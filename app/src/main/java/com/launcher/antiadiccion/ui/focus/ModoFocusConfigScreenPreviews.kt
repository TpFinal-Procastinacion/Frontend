package com.launcher.antiadiccion.ui.focus

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.presentation.focus.ModoFocusConfigUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Composable
private fun FocusPreview(state: ModoFocusConfigUiState) {
    LauncherTheme {
        ModoFocusConfigScreen(
            state = state,
            onToggleApp = {},
            onSelectDuration = {},
            onAddSchedule = { _, _, _ -> },
            onEditSchedule = { _, _, _, _ -> },
            onDeleteSchedule = {},
            onSelectPriority = {},
            onActivateManually = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Focus - carga", showBackground = true)
@Composable
private fun FocusLoadingPreview() {
    FocusPreview(ModoFocusConfigUiState.Loading)
}

@Preview(name = "Focus - configuración", showBackground = true)
@Composable
private fun FocusDataPreview() {
    val app = AppInstalada(
        packageName = "com.example.video",
        displayName = "Video",
        iconKey = "video",
        isSocial = false,
        launchable = true,
    )
    FocusPreview(
        ModoFocusConfigUiState.Data(
            config = ModoFocusConfig(
                selectedPackageNames = setOf(app.packageName),
                manualDuration = DuracionFocus(30),
                availableManualDurations = listOf(DuracionFocus(15), DuracionFocus(30)),
                schedules = emptyList(),
            ),
            apps = listOf(app),
            activeSession = null,
        ),
    )
}

@Preview(name = "Focus - error", showBackground = true)
@Composable
private fun FocusErrorPreview() {
    FocusPreview(
        ModoFocusConfigUiState.Error(
            message = "No se pudo cargar la configuración.",
            retryable = true,
        ),
    )
}
