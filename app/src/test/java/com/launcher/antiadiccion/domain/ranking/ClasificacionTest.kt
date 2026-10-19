package com.launcher.antiadiccion.domain.ranking

import org.junit.Assert.assertEquals
import org.junit.Test

class ClasificacionTest {
    private val classifier = Clasificacion()

    @Test
    fun `time ranking sorts ascending and shares tied positions`() {
        val profiles = listOf(
            profile("c", "C", AgregadosMiembro(300, 0, 0)),
            profile("b", "B", AgregadosMiembro(100, 0, 0)),
            profile("a", "A", AgregadosMiembro(100, 0, 0)),
        )

        val ranking = classifier.ordenar(profiles, MetricaRanking.MENOR_TIEMPO_USO, "a", TODAY)

        assertEquals(listOf("a", "b", "c"), ranking.map { it.perfil.uid })
        assertEquals(listOf(1, 1, 3), ranking.map { it.posicion })
        assertEquals(listOf(true, false, false), ranking.map { it.esPropia })
    }

    @Test
    fun `completed tasks sorts descending and puts unavailable values last`() {
        val profiles = listOf(
            profile("none", "Nadie", AgregadosMiembro(null, null, null)),
            profile("low", "Low", AgregadosMiembro(null, 2, null)),
            profile("high", "High", AgregadosMiembro(null, 8, null)),
        )

        val ranking = classifier.ordenar(
            profiles,
            MetricaRanking.MAS_TAREAS_COMPLETADAS,
            null,
            TODAY,
        )

        assertEquals(listOf("high", "low", "none"), ranking.map { it.perfil.uid })
        assertEquals(listOf(1, 2, 3), ranking.map { it.posicion })
        assertEquals(listOf(8L, 2L, null), ranking.map { it.valor })
    }

    @Test
    fun `streak ranking ignores aggregation date and podium takes first three`() {
        val profiles = (1..4).map { index ->
            profile(
                uid = "u$index",
                alias = "Amigo $index",
                aggregates = AgregadosMiembro(null, null, 5 - index),
                date = "2026-10-13",
            )
        }

        val ranking = classifier.ordenar(profiles, MetricaRanking.RACHA_LIMITES, null, TODAY)

        assertEquals(listOf("u1", "u2", "u3", "u4"), ranking.map { it.perfil.uid })
        assertEquals(3, classifier.podio(ranking).size)
    }

    @Test
    fun `daily metrics from an old day are unavailable`() {
        val profile = profile(
            "old",
            "Antiguo",
            AgregadosMiembro(100, 5, 3),
            date = "2026-10-13",
        )

        assertEquals(
            null,
            classifier.ordenar(listOf(profile), MetricaRanking.MENOR_TIEMPO_USO, null, TODAY)
                .single().valor,
        )
        assertEquals(
            null,
            classifier.ordenar(
                listOf(profile),
                MetricaRanking.MAS_TAREAS_COMPLETADAS,
                null,
                TODAY,
            ).single().valor,
        )
    }

    private fun profile(
        uid: String,
        alias: String,
        aggregates: AgregadosMiembro,
        date: String = TODAY,
    ) = PerfilAmigo(uid, alias, aggregates, date)

    private companion object {
        const val TODAY = "2026-10-14"
    }
}
