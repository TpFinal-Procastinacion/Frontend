package com.launcher.antiadiccion.domain.ranking

class Clasificacion {
    fun ordenar(
        miembros: List<PerfilAmigo>,
        metrica: MetricaRanking,
        uidPropio: String?,
        fechaActual: String,
    ): List<EntradaRanking> {
        val ordered = miembros.sortedWith { left, right ->
            val leftValue = valor(left, metrica, fechaActual)
            val rightValue = valor(right, metrica, fechaActual)
            val metricComparison = when {
                leftValue == null && rightValue == null -> 0
                leftValue == null -> 1
                rightValue == null -> -1
                metrica.ordenarAscendente -> leftValue.compareTo(rightValue)
                else -> rightValue.compareTo(leftValue)
            }
            if (metricComparison != 0) {
                metricComparison
            } else {
                left.alias.lowercase().compareTo(right.alias.lowercase())
                    .takeIf { it != 0 }
                    ?: left.uid.compareTo(right.uid)
            }
        }

        var previousValue: Long? = null
        var previousWasNull = false
        var previousPosition = 0
        return ordered.mapIndexed { index, profile ->
            val value = valor(profile, metrica, fechaActual)
            val isTie = if (value == null) {
                previousWasNull
            } else {
                !previousWasNull && value == previousValue
            }
            val position = if (isTie) previousPosition else index + 1
            previousValue = value
            previousWasNull = value == null
            previousPosition = position
            EntradaRanking(
                perfil = profile,
                valor = value,
                posicion = position,
                esPropia = profile.uid == uidPropio,
            )
        }
    }

    fun podio(ranking: List<EntradaRanking>): List<EntradaRanking> = ranking.take(3)

    private fun valor(
        perfil: PerfilAmigo,
        metrica: MetricaRanking,
        fechaActual: String,
    ): Long? = when (metrica) {
        MetricaRanking.MENOR_TIEMPO_USO ->
            perfil.agregados.tiempoUsoMs.takeIf { perfil.fecha == fechaActual }
        MetricaRanking.MAS_TAREAS_COMPLETADAS ->
            perfil.agregados.tareasCompletadas?.toLong()
                .takeIf { perfil.fecha == fechaActual }
        MetricaRanking.RACHA_LIMITES -> perfil.agregados.rachaDias?.toLong()
    }
}
