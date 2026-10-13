package com.launcher.antiadiccion.ui.limit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LimiteAlcanzadoScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateIsExplicit() {
        setContent(LimiteAlcanzadoUiState.Loading)
        composeRule.onNodeWithText("Cargando información del límite…").assertIsDisplayed()
    }

    @Test
    fun errorStateOffersRetry() {
        setContent(LimiteAlcanzadoUiState.Error)
        composeRule.onNodeWithText("No se pudo cargar la información del límite").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
    }

    @Test
    fun dataShowsNeutralMessageAlternativesAndEmergencyConfirmation() {
        val limit = sampleLimit()
        var confirmCount = 0
        var cancelCount = 0
        setContent(
            state = LimiteAlcanzadoUiState.Data(
                limite = limit,
            ),
        )

        composeRule.onNodeWithText("YouTube").assertIsDisplayed()
        composeRule.onNodeWithText("Usaste 1 h 15 min hoy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tómate un momento; siempre puedes volver más tarde.").assertIsDisplayed()
        composeRule.onNodeWithText("Música").assertIsDisplayed()
        composeRule.onNodeWithText("Usar 10 minutos extra").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emergencyConfirmationEmitsConfirmAndCancelActions() {
        val limit = sampleLimit()
        var confirmCount = 0
        var cancelCount = 0
        setContent(
            LimiteAlcanzadoUiState.Data(limite = limit, confirmacionVisible = true),
            onConfirmEmergency = { confirmCount++ },
            onCancelEmergency = { cancelCount++ },
        )

        composeRule.onNodeWithText("¿Seguro?").assertIsDisplayed()
        composeRule.onNodeWithText("Puedes usar 10 minutos extra una vez hoy.").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar").performClick()
        assertEquals(1, confirmCount)
    }

    @Test
    fun emergencyConfirmationCanBeCancelled() {
        var cancelCount = 0
        setContent(
            LimiteAlcanzadoUiState.Data(
                limite = sampleLimit(),
                confirmacionVisible = true,
            ),
            onCancelEmergency = { cancelCount++ },
        )

        composeRule.onNodeWithText("Cancelar").performClick()
        assertEquals(1, cancelCount)
    }

    @Test
    fun emergencyButtonIsHiddenWhenUnavailable() {
        setContent(
            LimiteAlcanzadoUiState.Data(
                limite = sampleLimit(emergencyAvailable = false),
            ),
        )

        composeRule.onNodeWithText("Ya usaste los minutos extra de hoy").assertIsDisplayed()
        composeRule.onAllNodesWithText("Usar 10 minutos extra").assertCountEquals(0)
    }

    @Test
    fun focusOnlyShowsRemainingTimeWithoutLimitUsage() {
        setContent(
            LimiteAlcanzadoUiState.Data(
                limite = null,
                app = sampleLimit().app,
                causasBloqueo = setOf(CausaBloqueoApp.ModoFocus),
                prioridadMostrada = CausaBloqueoApp.ModoFocus,
                remainingSeconds = 600,
            ),
        )

        composeRule.onNodeWithText("Modo Focus activo").assertIsDisplayed()
        composeRule.onNodeWithText("Quedan 10 min para terminar Modo Focus.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Usaste 1 h 15 min hoy").assertCountEquals(0)
    }

    @Test
    fun combinedBlockShowsThePrioritizedCauseAndKeepsLimitActions() {
        setContent(
            LimiteAlcanzadoUiState.Data(
                limite = sampleLimit(),
                causasBloqueo = setOf(
                    CausaBloqueoApp.ModoFocus,
                    CausaBloqueoApp.LimiteDiario,
                ),
                prioridadMostrada = CausaBloqueoApp.LimiteDiario,
                remainingSeconds = 600,
            ),
        )

        composeRule.onNodeWithText("Ya alcanzaste el límite").assertIsDisplayed()
        composeRule.onNodeWithText("Usaste 1 h 15 min hoy").assertIsDisplayed()
        composeRule.onNodeWithText("Usar 10 minutos extra").assertIsDisplayed()
    }

    private fun setContent(
        state: LimiteAlcanzadoUiState,
        onConfirmEmergency: () -> Unit = {},
        onCancelEmergency: () -> Unit = {},
    ) {
        composeRule.setContent {
            LauncherTheme {
                LimiteAlcanzadoScreen(
                    state = state,
                    onRetry = {},
                    onRequestEmergency = {},
                    onConfirmEmergency = onConfirmEmergency,
                    onCancelEmergency = onCancelEmergency,
                    onClose = {},
                    onOpenAlternative = {},
                )
            }
        }
    }

    private fun sampleLimit(
        emergencyAvailable: Boolean = true,
    ) = LimiteAlcanzado(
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
        alternativas = listOf(
            AppInstalada(
                packageName = "com.example.music",
                displayName = "Música",
                iconKey = "music",
                isSocial = false,
                launchable = true,
            ),
        ),
        emergenciaDisponible = emergencyAvailable,
    )
}
