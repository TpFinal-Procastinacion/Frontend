package com.launcher.antiadiccion.domain.account;

/** Progreso de una operación recuperable. Nunca contiene contraseñas, correos ni fecha de nacimiento. */
public record ProgresoOperacion(String uid, Tipo tipo, Etapa etapa) {
    public enum Tipo {
        REGISTRO,
        ELIMINACION
    }

    public enum Etapa {
        INICIADA,
        PERFIL_MARCADO,
        MEMBRESIAS_ELIMINADAS,
        PERFIL_ELIMINADO
    }
}
