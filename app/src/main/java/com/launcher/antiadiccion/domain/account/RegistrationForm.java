package com.launcher.antiadiccion.domain.account;

import java.time.LocalDate;

/** Datos del formulario de registro; la contraseña solo se valida localmente. */
public record RegistrationForm(
        String nombre,
        String apellido,
        String username,
        Genero genero,
        String pais,
        LocalDate fechaNacimiento,
        String correo,
        String contrasena,
        String confirmacion) {
}
