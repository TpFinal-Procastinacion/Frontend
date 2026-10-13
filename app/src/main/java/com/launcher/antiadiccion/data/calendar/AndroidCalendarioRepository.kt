package com.launcher.antiadiccion.data.calendar

import android.content.ContentResolver
import android.database.sqlite.SQLiteException
import android.provider.CalendarContract
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidCalendarioRepository(
    private val contentResolver: ContentResolver,
    private val completionDao: CalendarCompletionDao,
    private val hasReadPermission: () -> Boolean,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val locale: Locale = Locale.getDefault(),
) : CalendarioRepository {
    override suspend fun cargarSemana(referenceDate: LocalDate): ResultadoCargaCalendario =
        withContext(Dispatchers.IO) {
            if (!hasReadPermission()) return@withContext ResultadoCargaCalendario.MissingPermission

            try {
                val firstDay = WeekFields.of(locale).firstDayOfWeek
                val weekStart = referenceDate.with(TemporalAdjusters.previousOrSame(firstDay))
                val weekEnd = weekStart.plusDays(7)
                val days = (0L..6L).map(weekStart::plusDays)
                val startMillis = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMillis = weekEnd.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val instancesUri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .appendPath(startMillis.toString())
                    .appendPath(endMillis.toString())
                    .build()
                val projection = arrayOf(
                    CalendarContract.Instances.CALENDAR_ID,
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                )
                val tasks = mutableListOf<TareaCalendario>()
                contentResolver.query(
                    instancesUri,
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC, " +
                        "${CalendarContract.Instances.CALENDAR_ID} ASC, " +
                        "${CalendarContract.Instances.EVENT_ID} ASC",
                )?.use { cursor ->
                    val calendarIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                    val eventIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                    val titleIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                    val beginIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    val endIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                    val allDayIndex =
                        cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                    while (cursor.moveToNext()) {
                        tasks += TareaCalendario(
                            calendarId = cursor.getLong(calendarIndex),
                            eventId = cursor.getLong(eventIndex),
                            title = cursor.getString(titleIndex).orEmpty(),
                            startTime = java.time.Instant.ofEpochMilli(cursor.getLong(beginIndex)),
                            endTime = java.time.Instant.ofEpochMilli(cursor.getLong(endIndex)),
                            allDay = cursor.getInt(allDayIndex) != 0,
                            isCompleted = false,
                        )
                    }
                } ?: return@withContext ResultadoCargaCalendario.Error

                val completions = completionDao.getAllCompletions()
                    .associate { IdentidadTareaCalendario(it.calendarId, it.eventId) to it.isCompleted }
                val mergedTasks = tasks
                    .map { task ->
                        task.copy(isCompleted = completions[task.identidad] == true)
                    }
                    .sortedWith(
                        compareBy<TareaCalendario> { it.startTime }
                            .thenBy { it.calendarId }
                            .thenBy { it.eventId },
                    )
                ResultadoCargaCalendario.Success(
                    SemanaCalendario(
                        hoy = LocalDate.now(zoneId),
                        dias = days,
                        tareas = mergedTasks,
                    ),
                )
            } catch (_: SecurityException) {
                ResultadoCargaCalendario.MissingPermission
            } catch (_: SQLiteException) {
                ResultadoCargaCalendario.Error
            } catch (_: IllegalArgumentException) {
                ResultadoCargaCalendario.Error
            }
        }

    override suspend fun alternarHecha(
        identidad: IdentidadTareaCalendario,
    ): ResultadoToggleCalendario = withContext(Dispatchers.IO) {
        try {
            ResultadoToggleCalendario.Saved(
                completionDao.toggleCompletion(identidad.calendarId, identidad.eventId),
            )
        } catch (_: SQLiteException) {
            ResultadoToggleCalendario.Error
        }
    }

    override suspend fun contarCompletadas(): Int =
        withContext(Dispatchers.IO) { completionDao.countCompletedSeries() }
}
