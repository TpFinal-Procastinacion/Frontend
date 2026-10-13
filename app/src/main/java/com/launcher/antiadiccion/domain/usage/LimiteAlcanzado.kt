package com.launcher.antiadiccion.domain.usage

import com.launcher.antiadiccion.domain.apps.AppInstalada

data class LimiteAlcanzado(
    val app: AppInstalada,
    val minutosUsados: Int,
    val porcentajeConsumido: Float,
    val mensaje: String,
    val alternativas: List<AppInstalada>,
    val emergenciaDisponible: Boolean,
) {
    init {
        require(minutosUsados >= 0)
        require(porcentajeConsumido.isFinite() && porcentajeConsumido >= 0f)
        require(mensaje.isNotBlank())
    }
}
