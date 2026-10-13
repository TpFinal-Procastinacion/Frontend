package com.launcher.antiadiccion.domain.usage

import com.launcher.antiadiccion.domain.apps.AppInstalada
import java.time.LocalDate

data class UsoDia(
    val fechaLocal: LocalDate,
    val minutosTotales: Int,
) {
    init {
        require(minutosTotales >= 0)
    }
}

data class UsoApp(
    val app: AppInstalada,
    val minutosUsados: Int,
    val limite: LimiteDiario?,
    val porcentajeConsumido: Float,
) {
    init {
        require(minutosUsados >= 0)
        require(porcentajeConsumido.isFinite() && porcentajeConsumido >= 0f)
    }
}

data class UsoResumen(
    val minutosTotalesHoy: Int,
    val variacionRespectoAyer: Int,
    val ultimosSieteDias: List<UsoDia>,
    val apps: List<UsoApp>,
) {
    init {
        require(minutosTotalesHoy >= 0)
        require(ultimosSieteDias.size == 7)
        require(ultimosSieteDias.zipWithNext().all { (first, second) ->
            first.fechaLocal.isBefore(second.fechaLocal)
        })
    }
}

sealed interface ResultadoConsultaUso {
    data class Disponible(val resumen: UsoResumen) : ResultadoConsultaUso
    data object Vacio : ResultadoConsultaUso
    data object SinPermiso : ResultadoConsultaUso
}
