package com.launcher.antiadiccion.ui.permissions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.permissions.CapabilityCatalog
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.CapabilityStatus
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso
import com.launcher.antiadiccion.presentation.permissions.PermisosUiState
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Composable
private fun PermisosStatePreview(state: PermisosUiState) {
    LauncherTheme {
        Column(modifier = Modifier.padding(LauncherTokens.Spacing.standard)) {
            PermisosScreen(
                state = state,
                onRequestPermission = {},
                onRetry = {},
            )
        }
    }
}

@Preview(name = "PermisosScreen - Cargando", showBackground = true)
@Composable
private fun PermissionsLoadingPreview() {
    PermisosStatePreview(PermisosUiState.Loading)
}

@Preview(name = "PermisosScreen - Con datos", showBackground = true)
@Composable
private fun PermissionsDataPreview() {
    PermisosStatePreview(PermisosUiState.Data(CapabilityCatalog.all.map {
        EstadoPermiso(
            id = it.id,
            titleResId = it.titleResId,
            purposeResId = it.purposeResId,
            dependentFeatureResId = it.dependentFeatureResId,
            status = if (it.id == CapabilityId.DefaultLauncher) {
                CapabilityStatus.Denied
            } else {
                CapabilityStatus.NotAvailableInThisVersion
            },
            kind = it.kind,
            isAvailableInVersion = it.isAvailableInVersion,
        )
    }))
}

@Preview(name = "PermisosScreen - Error", showBackground = true)
@Composable
private fun PermissionsErrorPreview() {
    PermisosStatePreview(PermisosUiState.Error)
}
