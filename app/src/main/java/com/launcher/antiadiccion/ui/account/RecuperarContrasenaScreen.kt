package com.launcher.antiadiccion.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.presentation.account.RecuperarContrasenaUiState
import com.launcher.antiadiccion.presentation.account.RecuperarEstado
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun RecuperarContrasenaScreen(
    state: RecuperarContrasenaUiState,
    onEmailChange: (String) -> Unit,
    onRequestRecovery: () -> Unit,
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = state.estado == RecuperarEstado.CARGANDO
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = LauncherTokens.Spacing.standard)
            .padding(bottom = LauncherTokens.Spacing.large),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
    ) {
        LauncherScreenHeader(
            title = stringResource(R.string.recover_title),
            subtitle = stringResource(R.string.recover_subtitle),
        )
        AccountTextField(
            label = stringResource(R.string.account_email_label),
            value = state.correo,
            onValueChange = onEmailChange,
            error = state.errorCorreo,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            enabled = !loading,
        )
        when (state.estado) {
            RecuperarEstado.CARGANDO -> AccountLoadingRow(stringResource(R.string.recover_loading))
            RecuperarEstado.SIN_CONEXION -> AccountNotice(stringResource(R.string.account_offline_notice))
            RecuperarEstado.ERROR -> AccountNotice(stringResource(R.string.account_generic_error))
            RecuperarEstado.ENVIADO -> AccountInfo(stringResource(R.string.recover_sent))
            RecuperarEstado.VACIO, RecuperarEstado.CON_DATOS -> Unit
        }
        Button(onClick = onRequestRecovery, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.recover_action))
        }
        TextButton(onClick = onBackToSignIn, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.recover_back))
        }
    }
}
