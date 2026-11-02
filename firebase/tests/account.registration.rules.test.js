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
  updateDoc,
  writeBatch,
} from "firebase/firestore";
import { passwordToken, profile, seedAccount } from "./account.helpers.js";

let environment;

before(async () => {
  environment = await initializeTestEnvironment({
    projectId: "antiadiccion-account-registration",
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

const register = (db, uid, username, overrides = {}) => {
  const batch = writeBatch(db);
  batch.set(doc(db, `usernames/${username}`), { uid });
  batch.set(doc(db, `perfiles/${uid}`), profile(uid, username, overrides));
  return batch.commit();
};

// El correo no está verificado en estos contextos: la cuenta debe funcionar igual (A7).
test("the owner creates profile and username reservation atomically", async () => {
  const alice = environment.authenticatedContext("alice", passwordToken).firestore();

  await assertSucceeds(register(alice, "alice", "alice.g"));
  await assertSucceeds(getDoc(doc(alice, "perfiles/alice")));
});

test("a username can only be reserved once", async () => {
  const bob = environment.authenticatedContext("bob", passwordToken).firestore();
  await seedAccount(environment, "alice", "alice.g");

  await assertFails(register(bob, "bob", "alice.g"));
});

test("a profile cannot be created for another uid or with extra or invalid fields", async () => {
  const alice = environment.authenticatedContext("alice", passwordToken).firestore();

  await assertFails(register(alice, "bob", "bob.x"));
  await assertFails(register(alice, "alice", "alice.a", { correo: "a@b.com" }));
  await assertFails(register(alice, "alice", "alice.b", { genero: "otro" }));
  await assertFails(register(alice, "alice", "alice.c", { fechaNacimiento: "20/05/2010" }));
  await assertFails(register(alice, "alice", "alice.d", { estado: "eliminando" }));
  await assertFails(register(alice, "alice", "AB"));
});

test("the profile username must match the reserved username", async () => {
  const alice = environment.authenticatedContext("alice", passwordToken).firestore();
  const batch = writeBatch(alice);
  batch.set(doc(alice, "usernames/reservado"), { uid: "alice" });
  batch.set(doc(alice, "perfiles/alice"), profile("alice", "otro.nombre"));

  await assertFails(batch.commit());
});

test("the private profile is readable only by its owner and never listable", async () => {
  const alice = await seedAccount(environment, "alice", "alice.g");
  const bob = await seedAccount(environment, "bob", "bob.g");
  const anonymous = environment.unauthenticatedContext().firestore();

  await assertSucceeds(getDoc(doc(alice, "perfiles/alice")));
  await assertFails(getDoc(doc(bob, "perfiles/alice")));
  await assertFails(getDoc(doc(anonymous, "perfiles/alice")));
  await assertFails(getDocs(collection(bob, "perfiles")));
});

test("username reservations support point lookups but never listing", async () => {
  const bob = await seedAccount(environment, "bob", "bob.g");
  await seedAccount(environment, "alice", "alice.g");
  const anonymous = environment.unauthenticatedContext().firestore();

  await assertSucceeds(getDoc(doc(bob, "usernames/alice.g")));
  await assertFails(getDocs(collection(bob, "usernames")));
  await assertFails(getDoc(doc(anonymous, "usernames/alice.g")));
});

test("the only profile update allowed is the irreversible active to deleting transition", async () => {
  const alice = await seedAccount(environment, "alice", "alice.g");
  const target = doc(alice, "perfiles/alice");

  await assertFails(updateDoc(target, { nombre: "Otro" }));
  await assertFails(updateDoc(target, { username: "nuevo.nombre" }));
  await assertSucceeds(updateDoc(target, { estado: "eliminando" }));
  await assertFails(updateDoc(target, { estado: "activo" }));
});
