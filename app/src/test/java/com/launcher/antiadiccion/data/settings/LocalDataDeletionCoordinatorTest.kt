package com.launcher.antiadiccion.data.settings

import android.os.Looper
import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.settings.EstadoBorradoLocal
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalDataDeletionCoordinatorTest {
    @Test
    fun localPreferencesAreErasedAndCloudFailureIsReported() {
        val preferences = FakePreferencesRepository(
            PreferenciasUsuario(notificationsEnabled = true),
        )
        val cloudEraser = FakeLocalDataEraser(
            LocalDataCategory.CloudRanking,
            ErasureResult.Failure,
        )
        val historyEraser = FakeLocalDataEraser(LocalDataCategory.History)
        val limitsEraser = FakeLocalDataEraser(LocalDataCategory.Limits)
        val schedulesEraser = FakeLocalDataEraser(LocalDataCategory.Schedules)
        val calendarEraser = FakeLocalDataEraser(LocalDataCategory.CalendarCompletions)
        val coordinator = LocalDataDeletionCoordinator(
            listOf(
                historyEraser,
                limitsEraser,
                schedulesEraser,
                calendarEraser,
                cloudEraser,
                PreferencesLocalDataEraser(preferences),
            ),
        )
        val viewModel = AjustesViewModel(preferences, coordinator)
        idleMainLooper()

        viewModel.solicitarBorrado()
        viewModel.confirmarBorrado()
        idleMainLooper()

        val state = viewModel.uiState.value as AjustesUiState.Data
        assertEquals(
            EstadoBorradoLocal.Error(
                listOf(ErasureFailure(LocalDataCategory.CloudRanking)),
            ),
            state.deletionState,
        )
        assertEquals(PreferenciasUsuario(), preferences.currentValue)
        assertEquals(1, preferences.clearCount)
        assertEquals(1, historyEraser.eraseCount)
        assertEquals(1, limitsEraser.eraseCount)
        assertEquals(1, schedulesEraser.eraseCount)
        assertEquals(1, calendarEraser.eraseCount)
        assertEquals(1, cloudEraser.eraseCount)

        cloudEraser.result = ErasureResult.Success
        viewModel.reintentarBorradoNube()
        idleMainLooper()

        assertEquals(
            EstadoBorradoLocal.Completed,
            (viewModel.uiState.value as AjustesUiState.Data).deletionState,
        )
        assertEquals(1, preferences.clearCount)
        assertEquals(1, historyEraser.eraseCount)
        assertEquals(2, cloudEraser.eraseCount)
    }

    private fun idleMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
