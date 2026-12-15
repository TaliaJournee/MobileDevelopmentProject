
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  deleteDoc,
  doc,
  GeoPoint,
  getDoc,
  runTransaction,
  setDoc,
  updateDoc,
} from "firebase/firestore";

async function createEnvironment() {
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

function createStoreData(ownerId) {
  return {
    ownerId,
    name: "Test Bakery",
    category: "Bakery",
    location: new GeoPoint(51.16, 4.49),
    address: "Teststraat 10",
    postalCode: "2530",
    city: "Boechout",
  };
}

test("A merchant can register and read their own store", async () => {
  const environment = await createEnvironment();

  try {
    const merchantId = "store-registration-merchant";
    const email = "store-merchant@example.com";

    const db = environment.authenticatedContext(
      merchantId,
      { email }
    ).firestore();

    await assertSucceeds(setDoc(doc(db, "users", merchantId), {
      name: "Test Merchant",
      email,
      role: "merchant",
    }));

    const storeRef = doc(db, "stores", merchantId);
    const store = createStoreData(merchantId);

    await assertSucceeds(runTransaction(db, async transaction => {
      const existing = await transaction.get(storeRef);

      assert.equal(existing.exists(), false);

      transaction.set(storeRef, store);
    }));

    const snapshot = await assertSucceeds(getDoc(storeRef));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), store);
  } finally {
    await environment.cleanup();
  }
});

test("A customer can read registered store details", async () => {
  const environment = await createEnvironment();

  try {
    const merchantId = "store-reading-merchant";
    const customerId = "store-reading-customer";

    const merchantEmail = "reading-merchant@example.com";
    const customerEmail = "reading-customer@example.com";

    const merchantDb = environment.authenticatedContext(
      merchantId,
      { email: merchantEmail }
    ).firestore();

    const customerDb = environment.authenticatedContext(
      customerId,
      { email: customerEmail }
    ).firestore();

    await assertSucceeds(setDoc(
      doc(merchantDb, "users", merchantId),
      {
        name: "Test Merchant",
        email: merchantEmail,
        role: "merchant",
      }
    ));

    await assertSucceeds(setDoc(
      doc(customerDb, "users", customerId),
      {
        name: "Test Customer",
        email: customerEmail,
        role: "customer",
      }
    ));

    const store = createStoreData(merchantId);

    await assertSucceeds(setDoc(
      doc(merchantDb, "stores", merchantId),
      store
    ));

    const snapshot = await assertSucceeds(getDoc(
      doc(customerDb, "stores", merchantId)
    ));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), store);
  } finally {
    await environment.cleanup();
  }
});

test("Store registration preserves ownership and store data", async () => {
  const environment = await createEnvironment();

  try {
    const merchantId = "store-protection-merchant";
    const email = "protection-merchant@example.com";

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

    const storeRef = doc(db, "stores", merchantId);
    const store = createStoreData(merchantId);

    await assertSucceeds(setDoc(storeRef, store));

    const snapshot = await assertSucceeds(getDoc(storeRef));

    assert.equal(snapshot.exists(), true);
    assert.equal(snapshot.id, merchantId);
    assert.equal(snapshot.data().ownerId, merchantId);
    assert.deepEqual(snapshot.data(), store);
  } finally {
    await environment.cleanup();
  }
});

test.todo("Stores enforce ownership and access restrictions");
