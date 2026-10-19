import { readFileSync } from "node:fs";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from "firebase/firestore";

const projectId = "antiadiccion-ranking-tests";
const code = "ABCDEFGHJK";
const rules = readFileSync(new URL("../firestore.rules", import.meta.url), "utf8");

let environment;

const member = (alias = "Amigo", overrides = {}) => ({
  alias,
  tiempoUsoMs: 3_600_000,
  tareasCompletadas: 4,
  rachaDias: 3,
  fecha: "2026-10-14",
  actualizadoEn: serverTimestamp(),
  expiraEn: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
  ...overrides,
});

before(async () => {
  environment = await initializeTestEnvironment({
    projectId,
    firestore: { rules },
  });
});

beforeEach(async () => {
  await environment.clearFirestore();
});

after(async () => {
  await environment.cleanup();
});

test("only the authenticated owner can write their own member document", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const bob = environment.authenticatedContext("bob", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    await context.firestore().doc(`grupos/${code}`).set({
      creadoEn: new Date(),
      cantidadMiembros: 1,
    });
    await context.firestore().doc(`grupos/${code}/miembros/alice`).set(member());
  });

  await assertFails(updateDoc(doc(bob, `grupos/${code}/miembros/alice`), member()));
  await assertSucceeds(updateDoc(doc(alice, `grupos/${code}/miembros/alice`), member()));
});

test("nonmembers cannot read members or list groups", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  const bob = environment.authenticatedContext("bob", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    await context.firestore().doc(`grupos/${code}`).set({
      creadoEn: new Date(),
      cantidadMiembros: 1,
    });
    await context.firestore().doc(`grupos/${code}/miembros/alice`).set(member());
  });

  await assertFails(getDoc(doc(bob, `grupos/${code}/miembros/alice`)));
  await assertFails(getDocs(collection(bob, "grupos")));
  await assertSucceeds(getDoc(doc(bob, `grupos/${code}`)));
});

test("member documents reject extra fields and invalid values", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    await context.firestore().doc(`grupos/${code}`).set({
      creadoEn: new Date(),
      cantidadMiembros: 1,
    });
    await context.firestore().doc(`grupos/${code}/miembros/alice`).set(member());
  });

  await assertFails(updateDoc(
    doc(alice, `grupos/${code}/miembros/alice`),
    member("Amigo", { usoPorApp: { packageName: "private.app", minutes: 10 } }),
  ));
  await assertFails(updateDoc(doc(alice, `grupos/${code}/miembros/alice`), member("A")));
  await assertFails(updateDoc(
    doc(alice, `grupos/${code}/miembros/alice`),
    member("Amigo", { tiempoUsoMs: -1 }),
  ));
});

test("unauthenticated users cannot read or write members", async () => {
  const unauthenticatedDb = environment.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthenticatedDb, `grupos/${code}/miembros/alice`)));
  await assertFails(setDoc(
    doc(unauthenticatedDb, `grupos/${code}/miembros/alice`),
    member(),
  ));
});

test("group codes reject ambiguous or invalid characters", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();
  await assertFails(setDoc(doc(alice, "grupos/ABCDEFGHIK"), {
    creadoEn: serverTimestamp(),
    cantidadMiembros: 1,
  }));
});

test("a member can delete only their own member document", async () => {
  const alice = environment.authenticatedContext("alice", {
    firebase: { sign_in_provider: "anonymous" },
  }).firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`grupos/${code}`).set({
      creadoEn: new Date(),
      cantidadMiembros: 2,
    });
    await db.doc(`grupos/${code}/miembros/alice`).set(member("Al"));
    await db.doc(`grupos/${code}/miembros/bob`).set(member("Bea"));
  });

  const batch = writeBatch(alice);
  batch.update(doc(alice, `grupos/${code}`), { cantidadMiembros: 1 });
  batch.delete(doc(alice, `grupos/${code}/miembros/alice`));
  await assertSucceeds(batch.commit());
});
