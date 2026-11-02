package com.launcher.antiadiccion.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.input.ImeAction
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.presentation.account.CuentaAviso
import com.launcher.antiadiccion.presentation.account.CuentaUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.components.LauncherPanel
import com.launcher.antiadiccion.ui.theme.LauncherTokens

/** Sección "Cuenta" de AjustesScreen: datos básicos, cerrar sesión y eliminar cuenta. */
@Composable
fun CuentaSection(
    state: CuentaUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRequestDelete: () -> Unit,
    onConfirmDelete: (String) -> Unit,
    onCancelDelete: () -> Unit,
    onRetryDelete: () -> Unit,
    onReauthenticate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LauncherPanel(modifier = modifier, title = stringResource(R.string.account_section_title)) {
        LauncherCard {
            Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                when (state) {
                    CuentaUiState.SinSesion -> {
                        AccountInfo(stringResource(R.string.account_signed_out_body))
                        Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.account_sign_in))
                        }
                    }
                    is CuentaUiState.ConDatos -> {
                        Text(
                            stringResource(R.string.account_name_label),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(state.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.account_username_label),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(state.username, style = MaterialTheme.typography.titleMedium)
                        state.aviso?.let { AccountNotice(stringResource(it.messageRes())) }
                        TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.account_sign_out))
                        }
                        TextButton(onClick = onRequestDelete, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.account_delete))
                        }
                    }
                    is CuentaUiState.Cargando -> AccountLoadingRow(stringResource(R.string.account_working))
                    is CuentaUiState.Eliminando -> {
                        AccountInfo(stringResource(R.string.account_deleting))
                        state.aviso?.let { AccountNotice(stringResource(it.messageRes())) }
                        Button(onClick = onRetryDelete, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.account_delete_retry))
                        }
                    }
                    is CuentaUiState.ConfirmacionEliminar -> PasswordDialog(
                        title = stringResource(R.string.account_delete_title),
                        explanation = stringResource(R.string.account_delete_explanation),
                        wrongPassword = state.contrasenaIncorrecta,
                        confirmLabel = stringResource(R.string.account_delete_confirm),
                        onConfirm = onConfirmDelete,
                        onCancel = onCancelDelete,
                    )
                    is CuentaUiState.ReautenticacionRequerida -> PasswordDialog(
                        title = stringResource(R.string.account_delete_title),
                        explanation = stringResource(R.string.account_delete_reauth),
                        wrongPassword = state.contrasenaIncorrecta,
                        confirmLabel = stringResource(R.string.account_delete_confirm),
                        onConfirm = onReauthenticate,
                        onCancel = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordDialog(
    title: String,
    explanation: String,
    wrongPassword: Boolean,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onCancel: (() -> Unit)?,
) {
    // La contraseña vive solo en este estado de composición y se descarta al cerrar el diálogo.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { onCancel?.invoke() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                Text(explanation)
                AccountTextField(
                    label = stringResource(R.string.account_delete_password),
                    value = password,
                    onValueChange = { password = it },
                    imeAction = ImeAction.Done,
                    password = true,
                    passwordVisible = visible,
                    onTogglePasswordVisibility = { visible = !visible },
                )
                if (wrongPassword) AccountNotice(stringResource(R.string.account_wrong_password))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }) { Text(confirmLabel) }
        },
        dismissButton = onCancel?.let {
            { TextButton(onClick = it) { Text(stringResource(R.string.account_cancel)) } }
        },
    )
}

private fun CuentaAviso.messageRes(): Int = when (this) {
    CuentaAviso.ERROR -> R.string.account_error
    CuentaAviso.SIN_CONEXION -> R.string.account_offline_notice
}
