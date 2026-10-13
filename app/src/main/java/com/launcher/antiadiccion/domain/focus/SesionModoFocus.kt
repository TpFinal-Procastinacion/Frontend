package com.launcher.antiadiccion.domain.focus

import java.time.Instant

sealed interface OrigenSesionModoFocus {
    data object Manual : OrigenSesionModoFocus

    data class Programada(val scheduleId: String) : OrigenSesionModoFocus {
        init {
            require(scheduleId.isNotBlank()) { "scheduleId must not be blank" }
        }
    }
}

data class SesionModoFocus(
    val startedAt: Instant,
    val endsAt: Instant,
    val source: OrigenSesionModoFocus,
    val remainingSeconds: Long,
) {
    init {
        require(endsAt.isAfter(startedAt)) { "endsAt must be after startedAt" }
        require(remainingSeconds >= 0) { "remainingSeconds must not be negative" }
    }
}
