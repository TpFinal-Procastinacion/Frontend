package com.launcher.antiadiccion.presentation.usage

import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.domain.usage.UsoResumen

sealed interface UsoUiState {
    data object Loading : UsoUiState

    data class Data(
        val resumen: UsoResumen,
        val appSeleccionada: UsoApp? = null,
    ) : UsoUiState

    data object Empty : UsoUiState
    data object Error : UsoUiState
    data object MissingPermission : UsoUiState
}
