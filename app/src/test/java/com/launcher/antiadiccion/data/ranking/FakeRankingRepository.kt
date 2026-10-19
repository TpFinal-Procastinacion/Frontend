package com.launcher.antiadiccion.data.ranking

import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.AgregadosRankingSource
import com.launcher.antiadiccion.domain.ranking.Alias
import com.launcher.antiadiccion.domain.ranking.CodigoGrupo
import com.launcher.antiadiccion.domain.ranking.RankingRepository
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import com.launcher.antiadiccion.domain.ranking.ResultadoRanking
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeRankingRepository : RankingRepository {
    val ranking = MutableStateFlow<ResultadoRanking>(ResultadoRanking.Vacio)
    var operationResult: ResultadoOperacion = ResultadoOperacion.Exito
    var createdCode = CodigoGrupo.desdeTextoOLink("ABCDEFGHJK")
    val joinedCodes = mutableListOf<CodigoGrupo>()
    var selectedAlias: Alias? = null
    var onDelete: suspend () -> Unit = {}

    override fun observarClasificacion(): Flow<ResultadoRanking> = ranking
    override suspend fun publicarAgregados(fecha: LocalDate) = operationResult
    override suspend fun crearGrupo() = createdCode
    override suspend fun unirse(codigo: CodigoGrupo): ResultadoOperacion {
        if (operationResult == ResultadoOperacion.Exito) joinedCodes += codigo
        return operationResult
    }
    override suspend fun salir(codigo: CodigoGrupo) = operationResult
    override suspend fun cambiarAlias(alias: Alias): ResultadoOperacion {
        if (operationResult == ResultadoOperacion.Exito) selectedAlias = alias
        return operationResult
    }
    override suspend fun borrarDatosEnNube(): ResultadoOperacion {
        onDelete()
        return operationResult
    }
}

class FakeAgregadosRankingSource(
    private val values: AgregadosMiembro = AgregadosMiembro.NoDisponibles,
) : AgregadosRankingSource {
    override suspend fun leerAgregadosDelDia(fecha: LocalDate) = values
}
