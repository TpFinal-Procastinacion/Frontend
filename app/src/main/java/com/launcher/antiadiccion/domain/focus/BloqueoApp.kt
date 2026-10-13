package com.launcher.antiadiccion.domain.focus

import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado

data class BloqueoApp(
    val app: AppInstalada,
    val limite: LimiteAlcanzado?,
    val causas: Set<CausaBloqueoApp>,
    val prioridadMostrada: CausaBloqueoApp,
    val remainingSeconds: Long?,
) {
    init {
        require(causas.isNotEmpty()) { "causas must not be empty" }
        require(prioridadMostrada in causas) { "displayed priority must be an active cause" }
        require((CausaBloqueoApp.LimiteDiario in causas) == (limite != null)) {
            "daily-limit cause and limit data must agree"
        }
        require(limite == null || limite.app.packageName == app.packageName) {
            "app and limit data must refer to the same package"
        }
        if (CausaBloqueoApp.ModoFocus in causas) {
            require(remainingSeconds != null && remainingSeconds >= 0) {
                "focus remaining time must be non-negative"
            }
        }
    }
}
