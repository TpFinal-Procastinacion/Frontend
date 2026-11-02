package com.launcher.antiadiccion.data.account

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.launcher.antiadiccion.domain.account.OperationProgressStore
import com.launcher.antiadiccion.domain.account.ProgresoOperacion
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.accountDataStore by preferencesDataStore(name = "account_local")

/**
 * Almacén local mínimo de la cuenta: progreso operativo y bandera de oferta inicial.
 * Nunca guarda contraseñas, correos, perfiles ni fecha de nacimiento.
 */
class DataStoreOperationProgressStore(
    private val dataStore: DataStore<Preferences>,
) : OperationProgressStore {
    constructor(context: Context) : this(context.accountDataStore)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun read(uid: String): CompletionStage<ProgresoOperacion?> = future {
        snapshot()?.takeIf { it.uid() == uid }
    }

    override fun readAny(): CompletionStage<ProgresoOperacion?> = future { snapshot() }

    override fun save(progreso: ProgresoOperacion): CompletionStage<Void?> = future {
        dataStore.edit {
            it[UidKey] = progreso.uid()
            it[TypeKey] = progreso.tipo().name
            it[StageKey] = progreso.etapa().name
        }
        null
    }

    override fun clear(uid: String): CompletionStage<Void?> = future {
        dataStore.edit {
            if (it[UidKey] == uid) {
                it.remove(UidKey)
                it.remove(TypeKey)
                it.remove(StageKey)
            }
        }
        null
    }

    private suspend fun snapshot(): ProgresoOperacion? {
        val preferences = dataStore.data.first()
        val uid = preferences[UidKey] ?: return null
        val type = preferences[TypeKey]?.let { runCatching { ProgresoOperacion.Tipo.valueOf(it) }.getOrNull() }
            ?: return null
        val stage = preferences[StageKey]?.let { runCatching { ProgresoOperacion.Etapa.valueOf(it) }.getOrNull() }
            ?: return null
        return ProgresoOperacion(uid, type, stage)
    }

    private fun <T> future(block: suspend () -> T): CompletableFuture<T> {
        val future = CompletableFuture<T>()
        scope.launch {
            try {
                future.complete(block())
            } catch (failure: Throwable) {
                future.completeExceptionally(failure)
            }
        }
        return future
    }

    private companion object {
        val UidKey = stringPreferencesKey("progress_uid")
        val TypeKey = stringPreferencesKey("progress_type")
        val StageKey = stringPreferencesKey("progress_stage")
    }
}

/** Bandera local de la oferta inicial de cuenta (FR-015); se conserva al cerrar sesión. */
class AccountOfferStore(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.accountDataStore)

    val mostrada: Flow<Boolean> = dataStore.data.map { it[OfferShownKey] ?: false }

    suspend fun marcarMostrada() {
        dataStore.edit { it[OfferShownKey] = true }
    }

    /** Solo para pruebas instrumentadas que necesitan simular el primer arranque. */
    suspend fun reiniciarParaPruebas() {
        dataStore.edit { it.remove(OfferShownKey) }
    }

    private companion object {
        val OfferShownKey = booleanPreferencesKey("account_offer_shown")
    }
}
