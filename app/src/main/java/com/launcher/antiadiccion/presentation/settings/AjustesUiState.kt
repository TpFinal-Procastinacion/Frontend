package com.launcher.antiadiccion.presentation.settings

import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario

sealed interface EstadoBorradoLocal {
    data object Inactive : EstadoBorradoLocal
    data object ConfirmationRequired : EstadoBorradoLocal
    data object InProgress : EstadoBorradoLocal
    data object Completed : EstadoBorradoLocal
    data class Error(val failures: List<ErasureFailure>) : EstadoBorradoLocal
}

sealed interface AjustesUiState {
    data object Loading : AjustesUiState

    data class Data(
        val preferences: PreferenciasUsuario,
        val deletionState: EstadoBorradoLocal = EstadoBorradoLocal.Inactive,
        val appsEjemplo: List<AppConLimite> = emptyList(),
        val verMasAppsExpandido: Boolean = false,
        val appsRestantes: List<AppConLimite> = emptyList(),
        val limitLoading: Boolean = false,
        val limitLoadError: Boolean = false,
        val limitSavingPackage: String? = null,
        val limitSaveError: Boolean = false,
        val limitSaveGeneration: Long = 0,
    ) : AjustesUiState

    data object Error : AjustesUiState
}
