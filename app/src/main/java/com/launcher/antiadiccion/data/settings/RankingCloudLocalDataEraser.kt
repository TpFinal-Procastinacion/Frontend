package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.data.ranking.RankingLocalStore
import com.launcher.antiadiccion.domain.ranking.RankingRepository
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.LocalDataEraser

class RankingCloudLocalDataEraser(
    private val repository: RankingRepository,
    private val localStore: RankingLocalStore,
) : LocalDataEraser {
    override val category = LocalDataCategory.CloudRanking

    override suspend fun erase(): ErasureResult {
        localStore.markDeletionPending()
        return eraseRemote()
    }

    suspend fun retryPending(): ErasureResult {
        if (!localStore.snapshot().deletionPending) return ErasureResult.Success
        return eraseRemote()
    }

    private suspend fun eraseRemote() = when (repository.borrarDatosEnNube()) {
        ResultadoOperacion.Exito -> ErasureResult.Success
        else -> ErasureResult.Failure
    }
}
