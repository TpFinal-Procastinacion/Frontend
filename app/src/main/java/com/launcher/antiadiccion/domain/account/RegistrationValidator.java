package com.launcher.antiadiccion.domain.account;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class RegistrationValidator {
    public static final int EDAD_MINIMA = 13;
    public static final int EDAD_MAXIMA = 17;
    public static final int CONTRASENA_MINIMA = 8;

    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final Set<String> PAISES =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList(Locale.getISOCountries())));

    private RegistrationValidator() {
    }

    public static Map<CampoRegistro, ErrorCampo> validar(RegistrationForm form, Clock clock) {
        Map<CampoRegistro, ErrorCampo> errores = new EnumMap<>(CampoRegistro.class);
        if (esVacio(form.nombre())) {
            errores.put(CampoRegistro.NOMBRE, ErrorCampo.VACIO);
        }
        if (esVacio(form.apellido())) {
            errores.put(CampoRegistro.APELLIDO, ErrorCampo.VACIO);
        }
        ErrorCampo username = validarUsername(form.username());
        if (username != null) {
            errores.put(CampoRegistro.USERNAME, username);
        }
        if (form.genero() == null) {
            errores.put(CampoRegistro.GENERO, ErrorCampo.VACIO);
        }
        if (esVacio(form.pais()) || !PAISES.contains(form.pais().trim().toUpperCase(Locale.ROOT))) {
            errores.put(CampoRegistro.PAIS, ErrorCampo.VACIO);
        }
        ErrorCampo fecha = validarFecha(form.fechaNacimiento(), LocalDate.now(clock));
        if (fecha != null) {
            errores.put(CampoRegistro.FECHA_NACIMIENTO, fecha);
        }
        ErrorCampo correo = validarCorreo(form.correo());
        if (correo != null) {
            errores.put(CampoRegistro.CORREO, correo);
        }
        ErrorCampo contrasena = validarContrasena(form.contrasena());
        if (contrasena != null) {
            errores.put(CampoRegistro.CONTRASENA, contrasena);
        }
        if (esVacio(form.confirmacion())) {
            errores.put(CampoRegistro.CONFIRMACION, ErrorCampo.VACIO);
        } else if (!form.confirmacion().equals(form.contrasena())) {
            errores.put(CampoRegistro.CONFIRMACION, ErrorCampo.CONFIRMACION_DISTINTA);
        }
        return errores;
    }

    public static ErrorCampo validarUsername(String username) {
        if (esVacio(username)) {
            return ErrorCampo.VACIO;
        }
        return Username.esValido(username) ? null : ErrorCampo.USERNAME_FORMATO;
    }

    public static ErrorCampo validarCorreo(String correo) {
        if (esVacio(correo)) {
            return ErrorCampo.VACIO;
        }
        return CORREO.matcher(correo.trim()).matches() ? null : ErrorCampo.CORREO_INVALIDO;
    }

    public static ErrorCampo validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return ErrorCampo.VACIO;
        }
        boolean letra = contrasena.chars().anyMatch(Character::isLetter);
        boolean numero = contrasena.chars().anyMatch(Character::isDigit);
        return contrasena.length() >= CONTRASENA_MINIMA && letra && numero
                ? null
                : ErrorCampo.CONTRASENA_DEBIL;
    }

    public static ErrorCampo validarFecha(LocalDate fecha, LocalDate hoy) {
        if (fecha == null) {
            return ErrorCampo.VACIO;
        }
        if (fecha.isAfter(hoy)) {
            return ErrorCampo.FECHA_INVALIDA;
        }
        int edad = edadEn(fecha, hoy);
        return edad >= EDAD_MINIMA && edad <= EDAD_MAXIMA ? null : ErrorCampo.EDAD_FUERA_DE_RANGO;
    }

    /** Años cumplidos; el 29/02 cumple el 28/02 en años no bisiestos. */
    public static int edadEn(LocalDate nacimiento, LocalDate hoy) {
        int edad = hoy.getYear() - nacimiento.getYear();
        LocalDate cumpleEsteAnio = nacimiento.withYear(hoy.getYear());
        return hoy.isBefore(cumpleEsteAnio) ? edad - 1 : edad;
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}
