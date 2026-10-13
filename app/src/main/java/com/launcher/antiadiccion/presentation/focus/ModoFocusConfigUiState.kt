package com.launcher.antiadiccion.presentation.focus

import androidx.annotation.StringRes
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.SesionModoFocus

sealed interface ModoFocusConfigUiState {
    data object Loading : ModoFocusConfigUiState

    data class Data(
        val config: ModoFocusConfig,
        val apps: List<AppInstalada>,
        val activeSession: SesionModoFocus?,
        val isSaving: Boolean = false,
        val isActivating: Boolean = false,
    ) : ModoFocusConfigUiState

    data class Error(
        val message: String? = null,
        val retryable: Boolean,
        @StringRes val messageResource: Int? = null,
    ) : ModoFocusConfigUiState
}
