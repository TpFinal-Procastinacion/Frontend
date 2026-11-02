package com.launcher.antiadiccion.domain.account;

import java.time.LocalDate;

public record Perfil(
        String uid,
        String nombre,
        String apellido,
        String username,
        Genero genero,
        String pais,
        LocalDate fechaNacimiento,
        Estado estado) {
    public enum Estado {
        ACTIVO,
        ELIMINANDO
    }

    public boolean isActivo() {
        return estado == Estado.ACTIVO;
    }
}
