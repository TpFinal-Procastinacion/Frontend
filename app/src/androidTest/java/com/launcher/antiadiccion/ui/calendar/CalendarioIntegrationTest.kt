package com.launcher.antiadiccion.ui.calendar

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.data.calendar.CalendarioRepository
import com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario
import com.launcher.antiadiccion.data.calendar.ResultadoToggleCalendario
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import com.launcher.antiadiccion.presentation.calendar.CalendarioUiState
import com.launcher.antiadiccion.presentation.calendar.CalendarioViewModel
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CalendarioIntegrationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun completionIsPersistedForTheWholeSeriesAndRenderedInUnderOneSecond() {
        val monday = LocalDate.of(2026, 10, 12)
        val today = monday.plusDays(1)
        val identity = IdentidadTareaCalendario(calendarId = 4, eventId = 11)
        val zone = ZoneId.systemDefault()
        val week = SemanaCalendario(
            hoy = today,
            dias = (0L..6L).map(monday::plusDays),
            tareas = listOf(
                task(identity, today, zone),
                task(identity, monday.plusDays(2), zone),
            ),
        )
        val repository = FakeCalendarioRepository(week)
        lateinit var viewModel: CalendarioViewModel
        var toggleStartedAt = 0L
        composeRule.runOnUiThread {
            viewModel = CalendarioViewModel(repository) { today }
        }
        composeRule.setContent {
            val state by viewModel.uiState.observeAsState(CalendarioUiState.Loading)
            LauncherTheme {
                CalendarioScreen(
                    state = state,
                    onSelectDay = viewModel::seleccionarDia,
                    onToggleTask = {
                        toggleStartedAt = SystemClock.elapsedRealtime()
                        viewModel.alternarHecha(it)
                    },
                    onOpenPermissions = {},
                    onRetry = viewModel::refrescar,
                )
            }
        }

        composeRule.waitUntil(5_000) {
            viewModel.uiState.value is CalendarioUiState.ConDatos
        }
        composeRule.onNodeWithTag("calendar-day-$today").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Marcar Tarea recurrente como hecha")
            .performClick()
        composeRule.waitUntil(5_000) {
            val state = viewModel.uiState.value as? CalendarioUiState.ConDatos
            state?.tareas?.all { it.isCompleted } == true
        }

        assertTrue(SystemClock.elapsedRealtime() - toggleStartedAt < 1_000)
        assertEquals(identity, repository.lastToggledIdentity)
        composeRule.onNodeWithTag("calendar-day-${today.plusDays(1)}").performClick()
        composeRule.waitUntil(1_000) {
            val state = viewModel.uiState.value as? CalendarioUiState.ConDatos
            state?.tareas?.singleOrNull()?.isCompleted == true
        }
        assertEquals(0, repository.providerWriteAttempts)
    }

    private fun task(
        identity: IdentidadTareaCalendario,
        day: LocalDate,
        zone: ZoneId,
    ) = TareaCalendario(
        calendarId = identity.calendarId,
        eventId = identity.eventId,
        title = "Tarea recurrente",
        startTime = day.atTime(9, 0).atZone(zone).toInstant(),
        endTime = day.atTime(10, 0).atZone(zone).toInstant(),
        allDay = false,
        isCompleted = false,
    )

    private class FakeCalendarioRepository(
        private val originalWeek: SemanaCalendario,
    ) : CalendarioRepository {
        private val completionByIdentity = mutableMapOf<IdentidadTareaCalendario, Boolean>()
        var lastToggledIdentity: IdentidadTareaCalendario? = null
        var providerWriteAttempts = 0

        override suspend fun cargarSemana(referenceDate: LocalDate): ResultadoCargaCalendario =
            ResultadoCargaCalendario.Success(
                originalWeek.copy(
                    tareas = originalWeek.tareas.map { task ->
                        task.copy(
                            isCompleted = completionByIdentity[task.identidad] ?: task.isCompleted,
                        )
                    },
                ),
            )

        override suspend fun alternarHecha(
            identidad: IdentidadTareaCalendario,
        ): ResultadoToggleCalendario {
            lastToggledIdentity = identidad
            val updated = !(completionByIdentity[identidad] ?: false)
            completionByIdentity[identidad] = updated
            return ResultadoToggleCalendario.Saved(updated)
        }

        override suspend fun contarCompletadas(): Int =
            completionByIdentity.values.count { it }
    }
}
