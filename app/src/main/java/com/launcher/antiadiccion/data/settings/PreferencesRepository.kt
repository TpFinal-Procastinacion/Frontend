package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val preferences: Flow<PreferenciasUsuario>

    suspend fun update(preference: Preferencia, value: PreferenciaValor)

    suspend fun clear()
}
