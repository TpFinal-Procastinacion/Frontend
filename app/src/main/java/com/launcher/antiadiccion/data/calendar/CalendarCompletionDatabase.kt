package com.launcher.antiadiccion.data.calendar

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Entity(
    tableName = "calendar_task_completion",
    primaryKeys = ["calendarId", "eventId"],
)
data class CalendarTaskCompletionEntity(
    val calendarId: Long,
    val eventId: Long,
    val isCompleted: Boolean,
)

@Dao
abstract class CalendarCompletionDao {
    @Query(
        """
        SELECT isCompleted FROM calendar_task_completion
        WHERE calendarId = :calendarId AND eventId = :eventId
        """,
    )
    abstract suspend fun isCompleted(calendarId: Long, eventId: Long): Boolean

    @Query("SELECT * FROM calendar_task_completion")
    abstract suspend fun getAllCompletions(): List<CalendarTaskCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setCompletion(completion: CalendarTaskCompletionEntity)

    @Query("SELECT COUNT(*) FROM calendar_task_completion WHERE isCompleted = 1")
    abstract suspend fun countCompletedSeries(): Int

    @Query("DELETE FROM calendar_task_completion")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun toggleCompletion(calendarId: Long, eventId: Long): Boolean {
        val updated = !isCompleted(calendarId, eventId)
        setCompletion(
            CalendarTaskCompletionEntity(
                calendarId = calendarId,
                eventId = eventId,
                isCompleted = updated,
            ),
        )
        return updated
    }
}

@Database(
    entities = [CalendarTaskCompletionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CalendarCompletionDatabase : RoomDatabase() {
    abstract fun completionDao(): CalendarCompletionDao
}
