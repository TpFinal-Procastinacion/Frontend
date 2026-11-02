package com.launcher.antiadiccion.domain.account;

import java.util.Locale;
import java.util.regex.Pattern;

/** Username canónico: minúsculas, 3 a 20 caracteres de [a-z0-9._]. */
public final class Username {
    private static final Pattern FORMATO = Pattern.compile("^[a-z0-9._]{3,20}$");

    private Username() {
    }

    public static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean esValido(String texto) {
        return FORMATO.matcher(normalizar(texto)).matches();
    }
}
