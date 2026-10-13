package com.launcher.antiadiccion.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import com.launcher.antiadiccion.presentation.calendar.CalendarioUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import java.time.ZoneId

@Preview(name = "Calendario - cargando", showBackground = true)
@Composable
private fun CalendarioLoadingPreview() {
    LauncherTheme {
        CalendarioScreen(CalendarioUiState.Loading, {}, {}, {}, {})
    }
}

@Preview(name = "Calendario - con datos", showBackground = true)
@Composable
private fun CalendarioDataPreview() {
    val today = LocalDate.of(2026, 10, 12)
    val task = TareaCalendario(
        calendarId = 1,
        eventId = 1,
        title = "Preparar la mochila",
        startTime = today.atTime(8, 0).atZone(ZoneId.systemDefault()).toInstant(),
        endTime = today.atTime(8, 30).atZone(ZoneId.systemDefault()).toInstant(),
        allDay = false,
        isCompleted = false,
    )
    val week = SemanaCalendario(today, (0L..6L).map(today::plusDays), listOf(task))
    LauncherTheme {
        CalendarioScreen(
            CalendarioUiState.ConDatos(week, today, listOf(task)),
            {},
            {},
            {},
            {},
        )
    }
}

@Preview(name = "Calendario - vacío", showBackground = true)
@Composable
private fun CalendarioEmptyPreview() {
    val today = LocalDate.of(2026, 10, 12)
    val week = SemanaCalendario(today, (0L..6L).map(today::plusDays), emptyList())
    LauncherTheme {
        CalendarioScreen(CalendarioUiState.Vacio(week, today), {}, {}, {}, {})
    }
}

@Preview(name = "Calendario - error", showBackground = true)
@Composable
private fun CalendarioErrorPreview() {
    LauncherTheme {
        CalendarioScreen(CalendarioUiState.Error, {}, {}, {}, {})
    }
}

@Preview(name = "Calendario - sin permiso", showBackground = true)
@Composable
private fun CalendarioPermissionPreview() {
    LauncherTheme {
        CalendarioScreen(CalendarioUiState.SinPermiso, {}, {}, {}, {})
    }
}
