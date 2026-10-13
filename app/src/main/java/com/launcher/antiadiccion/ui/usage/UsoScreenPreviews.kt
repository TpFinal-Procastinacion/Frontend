package com.launcher.antiadiccion.ui.usage

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.domain.usage.UsoDia
import com.launcher.antiadiccion.domain.usage.UsoResumen
import com.launcher.antiadiccion.presentation.usage.UsoUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalDate

@Composable
private fun UsoScreenPreviewContent(state: UsoUiState) {
    LauncherTheme {
        UsoScreen(
            state = state,
            onRefresh = {},
            onSelectApp = {},
            onOpenPermissions = {},
        )
    }
}

@Preview(name = "UsoScreen - Cargando", showBackground = true)
@Composable
private fun UsoLoadingPreview() {
    UsoScreenPreviewContent(UsoUiState.Loading)
}

@Preview(name = "UsoScreen - Con datos", showBackground = true)
@Composable
private fun UsoDataPreview() {
    val app = AppInstalada(
        packageName = "com.example.video",
        displayName = "YouTube",
        iconKey = "youtube",
        isSocial = false,
        launchable = true,
    )
    val days = (0..6).map { index ->
        UsoDia(
            fechaLocal = LocalDate.of(2026, 10, 5).minusDays((6 - index).toLong()),
            minutosTotales = (index + 1) * 15,
        )
    }
    UsoScreenPreviewContent(
        UsoUiState.Data(
            resumen = UsoResumen(
                minutosTotalesHoy = 166,
                variacionRespectoAyer = 24,
                ultimosSieteDias = days,
                apps = listOf(
                    UsoApp(
                        app = app,
                        minutosUsados = 75,
                        limite = LimiteDiario.Limitada(120),
                        porcentajeConsumido = 62.5f,
                    ),
                ),
            ),
        ),
    )
}

@Preview(name = "UsoScreen - Vacío", showBackground = true)
@Composable
private fun UsoEmptyPreview() {
    UsoScreenPreviewContent(UsoUiState.Empty)
}

@Preview(name = "UsoScreen - Error", showBackground = true)
@Composable
private fun UsoErrorPreview() {
    UsoScreenPreviewContent(UsoUiState.Error)
}

@Preview(name = "UsoScreen - Sin permiso", showBackground = true)
@Composable
private fun UsoMissingPermissionPreview() {
    UsoScreenPreviewContent(UsoUiState.MissingPermission)
}
