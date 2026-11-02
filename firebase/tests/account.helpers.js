export const GROUP_CODE = "ABCDEFGHJK";

export const profile = (uid, username, overrides = {}) => ({
  uid,
  nombre: "Martina",
  apellido: "Gómez",
  username,
  genero: "FEMENINO",
  pais: "AR",
  fechaNacimiento: "2010-05-20",
  estado: "activo",
  ...overrides,
});

export const passwordToken = { firebase: { sign_in_provider: "password" } };
export const anonymousToken = { firebase: { sign_in_provider: "anonymous" } };

/** Crea una cuenta registrada con perfil y reserva de username ya existentes. */
export async function seedAccount(environment, uid, username, overrides = {}) {
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`perfiles/${uid}`).set(profile(uid, username, overrides));
    await db.doc(`usernames/${username}`).set({ uid });
  });
  return environment.authenticatedContext(uid, passwordToken).firestore();
}

export const member = (uid, alias, overrides = {}) => ({
  uid,
  alias,
  tiempoUsoMs: 3_600_000,
  tareasCompletadas: 4,
  rachaDias: 3,
  fecha: "2026-10-14",
  actualizadoEn: new Date(),
  expiraEn: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
  ...overrides,
});
