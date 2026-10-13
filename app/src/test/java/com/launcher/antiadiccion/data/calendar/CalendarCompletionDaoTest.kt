package com.launcher.antiadiccion.data.calendar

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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarCompletionDaoTest {
    private lateinit var database: CalendarCompletionDatabase
    private lateinit var dao: CalendarCompletionDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CalendarCompletionDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.completionDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun toggleIsSeriesWideAndUsesCalendarAndEventAsCompositeIdentity() = runBlocking {
        assertTrue(dao.toggleCompletion(calendarId = 4, eventId = 19))
        assertTrue(dao.isCompleted(calendarId = 4, eventId = 19))
        assertFalse(dao.isCompleted(calendarId = 5, eventId = 19))
        assertFalse(dao.toggleCompletion(calendarId = 4, eventId = 19))
        assertEquals(0, dao.countCompletedSeries())
    }

    @Test
    fun completionSurvivesClosingAndReopeningTheDatabase() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(DATABASE_NAME)
        var persistentDatabase = Room.databaseBuilder(
            context,
            CalendarCompletionDatabase::class.java,
            DATABASE_NAME,
        ).build()
        try {
            persistentDatabase.completionDao().setCompletion(
                CalendarTaskCompletionEntity(
                    calendarId = 2,
                    eventId = 31,
                    isCompleted = true,
                ),
            )
        } finally {
            persistentDatabase.close()
        }

        persistentDatabase = Room.databaseBuilder(
            context,
            CalendarCompletionDatabase::class.java,
            DATABASE_NAME,
        ).build()
        try {
            assertTrue(
                persistentDatabase.completionDao().isCompleted(
                    calendarId = 2,
                    eventId = 31,
                ),
            )
        } finally {
            persistentDatabase.close()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    @Test
    fun deleteAllRemovesEveryCompletion() = runBlocking {
        dao.setCompletion(CalendarTaskCompletionEntity(1, 1, true))
        dao.setCompletion(CalendarTaskCompletionEntity(1, 2, false))

        dao.deleteAll()

        assertEquals(0, dao.countCompletedSeries())
        assertFalse(dao.isCompleted(calendarId = 1, eventId = 1))
    }

    private companion object {
        const val DATABASE_NAME = "calendar-completion-test.db"
    }
}
