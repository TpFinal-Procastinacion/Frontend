package com.launcher.antiadiccion.presentation.permissions

import com.launcher.antiadiccion.domain.permissions.EstadoPermiso

sealed interface PermisosUiState {
    data object Loading : PermisosUiState
    data class Data(val capabilities: List<EstadoPermiso>) : PermisosUiState
    data object Error : PermisosUiState
}
