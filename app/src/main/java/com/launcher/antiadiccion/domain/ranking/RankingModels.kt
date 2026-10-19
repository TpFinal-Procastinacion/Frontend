package com.launcher.antiadiccion.domain.ranking

import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale

enum class MetricaRanking(val ordenarAscendente: Boolean) {
    MENOR_TIEMPO_USO(true),
    MAS_TAREAS_COMPLETADAS(false),
    RACHA_LIMITES(false),
}

@JvmInline
value class CodigoGrupo private constructor(val value: String) {
    companion object {
        private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()

        fun generar(): CodigoGrupo = CodigoGrupo(
            buildString(LENGTH) {
                repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
            },
        )

        fun desdeTextoOLink(input: String): CodigoGrupo {
            val candidate = input.trim().substringAfterLast('/').uppercase(Locale.ROOT)
            require(candidate.length == LENGTH && candidate.all(ALPHABET::contains)) {
                "El código debe tener 10 caracteres válidos."
            }
            return CodigoGrupo(candidate)
        }

        private const val LENGTH = 10
    }
}

@JvmInline
value class Alias private constructor(val value: String) {
    companion object {
        fun desdeTexto(input: String): Alias {
            val normalized = Normalizer.normalize(input.trim(), Normalizer.Form.NFC)
            require(normalized.length in 2..20 && normalized.none(Char::isISOControl)) {
                "El alias debe tener entre 2 y 20 caracteres sin caracteres de control."
            }
            return Alias(normalized)
        }
    }
}

data class AgregadosMiembro(
    val tiempoUsoMs: Long?,
    val tareasCompletadas: Int?,
    val rachaDias: Int?,
) {
    init {
        require(tiempoUsoMs == null || tiempoUsoMs >= 0)
        require(tareasCompletadas == null || tareasCompletadas >= 0)
        require(rachaDias == null || rachaDias >= 0)
    }

    companion object {
        val NoDisponibles = AgregadosMiembro(null, null, null)
    }
}

data class PerfilAmigo(
    val uid: String,
    val alias: String,
    val agregados: AgregadosMiembro,
    val fecha: String,
)

data class EntradaRanking(
    val perfil: PerfilAmigo,
    val valor: Long?,
    val posicion: Int,
    val esPropia: Boolean,
) {
    init {
        require(posicion >= 1)
    }
}

data class GrupoAmigos(
    val codigo: CodigoGrupo,
    val miembros: List<PerfilAmigo>,
    val cantidadMiembros: Int,
) {
    init {
        require(cantidadMiembros in 1..20)
        require(miembros.size == cantidadMiembros)
    }
}

data class RecompensaDia(
    val texto: String,
    val ganador: PerfilAmigo?,
)
