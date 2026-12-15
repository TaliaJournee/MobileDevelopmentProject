
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  doc,
  GeoPoint,
  getDoc,
  getDocs,
  query,
  setDoc,
  Timestamp,
  where,
} from "firebase/firestore";

async function createEnvironment() {
  assert.equal(
    process.env.FIRESTORE_EMULATOR_HOST,
    "127.0.0.1:8080",
    "Tests must run against the local Firestore emulator"
  );

  return initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });
}

async function createMerchant(environment, merchantId) {
  const email = `${merchantId}@example.com`;

  const db = environment.authenticatedContext(
    merchantId,
    { email }
  ).firestore();

  await assertSucceeds(setDoc(
    doc(db, "users", merchantId),
    {
      name: "Test Merchant",
      email,
      role: "merchant",
    }
  ));

  const store = {
    ownerId: merchantId,
    name: "Test Bakery",
    category: "Bakery",
    location: new GeoPoint(51.16, 4.49),
    address: "Teststraat 10",
    postalCode: "2530",
    city: "Boechout",
  };

  await assertSucceeds(setDoc(
    doc(db, "stores", merchantId),
    store
  ));

  return { db, store };
}

async function createCustomer(environment, customerId) {
  const email = `${customerId}@example.com`;

  const db = environment.authenticatedContext(
    customerId,
    { email }
  ).firestore();

  await assertSucceeds(setDoc(
    doc(db, "users", customerId),
    {
      name: "Test Customer",
      email,
      role: "customer",
    }
  ));

  return db;
}

function createBagData(store) {
  const now = Date.now();

  return {
    storeId: store.ownerId,
    storeName: store.name,
    title: "Surprise Bag",
    description: "Fresh bakery products",
    price: 4.5,
    originalValue: 12,
    quantityTotal: 3,
    quantityLeft: 3,
    pickupStart: Timestamp.fromMillis(now + 3600000),
    pickupEnd: Timestamp.fromMillis(now + 7200000),
    location: store.location,
    active: true,
    photoBase64: "",
  };
}

test("A merchant can publish a valid bag", async () => {
  const environment = await createEnvironment();

  try {
    const { db, store } = await createMerchant(
      environment,
      "bag-publication-merchant"
    );

    const bag = createBagData(store);

    await assertSucceeds(setDoc(
      doc(db, "bags", "valid-publication-bag"),
      bag
    ));

    const snapshot = await assertSucceeds(getDocs(
      query(
        collection(db, "bags"),
        where("storeId", "==", store.ownerId)
      )
    ));

    assert.equal(snapshot.size, 1);
    assert.deepEqual(snapshot.docs[0].data(), bag);
  } finally {
    await environment.cleanup();
  }
});

test("A customer can read an available bag", async () => {
  const environment = await createEnvironment();

  try {
    const { db, store } = await createMerchant(
      environment,
      "bag-reading-merchant"
    );

    const customerDb = await createCustomer(
      environment,
      "bag-reading-customer"
    );

    const bag = createBagData(store);

    await assertSucceeds(setDoc(
      doc(db, "bags", "customer-readable-bag"),
      bag
    ));

    const snapshot = await assertSucceeds(getDoc(
      doc(customerDb, "bags", "customer-readable-bag")
    ));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), bag);
  } finally {
    await environment.cleanup();
  }
});

test("A merchant cannot publish invalid bag data", async () => {
  const environment = await createEnvironment();

  try {
    const { db, store } = await createMerchant(
      environment,
      "bag-validation-merchant"
    );

    const bag = createBagData(store);

    const invalidCases = [
      { name: "empty-title", changes: { title: "" } },
      { name: "empty-description", changes: { description: "" } },
      { name: "zero-price", changes: { price: 0 } },
      { name: "negative-price", changes: { price: -1 } },
      { name: "zero-original-value", changes: { originalValue: 0 } },
      {
        name: "zero-quantity",
        changes: { quantityTotal: 0, quantityLeft: 0 },
      },
      {
        name: "decimal-quantity",
        changes: { quantityTotal: 1.5, quantityLeft: 1.5 },
      },
      {
        name: "incorrect-initial-stock",
        changes: { quantityLeft: 2 },
      },
      {
        name: "equal-pickup-times",
        changes: { pickupEnd: bag.pickupStart },
      },
      {
        name: "reversed-pickup-times",
        changes: {
          pickupEnd: Timestamp.fromMillis(
            bag.pickupStart.toMillis() - 60000
          ),
        },
      },
      {
        name: "expired-pickup-window",
        changes: {
          pickupStart: Timestamp.fromMillis(Date.now() - 7200000),
          pickupEnd: Timestamp.fromMillis(Date.now() - 3600000),
        },
      },
      { name: "invalid-photo", changes: { photoBase64: "invalid" } },
      { name: "inactive-bag", changes: { active: false } },
    ];

    for (const { name, changes } of invalidCases) {
      await assertFails(setDoc(
        doc(db, "bags", `invalid-bag-${name}`),
        { ...bag, ...changes }
      ));
    }

    const snapshot = await assertSucceeds(getDocs(
      query(
        collection(db, "bags"),
        where("storeId", "==", store.ownerId)
      )
    ));

    assert.equal(snapshot.empty, true);
  } finally {
    await environment.cleanup();
  }
});
