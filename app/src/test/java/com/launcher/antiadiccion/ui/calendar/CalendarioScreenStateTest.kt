package com.launcher.antiadiccion.ui.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import com.launcher.antiadiccion.presentation.calendar.CalendarioUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarioScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val monday = LocalDate.of(2026, 10, 12)
    private val today = monday.plusDays(1)
    private val task = TareaCalendario(
        calendarId = 4,
        eventId = 11,
        title = "Tarea de prueba",
        startTime = today.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant(),
        endTime = today.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(),
        allDay = false,
        isCompleted = false,
    )
    private val week = SemanaCalendario(
        hoy = today,
        dias = (0L..6L).map(monday::plusDays),
        tareas = listOf(task),
    )

    @Test
    fun loadingStateIsDisplayed() {
        show(CalendarioUiState.Loading)

        composeRule.onNodeWithText("Cargando calendario…").assertIsDisplayed()
    }

    @Test
    fun dataStateShowsSelectedDayTaskAndEmitsAccessibleActions() {
        var selectedDay: LocalDate? = null
        var completedIdentity: IdentidadTareaCalendario? = null
        show(
            state = CalendarioUiState.ConDatos(
                semana = week,
                diaSeleccionado = today,
                tareas = listOf(task),
            ),
            onSelectDay = { selectedDay = it },
            onToggleTask = { completedIdentity = it },
        )

        composeRule.onNodeWithText("Tareas de hoy").assertIsDisplayed()
        composeRule.onNodeWithText("Tarea de prueba").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar-day-$monday").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Marcar Tarea de prueba como hecha")
            .assert(hasClickAction())
            .performClick()

        assertEquals(monday, selectedDay)
        assertEquals(task.identidad, completedIdentity)
    }

    @Test
    fun emptyStateIsDisplayed() {
        show(CalendarioUiState.Vacio(semana = week, diaSeleccionado = monday))

        composeRule.onNodeWithText("No hay tareas para este día").assertIsDisplayed()
    }

    @Test
    fun errorStateOffersRetry() {
        var retried = false
        show(CalendarioUiState.Error, onRetry = { retried = true })

        composeRule.onNodeWithText("No se pudo cargar el calendario").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(true, retried)
    }

    @Test
    fun missingPermissionOffersPermissionNavigation() {
        var openedPermissions = false
        show(CalendarioUiState.MissingPermission) {
            onOpenPermissions = { openedPermissions = true }
        }

        composeRule.onNodeWithText("Ver permisos").performClick()
        assertEquals(true, openedPermissions)
    }

    private fun show(
        state: CalendarioUiState,
        onSelectDay: (LocalDate) -> Unit = {},
        onToggleTask: (IdentidadTareaCalendario) -> Unit = {},
        onRetry: () -> Unit = {},
        update: ScreenActions.() -> Unit = {},
    ) {
        val actions = ScreenActions().apply(update)
        composeRule.setContent {
            LauncherTheme {
                CalendarioScreen(
                    state = state,
                    onSelectDay = onSelectDay,
                    onToggleTask = onToggleTask,
                    onOpenPermissions = actions.onOpenPermissions,
                    onRetry = onRetry,
                )
            }
        }
    }

    private class ScreenActions {
        var onOpenPermissions: () -> Unit = {}
    }
}
