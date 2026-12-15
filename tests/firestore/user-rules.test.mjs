
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import {
  assertSucceeds,
  initializeTestEnvironment,
  assertFails,
} from "@firebase/rules-unit-testing";
import {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  collection,
  deleteDoc,
  getDocs,
} from "firebase/firestore";

test("A customer can create and read their own profile", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  try {
    const db = environment.authenticatedContext(
      "profile-customer",
      { email: "customer@example.com" }
    ).firestore();

    const profileRef = doc(db, "users/profile-customer");

    const profile = {
      name: "Test Customer",
      email: "customer@example.com",
      role: "customer",
    };

    await assertSucceeds(setDoc(profileRef, profile));

    const snapshot = await assertSucceeds(getDoc(profileRef));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), profile);
  } finally {
    await environment.cleanup();
  }
});

test("A merchant can create and read their own profile", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  try {
    const db = environment.authenticatedContext(
      "profile-merchant",
      { email: "merchant@example.com" }
    ).firestore();

    const profileRef = doc(db, "users/profile-merchant");

    const profile = {
      name: "Test Merchant",
      email: "merchant@example.com",
      role: "merchant",
    };

    await assertSucceeds(setDoc(profileRef, profile));

    const snapshot = await assertSucceeds(getDoc(profileRef));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), profile);
  } finally {
    await environment.cleanup();
  }
});

test("A user can update their own display name", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  try {
    const db = environment.authenticatedContext(
      "profile-update",
      { email: "update@example.com" }
    ).firestore();

    const profileRef = doc(db, "users/profile-update");

    await assertSucceeds(setDoc(profileRef, {
      name: "Original Name",
      email: "update@example.com",
      role: "customer",
    }));

    await assertSucceeds(updateDoc(profileRef, {
      name: "Updated Name",
    }));

    const snapshot = await assertSucceeds(getDoc(profileRef));

    assert.deepEqual(snapshot.data(), {
      name: "Updated Name",
      email: "update@example.com",
      role: "customer",
    });
  } finally {
    await environment.cleanup();
  }
});

test("User profiles enforce access restrictions", async () => {
  const environment = await initializeTestEnvironment({
    projectId: "demo-k8-rules",
    firestore: {
      rules: await readFile(
        new URL("../../firestore.rules", import.meta.url),
        "utf8"
      ),
    },
  });

  try {
    const ownerId = "protected-profile-owner";
    const profile = {
      name: "Protected Profile",
      email: "owner@example.com",
      role: "customer",
    };

    const ownerDb = environment.authenticatedContext(
      ownerId,
      { email: profile.email }
    ).firestore();

    const otherDb = environment.authenticatedContext(
      "protected-profile-other",
      { email: "other@example.com" }
    ).firestore();

    const anonymousDb =
      environment.unauthenticatedContext().firestore();

    const ownerRef = doc(ownerDb, "users", ownerId);
    const otherRef = doc(otherDb, "users", ownerId);
    const anonymousRef = doc(anonymousDb, "users", ownerId);

    await assertSucceeds(setDoc(ownerRef, profile));

    await assertFails(getDoc(anonymousRef));
    await assertFails(getDoc(otherRef));

    await assertFails(updateDoc(otherRef, {
      name: "Changed Name",
    }));

    await assertFails(updateDoc(ownerRef, {
      role: "merchant",
    }));

    await assertFails(updateDoc(ownerRef, {
      email: "changed@example.com",
    }));

    await assertFails(getDocs(collection(ownerDb, "users")));
    await assertFails(deleteDoc(ownerRef));

    const snapshot = await assertSucceeds(getDoc(ownerRef));

    assert.equal(snapshot.exists(), true);
    assert.deepEqual(snapshot.data(), profile);
  } finally {
    await environment.cleanup();
  }
});
