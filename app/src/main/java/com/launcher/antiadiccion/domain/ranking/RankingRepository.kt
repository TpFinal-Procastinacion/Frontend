package com.launcher.antiadiccion.domain.ranking

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

sealed interface ResultadoRanking {
    data object Cargando : ResultadoRanking
    data class Datos(val grupos: List<GrupoAmigos>, val uidPropio: String) : ResultadoRanking
    data object Vacio : ResultadoRanking
    data object SinConexion : ResultadoRanking
    data class Error(val causa: Throwable) : ResultadoRanking
}

sealed interface ResultadoOperacion {
    data object Exito : ResultadoOperacion
    data object CodigoInvalido : ResultadoOperacion
    data object GrupoLleno : ResultadoOperacion
    data object LimiteGrupos : ResultadoOperacion
    data object SinConexion : ResultadoOperacion
    data class Error(val causa: Throwable) : ResultadoOperacion
}

interface RankingRepository {
    fun observarClasificacion(): Flow<ResultadoRanking>

    suspend fun publicarAgregados(fecha: LocalDate): ResultadoOperacion

    suspend fun crearGrupo(): CodigoGrupo

    suspend fun unirse(codigo: CodigoGrupo): ResultadoOperacion

    suspend fun salir(codigo: CodigoGrupo): ResultadoOperacion

    suspend fun cambiarAlias(alias: Alias): ResultadoOperacion

    suspend fun borrarDatosEnNube(): ResultadoOperacion
}

fun interface AgregadosRankingSource {
    suspend fun leerAgregadosDelDia(fecha: LocalDate): AgregadosMiembro
}
