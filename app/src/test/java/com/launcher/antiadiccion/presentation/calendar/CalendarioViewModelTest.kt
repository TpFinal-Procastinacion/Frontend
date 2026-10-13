package com.launcher.antiadiccion.presentation.calendar

import com.launcher.antiadiccion.data.calendar.CalendarioRepository
import com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario
import com.launcher.antiadiccion.data.calendar.ResultadoToggleCalendario
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarioViewModelTest {
    private lateinit var repository: FakeCalendarioRepository
    private lateinit var viewModel: CalendarioViewModel
    private val monday = LocalDate.of(2026, 10, 12)
    private val today = monday.plusDays(1)

    @Before
    fun setUp() {
        repository = FakeCalendarioRepository(weekWithTasks())
        viewModel = CalendarioViewModel(repository) { today }
        idleMainLooper()
    }

    @Test
    fun loadsTodayAndSelectsAnotherDayOrAnEmptyDay() {
        val initial = viewModel.uiState.value as CalendarioUiState.ConDatos
        assertEquals(today, initial.diaSeleccionado)
        assertEquals(today, initial.semana.hoy)
        assertEquals(listOf(11L), initial.tareas.map { it.eventId })

        viewModel.seleccionarDia(monday)
        idleMainLooper()
        assertEquals(monday, (viewModel.uiState.value as CalendarioUiState.ConDatos).diaSeleccionado)

        viewModel.seleccionarDia(monday.plusDays(2))
        idleMainLooper()
        assertTrue(viewModel.uiState.value is CalendarioUiState.Vacio)
    }

    @Test
    fun ignoresDatesOutsideTheVisibleWeek() {
        val before = viewModel.uiState.value

        viewModel.seleccionarDia(monday.minusDays(1))

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun toggleUpdatesUiOnlyAfterRepositoryConfirmsLocalPersistence() {
        val identity = IdentidadTareaCalendario(calendarId = 4, eventId = 11)
        repository.toggleResult = ResultadoToggleCalendario.Saved(isCompleted = true)

        viewModel.alternarHecha(identity)
        idleMainLooper()

        val state = viewModel.uiState.value as CalendarioUiState.ConDatos
        assertTrue(state.tareas.single { it.eventId == 11L }.isCompleted)
        assertEquals(identity, repository.toggledIdentity)
    }

    @Test
    fun failedToggleIsNotReportedAsCompleted() {
        repository.toggleResult = ResultadoToggleCalendario.Error
        viewModel.alternarHecha(IdentidadTareaCalendario(4, 11))
        idleMainLooper()

        assertEquals(CalendarioUiState.Error, viewModel.uiState.value)
        assertFalse(repository.persistedCompletion)
    }

    @Test
    fun missingPermissionOnRefreshChangesTheScreenState() {
        repository.loadResult = ResultadoCargaCalendario.MissingPermission

        viewModel.refrescar()
        idleMainLooper()

        assertEquals(CalendarioUiState.SinPermiso, viewModel.uiState.value)
    }

    @Test
    fun repositoryLoadFailureIsExposedAsError() {
        repository.loadResult = ResultadoCargaCalendario.Error

        viewModel.refrescar()
        idleMainLooper()

        assertEquals(CalendarioUiState.Error, viewModel.uiState.value)
    }

    private fun weekWithTasks(): SemanaCalendario {
        val zone = ZoneId.systemDefault()
        fun task(eventId: Long, day: LocalDate) = TareaCalendario(
            calendarId = 4,
            eventId = eventId,
            title = "Tarea $eventId",
            startTime = day.atTime(9, 0).atZone(zone).toInstant(),
            endTime = day.atTime(10, 0).atZone(zone).toInstant(),
            allDay = false,
            isCompleted = false,
        )
        return SemanaCalendario(
            hoy = today,
            dias = (0L..6L).map(monday::plusDays),
            tareas = listOf(task(10, monday), task(11, today)),
        )
    }

    private fun idleMainLooper() {
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private class FakeCalendarioRepository(
        private val week: SemanaCalendario,
    ) : CalendarioRepository {
        var loadResult: ResultadoCargaCalendario =
            ResultadoCargaCalendario.Success(week)
        var toggleResult: ResultadoToggleCalendario =
            ResultadoToggleCalendario.Saved(isCompleted = true)
        var toggledIdentity: IdentidadTareaCalendario? = null
        var persistedCompletion = false

        override suspend fun cargarSemana(referenceDate: LocalDate): ResultadoCargaCalendario =
            loadResult

        override suspend fun alternarHecha(
            identidad: IdentidadTareaCalendario,
        ): ResultadoToggleCalendario {
            toggledIdentity = identidad
            if (toggleResult is ResultadoToggleCalendario.Saved) {
                persistedCompletion = (toggleResult as ResultadoToggleCalendario.Saved).isCompleted
            }
            return toggleResult
        }

        override suspend fun contarCompletadas(): Int = 0
    }
}
