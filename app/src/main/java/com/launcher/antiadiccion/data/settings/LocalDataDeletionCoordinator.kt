package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.LocalDataEraser
import java.io.IOException

class LocalDataDeletionCoordinator(
    private val erasers: List<LocalDataEraser>,
) {
    init {
        require(
            erasers.size == LocalDataCategory.entries.size &&
                erasers.map { it.category }.toSet() == LocalDataCategory.entries.toSet(),
        ) {
            "A local eraser must be registered for every data category"
        }
    }

    suspend fun eraseAll(): List<ErasureFailure> {
        val failures = mutableListOf<ErasureFailure>()
        for (eraser in erasers) {
            val result = erase(eraser)
            if (result == ErasureResult.Failure) {
                failures += ErasureFailure(eraser.category)
            }
        }
        return failures
    }

    suspend fun retry(category: LocalDataCategory): ErasureResult {
        val eraser = erasers.single { it.category == category }
        return erase(eraser)
    }

    private suspend fun erase(eraser: LocalDataEraser): ErasureResult = try {
        eraser.erase()
    } catch (_: IOException) {
        ErasureResult.Failure
    }
}
