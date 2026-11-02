package com.launcher.antiadiccion.data.account

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.launcher.antiadiccion.domain.account.ProgresoOperacion
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OperationProgressStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun open(file: File, scope: CoroutineScope) =
        PreferenceDataStoreFactory.create(scope = scope) { file }

    @Test
    fun progressSurvivesReopeningTheStore() = runBlocking {
        val file = File(folder.root, "account.preferences_pb")
        var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val first = DataStoreOperationProgressStore(open(file, scope))
        val progress = ProgresoOperacion("uid-1", ProgresoOperacion.Tipo.ELIMINACION, ProgresoOperacion.Etapa.PERFIL_MARCADO)
        first.save(progress).toCompletableFuture().get()
        scope.coroutineContext[Job]!!.cancelAndJoin()

        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val reopened = DataStoreOperationProgressStore(open(file, scope))
        assertEquals(progress, reopened.read("uid-1").toCompletableFuture().get())
        assertEquals(progress, reopened.readAny().toCompletableFuture().get())
        assertNull(reopened.read("otro-uid").toCompletableFuture().get())
        scope.coroutineContext[Job]!!.cancelAndJoin()
    }

    @Test
    fun clearingRemovesOnlyTheProgressOfThatUid() = runBlocking {
        // DataStore en disco no permite varias escrituras en Windows (renameTo no sobrescribe); en memoria sí.
        val store = DataStoreOperationProgressStore(InMemoryPreferencesDataStore())
        val progress = ProgresoOperacion("uid-1", ProgresoOperacion.Tipo.ELIMINACION, ProgresoOperacion.Etapa.INICIADA)
        store.save(progress).toCompletableFuture().get()

        store.clear("otro-uid").toCompletableFuture().get()
        assertEquals(progress, store.readAny().toCompletableFuture().get())
        store.clear("uid-1").toCompletableFuture().get()
        assertNull(store.readAny().toCompletableFuture().get())
    }

    private class InMemoryPreferencesDataStore : androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> {
        private val state = kotlinx.coroutines.flow.MutableStateFlow(androidx.datastore.preferences.core.emptyPreferences())
        override val data: kotlinx.coroutines.flow.Flow<androidx.datastore.preferences.core.Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: androidx.datastore.preferences.core.Preferences) -> androidx.datastore.preferences.core.Preferences,
        ): androidx.datastore.preferences.core.Preferences = transform(state.value).also { state.value = it }
    }

    @Test
    fun storedFilesNeverContainPasswordsEmailsOrBirthDates() = runBlocking {
        val file = File(folder.root, "account.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = DataStoreOperationProgressStore(open(file, scope))
        store.save(
            ProgresoOperacion("uid-1", ProgresoOperacion.Tipo.ELIMINACION, ProgresoOperacion.Etapa.INICIADA),
        ).toCompletableFuture().get()
        scope.coroutineContext[Job]!!.cancelAndJoin()

        val raw = file.readBytes().toString(Charsets.ISO_8859_1)
        assertTrue(raw.contains("uid-1"))
        for (forbidden in listOf("clave", "@", "2010-05-20", "password")) {
            assertFalse("El archivo guarda $forbidden", raw.contains(forbidden))
        }
    }

    @Test
    fun accountOfferFlagPersistsAndDefaultsToNotShown() = runBlocking {
        val file = File(folder.root, "offer.preferences_pb")
        var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val offer = AccountOfferStore(open(file, scope))
        assertFalse(offer.mostrada.first())

        offer.marcarMostrada()
        scope.coroutineContext[Job]!!.cancelAndJoin()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        assertTrue(AccountOfferStore(open(file, scope)).mostrada.first())
        scope.coroutineContext[Job]!!.cancelAndJoin()
    }
}
