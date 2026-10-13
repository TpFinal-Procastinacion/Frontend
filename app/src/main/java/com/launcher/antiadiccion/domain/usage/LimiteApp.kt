package com.launcher.antiadiccion.domain.usage

import com.launcher.antiadiccion.domain.apps.AppInstalada

data class LimiteApp(
    val app: AppInstalada,
    val limiteDiario: LimiteDiario,
    val umbralAvisoPercent: Int,
) {
    init {
        require(umbralAvisoPercent in 0..100)
    }
}
