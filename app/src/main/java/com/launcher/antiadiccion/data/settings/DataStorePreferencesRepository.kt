package com.launcher.antiadiccion.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "user_settings")

class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {
    constructor(context: Context) : this(context.settingsDataStore)

    override val preferences: Flow<PreferenciasUsuario> = dataStore.data.map { values ->
        PreferenciasUsuario(
            notificationsEnabled = values[NotificationsKey] ?: false,
            remindersEnabled = values[RemindersKey] ?: false,
            themeMode = ThemeMode.valueOf(values[ThemeKey] ?: ThemeMode.Light.name),
        )
    }

    override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
        dataStore.edit { values ->
            when {
                preference == Preferencia.Notifications && value is PreferenciaValor.Enabled ->
                    values[NotificationsKey] = value.value
                preference == Preferencia.Reminders && value is PreferenciaValor.Enabled ->
                    values[RemindersKey] = value.value
                preference == Preferencia.Theme && value is PreferenciaValor.Theme ->
                    values[ThemeKey] = value.value.name
                else -> error("The value does not match the preference $preference")
            }
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val NotificationsKey = booleanPreferencesKey("notifications_enabled")
        val RemindersKey = booleanPreferencesKey("reminders_enabled")
        val ThemeKey = stringPreferencesKey("theme_mode")
    }
}
