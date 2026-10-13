package com.launcher.antiadiccion.domain.focus

import java.time.DayOfWeek
import java.time.LocalTime

data class HorarioFocus(
    val id: String,
    val daysOfWeek: Set<DayOfWeek>,
    val startTime: LocalTime,
    val duration: DuracionFocus,
    val enabled: Boolean = true,
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(daysOfWeek.isNotEmpty()) { "daysOfWeek must not be empty" }
    }
}
