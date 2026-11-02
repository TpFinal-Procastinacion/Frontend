package com.launcher.antiadiccion.presentation.ranking

import com.launcher.antiadiccion.domain.ranking.EntradaRanking
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.domain.ranking.RecompensaDia

enum class AmigosAviso {
    INVALID_GROUP_CODE,
    GROUP_FULL,
    GROUP_LIMIT,
    NETWORK_ERROR,
    GENERIC_ERROR,
}

sealed interface AmigosUiState {
    data object Cargando : AmigosUiState

    data object SinSesion : AmigosUiState

    data class ConDatos(
        val metricaSeleccionada: MetricaRanking,
        val metricasDisponibles: List<MetricaRanking>,
        val podio: List<EntradaRanking>,
        val recompensaDelDia: RecompensaDia?,
        val clasificacion: List<EntradaRanking>,
        val codigoInvitacion: String?,
        val aviso: AmigosAviso?,
    ) : AmigosUiState

    data class Vacio(
        val codigoInvitacion: String?,
        val aviso: AmigosAviso?,
    ) : AmigosUiState

    data class Error(
        val aviso: AmigosAviso = AmigosAviso.GENERIC_ERROR,
        val codigoInvitacion: String?,
    ) : AmigosUiState

    data class SinConexion(
        val codigoInvitacion: String?,
    ) : AmigosUiState
}
