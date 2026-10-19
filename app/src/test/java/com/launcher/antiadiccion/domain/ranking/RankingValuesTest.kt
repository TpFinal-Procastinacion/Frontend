package com.launcher.antiadiccion.domain.ranking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RankingValuesTest {
    @Test
    fun `group code normalizes text and extracts invite links`() {
        assertEquals(
            "ABCDEFGHJK",
            CodigoGrupo.desdeTextoOLink("antiadiccion://unirse/abcdefghjk").value,
        )
        assertEquals(10, CodigoGrupo.generar().value.length)
    }

    @Test
    fun `group code rejects invalid length and excluded alphabet characters`() {
        assertThrows(IllegalArgumentException::class.java) {
            CodigoGrupo.desdeTextoOLink("ABC")
        }
        assertThrows(IllegalArgumentException::class.java) {
            CodigoGrupo.desdeTextoOLink("ABCDEFGHIK")
        }
    }

    @Test
    fun `aliases are trimmed and limited to two through twenty characters`() {
        assertEquals("Mia", Alias.desdeTexto(" Mia ").value)
        assertThrows(IllegalArgumentException::class.java) { Alias.desdeTexto("A") }
        assertThrows(IllegalArgumentException::class.java) {
            Alias.desdeTexto("EsteAliasTieneMasDeVeinte")
        }
        assertThrows(IllegalArgumentException::class.java) { Alias.desdeTexto("Ab\nCd") }
    }

    @Test
    fun `aggregates reject negative values and ranking has exactly three metrics`() {
        assertThrows(IllegalArgumentException::class.java) {
            AgregadosMiembro(tiempoUsoMs = -1, tareasCompletadas = 0, rachaDias = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AgregadosMiembro(tiempoUsoMs = 0, tareasCompletadas = -1, rachaDias = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AgregadosMiembro(tiempoUsoMs = 0, tareasCompletadas = 0, rachaDias = -1)
        }
        assertEquals(3, MetricaRanking.entries.size)
        assertNotEquals(
            CodigoGrupo.desdeTextoOLink("ABCDEFGHJK"),
            CodigoGrupo.desdeTextoOLink("ABCDEFGHJM"),
        )
    }
}
