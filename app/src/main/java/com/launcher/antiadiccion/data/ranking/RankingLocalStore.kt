package com.launcher.antiadiccion.data.ranking

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.rankingDataStore by preferencesDataStore(name = "friends_ranking")

data class RankingLocalState(
    val alias: String?,
    val groupCodes: Set<String>,
    val deletionPending: Boolean,
)

class RankingLocalStore(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.rankingDataStore)

    val state: Flow<RankingLocalState> = dataStore.data.map { preferences ->
        RankingLocalState(
            alias = preferences[AliasKey],
            groupCodes = preferences[GroupCodesKey].orEmpty(),
            deletionPending = preferences[DeletionPendingKey] ?: false,
        )
    }

    suspend fun snapshot(): RankingLocalState = state.first()

    suspend fun saveAlias(alias: String) {
        dataStore.edit { it[AliasKey] = alias }
    }

    suspend fun addGroup(code: String, maximumGroups: Int = 5) {
        dataStore.edit { preferences ->
            val updated = preferences[GroupCodesKey].orEmpty() + code
            require(updated.size <= maximumGroups) { "No se pueden unir más de $maximumGroups grupos." }
            preferences[GroupCodesKey] = updated
        }
    }

    suspend fun removeGroup(code: String) {
        dataStore.edit { preferences ->
            preferences[GroupCodesKey] = preferences[GroupCodesKey].orEmpty() - code
        }
    }

    suspend fun markDeletionPending() {
        dataStore.edit { it[DeletionPendingKey] = true }
    }

    suspend fun clearAfterRemoteDeletion() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val AliasKey = stringPreferencesKey("alias")
        val GroupCodesKey = stringSetPreferencesKey("joined_group_codes")
        val DeletionPendingKey = booleanPreferencesKey("cloud_deletion_pending")
    }
}
