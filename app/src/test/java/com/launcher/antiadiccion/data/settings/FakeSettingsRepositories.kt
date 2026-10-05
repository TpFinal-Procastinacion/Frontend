package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.LocalDataEraser
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.actualizada
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePreferencesRepository(
    initial: PreferenciasUsuario = PreferenciasUsuario(),
) : PreferencesRepository {
    private val current = MutableStateFlow(initial)
    override val preferences: Flow<PreferenciasUsuario> = current

    override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
        current.value = current.value.actualizada(preference, value)
    }

    override suspend fun clear() {
        current.value = PreferenciasUsuario()
    }
}

class FakeLocalDataEraser(
    override val category: LocalDataCategory,
    var result: ErasureResult = ErasureResult.Success,
) : LocalDataEraser {
    var eraseCount: Int = 0
        private set

    override suspend fun erase(): ErasureResult {
        eraseCount++
        return result
    }
}
