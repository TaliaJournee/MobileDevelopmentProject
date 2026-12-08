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
} from "firebase/firestore";

test("A customer can reserve stock but cannot lower stock separately", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(new URL("./firestore.rules", import.meta.url), "utf8"),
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