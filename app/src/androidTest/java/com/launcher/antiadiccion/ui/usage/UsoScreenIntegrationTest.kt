package com.launcher.antiadiccion.ui.usage

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.data.usage.UsoRepository
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.domain.usage.ResultadoConsultaUso
import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.domain.usage.UsoDia
import com.launcher.antiadiccion.domain.usage.UsoResumen
import com.launcher.antiadiccion.presentation.usage.UsoUiState
import com.launcher.antiadiccion.presentation.usage.UsoViewModel
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UsoScreenIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun fakeUsageCanRefreshAndSelectApp() {
        val refreshCount = AtomicInteger()
        val repository = object : UsoRepository {
            override suspend fun cargarResumen(): ResultadoConsultaUso {
                refreshCount.incrementAndGet()
                return ResultadoConsultaUso.Disponible(sampleSummary())
            }
        }
        lateinit var viewModel: UsoViewModel
        composeRule.runOnUiThread {
            viewModel = UsoViewModel(repository)
            composeRule.activity.viewModelStore.put("usage-integration", viewModel)
        }
        composeRule.setContent {
            LauncherTheme {
                val state by viewModel.uiState.observeAsState(UsoUiState.Loading)
                UsoScreen(
                    state = state,
                    onRefresh = viewModel::refrescar,
                    onSelectApp = viewModel::seleccionarApp,
                    onOpenPermissions = {},
                    onCloseAppDetails = viewModel::cerrarDetalleApp,
                )
            }
        }

        composeRule.onNodeWithText("YouTube").performClick()
        composeRule.onNodeWithText("Usaste 45 min hoy").assertIsDisplayed()
        composeRule.onNodeWithText("Actualizar uso").performClick()
        composeRule.waitUntil(10_000) { refreshCount.get() >= 2 }
        assertTrue(refreshCount.get() >= 2)
    }

    @Test
    fun missingPermissionNavigatesToPermissions() {
        lateinit var missingPermissionModel: UsoViewModel
        composeRule.runOnUiThread {
            missingPermissionModel = UsoViewModel(
                object : UsoRepository {
                    override suspend fun cargarResumen() = ResultadoConsultaUso.SinPermiso
                },
            )
            composeRule.activity.viewModelStore.put(
                "usage-permission-integration",
                missingPermissionModel,
            )
        }
        val openedPermissions = AtomicBoolean()
        composeRule.setContent {
            LauncherTheme {
                val state by missingPermissionModel.uiState.observeAsState(UsoUiState.Loading)
                UsoScreen(
                    state = state,
                    onRefresh = missingPermissionModel::refrescar,
                    onSelectApp = {},
                    onOpenPermissions = { openedPermissions.set(true) },
                )
            }
        }
        composeRule.onNodeWithText("Ver permisos").performClick()
        assertTrue(openedPermissions.get())
    }

    private fun sampleSummary() = UsoResumen(
        minutosTotalesHoy = 85,
        variacionRespectoAyer = 10,
        ultimosSieteDias = (0..6).map { index ->
            UsoDia(
                fechaLocal = LocalDate.of(2026, 10, 5).minusDays((6 - index).toLong()),
                minutosTotales = (index + 1) * 10,
            )
        },
        apps = listOf(
            UsoApp(
                app = AppInstalada(
                    packageName = "com.example.video",
                    displayName = "YouTube",
                    iconKey = "youtube",
                    isSocial = false,
                    launchable = true,
                ),
                minutosUsados = 45,
                limite = LimiteDiario.Limitada(60),
                porcentajeConsumido = 75f,
            ),
        ),
    )
}
