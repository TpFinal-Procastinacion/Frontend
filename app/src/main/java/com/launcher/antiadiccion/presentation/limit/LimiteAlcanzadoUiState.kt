package com.launcher.antiadiccion.presentation.limit

import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado

sealed interface LimiteAlcanzadoUiState {
    data object Loading : LimiteAlcanzadoUiState

    data class Data(
        val limite: LimiteAlcanzado?,
        val app: AppInstalada = requireNotNull(limite?.app) {
            "app is required when there is no daily limit"
        },
        val causasBloqueo: Set<CausaBloqueoApp> =
            setOf(CausaBloqueoApp.LimiteDiario),
        val prioridadMostrada: CausaBloqueoApp = CausaBloqueoApp.LimiteDiario,
        val remainingSeconds: Long? = null,
        val confirmacionVisible: Boolean = false,
        val emergenciaEnProceso: Boolean = false,
        val minutosExtraConcedidos: Int? = null,
        val errorEmergencia: Boolean = false,
    ) : LimiteAlcanzadoUiState {
        init {
            require(causasBloqueo.isNotEmpty()) { "causasBloqueo must not be empty" }
            require(prioridadMostrada in causasBloqueo) {
                "prioridadMostrada must be an active cause"
            }
            require((CausaBloqueoApp.LimiteDiario in causasBloqueo) == (limite != null)) {
                "daily-limit cause and limit data must agree"
            }
            require(limite == null || limite.app.packageName == app.packageName) {
                "app and limit data must refer to the same package"
            }
            if (CausaBloqueoApp.ModoFocus in causasBloqueo) {
                require(remainingSeconds != null && remainingSeconds >= 0) {
                    "focus remaining time must be non-negative"
                }
            }
        }
    }

    data object Error : LimiteAlcanzadoUiState
}
