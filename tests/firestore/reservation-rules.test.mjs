import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  Timestamp,
  doc,
  getDoc,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  collection,
  getDocs,
  query,
  where,
} from "firebase/firestore";

test("A customer can reserve stock but cannot lower stock separately", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(new URL("../../firestore.rules", import.meta.url), "utf8"),
    },
  });

  try {
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(doc(db, "users/customer-a"), { role: "customer" });
      await setDoc(doc(db, "bags/bag-a"), {
        storeId: "store-a",
        active: true,
        quantityLeft: 5,
        pickupEnd: Timestamp.fromMillis(Date.now() + 3_600_000),
      });
    });

    const db = environment.authenticatedContext("customer-a").firestore();
    const bagRef = doc(db, "bags/bag-a");
    const reservationRef = doc(db, "reservations/reservation-a");
    const quantity = 2;

    await assertSucceeds(runTransaction(db, async (transaction) => {
      const bag = await transaction.get(bagRef);

      transaction.set(reservationRef, {
        bagId: bagRef.id,
        storeId: bag.get("storeId"),
        customerId: "customer-a",
        quantity,
        pickupCode: "ABC234",
        status: "reserved",
        createdAt: serverTimestamp(),
      });
      transaction.update(bagRef, {
        quantityLeft: bag.get("quantityLeft") - quantity,
        lastReservationId: reservationRef.id,
      });
    }));

    assert.equal((await getDoc(bagRef)).get("quantityLeft"), 3);

    await assertFails(updateDoc(bagRef, {
      quantityLeft: 2,
      lastReservationId: "missing-reservation",
    }));

    assert.equal((await getDoc(bagRef)).get("quantityLeft"), 3);

    await environment.withSecurityRulesDisabled(async (context) => {
      const reservation = await getDoc(doc(context.firestore(), reservationRef.path));
      assert.equal(reservation.get("quantity"), 2);
    });
  } finally {
    await environment.cleanup();
  }
});

test("Only one of two customers can reserve the last bag", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(new URL("../../firestore.rules", import.meta.url), "utf8"),
    },
  });

  const bagId = "last-bag";
  const customers = ["last-bag-customer-a", "last-bag-customer-b"];

  try {
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      for (const customerId of customers) {
        await setDoc(doc(db, "users", customerId), { role: "customer" });
      }
      await setDoc(doc(db, "bags", bagId), {
        storeId: "last-bag-store",
        active: true,
        quantityLeft: 1,
        pickupEnd: Timestamp.fromMillis(Date.now() + 3_600_000),
      });
    });

    function reserveLastBag(customerId) {
      const db = environment.authenticatedContext(customerId).firestore();
      const bagRef = doc(db, "bags", bagId);
      const reservationRef = doc(collection(db, "reservations"));

      return runTransaction(db, async (transaction) => {
        const bag = await transaction.get(bagRef);
        const quantityLeft = bag.get("quantityLeft");

        if (quantityLeft < 1) {
          throw new Error("Insufficient stock.");
        }

        transaction.set(reservationRef, {
          bagId,
          storeId: bag.get("storeId"),
          customerId,
          quantity: 1,
          pickupCode: "ABC234",
          status: "reserved",
          createdAt: serverTimestamp(),
        });
        transaction.update(bagRef, {
          quantityLeft: quantityLeft - 1,
          lastReservationId: reservationRef.id,
        });

        return { customerId, reservationId: reservationRef.id };
      });
    }

    const results = await Promise.allSettled(customers.map(reserveLastBag));
    const successes = results.filter((result) => result.status === "fulfilled");
    const failures = results.filter((result) => result.status === "rejected");

    assert.equal(successes.length, 1, "Exactly one customer should succeed.");
    assert.equal(failures.length, 1, "Exactly one customer should be refused.");
    const failure = failures[0].reason;
    assert.ok(
      failure.message === "Insufficient stock." || failure.code === "permission-denied",
      `Unexpected reservation failure: ${failure.code ?? failure.message}`
    );

    const losingCustomer = customers[results.findIndex((result) => result.status === "rejected")];
    await assert.rejects(
      () => reserveLastBag(losingCustomer),
      { message: "Insufficient stock." }
    );

    const winner = successes[0].value;
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      const bag = await getDoc(doc(db, "bags", bagId));
      const reservations = await getDocs(collection(db, "reservations"));
      const matching = reservations.docs.filter((entry) => entry.get("bagId") === bagId);

      assert.equal(bag.get("quantityLeft"), 0);
      assert.equal(matching.length, 1);
      assert.equal(matching[0].id, winner.reservationId);
      assert.equal(matching[0].get("customerId"), winner.customerId);
      assert.equal(matching[0].get("quantity"), 1);
      assert.equal(bag.get("lastReservationId"), winner.reservationId);
    });
  } finally {
    await environment.cleanup();
  }
});

test("A customer can query only their own reservations", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(new URL("../../firestore.rules", import.meta.url), "utf8"),
    },
  });

  const customerA = "orders-customer-a";
  const customerB = "orders-customer-b";

  try {
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(doc(db, "users", customerA), { role: "customer" });
      await setDoc(doc(db, "users", customerB), { role: "customer" });
      await setDoc(doc(db, "reservations/orders-a"), {
        customerId: customerA,
        storeId: "orders-store",
        pickupCode: "ABC234",
      });
      await setDoc(doc(db, "reservations/orders-b"), {
        customerId: customerB,
        storeId: "orders-store",
        pickupCode: "DEF567",
      });
    });

    const db = environment.authenticatedContext(customerA).firestore();
    const reservations = collection(db, "reservations");

    const ownOrders = await assertSucceeds(
      getDocs(query(reservations, where("customerId", "==", customerA)))
    );
    assert.deepEqual(ownOrders.docs.map((entry) => entry.id), ["orders-a"]);
    assert.equal(ownOrders.docs[0].get("pickupCode"), "ABC234");

    await assertFails(
      getDocs(query(reservations, where("customerId", "==", customerB)))
    );
    await assertFails(getDocs(reservations));
  } finally {
    await environment.cleanup();
  }
});

test("A merchant can collect their own reserved order", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  const merchantId = "pickup-merchant-a";
  const customerId = "pickup-customer-a";
  const reservationId = "pickup-reservation-a";
  const bagId = "pickup-bag-a";

  const reservationData = {
    bagId,
    storeId: merchantId,
    customerId,
    quantity: 2,
    pickupCode: "ABC234",
    status: "reserved",
    createdAt: Timestamp.now(),
  };

  try {
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();

      await setDoc(doc(db, "users", merchantId), {
        role: "merchant",
      });

      await setDoc(doc(db, "users", customerId), {
        role: "customer",
      });

      await setDoc(doc(db, "stores", merchantId), {
        ownerId: merchantId,
      });

      await setDoc(doc(db, "bags", bagId), {
        storeId: merchantId,
        quantityLeft: 3,
      });

      await setDoc(
        doc(db, "reservations", reservationId),
        reservationData
      );
    });

    const db = environment.authenticatedContext(merchantId).firestore();
    const reservationRef = doc(db, "reservations", reservationId);

    const reservation = await assertSucceeds(getDoc(reservationRef));

    assert.equal(reservation.get("status"), "reserved");

    await assertSucceeds(
      updateDoc(reservationRef, {
        status: "collected",
      })
    );

    const collectedReservation = await getDoc(reservationRef);

    assert.deepEqual(collectedReservation.data(), {
      ...reservationData,
      status: "collected",
    });

    await environment.withSecurityRulesDisabled(async (context) => {
      const bag = await getDoc(
        doc(context.firestore(), "bags", bagId)
      );

      assert.equal(bag.get("quantityLeft"), 3);
    });
  } finally {
    await environment.cleanup();
  }
});

test("Collecting a reservation preserves reservation data and stock", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  const merchantId = "integrity-merchant";
  const customerId = "integrity-customer";
  const bagId = "integrity-bag";
  const reservationId = "integrity-reservation";

  const reservationData = {
    bagId,
    storeId: merchantId,
    customerId,
    quantity: 2,
    pickupCode: "ABC234",
    status: "reserved",
    createdAt: Timestamp.now(),
  };

  const bagData = {
    storeId: merchantId,
    quantityTotal: 5,
    quantityLeft: 3,
  };

  try {
    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();

      await setDoc(doc(db, "users", merchantId), {
        role: "merchant",
      });

      await setDoc(doc(db, "users", customerId), {
        role: "customer",
      });

      await setDoc(doc(db, "stores", merchantId), {
        ownerId: merchantId,
      });

      await setDoc(doc(db, "bags", bagId), bagData);

      await setDoc(
        doc(db, "reservations", reservationId),
        reservationData
      );
    });

    const merchantDb = environment
      .authenticatedContext(merchantId)
      .firestore();

    const reservationRef = doc(
      merchantDb,
      "reservations",
      reservationId
    );

    await assertSucceeds(
      updateDoc(reservationRef, {
        status: "collected",
      })
    );

    await environment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();

      const reservation = await getDoc(
        doc(db, "reservations", reservationId)
      );

      const bag = await getDoc(
        doc(db, "bags", bagId)
      );

      assert.deepEqual(reservation.data(), {
        ...reservationData,
        status: "collected",
      });

      assert.deepEqual(bag.data(), bagData);
    });

    const customerDb = environment
      .authenticatedContext(customerId)
      .firestore();

    const customerReservations = await assertSucceeds(
      getDocs(
        query(
          collection(customerDb, "reservations"),
          where("customerId", "==", customerId)
        )
      )
    );

    const customerReservation = customerReservations.docs.find(
      (reservation) => reservation.id === reservationId
    );

    assert.ok(customerReservation);
    assert.equal(customerReservation.get("status"), "collected");
  } finally {
    await environment.cleanup();
  }
});