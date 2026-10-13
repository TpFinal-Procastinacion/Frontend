package com.launcher.antiadiccion.data.calendar

import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import java.time.LocalDate

sealed interface ResultadoCargaCalendario {
    data class Success(val semana: SemanaCalendario) : ResultadoCargaCalendario
    data object MissingPermission : ResultadoCargaCalendario
    data object Error : ResultadoCargaCalendario
}

sealed interface ResultadoToggleCalendario {
    data class Saved(val isCompleted: Boolean) : ResultadoToggleCalendario
    data object Error : ResultadoToggleCalendario
}

interface CalendarioRepository {
    suspend fun cargarSemana(referenceDate: LocalDate): ResultadoCargaCalendario

    suspend fun alternarHecha(
        identidad: IdentidadTareaCalendario,
    ): ResultadoToggleCalendario

    suspend fun contarCompletadas(): Int
}
