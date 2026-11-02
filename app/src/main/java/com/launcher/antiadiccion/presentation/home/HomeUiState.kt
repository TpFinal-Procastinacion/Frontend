package com.launcher.antiadiccion.presentation.home

import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.ui.navigation.AppDestination

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Data(
        val greeting: String?,
        val alerts: List<HomeAlert>,
        val socialApps: List<AppShortcut>,
        val apps: List<AppShortcut>,
        val isDefaultLauncher: Boolean,
        val selectedDestination: AppDestination,
        val nombreCuenta: String? = null,
    ) : HomeUiState

    data object Empty : HomeUiState

    data object Error : HomeUiState

    data class MissingPermission(
        val message: String,
        val apps: List<AppShortcut>,
        val selectedDestination: AppDestination,
    ) : HomeUiState
}

data class HomeAlert(
    val id: String,
    val packageName: String,
    val displayName: String,
    val type: HomeAlertType,
) {
    init {
        require(id.isNotBlank())
        require(packageName.isNotBlank())
        require(displayName.isNotBlank())
    }
}

enum class HomeAlertType {
    NearLimit,
    LimitReached,
}
