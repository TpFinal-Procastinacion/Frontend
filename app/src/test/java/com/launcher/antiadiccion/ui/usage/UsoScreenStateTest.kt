package com.launcher.antiadiccion.ui.usage

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.domain.usage.UsoDia
import com.launcher.antiadiccion.domain.usage.UsoResumen
import com.launcher.antiadiccion.presentation.usage.UsoUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UsoScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateIsDisplayed() {
        setUsageContent(UsoUiState.Loading)

        composeRule.onNodeWithText("Cargando uso…").assertIsDisplayed()
    }

    @Test
    fun emptyStateIsDisplayed() {
        setUsageContent(UsoUiState.Empty)

        composeRule.onNodeWithText("Aún no hay datos de uso").assertIsDisplayed()
    }

    @Test
    fun errorStateCanRetry() {
        var retryCount = 0
        setUsageContent(UsoUiState.Error, onRefresh = { retryCount++ })

        composeRule.onNodeWithText("No se pudo cargar el uso").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(1, retryCount)
    }

    @Test
    fun missingPermissionOffersPermissionNavigation() {
        var navigationCount = 0
        setUsageContent(
            UsoUiState.MissingPermission,
            onOpenPermissions = { navigationCount++ },
        )

        composeRule.onNodeWithText("Activa el acceso a estadísticas de uso").assertIsDisplayed()
        composeRule.onNodeWithText("Ver permisos").performClick()
        assertEquals(1, navigationCount)
    }

    @Test
    fun dataStateShowsTodayWeeklyChartAndLimitedApps() {
        val days = (0..6).map { index ->
            UsoDia(
                fechaLocal = LocalDate.of(2026, 10, 5).minusDays((6 - index).toLong()),
                minutosTotales = (index + 1) * 10,
            )
        }
        val app = AppInstalada(
            packageName = "com.example.video",
            displayName = "YouTube",
            iconKey = "youtube",
            isSocial = false,
            launchable = true,
        )
        setUsageContent(
            UsoUiState.Data(
                resumen = UsoResumen(
                    minutosTotalesHoy = 150,
                    variacionRespectoAyer = -25,
                    ultimosSieteDias = days,
                    apps = listOf(
                        UsoApp(
                            app = app,
                            minutosUsados = 75,
                            limite = LimiteDiario.Limitada(120),
                            porcentajeConsumido = 62.5f,
                        ),
                    ),
                ),
            ),
        )

        composeRule.onNodeWithText("Tiempo total hoy").assertIsDisplayed()
        composeRule.onNodeWithText("2 h 30 min").assertIsDisplayed()
        composeRule.onNodeWithText("25 min menos que ayer").assertIsDisplayed()
        composeRule.onNodeWithText("Uso semanal").assertIsDisplayed()
        composeRule.onAllNodesWithTag("usage-chart-day").assertCountEquals(7)
        composeRule.onNodeWithContentDescription(
            "Gráfico de uso semanal",
            substring = true,
        ).assertIsDisplayed()
        composeRule.onNodeWithText("YouTube").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("62.5%", substring = true).assertIsDisplayed()
    }

    private fun setUsageContent(
        state: UsoUiState,
        onRefresh: () -> Unit = {},
        onSelectApp: (String) -> Unit = {},
        onOpenPermissions: () -> Unit = {},
    ) {
        composeRule.setContent {
            LauncherTheme {
                UsoScreen(
                    state = state,
                    onRefresh = onRefresh,
                    onSelectApp = onSelectApp,
                    onOpenPermissions = onOpenPermissions,
                )
            }
        }
    }
}
