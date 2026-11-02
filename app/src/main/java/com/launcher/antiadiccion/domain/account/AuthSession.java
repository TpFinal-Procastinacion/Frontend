package com.launcher.antiadiccion.domain.account;

/**
 * Estado de la identidad en Firebase Auth. {@code uid} nulo significa sin sesión.
 * {@code legacyAnonymous} marca la identidad anónima de la versión 005, que nunca es una cuenta activa.
 */
public record AuthSession(String uid, boolean legacyAnonymous, boolean revoked) {
    public static final AuthSession NONE = new AuthSession(null, false, false);
    public static final AuthSession REVOKED = new AuthSession(null, false, true);

    public boolean hasRegisteredIdentity() {
        return uid != null && !legacyAnonymous;
    }
}
