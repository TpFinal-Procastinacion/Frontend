package com.launcher.antiadiccion.data.usage

import com.launcher.antiadiccion.domain.usage.ResultadoConsultaUso

interface UsoRepository {
    suspend fun cargarResumen(): ResultadoConsultaUso
}
