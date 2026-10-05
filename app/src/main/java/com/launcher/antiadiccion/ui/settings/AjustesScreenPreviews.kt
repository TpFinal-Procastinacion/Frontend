package com.launcher.antiadiccion.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.EstadoBorradoLocal
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Composable
private fun SettingsPreview(state: AjustesUiState) {
    LauncherTheme {
        AjustesScreen(
            state = state,
            onChangePreference = { _, _ -> },
            onRequestDeletion = {},
            onConfirmDeletion = {},
            onCancelDeletion = {},
            onDismissDeletionResult = {},
            onNavigateToPermissions = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Ajustes - Cargando", showBackground = true)
@Composable
private fun SettingsLoadingPreview() {
    SettingsPreview(AjustesUiState.Loading)
}

@Preview(name = "Ajustes - Con datos", showBackground = true)
@Composable
private fun SettingsDataPreview() {
    SettingsPreview(
        AjustesUiState.Data(
            preferences = PreferenciasUsuario(),
            deletionState = EstadoBorradoLocal.ConfirmationRequired,
        ),
    )
}

@Preview(name = "Ajustes - Error", showBackground = true)
@Composable
private fun SettingsErrorPreview() {
    SettingsPreview(AjustesUiState.Error)
}
