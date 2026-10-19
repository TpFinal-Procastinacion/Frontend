package com.launcher.antiadiccion.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import com.launcher.antiadiccion.data.apps.SocialPackageRegistry
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.usage.ResultadoConsultaUso
import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.domain.usage.UsoDia
import com.launcher.antiadiccion.domain.usage.UsoResumen
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidUsoRepository(
    private val context: Context,
) : UsoRepository {
    override suspend fun cargarResumen(): ResultadoConsultaUso = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext ResultadoConsultaUso.SinPermiso
        val usageStats = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = System.currentTimeMillis()

        fun statsFor(day: LocalDate) = usageStats.queryAndAggregateUsageStats(
            day.atStartOfDay(zone).toInstant().toEpochMilli(),
            minOf(day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), now),
        ).filterValues { it.totalTimeInForeground > 0L }

        val days = (6L downTo 0L).map { today.minusDays(it) }
        val perDay = days.associateWith { statsFor(it) }
        val minutesByDay = perDay.mapValues { (_, stats) ->
            (stats.values.sumOf { it.totalTimeInForeground } / MILLIS_PER_MINUTE).toInt()
        }
        val todayStats = perDay.getValue(today)
        val yesterdayMinutes = minutesByDay.getValue(today.minusDays(1))
        val todayMinutes = minutesByDay.getValue(today)
        if (minutesByDay.values.all { it == 0 }) return@withContext ResultadoConsultaUso.Vacio

        val apps = todayStats.entries
            .mapNotNull { (packageName, stat) ->
                val minutes = (stat.totalTimeInForeground / MILLIS_PER_MINUTE).toInt()
                if (minutes <= 0) return@mapNotNull null
                val app = describe(packageName) ?: return@mapNotNull null
                UsoApp(app = app, minutosUsados = minutes, limite = null, porcentajeConsumido = 0f)
            }
            .sortedByDescending { it.minutosUsados }

        ResultadoConsultaUso.Disponible(
            UsoResumen(
                minutosTotalesHoy = todayMinutes,
                variacionRespectoAyer = todayMinutes - yesterdayMinutes,
                ultimosSieteDias = days.map { UsoDia(it, minutesByDay.getValue(it)) },
                apps = apps,
            ),
        )
    }

    private fun describe(packageName: String): AppInstalada? {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        val label = try {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        if (label.isBlank()) return null
        return AppInstalada(
            packageName = packageName,
            displayName = label,
            iconKey = packageName,
            isSocial = SocialPackageRegistry.isSocial(packageName),
            launchable = launchIntent != null && launchIntent.action != Intent.ACTION_VIEW,
        )
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
