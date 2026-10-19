package com.launcher.antiadiccion.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.launcher.antiadiccion.data.settings.DataStorePreferencesRepository
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.ThemeMode
import com.launcher.antiadiccion.domain.settings.actualizada
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.settings.EstadoBorradoLocal
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class SettingsContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun preferencesPersistInDataStoreAndRemainSeparateValues() = runBlocking {
        val file = File(
            composeRule.activity.cacheDir,
            "settings-contract-${System.nanoTime()}.preferences_pb",
        )
        var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repository = DataStorePreferencesRepository(
                PreferenceDataStoreFactory.create(scope = scope) { file },
            )
            repository.update(Preferencia.Notifications, PreferenciaValor.Enabled(true))
            repository.update(Preferencia.Reminders, PreferenciaValor.Enabled(false))
            repository.update(Preferencia.Theme, PreferenciaValor.Theme(ThemeMode.Dark))
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
            scope.coroutineContext[kotlinx.coroutines.Job]?.join()
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val reopened = DataStorePreferencesRepository(
                PreferenceDataStoreFactory.create(scope = scope) { file },
            )
            assertEquals(
                PreferenciasUsuario(true, false, ThemeMode.Dark),
                reopened.preferences.first(),
            )
        } finally {
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
            scope.coroutineContext[kotlinx.coroutines.Job]?.join()
            check(file.delete() || !file.exists()) { "Could not remove the test DataStore" }
        }
    }

    @Test
    fun cancellingDeletionDoesNotEraseAnyCategory() {
        val erasers = LocalDataCategory.entries.map { CountingEraser(it) }
        val coordinator = LocalDataDeletionCoordinator(erasers)
        var state by mutableStateOf(
            AjustesUiState.Data(preferences = PreferenciasUsuario()),
        )

        composeRule.setContent {
            AjustesScreen(
                state = state,
                onChangePreference = { _, _ -> },
                onRequestDeletion = {
                    state = (state as AjustesUiState.Data).copy(
                        deletionState = EstadoBorradoLocal.ConfirmationRequired,
                    )
                },
                onConfirmDeletion = {
                    runBlocking {
                        coordinator.eraseAll()
                    }
                },
                onCancelDeletion = {
                    state = (state as AjustesUiState.Data).copy(
                        deletionState = EstadoBorradoLocal.Inactive,
                    )
                },
                onDismissDeletionResult = {},
                onNavigateToPermissions = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithText("Borrar mis datos").performClick()
        composeRule.onNodeWithText("¿Borrar tus datos?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()

        assertEquals(EstadoBorradoLocal.Inactive, (state as AjustesUiState.Data).deletionState)
        assertTrue(erasers.all { it.eraseCount == 0 })
    }

    @Test
    fun confirmedDeletionAttemptsEveryCategoryAndReportsFailures() = runBlocking {
        val erasers = LocalDataCategory.entries.map { category ->
            CountingEraser(
                category = category,
                result = if (category == LocalDataCategory.Limits) {
                    ErasureResult.Failure
                } else {
                    ErasureResult.Success
                },
            )
        }
        val failures = LocalDataDeletionCoordinator(erasers).eraseAll()

        assertEquals(listOf(ErasureFailure(LocalDataCategory.Limits)), failures)
        assertTrue(erasers.all { it.eraseCount == 1 })
    }

    @Test
    fun viewModelLoadsPreferencesAndRequiresConfirmationBeforeDeleting() {
        val values = kotlinx.coroutines.flow.MutableStateFlow(PreferenciasUsuario(true, true))
        val preferences = object : PreferencesRepository {
            override val preferences = values
            override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
                values.value = values.value.actualizada(preference, value)
            }
            override suspend fun clear() {
                values.value = PreferenciasUsuario()
            }
        }
        val erasers = listOf(
            CountingEraser(LocalDataCategory.History),
            CountingEraser(LocalDataCategory.Limits),
            CountingEraser(LocalDataCategory.Schedules),
            CountingEraser(LocalDataCategory.CalendarCompletions),
            CountingEraser(LocalDataCategory.CloudRanking),
        )
        lateinit var viewModel: AjustesViewModel
        composeRule.runOnUiThread {
            viewModel = AjustesViewModel(
                preferences,
                LocalDataDeletionCoordinator(erasers + PreferencesLocalDataEraser(preferences)),
            )
            composeRule.activity.viewModelStore.put("settings", viewModel)
        }
        composeRule.waitUntil(10_000) { viewModel.uiState.value is AjustesUiState.Data }
        composeRule.runOnUiThread {
            viewModel.confirmarBorrado()
            assertTrue(erasers.all { it.eraseCount == 0 })
            viewModel.solicitarBorrado()
            viewModel.cancelarBorrado()
            assertEquals(PreferenciasUsuario(true, true), values.value)
            assertTrue(erasers.all { it.eraseCount == 0 })
            viewModel.solicitarBorrado()
            viewModel.confirmarBorrado()
        }
        composeRule.waitUntil(10_000) {
            (viewModel.uiState.value as? AjustesUiState.Data)?.deletionState ==
                EstadoBorradoLocal.Completed
        }
        composeRule.runOnUiThread {
            assertEquals(PreferenciasUsuario(), values.value)
            assertTrue(erasers.all { it.eraseCount == 1 })
        }
    }
}

private class CountingEraser(
    override val category: LocalDataCategory,
    private val result: ErasureResult = ErasureResult.Success,
) : com.launcher.antiadiccion.domain.settings.LocalDataEraser {
    var eraseCount = 0
        private set

    override suspend fun erase(): ErasureResult {
        eraseCount++
        return result
    }
}
