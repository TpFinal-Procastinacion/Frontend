package com.launcher.antiadiccion.domain.account;

/** Estado de la cuenta derivado de Auth + perfil + operación en curso. */
public record Sesion(Estado estado, String uid, String nombre, String username, boolean avisoRevocada) {
    public enum Estado {
        SIN_SESION,
        AUTENTICANDO,
        PREPARANDO_PERFIL,
        ACTIVA,
        ELIMINANDO,
        REQUIERE_REAUTENTICACION
    }

    public static final Sesion SIN_SESION = new Sesion(Estado.SIN_SESION, null, null, null, false);

    public static Sesion sinSesionConAviso() {
        return new Sesion(Estado.SIN_SESION, null, null, null, true);
    }

    public static Sesion of(Estado estado) {
        return new Sesion(estado, null, null, null, false);
    }

    public static Sesion activa(String uid, String nombre, String username) {
        return new Sesion(Estado.ACTIVA, uid, nombre, username, false);
    }

    public boolean isActiva() {
        return estado == Estado.ACTIVA;
    }
}
