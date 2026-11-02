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
import {
  anonymousToken,
  GROUP_CODE as code,
  member,
  seedAccount,
} from "./account.helpers.js";

const rules = readFileSync(new URL("../firestore.rules", import.meta.url), "utf8");
let environment;

const stamp = (uid, alias, overrides = {}) =>
  member(uid, alias, { actualizadoEn: serverTimestamp(), ...overrides });

const seedGroup = async (members) => {
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`grupos/${code}`).set({ creadoEn: new Date(), cantidadMiembros: members.length });
    for (const uid of members) {
      await db.doc(`grupos/${code}/miembros/${uid}`).set(member(uid, uid));
    }
  });
};

before(async () => {
  environment = await initializeTestEnvironment({
    projectId: "antiadiccion-ranking-tests",
    firestore: { rules },
  });
});

beforeEach(async () => {
  await environment.clearFirestore();
});

after(async () => {
  await environment.cleanup();
});

test("only the active account owner can write their own member document", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  const bob = await seedAccount(environment, "bob", "bob");
  await seedGroup(["alice"]);

  await assertFails(updateDoc(doc(bob, `grupos/${code}/miembros/alice`), stamp("alice", "alice")));
  await assertSucceeds(updateDoc(doc(alice, `grupos/${code}/miembros/alice`), stamp("alice", "alice")));
});

test("the visible alias must be the account username", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  await seedGroup(["alice"]);

  await assertFails(updateDoc(doc(alice, `grupos/${code}/miembros/alice`), stamp("alice", "otro.nombre")));
});

test("nonmembers cannot read members or list groups", async () => {
  await seedAccount(environment, "alice", "alice");
  const bob = await seedAccount(environment, "bob", "bob");
  await seedGroup(["alice"]);

  await assertFails(getDoc(doc(bob, `grupos/${code}/miembros/alice`)));
  await assertFails(getDocs(collection(bob, "grupos")));
  await assertSucceeds(getDoc(doc(bob, `grupos/${code}`)));
});

test("member documents reject extra fields and invalid values", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  await seedGroup(["alice"]);
  const target = doc(alice, `grupos/${code}/miembros/alice`);

  await assertFails(updateDoc(target, stamp("alice", "alice", {
    usoPorApp: { packageName: "private.app", minutes: 10 },
  })));
  await assertFails(updateDoc(target, stamp("alice", "alice", { tiempoUsoMs: -1 })));
  await assertFails(updateDoc(target, stamp("alice", "alice", { nombre: "Martina" })));
});

test("unauthenticated users cannot read or write members", async () => {
  const unauthenticatedDb = environment.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthenticatedDb, `grupos/${code}/miembros/alice`)));
  await assertFails(setDoc(doc(unauthenticatedDb, `grupos/${code}/miembros/alice`), stamp("alice", "alice")));
});

test("legacy anonymous identities cannot read or publish, only leave their own group", async () => {
  await seedGroup(["legacy", "bob"]);
  const legacy = environment.authenticatedContext("legacy", anonymousToken).firestore();

  await assertFails(getDoc(doc(legacy, `grupos/${code}`)));
  await assertFails(updateDoc(doc(legacy, `grupos/${code}/miembros/legacy`), stamp("legacy", "legacy")));

  const batch = writeBatch(legacy);
  batch.update(doc(legacy, `grupos/${code}`), { cantidadMiembros: 1 });
  batch.delete(doc(legacy, `grupos/${code}/miembros/legacy`));
  await assertSucceeds(batch.commit());
});

test("accounts without an active profile cannot use the ranking", async () => {
  const noProfile = environment.authenticatedContext("ghost", {
    firebase: { sign_in_provider: "password" },
  }).firestore();
  await seedGroup(["alice"]);

  await assertFails(getDoc(doc(noProfile, `grupos/${code}`)));
});

test("group codes reject ambiguous or invalid characters", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  await assertFails(setDoc(doc(alice, "grupos/ABCDEFGHIK"), {
    creadoEn: serverTimestamp(),
    cantidadMiembros: 1,
  }));
});

test("two accounts can create and join by code, outsiders cannot read, and only the username is exposed", async () => {
  const alice = await seedAccount(environment, "alice", "alice");
  const bob = await seedAccount(environment, "bob", "bob");
  const outsider = await seedAccount(environment, "outsider", "outsider");

  const create = writeBatch(alice);
  create.set(doc(alice, `grupos/${code}`), { creadoEn: serverTimestamp(), cantidadMiembros: 1 });
  create.set(doc(alice, `grupos/${code}/miembros/alice`), stamp("alice", "alice"));
  await assertSucceeds(create.commit());

  const join = writeBatch(bob);
  join.update(doc(bob, `grupos/${code}`), { cantidadMiembros: 2 });
  join.set(doc(bob, `grupos/${code}/miembros/bob`), stamp("bob", "bob"));
  await assertSucceeds(join.commit());

  const members = await getDocs(collection(alice, `grupos/${code}/miembros`));
  const keys = Object.keys(members.docs[0].data());
  for (const field of ["nombre", "apellido", "genero", "pais", "fechaNacimiento", "correo", "email"]) {
    if (keys.includes(field)) throw new Error(`El ranking expone el campo privado ${field}`);
  }
  await assertFails(getDocs(collection(outsider, `grupos/${code}/miembros`)));
});
