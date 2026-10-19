package com.launcher.antiadiccion.domain.settings

enum class LocalDataCategory {
    History,
    Limits,
    Schedules,
    CalendarCompletions,
    CloudRanking,
    Configuration,
}

data class ErasureFailure(val category: LocalDataCategory)

sealed interface ErasureResult {
    data object Success : ErasureResult
    data object Failure : ErasureResult
}

interface LocalDataEraser {
    val category: LocalDataCategory

    suspend fun erase(): ErasureResult
}
