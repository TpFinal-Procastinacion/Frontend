package com.launcher.antiadiccion.data.settings

import android.database.sqlite.SQLiteException
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.LocalDataEraser

class CalendarCompletionLocalDataEraser(
    private val eraseCompletions: suspend () -> Unit,
) : LocalDataEraser {
    override val category = LocalDataCategory.CalendarCompletions

    override suspend fun erase(): ErasureResult = try {
        eraseCompletions()
        ErasureResult.Success
    } catch (_: SQLiteException) {
        ErasureResult.Failure
    }
}
