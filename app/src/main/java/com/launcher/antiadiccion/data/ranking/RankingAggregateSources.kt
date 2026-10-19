package com.launcher.antiadiccion.data.ranking

import com.launcher.antiadiccion.data.calendar.CalendarioRepository
import com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario
import com.launcher.antiadiccion.data.usage.UsoRepository
import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.AgregadosRankingSource
import com.launcher.antiadiccion.domain.usage.ResultadoConsultaUso
import java.time.LocalDate
import java.time.ZoneId

class UsageRankingSource(
    private val repository: UsoRepository?,
    private val streakProvider: (suspend (LocalDate) -> Int?)? = null,
) : AgregadosRankingSource {
    override suspend fun leerAgregadosDelDia(fecha: LocalDate): AgregadosMiembro {
        val usage = repository?.cargarResumen() as? ResultadoConsultaUso.Disponible
        val minutes = usage?.resumen
            ?.takeIf { fecha == LocalDate.now() }
            ?.minutosTotalesHoy
        return AgregadosMiembro(
            tiempoUsoMs = minutes?.toLong()?.times(MILLIS_PER_MINUTE),
            tareasCompletadas = null,
            rachaDias = streakProvider?.invoke(fecha),
        )
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}

class CalendarRankingSource(
    private val repository: CalendarioRepository?,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : AgregadosRankingSource {
    override suspend fun leerAgregadosDelDia(fecha: LocalDate): AgregadosMiembro {
        val loaded = repository?.cargarSemana(fecha) as? ResultadoCargaCalendario.Success
        val completed = loaded?.semana?.tareas
            ?.count { task ->
                task.isCompleted &&
                    task.startTime.atZone(zoneId).toLocalDate() == fecha
            }
        return AgregadosMiembro(
            tiempoUsoMs = null,
            tareasCompletadas = completed,
            rachaDias = null,
        )
    }
}
