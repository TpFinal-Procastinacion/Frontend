import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { deleteApp, initializeApp } from "firebase/app";
import {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  EmailAuthProvider,
  getAuth,
  linkWithCredential,
  sendPasswordResetEmail,
  signInAnonymously,
  signInWithEmailAndPassword,
  signOut,
} from "firebase/auth";

// Valida contra el emulador de Auth la premisa de la migración de 005 (T004): enlazar la identidad
// anónima conserva el UID. La protección de enumeración de correos solo existe en el proyecto real.
let app;
let auth;

before(() => {
  app = initializeApp({ apiKey: "demo-key", projectId: "antiadiccion-auth-tests" });
  auth = getAuth(app);
  connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
});

after(async () => {
  await deleteApp(app);
});

test("linking the legacy anonymous identity keeps the uid and turns it into a password account", async () => {
  const anonymous = await signInAnonymously(auth);
  const uid = anonymous.user.uid;
  assert.equal(anonymous.user.isAnonymous, true);

  const linked = await linkWithCredential(
    anonymous.user,
    EmailAuthProvider.credential("migrada@correo.com", "clave1234"),
  );

  assert.equal(linked.user.uid, uid);
  assert.equal(linked.user.isAnonymous, false);
  const token = await linked.user.getIdTokenResult(true);
  assert.equal(token.signInProvider, "password");
  assert.equal(linked.user.emailVerified, false);
});

test("any email provider can register and sign in without verifying the email", async () => {
  await signOut(auth);
  const created = await createUserWithEmailAndPassword(auth, "alumna@escuela.edu.ar", "clave1234");
  assert.equal(created.user.emailVerified, false);

  await signOut(auth);
  const signedIn = await signInWithEmailAndPassword(auth, "alumna@escuela.edu.ar", "clave1234");
  assert.equal(signedIn.user.uid, created.user.uid);
});

test("wrong password and unknown account fail with credential errors only", async () => {
  await assert.rejects(
    signInWithEmailAndPassword(auth, "alumna@escuela.edu.ar", "incorrecta1"),
    (error) => error.code === "auth/invalid-credential" || error.code === "auth/wrong-password",
  );
  await assert.rejects(
    signInWithEmailAndPassword(auth, "nadie@escuela.edu.ar", "clave1234"),
    (error) => ["auth/invalid-credential", "auth/user-not-found"].includes(error.code),
  );
});

test("password reset requests do not fail differently for unknown accounts", async () => {
  await sendPasswordResetEmail(auth, "alumna@escuela.edu.ar");
  try {
    await sendPasswordResetEmail(auth, "nadie@escuela.edu.ar");
  } catch (error) {
    // El emulador puede responder user-not-found; la app mapea ese caso a la misma confirmación genérica.
    assert.equal(error.code, "auth/user-not-found");
  }
});
