package com.launcher.antiadiccion.data.settings

import com.launcher.antiadiccion.domain.settings.AppConLimite

interface AjustesLimitesRepository {
    suspend fun cargarApps(): List<AppConLimite>

    suspend fun actualizarPosicion(packageName: String, position: Float): AppConLimite
}
