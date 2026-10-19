package com.launcher.antiadiccion.data.settings

import android.database.sqlite.SQLiteException
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.actualizada
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarCompletionLocalDataEraserTest {
    @Test
    fun completionRowsAreErasedOnlyAfterDeletionIsConfirmed() {
        var eraseCalls = 0
        val preferences = FakePreferencesRepository()
        val eraser = CalendarCompletionLocalDataEraser {
            eraseCalls++
            ErasureResult.Success
        }
        val viewModel = AjustesViewModel(
            preferencesRepository = preferences,
            deletionCoordinator = LocalDataDeletionCoordinator(
                listOf(
                    EmptyLocalDataEraser(LocalDataCategory.History),
                    EmptyLocalDataEraser(LocalDataCategory.Limits),
                    EmptyLocalDataEraser(LocalDataCategory.Schedules),
                    eraser,
                    EmptyLocalDataEraser(LocalDataCategory.CloudRanking),
                    PreferencesLocalDataEraser(preferences),
                ),
            ),
        )
        idleMainLooper()

        viewModel.solicitarBorrado()
        viewModel.cancelarBorrado()
        idleMainLooper()
        assertEquals(0, eraseCalls)

        viewModel.solicitarBorrado()
        viewModel.confirmarBorrado()
        idleMainLooper()

        assertEquals(1, eraseCalls)
    }

    @Test
    fun roomFailureIsReturnedAsAnErasureFailure() {
        val eraser = CalendarCompletionLocalDataEraser {
            throw SQLiteException("database unavailable")
        }

        assertEquals(LocalDataCategory.CalendarCompletions, eraser.category)
        assertEquals(ErasureResult.Failure, kotlinx.coroutines.runBlocking { eraser.erase() })
    }

    private fun idleMainLooper() {
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private class FakePreferencesRepository : PreferencesRepository {
        override val preferences = MutableStateFlow(PreferenciasUsuario())

        override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
            preferences.value = preferences.value.actualizada(preference, value)
        }

        override suspend fun clear() {
            preferences.value = PreferenciasUsuario()
        }
    }
}
