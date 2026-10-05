package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.LocalDataEraser
import java.io.IOException

class PreferencesLocalDataEraser(
    private val preferencesRepository: PreferencesRepository,
) : LocalDataEraser {
    override val category = LocalDataCategory.Configuration

    override suspend fun erase(): ErasureResult = try {
        preferencesRepository.clear()
        ErasureResult.Success
    } catch (_: IOException) {
        ErasureResult.Failure
    }
}

class EmptyLocalDataEraser(
    override val category: LocalDataCategory,
) : LocalDataEraser {
    init {
        require(category != LocalDataCategory.Configuration)
    }

    override suspend fun erase(): ErasureResult = ErasureResult.Success
}
