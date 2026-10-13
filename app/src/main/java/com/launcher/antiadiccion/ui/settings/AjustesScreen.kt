package com.launcher.antiadiccion.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.ThemeMode
import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.EstadoBorradoLocal
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun AjustesScreen(
    state: AjustesUiState,
    onChangePreference: (Preferencia, PreferenciaValor) -> Unit,
    onRequestDeletion: () -> Unit,
    onConfirmDeletion: () -> Unit,
    onCancelDeletion: () -> Unit,
    onDismissDeletionResult: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onRetry: () -> Unit,
    onMoveLimit: (String, Float) -> Unit = { _, _ -> },
    onExpandMoreApps: () -> Unit = {},
    onNavigateToFocus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (state) {
        AjustesUiState.Loading -> SettingsMessage(
            message = stringResource(R.string.loading),
            modifier = modifier,
        )
        AjustesUiState.Error -> Column(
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
        is AjustesUiState.Data -> SettingsContent(
            state = state,
            onChangePreference = onChangePreference,
            onRequestDeletion = onRequestDeletion,
            onConfirmDeletion = onConfirmDeletion,
            onCancelDeletion = onCancelDeletion,
            onDismissDeletionResult = onDismissDeletionResult,
            onNavigateToPermissions = onNavigateToPermissions,
            onRetry = onRetry,
            onMoveLimit = onMoveLimit,
            onExpandMoreApps = onExpandMoreApps,
            onNavigateToFocus = onNavigateToFocus,
            modifier = modifier,
        )
    }
}

@Composable
private fun SettingsContent(
    state: AjustesUiState.Data,
    onChangePreference: (Preferencia, PreferenciaValor) -> Unit,
    onRequestDeletion: () -> Unit,
    onConfirmDeletion: () -> Unit,
    onCancelDeletion: () -> Unit,
    onDismissDeletionResult: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onRetry: () -> Unit,
    onMoveLimit: (String, Float) -> Unit,
    onExpandMoreApps: () -> Unit,
    onNavigateToFocus: () -> Unit,
    modifier: Modifier,
) {
    var showDeleteDialog by remember(state.deletionState) {
        mutableStateOf(state.deletionState == EstadoBorradoLocal.ConfirmationRequired)
    }
    var moreAppsExpanded by remember {
        mutableStateOf(state.verMasAppsExpandido)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        PreferenceSwitch(
            label = stringResource(R.string.settings_notifications),
            checked = state.preferences.notificationsEnabled,
            onCheckedChange = {
                onChangePreference(Preferencia.Notifications, PreferenciaValor.Enabled(it))
            },
        )
        PreferenceSwitch(
            label = stringResource(R.string.settings_reminders),
            checked = state.preferences.remindersEnabled,
            onCheckedChange = {
                onChangePreference(Preferencia.Reminders, PreferenciaValor.Enabled(it))
            },
        )
        PreferenceSwitch(
            label = stringResource(R.string.settings_dark_theme),
            checked = state.preferences.themeMode == ThemeMode.Dark,
            onCheckedChange = {
                onChangePreference(
                    Preferencia.Theme,
                    PreferenciaValor.Theme(if (it) ThemeMode.Dark else ThemeMode.Light),
                )
            },
        )
        Text(
            text = stringResource(R.string.settings_limits_title),
            style = MaterialTheme.typography.titleMedium,
        )
        when {
            state.limitLoading -> Row(
                horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.settings_limits_loading))
            }
            state.limitLoadError -> Column(
                verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
            ) {
                Text(stringResource(R.string.settings_limits_unavailable))
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
            else -> {
                for (app in state.appsEjemplo) {
                    AppLimitRow(
                        app = app,
                        isSaving = state.limitSavingPackage != null,
                        showSaving = state.limitSavingPackage == app.packageName,
                        resetGeneration = state.limitSaveGeneration,
                        onPositionCommitted = { onMoveLimit(app.packageName, it) },
                    )
                }
                if (state.verMasAppsExpandido || moreAppsExpanded) {
                    for (app in state.appsRestantes) {
                        AppLimitRow(
                            app = app,
                            isSaving = state.limitSavingPackage != null,
                            showSaving = state.limitSavingPackage == app.packageName,
                            resetGeneration = state.limitSaveGeneration,
                            onPositionCommitted = { onMoveLimit(app.packageName, it) },
                        )
                    }
                } else if (state.appsRestantes.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            moreAppsExpanded = true
                            onExpandMoreApps()
                        },
                        modifier = Modifier.testTag("show-more-apps"),
                    ) {
                        Text(stringResource(R.string.settings_show_more_apps))
                    }
                }
            }
        }
        if (state.limitSaveError) {
            Text(stringResource(R.string.settings_limit_save_error))
        }
        TextButton(onClick = onNavigateToFocus) {
            Text(stringResource(R.string.settings_configure_focus))
        }
        TextButton(onClick = onNavigateToPermissions) {
            Text(stringResource(R.string.permissions_title))
        }
        Button(
            enabled = state.deletionState != EstadoBorradoLocal.InProgress,
            onClick = {
                onRequestDeletion()
                showDeleteDialog = true
            },
        ) {
            Text(stringResource(R.string.settings_delete_data))
        }

        when (state.deletionState) {
            EstadoBorradoLocal.Inactive,
            EstadoBorradoLocal.ConfirmationRequired,
            EstadoBorradoLocal.InProgress -> Unit
            EstadoBorradoLocal.Completed -> TextButton(onClick = onDismissDeletionResult) {
                Text(stringResource(R.string.settings_delete_success))
            }
            is EstadoBorradoLocal.Error -> Column(
                verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
            ) {
                Text(stringResource(R.string.settings_delete_error))
                TextButton(onClick = {
                    onDismissDeletionResult()
                    onRequestDeletion()
                    showDeleteDialog = true
                }) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
        if (state.deletionState == EstadoBorradoLocal.InProgress) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.settings_delete_in_progress))
            }
        }
    }

    if (showDeleteDialog && state.deletionState == EstadoBorradoLocal.ConfirmationRequired) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                onCancelDeletion()
            },
            title = { Text(stringResource(R.string.settings_delete_title)) },
            text = { Text(stringResource(R.string.settings_delete_explanation)) },
            confirmButton = {
                Button(onClick = {
                    showDeleteDialog = false
                    onConfirmDeletion()
                }) {
                    Text(stringResource(R.string.settings_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onCancelDeletion()
                }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun AppLimitRow(
    app: AppConLimite,
    isSaving: Boolean,
    showSaving: Boolean,
    resetGeneration: Long,
    onPositionCommitted: (Float) -> Unit,
) {
    var sliderPosition by remember(app.packageName, app.sliderPosition, resetGeneration) {
        mutableStateOf(app.sliderPosition)
    }
    val sliderDescription = stringResource(
        R.string.settings_limit_slider_description,
        app.displayName,
        app.limitLabel,
    )
    LauncherCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(0.8f),
                verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.xSmall),
            ) {
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = app.limitLabel,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Slider(
                value = sliderPosition,
                onValueChange = { sliderPosition = it },
                onValueChangeFinished = { onPositionCommitted(sliderPosition) },
                valueRange = 0f..1f,
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("app-limit-slider-${app.packageName}")
                    .semantics {
                        contentDescription = sliderDescription
                    },
            )
            if (showSaving) {
                CircularProgressIndicator()
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.settings_limit_blocked))
            Text(stringResource(R.string.settings_limit_unlimited))
        }
    }
}

@Composable
private fun PreferenceSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LauncherTokens.Spacing.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
private fun SettingsMessage(message: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message)
    }
}
