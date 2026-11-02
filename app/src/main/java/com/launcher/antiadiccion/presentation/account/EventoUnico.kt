package com.launcher.antiadiccion.presentation.account

import java.util.concurrent.atomic.AtomicLong

/** Evento de navegación consumible una sola vez; el identificador evita repetirlo al recomponer. */
data class EventoUnico<T>(val contenido: T, val id: Long = nextId.incrementAndGet()) {
    private companion object {
        val nextId = AtomicLong()
    }
}
