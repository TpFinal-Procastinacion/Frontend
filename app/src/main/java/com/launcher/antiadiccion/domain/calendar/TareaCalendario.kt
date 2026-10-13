package com.launcher.antiadiccion.domain.calendar

import java.time.Instant
import java.time.LocalDate

data class IdentidadTareaCalendario(
    val calendarId: Long,
    val eventId: Long,
) {
    init {
        require(calendarId > 0) { "calendarId must be valid" }
        require(eventId > 0) { "eventId must be valid" }
    }
}

data class TareaCalendario(
    val calendarId: Long,
    val eventId: Long,
    val title: String,
    val startTime: Instant,
    val endTime: Instant,
    val allDay: Boolean,
    val isCompleted: Boolean,
) {
    val identidad = IdentidadTareaCalendario(calendarId, eventId)

    init {
        require(endTime >= startTime) { "endTime must not be before startTime" }
    }
}

data class SemanaCalendario(
    val hoy: LocalDate,
    val dias: List<LocalDate>,
    val tareas: List<TareaCalendario>,
)
