package com.launcher.antiadiccion.data.calendar

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.content.pm.ProviderInfo
import android.provider.CalendarContract
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidCalendarioRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: CalendarCompletionDatabase
    private lateinit var provider: FakeCalendarProvider
    private lateinit var repository: AndroidCalendarioRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(
            context,
            CalendarCompletionDatabase::class.java,
        ).allowMainThreadQueries().build()
        provider = FakeCalendarProvider(context)
        ShadowContentResolver.registerProviderInternal(CalendarContract.AUTHORITY, provider)
        repository = AndroidCalendarioRepository(
            contentResolver = context.contentResolver,
            completionDao = database.completionDao(),
            hasReadPermission = { true },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun loadsInstancesMergesLocalCompletionAndNeverWritesProvider() = runBlocking {
        val zone = ZoneId.systemDefault()
        val monday = LocalDate.of(2026, 10, 12)
        val start = monday.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        provider.rows = listOf(
            instanceRow(calendarId = 4, eventId = 19, begin = start),
            instanceRow(calendarId = 3, eventId = 12, begin = start),
            instanceRow(calendarId = 4, eventId = 21, begin = start + 3_600_000),
        )
        database.completionDao().setCompletion(
            CalendarTaskCompletionEntity(4, 19, true),
        )

        val result = repository.cargarSemana(monday)

        assertTrue(result is ResultadoCargaCalendario.Success)
        val week = (result as ResultadoCargaCalendario.Success).semana
        assertEquals(3, week.tareas.size)
        assertEquals(listOf(12L, 19L, 21L), week.tareas.map { it.eventId })
        assertTrue(week.tareas.single { it.eventId == 19L }.isCompleted)
        assertFalse(week.tareas.single { it.eventId == 12L }.isCompleted)
        assertEquals(1, provider.queryCount)
        assertEquals(0, provider.insertCount + provider.updateCount + provider.deleteCount)
    }

    @Test
    fun missingReadPermissionDoesNotQueryProvider() = runBlocking {
        repository = AndroidCalendarioRepository(
            contentResolver = context.contentResolver,
            completionDao = database.completionDao(),
            hasReadPermission = { false },
        )

        assertEquals(
            ResultadoCargaCalendario.MissingPermission,
            repository.cargarSemana(LocalDate.of(2026, 10, 12)),
        )
        assertEquals(0, provider.queryCount)
    }

    private fun instanceRow(
        calendarId: Long,
        eventId: Long,
        begin: Long,
    ) = mapOf(
        CalendarContract.Instances.CALENDAR_ID to calendarId,
        CalendarContract.Instances.EVENT_ID to eventId,
        CalendarContract.Instances.TITLE to "Evento $eventId",
        CalendarContract.Instances.BEGIN to begin,
        CalendarContract.Instances.END to begin + 1_800_000,
        CalendarContract.Instances.ALL_DAY to 0,
    )

    private class FakeCalendarProvider(context: Context) : ContentProvider() {
        var rows: List<Map<String, Any>> = emptyList()
        var queryCount = 0
        var insertCount = 0
        var updateCount = 0
        var deleteCount = 0

        init {
            attachInfo(context, ProviderInfo().apply {
                authority = CalendarContract.AUTHORITY
            })
        }

        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            queryCount++
            val columns = projection ?: rows.flatMap { it.keys }.distinct().toTypedArray()
            return MatrixCursor(columns).apply {
                rows.forEach { row ->
                    addRow(columns.map { column -> row[column] })
                }
            }
        }

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            insertCount++
            return null
        }

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
            deleteCount++
            return 0
        }

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int {
            updateCount++
            return 0
        }
    }
}
