import { readFileSync } from "node:fs";
import assert from "node:assert/strict";
import { after, before, beforeEach, test } from "node:test";
import {
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  doc,
  getDocs,
  runTransaction,
  serverTimestamp,
  writeBatch,
} from "firebase/firestore";

let environment;

before(async () => {
  environment = await initializeTestEnvironment({
    projectId: "antiadiccion-ranking-deletion",
    firestore: {
      rules: readFileSync(new URL("../firestore.rules", import.meta.url), "utf8"),
    },
  });
});

beforeEach(async () => {
  await environment.clearFirestore();
});

after(async () => {
  await environment.cleanup();
});

test("deleted member disappears from every group visible to a friend", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const bob = environment.authenticatedContext("bob", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    for (const code of ["ABCDEFGHJK", "BCDEFGHJKM"]) {
      const db = context.firestore();
      await db.doc(`grupos/${code}`).set({ creadoEn: new Date(), cantidadMiembros: 2 });
      await db.doc(`grupos/${code}/miembros/alice`).set({ alias: "Al" });
      await db.doc(`grupos/${code}/miembros/bob`).set({ alias: "Bea" });
    }
  });

  for (const code of ["ABCDEFGHJK", "BCDEFGHJKM"]) {
    const batch = writeBatch(alice);
    batch.update(doc(alice, `grupos/${code}`), { cantidadMiembros: 1 });
    batch.delete(doc(alice, `grupos/${code}/miembros/alice`));
    await assertSucceeds(batch.commit());
    const remaining = await getDocs(collection(bob, `grupos/${code}/miembros`));
    assert.deepEqual(remaining.docs.map((snapshot) => snapshot.id), ["bob"]);
  }
});

test("removing an already missing member document is idempotent", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const bob = environment.authenticatedContext("bob", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc("grupos/ABCDEFGHJK").set({ creadoEn: new Date(), cantidadMiembros: 1 });
    await db.doc("grupos/ABCDEFGHJK/miembros/bob").set({ alias: "Bea" });
  });

  await runTransaction(alice, async (transaction) => {
    const group = doc(alice, "grupos/ABCDEFGHJK");
    const member = doc(alice, "grupos/ABCDEFGHJK/miembros/alice");
    const groupSnapshot = await transaction.get(group);
    if (!groupSnapshot.exists()) return;
    const memberSnapshot = await transaction.get(member);
    if (!memberSnapshot.exists()) return;
    transaction.delete(member);
  });

  const remaining = await getDocs(collection(bob, "grupos/ABCDEFGHJK/miembros"));
  assert.deepEqual(remaining.docs.map((snapshot) => snapshot.id), ["bob"]);
});
