package com.launcher.antiadiccion.domain.ranking

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

sealed interface ResultadoRanking {
    data object Cargando : ResultadoRanking
    data object SinSesion : ResultadoRanking
    data class Datos(val grupos: List<GrupoAmigos>, val uidPropio: String) : ResultadoRanking
    data object Vacio : ResultadoRanking
    data object SinConexion : ResultadoRanking
    data class Error(val causa: Throwable) : ResultadoRanking
}

sealed interface ResultadoOperacion {
    data object Exito : ResultadoOperacion
    data object SinSesion : ResultadoOperacion
    data object CodigoInvalido : ResultadoOperacion
    data object GrupoLleno : ResultadoOperacion
    data object LimiteGrupos : ResultadoOperacion
    data object SinConexion : ResultadoOperacion
    data class Error(val causa: Throwable) : ResultadoOperacion
}

/** Identidad de la cuenta activa; el username es el único nombre visible en el ranking. */
data class IdentidadRanking(val uid: String, val username: String)

interface IdentidadRankingSource {
    val identidad: Flow<IdentidadRanking?>

    fun actual(): IdentidadRanking?
}

interface RankingRepository {
    fun observarClasificacion(): Flow<ResultadoRanking>

    suspend fun publicarAgregados(fecha: LocalDate): ResultadoOperacion

    suspend fun crearGrupo(): CodigoGrupo

    suspend fun unirse(codigo: CodigoGrupo): ResultadoOperacion

    suspend fun salir(codigo: CodigoGrupo): ResultadoOperacion

    suspend fun borrarDatosEnNube(): ResultadoOperacion
}

fun interface AgregadosRankingSource {
    suspend fun leerAgregadosDelDia(fecha: LocalDate): AgregadosMiembro
}
