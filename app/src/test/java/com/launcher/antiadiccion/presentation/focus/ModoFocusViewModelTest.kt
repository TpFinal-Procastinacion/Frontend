package com.launcher.antiadiccion.presentation.focus

import com.launcher.antiadiccion.data.focus.ModoFocusRepository
import com.launcher.antiadiccion.data.focus.ModoFocusSnapshot
import com.launcher.antiadiccion.data.focus.ResultadoActivacionModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoCargaModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoOperacionModoFocus
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.PrioridadFocus
import com.launcher.antiadiccion.domain.focus.SesionModoFocus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModoFocusViewModelTest {
    private lateinit var repository: FakeModoFocusRepository
    private lateinit var viewModel: ModoFocusViewModel

    @Before
    fun setUp() {
        repository = FakeModoFocusRepository()
        viewModel = ModoFocusViewModel(repository)
        idleMainLooper()
    }

    @Test
    fun loadsConfigurationAndEligibleApps() {
        val state = viewModel.uiState.value as ModoFocusConfigUiState.Data
        assertEquals("com.example.video", state.apps.single().packageName)
        assertEquals(30, state.config.manualDuration.minutes)
    }

    @Test
    fun selectionAndPriorityAreSavedBeforeStateChanges() {
        viewModel.alternarSeleccionApp("com.example.video")
        idleMainLooper()
        viewModel.seleccionarPrioridad(PrioridadFocus.LimiteDiario)
        idleMainLooper()

        val state = viewModel.uiState.value as ModoFocusConfigUiState.Data
        assertTrue(state.config.selectedPackageNames.isEmpty())
        assertEquals(PrioridadFocus.LimiteDiario, state.config.priority)
        assertEquals(2, repository.savedConfigs.size)
    }

    @Test
    fun saveFailureIsExposedAsError() {
        repository.saveResult = ResultadoOperacionModoFocus.Failure("No se pudo guardar")
        viewModel.seleccionarDuracionManual(15)
        idleMainLooper()

        val state = viewModel.uiState.value as ModoFocusConfigUiState.Error
        assertEquals("No se pudo guardar", state.message)
        assertTrue(state.retryable)
    }

    @Test
    fun manualActivationFailureIsNotReportedAsSuccess() {
        repository.activationResult =
            ResultadoActivacionModoFocus.Failure("No se pudo activar")
        viewModel.activarManualmente(30)
        idleMainLooper()

        val state = viewModel.uiState.value as ModoFocusConfigUiState.Error
        assertEquals("No se pudo activar", state.message)
        assertEquals(1, repository.activationCalls)
    }

    private fun idleMainLooper() {
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private class FakeModoFocusRepository : ModoFocusRepository {
        private val app = AppInstalada(
            packageName = "com.example.video",
            displayName = "Video",
            iconKey = "video",
            isSocial = false,
            launchable = true,
        )
        private val initialConfig = ModoFocusConfig(
            selectedPackageNames = setOf(app.packageName),
            manualDuration = DuracionFocus(30),
            availableManualDurations = listOf(DuracionFocus(15), DuracionFocus(30)),
            schedules = emptyList(),
        )
        var saveResult: ResultadoOperacionModoFocus =
            ResultadoOperacionModoFocus.Success(initialConfig)
        var activationResult: ResultadoActivacionModoFocus =
            ResultadoActivacionModoFocus.Success(
                SesionModoFocus(
                    startedAt = Instant.parse("2026-10-06T15:00:00Z"),
                    endsAt = Instant.parse("2026-10-06T15:30:00Z"),
                    source = com.launcher.antiadiccion.domain.focus.OrigenSesionModoFocus.Manual,
                    remainingSeconds = 1_800,
                ),
            )
        val savedConfigs = mutableListOf<ModoFocusConfig>()
        var activationCalls = 0

        override suspend fun cargar() = ResultadoCargaModoFocus.Success(
            ModoFocusSnapshot(
                config = initialConfig,
                eligibleApps = listOf(app),
                activeSession = null,
            ),
        )

        override suspend fun guardar(config: ModoFocusConfig): ResultadoOperacionModoFocus {
            savedConfigs += config
            return saveResult.let {
                if (it is ResultadoOperacionModoFocus.Success) {
                    ResultadoOperacionModoFocus.Success(config)
                } else {
                    it
                }
            }
        }

        override suspend fun activarManualmente(durationMinutes: Int): ResultadoActivacionModoFocus {
            activationCalls++
            return activationResult
        }
    }
}
