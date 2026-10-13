package com.launcher.antiadiccion.data.focus

import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.SesionModoFocus

interface ModoFocusRepository {
    suspend fun cargar(): ResultadoCargaModoFocus

    suspend fun guardar(config: ModoFocusConfig): ResultadoOperacionModoFocus

    suspend fun activarManualmente(durationMinutes: Int): ResultadoActivacionModoFocus
}

data class ModoFocusSnapshot(
    val config: ModoFocusConfig,
    val eligibleApps: List<AppInstalada>,
    val activeSession: SesionModoFocus?,
)

sealed interface ResultadoCargaModoFocus {
    data class Success(val snapshot: ModoFocusSnapshot) : ResultadoCargaModoFocus
    data class Failure(val message: String, val retryable: Boolean) : ResultadoCargaModoFocus
}

sealed interface ResultadoOperacionModoFocus {
    data class Success(val config: ModoFocusConfig) : ResultadoOperacionModoFocus
    data class Failure(val message: String) : ResultadoOperacionModoFocus
}

sealed interface ResultadoActivacionModoFocus {
    data class Success(val session: SesionModoFocus) : ResultadoActivacionModoFocus
    data class Failure(val message: String) : ResultadoActivacionModoFocus
}
