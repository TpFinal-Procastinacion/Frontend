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
  doc,
  getDocs,
  serverTimestamp,
  writeBatch,
} from "firebase/firestore";

const environmentPromise = initializeTestEnvironment({
  projectId: "antiadiccion-ranking-integration",
  firestore: {
    rules: readFileSync(new URL("../firestore.rules", import.meta.url), "utf8"),
  },
});
let environment;

const member = (alias) => ({
  alias,
  tiempoUsoMs: 15 * 60 * 1000,
  tareasCompletadas: 2,
  rachaDias: 4,
  fecha: "2026-10-14",
  actualizadoEn: serverTimestamp(),
  expiraEn: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
});

before(async () => {
  environment = await environmentPromise;
});

beforeEach(async () => {
  await environment.clearFirestore();
});

after(async () => {
  await environment.cleanup();
});

test("two anonymous members can create and join by code, but outsiders cannot read rankings", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const bob = environment.authenticatedContext("bob", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const outsider = environment.authenticatedContext("outsider", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const groupRef = doc(alice, "grupos/ABCDEFGHJK");
  const aliceMember = doc(alice, "grupos/ABCDEFGHJK/miembros/alice");
  const createBatch = writeBatch(alice);
  createBatch.set(groupRef, { creadoEn: serverTimestamp(), cantidadMiembros: 1 });
  createBatch.set(aliceMember, member("Al"));
  await assertSucceeds(createBatch.commit());

  const joinBatch = writeBatch(bob);
  joinBatch.update(doc(bob, "grupos/ABCDEFGHJK"), { cantidadMiembros: 2 });
  joinBatch.set(doc(bob, "grupos/ABCDEFGHJK/miembros/bob"), member("Bea"));
  await assertSucceeds(joinBatch.commit());

  const members = await getDocs(collection(alice, "grupos/ABCDEFGHJK/miembros"));
  assert.equal(members.size, 2);
  assert.deepEqual(
    Object.keys(members.docs[0].data()).sort(),
    [
      "actualizadoEn",
      "alias",
      "expiraEn",
      "fecha",
      "rachaDias",
      "tareasCompletadas",
      "tiempoUsoMs",
    ].sort(),
  );
  await assertFails(getDocs(collection(outsider, "grupos/ABCDEFGHJK/miembros")));
});
