package com.launcher.antiadiccion.ui.ranking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performScrollTo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.EntradaRanking
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.domain.ranking.PerfilAmigo
import com.launcher.antiadiccion.domain.ranking.RecompensaDia
import com.launcher.antiadiccion.presentation.ranking.AmigosUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AmigosScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersLoadingEmptyErrorAndOfflineStates() {
        var state by mutableStateOf<AmigosUiState>(AmigosUiState.Cargando)
        composeRule.setContent {
            LauncherTheme {
                AmigosScreen(
                    state = state,
                    onRetry = {},
                    onSelectMetric = {},
                    onGenerateInvitation = {},
                    onJoinWithCode = {},
                    onShareInvitation = {},
                )
            }
        }
        composeRule.onNodeWithText("Cargando la clasificación…").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = AmigosUiState.SinSesion
        }
        composeRule.onNodeWithText("Inicia sesión para ver a tus amigos").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = AmigosUiState.Vacio(null, null)
        }
        composeRule.onNodeWithText(
            "Aún no tienes amigos en el ranking. Puedes crear una invitación o unirte con un código.",
        ).assertIsDisplayed()

        composeRule.runOnUiThread {
            state = AmigosUiState.Error(codigoInvitacion = null)
        }
        composeRule.onNodeWithText("No se pudo cargar Amigos. Inténtalo de nuevo.").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = AmigosUiState.SinConexion(null)
        }
        composeRule.onNodeWithText(
            "No hay conexión a internet. El ranking no está disponible sin conexión.",
        ).assertIsDisplayed()
    }

    @Test
    fun rendersRankingPodiumMetricsAndNoDataLabels() {
        val own = PerfilAmigo(
            uid = "own",
            alias = "Tú",
            agregados = AgregadosMiembro(900_000, 3, 5),
            fecha = "2026-10-14",
        )
        val friend = PerfilAmigo(
            uid = "friend",
            alias = "Amiga",
            agregados = AgregadosMiembro(null, null, null),
            fecha = "2026-10-14",
        )
        val ranking = listOf(
            EntradaRanking(own, 900_000, 1, true),
            EntradaRanking(friend, null, 2, false),
        )
        composeRule.setContent {
            LauncherTheme {
                AmigosScreen(
                    state = AmigosUiState.ConDatos(
                        metricaSeleccionada = MetricaRanking.MENOR_TIEMPO_USO,
                        metricasDisponibles = MetricaRanking.entries,
                        podio = ranking,
                        recompensaDelDia = RecompensaDia(
                            "friends_daily_reward_placeholder",
                            own,
                        ),
                        clasificacion = ranking,
                        codigoInvitacion = "ABCDEFGHJK",
                        aviso = null,
                    ),
                    onRetry = {},
                    onSelectMetric = {},
                    onGenerateInvitation = {},
                    onJoinWithCode = {},
                    onShareInvitation = {},
                )
            }
        }

        composeRule.onNodeWithText("Podio").assertIsDisplayed()
        composeRule.onNodeWithText("Más tareas completadas hoy").assertIsDisplayed()
        composeRule.onNodeWithText("Racha cumpliendo límites").assertIsDisplayed()
        composeRule.onAllNodesWithText("No disponible").assertCountEquals(2)
        composeRule.onAllNodesWithText("Amiga", substring = false).assertCountEquals(2)
        composeRule.onNodeWithText("ABCDEFGHJK").performScrollTo().assertIsDisplayed()
    }
}
