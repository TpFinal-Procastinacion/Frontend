package com.launcher.antiadiccion.ui.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.permissions.CapabilityStatus
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso
import com.launcher.antiadiccion.presentation.permissions.PermisosUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun PermisosScreen(
    state: PermisosUiState,
    onRequestPermission: (EstadoPermiso) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        PermisosUiState.Loading -> PermissionMessage(
            stringResource(R.string.loading),
            modifier,
        )
        PermisosUiState.Error -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(LauncherTokens.Spacing.standard),
            verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        ) {
            Text(stringResource(R.string.generic_error))
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
        is PermisosUiState.Data -> PermissionList(
            capabilities = state.capabilities,
            onRequestPermission = onRequestPermission,
            modifier = modifier,
        )
    }
}

@Composable
private fun PermissionList(
    capabilities: List<EstadoPermiso>,
    onRequestPermission: (EstadoPermiso) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCapability by remember { mutableStateOf<EstadoPermiso?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            vertical = LauncherTokens.Spacing.medium,
        ),
    ) {
        item {
            Text(
                text = stringResource(R.string.permissions_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        items(capabilities, key = { it.id.name }) { capability ->
            LauncherCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                ) {
                    Text(
                        text = stringResource(capability.titleResId),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(capability.dependentFeatureResId))
                    Text(stringResource(capability.status.labelResId))
                    if (capability.status != CapabilityStatus.Granted &&
                        capability.isAvailableInVersion
                    ) {
                        TextButton(
                            onClick = { selectedCapability = capability },
                        ) {
                            Text(stringResource(R.string.permission_action))
                        }
                    }
                }
            }
        }
    }

    selectedCapability?.let { capability ->
        AlertDialog(
            onDismissRequest = { selectedCapability = null },
            title = { Text(stringResource(capability.titleResId)) },
            text = { Text(stringResource(capability.purposeResId)) },
            confirmButton = {
                Button(
                    onClick = {
                        selectedCapability = null
                        onRequestPermission(capability)
                    },
                ) {
                    Text(stringResource(R.string.permission_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedCapability = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun PermissionMessage(message: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message)
    }
}

private val CapabilityStatus.labelResId: Int
    get() = when (this) {
        CapabilityStatus.Granted -> R.string.permission_status_granted
        CapabilityStatus.Denied -> R.string.permission_status_denied
        CapabilityStatus.Revoked -> R.string.permission_status_revoked
        CapabilityStatus.NotAvailableInThisVersion -> R.string.permission_unavailable
        CapabilityStatus.Error -> R.string.permission_status_error
    }
