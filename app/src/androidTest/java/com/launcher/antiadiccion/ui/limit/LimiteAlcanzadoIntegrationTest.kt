package com.launcher.antiadiccion.ui.limit

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.data.usage.LimiteAlcanzadoRepository
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.BloqueoApp
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoUiState
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoViewModel
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.io.IOException
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LimiteAlcanzadoIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun failedEmergencyIsShownAsErrorAndNotAsGranted() {
        lateinit var viewModel: LimiteAlcanzadoViewModel
        composeRule.runOnUiThread {
            viewModel = LimiteAlcanzadoViewModel(
                repository = object : LimiteAlcanzadoRepository {
                    override suspend fun cargar(packageName: String) = sampleLimit()

                    override suspend fun concederMinutosExtra(packageName: String): Int {
                        throw IOException("Backend unavailable")
                    }
                },
            )
            composeRule.activity.viewModelStore.put("limit-integration", viewModel)
            viewModel.cargar("com.example.video")
        }
        composeRule.setContent {
            LauncherTheme {
                val state by viewModel.uiState.observeAsState(LimiteAlcanzadoUiState.Loading)
                LimiteAlcanzadoScreen(
                    state = state,
                    onRetry = viewModel::reintentar,
                    onRequestEmergency = viewModel::solicitarEmergencia,
                    onConfirmEmergency = viewModel::confirmarEmergencia,
                    onCancelEmergency = viewModel::cancelarEmergencia,
                    onClose = viewModel::cerrar,
                    onOpenAlternative = viewModel::abrirAlternativa,
                )
            }
        }

        composeRule.onNodeWithText("Usar 10 minutos extra").performClick()
        composeRule.onNodeWithText("Confirmar").performClick()
        composeRule.onNodeWithText(
            "No se pudieron conceder los minutos extra. Inténtalo de nuevo más tarde.",
        ).assertIsDisplayed()
        assertNull(
            (viewModel.uiState.value as LimiteAlcanzadoUiState.Data)
                .minutosExtraConcedidos,
        )
    }

    @Test
    fun focusOnlyBlockLoadsAndRendersThroughSharedLimitScreen() {
        val app = AppInstalada(
            packageName = "com.example.video",
            displayName = "Video",
            iconKey = "video",
            isSocial = false,
            launchable = true,
        )
        val bloqueo = BloqueoApp(
            app = app,
            limite = null,
            causas = setOf(CausaBloqueoApp.ModoFocus),
            prioridadMostrada = CausaBloqueoApp.ModoFocus,
            remainingSeconds = 600,
        )
        lateinit var viewModel: LimiteAlcanzadoViewModel
        composeRule.runOnUiThread {
            viewModel = LimiteAlcanzadoViewModel(
                repository = object : LimiteAlcanzadoRepository {
                    override suspend fun cargar(packageName: String): LimiteAlcanzado =
                        error("Focus-only block must not request limit data")

                    override suspend fun cargarBloqueo(packageName: String) = bloqueo

                    override suspend fun concederMinutosExtra(packageName: String): Int =
                        error("Focus-only block has no emergency minutes")
                },
            )
            composeRule.activity.viewModelStore.put("focus-limit-integration", viewModel)
            viewModel.cargar(app.packageName)
        }
        composeRule.setContent {
            LauncherTheme {
                val state by viewModel.uiState.observeAsState(LimiteAlcanzadoUiState.Loading)
                LimiteAlcanzadoScreen(
                    state = state,
                    onRetry = viewModel::reintentar,
                    onRequestEmergency = viewModel::solicitarEmergencia,
                    onConfirmEmergency = viewModel::confirmarEmergencia,
                    onCancelEmergency = viewModel::cancelarEmergencia,
                    onClose = viewModel::cerrar,
                    onOpenAlternative = viewModel::abrirAlternativa,
                )
            }
        }

        composeRule.onNodeWithText("Modo Focus activo").assertIsDisplayed()
        composeRule.onNodeWithText("Quedan 10 min para terminar Modo Focus.").assertIsDisplayed()
        assertNull(
            (viewModel.uiState.value as LimiteAlcanzadoUiState.Data).limite,
        )
    }

    private fun sampleLimit() = LimiteAlcanzado(
        app = AppInstalada(
            packageName = "com.example.video",
            displayName = "YouTube",
            iconKey = "youtube",
            isSocial = false,
            launchable = true,
        ),
        minutosUsados = 75,
        porcentajeConsumido = 125f,
        mensaje = "Tómate un momento; siempre puedes volver más tarde.",
        alternativas = emptyList(),
        emergenciaDisponible = true,
    )
}
