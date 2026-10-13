package com.launcher.antiadiccion.ui.focus

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.data.focus.ModoFocusRepository
import com.launcher.antiadiccion.data.focus.ModoFocusSnapshot
import com.launcher.antiadiccion.data.focus.ResultadoActivacionModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoCargaModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoOperacionModoFocus
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.SesionModoFocus
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.presentation.focus.ModoFocusConfigUiState
import com.launcher.antiadiccion.presentation.focus.ModoFocusViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.settings.AjustesScreen
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ModoFocusConfigIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settingsEntryLoadsFakeConfigurationAndStartsFocus() {
        lateinit var repository: FakeModoFocusRepository
        lateinit var viewModel: ModoFocusViewModel
        composeRule.runOnUiThread {
            repository = FakeModoFocusRepository()
            viewModel = ModoFocusViewModel(repository)
            composeRule.activity.viewModelStore.put("focus-integration", viewModel)
        }
        var destination by mutableStateOf(AppDestination.Ajustes)
        composeRule.setContent {
            LauncherTheme {
                if (destination == AppDestination.Ajustes) {
                    AjustesScreen(
                        state = AjustesUiState.Data(preferences = PreferenciasUsuario()),
                        onChangePreference = { _, _ -> },
                        onRequestDeletion = {},
                        onConfirmDeletion = {},
                        onCancelDeletion = {},
                        onDismissDeletionResult = {},
                        onNavigateToPermissions = {},
                        onRetry = {},
                        onNavigateToFocus = { destination = AppDestination.ModoFocus },
                    )
                } else {
                    val state by viewModel.uiState.observeAsState(
                        ModoFocusConfigUiState.Loading,
                    )
                    ModoFocusConfigScreen(
                        state = state,
                        onToggleApp = viewModel::alternarSeleccionApp,
                        onSelectDuration = viewModel::seleccionarDuracionManual,
                        onAddSchedule = viewModel::agregarHorario,
                        onEditSchedule = viewModel::editarHorario,
                        onDeleteSchedule = viewModel::eliminarHorario,
                        onSelectPriority = viewModel::seleccionarPrioridad,
                        onActivateManually = viewModel::activarManualmente,
                        onRetry = viewModel::refrescar,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Configurar Modo Focus").performClick()
        composeRule.onNodeWithText("Video").assertIsDisplayed()
        composeRule.onNodeWithText("Activar Modo Focus").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            repository.activationCalls == 1
        }
        assertEquals(30, repository.activatedDurationMinutes)
    }

    private class FakeModoFocusRepository : ModoFocusRepository {
        private val app = AppInstalada(
            packageName = "com.example.video",
            displayName = "Video",
            iconKey = "video",
            isSocial = false,
            launchable = true,
        )
        private val config = ModoFocusConfig(
            selectedPackageNames = setOf(app.packageName),
            manualDuration = DuracionFocus(30),
            availableManualDurations = listOf(DuracionFocus(15), DuracionFocus(30)),
            schedules = emptyList(),
        )
        var activationCalls = 0
        var activatedDurationMinutes: Int? = null

        override suspend fun cargar() = ResultadoCargaModoFocus.Success(
            ModoFocusSnapshot(config, listOf(app), activeSession = null),
        )

        override suspend fun guardar(config: ModoFocusConfig) =
            ResultadoOperacionModoFocus.Success(config)

        override suspend fun activarManualmente(durationMinutes: Int) =
            run {
                activationCalls++
                activatedDurationMinutes = durationMinutes
                ResultadoActivacionModoFocus.Success(
                    SesionModoFocus(
                        startedAt = Instant.parse("2026-10-06T15:00:00Z"),
                        endsAt = Instant.parse("2026-10-06T15:30:00Z"),
                        source = com.launcher.antiadiccion.domain.focus.OrigenSesionModoFocus.Manual,
                        remainingSeconds = 1_800,
                    ),
                )
            }
    }
}
