package com.launcher.antiadiccion.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import com.launcher.antiadiccion.data.settings.AjustesLimitesRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.settings.EstadoBorradoLocal
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class AjustesLimitIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun sliderPersistsNormalizedPositionAndKeepsPreferences() {
        val app = AppConLimite(
            packageName = "com.example.video",
            displayName = "YouTube",
            dailyLimit = LimiteDiario.Limitada(30),
            sliderPosition = 0.3f,
            limitLabel = "30 min/día",
        )
        val savedPosition = AtomicReference<Float?>()
        val limitsRepository = object : AjustesLimitesRepository {
            override suspend fun cargarApps() = listOf(app)

            override suspend fun actualizarPosicion(
                packageName: String,
                position: Float,
            ): AppConLimite {
                savedPosition.set(position)
                return app.copy(
                    dailyLimit = LimiteDiario.Limitada(45),
                    sliderPosition = position,
                    limitLabel = "45 min/día",
                )
            }
        }
        lateinit var viewModel: AjustesViewModel
        lateinit var preferences: PreferencesRepository
        composeRule.runOnUiThread {
            preferences = object : PreferencesRepository {
                override val preferences = MutableStateFlow(
                    PreferenciasUsuario(notificationsEnabled = true),
                )
                override suspend fun update(preference: Preferencia, value: PreferenciaValor) = Unit
                override suspend fun clear() = Unit
            }
            viewModel = AjustesViewModel(
                preferencesRepository = preferences,
                deletionCoordinator = LocalDataDeletionCoordinator(
                    listOf(
                        EmptyLocalDataEraser(LocalDataCategory.History),
                        EmptyLocalDataEraser(LocalDataCategory.Limits),
                        EmptyLocalDataEraser(LocalDataCategory.Schedules),
                        EmptyLocalDataEraser(LocalDataCategory.CalendarCompletions),
                        EmptyLocalDataEraser(LocalDataCategory.CloudRanking),
                        PreferencesLocalDataEraser(preferences),
                    ),
                ),
                limitsRepository = limitsRepository,
            )
            composeRule.activity.viewModelStore.put("settings-limit-integration", viewModel)
        }
        composeRule.setContent {
            LauncherTheme {
                val state by viewModel.uiState.observeAsState(AjustesUiState.Loading)
                AjustesScreen(
                    state = state,
                    onChangePreference = viewModel::cambiarPreferencia,
                    onRequestDeletion = viewModel::solicitarBorrado,
                    onConfirmDeletion = viewModel::confirmarBorrado,
                    onCancelDeletion = viewModel::cancelarBorrado,
                    onDismissDeletionResult = viewModel::limpiarResultadoBorrado,
                    onNavigateToPermissions = {},
                    onRetry = viewModel::cargar,
                    onMoveLimit = viewModel::onMoverDeslizador,
                    onExpandMoreApps = viewModel::onExpandirVerMasApps,
                )
            }
        }

        composeRule.waitUntil(10_000) {
            (viewModel.uiState.value as? AjustesUiState.Data)
                ?.appsEjemplo
                ?.any { it.packageName == app.packageName } == true
        }
        composeRule.waitForIdle()
        val slider = composeRule.onNodeWithTag("app-limit-slider-com.example.video")
        val sliderSize = slider.fetchSemanticsNode().size
        slider.performTouchInput {
            click(Offset(x = sliderSize.width * 0.75f, y = sliderSize.height / 2f))
        }

        composeRule.waitUntil(10_000) { savedPosition.get() != null }
        composeRule.waitUntil(10_000) {
            (viewModel.uiState.value as? AjustesUiState.Data)
                ?.appsEjemplo
                ?.singleOrNull()
                ?.sliderPosition == savedPosition.get()
        }
        val state = viewModel.uiState.value as AjustesUiState.Data
        assertTrue(state.preferences.notificationsEnabled)
        assertEquals(EstadoBorradoLocal.Inactive, state.deletionState)
        composeRule.onNodeWithText("45 min/día").assertIsDisplayed()
    }
}
