package com.launcher.antiadiccion.domain.account;

import java.util.Arrays;

/** Contraseña efímera: no serializable, con toString redactado y borrable. */
public final class Secret {
    private char[] value;

    public Secret(CharSequence source) {
        this.value = new char[source.length()];
        for (int i = 0; i < source.length(); i++) {
            value[i] = source.charAt(i);
        }
    }

    public synchronized char[] copy() {
        if (value == null) {
            throw new IllegalStateException("El secreto ya fue borrado.");
        }
        return Arrays.copyOf(value, value.length);
    }

    public synchronized int length() {
        return value == null ? 0 : value.length;
    }

    public synchronized void clear() {
        if (value != null) {
            Arrays.fill(value, '\0');
            value = null;
        }
    }

    @Override
    public String toString() {
        return "Secret[REDACTED]";
    }

    @Override
    public boolean equals(Object other) {
        return this == other;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }
}
