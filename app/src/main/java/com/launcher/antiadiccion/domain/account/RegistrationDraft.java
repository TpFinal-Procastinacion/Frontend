package com.launcher.antiadiccion.domain.account;

import java.time.LocalDate;
import java.util.Objects;

/** Datos ya validados que se guardan en el perfil; nunca incluye contraseña ni correo. */
public record RegistrationDraft(
        String nombre,
        String apellido,
        String username,
        Genero genero,
        String pais,
        LocalDate fechaNacimiento) {
    public RegistrationDraft {
        Objects.requireNonNull(nombre);
        Objects.requireNonNull(apellido);
        Objects.requireNonNull(username);
        Objects.requireNonNull(genero);
        Objects.requireNonNull(pais);
        Objects.requireNonNull(fechaNacimiento);
    }
}
