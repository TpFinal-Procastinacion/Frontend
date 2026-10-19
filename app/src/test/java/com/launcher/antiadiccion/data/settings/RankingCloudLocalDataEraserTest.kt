package com.launcher.antiadiccion.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.launcher.antiadiccion.data.ranking.FakeRankingRepository
import com.launcher.antiadiccion.data.ranking.RankingLocalStore
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingCloudLocalDataEraserTest {
    @Test
    fun failedCloudDeletionPreservesPendingStateAndRetryClearsIt() = runBlocking {
        val store = RankingLocalStore(InMemoryPreferencesDataStore())
        store.addGroup("ABCDEFGHJK")
        store.addGroup("BCDEFGHJKM")
        val repository = FakeRankingRepository().apply {
            operationResult = ResultadoOperacion.SinConexion
        }
        val eraser = RankingCloudLocalDataEraser(repository, store)

        assertEquals(ErasureResult.Failure, eraser.erase())
        assertTrue(store.snapshot().deletionPending)
        assertEquals(setOf("ABCDEFGHJK", "BCDEFGHJKM"), store.snapshot().groupCodes)

        repository.operationResult = ResultadoOperacion.Exito
        repository.onDelete = { store.clearAfterRemoteDeletion() }
        assertEquals(ErasureResult.Success, eraser.retryPending())
        assertFalse(store.snapshot().deletionPending)
        assertTrue(store.snapshot().groupCodes.isEmpty())
    }

    @Test
    fun authDeletionFailureRetainsGroupCodesUntilCloudRetrySucceeds() = runBlocking {
        val store = RankingLocalStore(InMemoryPreferencesDataStore())
        val codes = setOf("ABCDEFGHJK", "BCDEFGHJKM")
        for (code in codes) store.addGroup(code)
        val remotelyDeletedGroups = mutableSetOf<String>()
        val repository = FakeRankingRepository().apply {
            operationResult = ResultadoOperacion.Error(
                IllegalStateException("La eliminación de Auth requiere reautenticación."),
            )
            onDelete = { remotelyDeletedGroups += codes }
        }
        val eraser = RankingCloudLocalDataEraser(repository, store)

        assertEquals(ErasureResult.Failure, eraser.erase())
        assertEquals(codes, remotelyDeletedGroups)
        assertTrue(store.snapshot().deletionPending)
        assertEquals(codes, store.snapshot().groupCodes)

        repository.operationResult = ResultadoOperacion.Exito
        repository.onDelete = { store.clearAfterRemoteDeletion() }
        assertEquals(ErasureResult.Success, eraser.retryPending())
        assertFalse(store.snapshot().deletionPending)
        assertTrue(store.snapshot().groupCodes.isEmpty())
    }

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = mutex.withLock {
            transform(state.value).also { state.value = it }
        }
    }
}
