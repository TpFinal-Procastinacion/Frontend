import { readFileSync } from "node:fs";
import assert from "node:assert/strict";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  collectionGroup,
  doc,
  getDocs,
  query,
  serverTimestamp,
  updateDoc,
  where,
  writeBatch,
} from "firebase/firestore";
import { member, seedAccount } from "./account.helpers.js";

let environment;

before(async () => {
  environment = await initializeTestEnvironment({
    projectId: "antiadiccion-account-deletion",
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

const seedGroups = async (codes, uids) => {
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    for (const code of codes) {
      await db.doc(`grupos/${code}`).set({ creadoEn: new Date(), cantidadMiembros: uids.length });
      for (const uid of uids) {
        await db.doc(`grupos/${code}/miembros/${uid}`).set(member(uid, uid));
      }
    }
  });
};

test("an account finds only its own memberships with a uid filter", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  await seedAccount(environment, "bob", "bob");
  await seedGroups(["ABCDEFGHJK", "BCDEFGHJKM"], ["alice", "bob"]);

  const own = await assertSucceeds(
    getDocs(query(collectionGroup(alice, "miembros"), where("uid", "==", "alice"))),
  );
  assert.equal(own.size, 2);
  await assertFails(getDocs(query(collectionGroup(alice, "miembros"), where("uid", "==", "bob"))));
  await assertFails(getDocs(collectionGroup(alice, "miembros")));
});

test("a deleted member disappears from every group visible to a friend", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  const bob = await seedAccount(environment, "bob", "bob");
  await seedGroups(["ABCDEFGHJK", "BCDEFGHJKM"], ["alice", "bob"]);

  for (const code of ["ABCDEFGHJK", "BCDEFGHJKM"]) {
    const batch = writeBatch(alice);
    batch.update(doc(alice, `grupos/${code}`), { cantidadMiembros: 1 });
    batch.delete(doc(alice, `grupos/${code}/miembros/alice`));
    await assertSucceeds(batch.commit());
    const remaining = await getDocs(collection(bob, `grupos/${code}/miembros`));
    assert.deepEqual(remaining.docs.map((snapshot) => snapshot.id), ["bob"]);
  }
});

test("an account being deleted can leave groups but can no longer publish", async () => {
  const alice = await seedAccount(environment, "alice", "alice", { estado: "eliminando" });
  await seedGroups(["ABCDEFGHJK"], ["alice", "bob"]);

  await assertFails(updateDoc(
    doc(alice, "grupos/ABCDEFGHJK/miembros/alice"),
    member("alice", "alice", { actualizadoEn: serverTimestamp() }),
  ));
  const batch = writeBatch(alice);
  batch.update(doc(alice, "grupos/ABCDEFGHJK"), { cantidadMiembros: 1 });
  batch.delete(doc(alice, "grupos/ABCDEFGHJK/miembros/alice"));
  await assertSucceeds(batch.commit());
});

test("an account being deleted can still query its own memberships", async () => {
  const alice = await seedAccount(environment, "alice", "alice", { estado: "eliminando" });
  await seedGroups(["ABCDEFGHJK"], ["alice", "bob"]);

  await assertSucceeds(
    getDocs(query(collectionGroup(alice, "miembros"), where("uid", "==", "alice"))),
  );
});

test("profile and username reservation can be removed only while deleting, and only by the owner", async () => {
  const active = await seedAccount(environment, "alice", "alice");
  const other = await seedAccount(environment, "bob", "bob");

  const early = writeBatch(active);
  early.delete(doc(active, "perfiles/alice"));
  early.delete(doc(active, "usernames/alice"));
  await assertFails(early.commit());

  await updateDoc(doc(active, "perfiles/alice"), { estado: "eliminando" });
  const foreign = writeBatch(other);
  foreign.delete(doc(other, "perfiles/alice"));
  foreign.delete(doc(other, "usernames/alice"));
  await assertFails(foreign.commit());

  const own = writeBatch(active);
  own.delete(doc(active, "perfiles/alice"));
  own.delete(doc(active, "usernames/alice"));
  await assertSucceeds(own.commit());
});
