package com.launcher.antiadiccion.presentation.calendar

import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import java.time.LocalDate

sealed interface CalendarioUiState {
    data object Loading : CalendarioUiState

    data class ConDatos(
        val semana: SemanaCalendario,
        val diaSeleccionado: LocalDate,
        val tareas: List<TareaCalendario>,
    ) : CalendarioUiState

    data class Vacio(
        val semana: SemanaCalendario,
        val diaSeleccionado: LocalDate,
    ) : CalendarioUiState

    data object Error : CalendarioUiState
    data object SinPermiso : CalendarioUiState

    companion object {
        val Cargando: CalendarioUiState
            get() = Loading
        val MissingPermission: CalendarioUiState
            get() = SinPermiso
    }
}
