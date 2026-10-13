package com.launcher.antiadiccion.ui.limit

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Composable
private fun LimitPreview(state: LimiteAlcanzadoUiState) {
    LauncherTheme {
        LimiteAlcanzadoScreen(
            state = state,
            onRetry = {},
            onRequestEmergency = {},
            onConfirmEmergency = {},
            onCancelEmergency = {},
            onClose = {},
            onOpenAlternative = {},
        )
    }
}

@Preview(name = "Límite - carga", showBackground = true)
@Composable
private fun LimitLoadingPreview() {
    LimitPreview(LimiteAlcanzadoUiState.Loading)
}

@Preview(name = "Límite - emergencia disponible", showBackground = true)
@Composable
private fun LimitAvailablePreview() {
    LimitPreview(LimiteAlcanzadoUiState.Data(sampleLimit(emergencyAvailable = true)))
}

@Preview(name = "Límite - confirmar emergencia", showBackground = true)
@Composable
private fun LimitConfirmationPreview() {
    LimitPreview(
        LimiteAlcanzadoUiState.Data(
            limite = sampleLimit(emergencyAvailable = true),
            confirmacionVisible = true,
        ),
    )
}

@Preview(name = "Límite - emergencia no disponible", showBackground = true)
@Composable
private fun LimitUnavailablePreview() {
    LimitPreview(LimiteAlcanzadoUiState.Data(sampleLimit(emergencyAvailable = false)))
}

@Preview(name = "Focus - bloqueo", showBackground = true)
@Composable
private fun FocusBlockedPreview() {
    LimitPreview(
        LimiteAlcanzadoUiState.Data(
            limite = null,
            app = sampleLimit(emergencyAvailable = false).app,
            causasBloqueo = setOf(CausaBloqueoApp.ModoFocus),
            prioridadMostrada = CausaBloqueoApp.ModoFocus,
            remainingSeconds = 600,
        ),
    )
}

@Preview(name = "Focus y límite", showBackground = true)
@Composable
private fun FocusAndLimitBlockedPreview() {
    LimitPreview(
        LimiteAlcanzadoUiState.Data(
            limite = sampleLimit(emergencyAvailable = true),
            causasBloqueo = setOf(
                CausaBloqueoApp.ModoFocus,
                CausaBloqueoApp.LimiteDiario,
            ),
            prioridadMostrada = CausaBloqueoApp.ModoFocus,
            remainingSeconds = 600,
        ),
    )
}

@Preview(name = "Límite - error", showBackground = true)
@Composable
private fun LimitErrorPreview() {
    LimitPreview(LimiteAlcanzadoUiState.Error)
}

private fun sampleLimit(emergencyAvailable: Boolean) = LimiteAlcanzado(
    app = AppInstalada(
        packageName = "com.example.video",
        displayName = "YouTube",
        iconKey = "youtube",
        isSocial = false,
        launchable = true,
    ),
    minutosUsados = 75,
    porcentajeConsumido = 125f,
    mensaje = "Tómate un momento; siempre puedes volver más tarde.",
    alternativas = emptyList(),
    emergenciaDisponible = emergencyAvailable,
)
