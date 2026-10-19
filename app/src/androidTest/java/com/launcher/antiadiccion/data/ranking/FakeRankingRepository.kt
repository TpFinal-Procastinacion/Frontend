package com.launcher.antiadiccion.data.ranking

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
    val joinedCodes = mutableListOf<CodigoGrupo>()

    override fun observarClasificacion(): Flow<ResultadoRanking> = ranking
    override suspend fun publicarAgregados(fecha: LocalDate) = ResultadoOperacion.Exito
    override suspend fun crearGrupo() = CodigoGrupo.desdeTextoOLink("ABCDEFGHJK")
    override suspend fun unirse(codigo: CodigoGrupo): ResultadoOperacion {
        joinedCodes += codigo
        return ResultadoOperacion.Exito
    }
    override suspend fun salir(codigo: CodigoGrupo) = ResultadoOperacion.Exito
    override suspend fun cambiarAlias(alias: Alias) = ResultadoOperacion.Exito
    override suspend fun borrarDatosEnNube() = ResultadoOperacion.Exito
}
