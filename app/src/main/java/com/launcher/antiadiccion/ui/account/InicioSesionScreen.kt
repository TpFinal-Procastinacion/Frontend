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
import com.launcher.antiadiccion.presentation.account.InicioSesionEstado
import com.launcher.antiadiccion.presentation.account.InicioSesionMensaje
import com.launcher.antiadiccion.presentation.account.InicioSesionUiState
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun InicioSesionScreen(
    state: InicioSesionUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSignIn: () -> Unit,
    onGoRegister: () -> Unit,
    onGoRecover: () -> Unit,
    onContinueWithoutAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = state.estado == InicioSesionEstado.CARGANDO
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
            title = stringResource(R.string.signin_title),
            eyebrow = stringResource(R.string.signin_eyebrow),
            subtitle = stringResource(R.string.signin_subtitle),
        )
        AccountTextField(
            label = stringResource(R.string.account_email_label),
            value = state.correo,
            onValueChange = onEmailChange,
            error = state.errorCorreo,
            keyboardType = KeyboardType.Email,
            enabled = !loading,
        )
        AccountTextField(
            label = stringResource(R.string.account_password_label),
            value = state.contrasena,
            onValueChange = onPasswordChange,
            error = state.errorContrasena,
            imeAction = ImeAction.Done,
            enabled = !loading,
            password = true,
            passwordVisible = state.contrasenaVisible,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
        )
        when (state.estado) {
            InicioSesionEstado.CARGANDO -> AccountLoadingRow(stringResource(R.string.signin_loading))
            InicioSesionEstado.SIN_CONEXION -> AccountNotice(stringResource(R.string.account_offline_notice))
            InicioSesionEstado.ERROR -> AccountNotice(stringResource(state.mensaje.messageRes()))
            InicioSesionEstado.VACIO, InicioSesionEstado.CON_DATOS -> Unit
        }
        Button(
            onClick = onSignIn,
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.signin_action))
        }
        TextButton(onClick = onGoRecover, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signin_forgot))
        }
        TextButton(onClick = onGoRegister, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signin_to_register))
        }
        if (state.puedeContinuarSinCuenta) {
            TextButton(
                onClick = onContinueWithoutAccount,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.signin_continue_without))
            }
        }
    }
}

private fun InicioSesionMensaje?.messageRes(): Int = when (this) {
    InicioSesionMensaje.LIMITE_INTENTOS -> R.string.signin_error_rate_limited
    InicioSesionMensaje.PERFIL_INCOMPLETO -> R.string.signin_error_profile
    InicioSesionMensaje.CUENTA_ELIMINANDO -> R.string.signin_error_deleting
    InicioSesionMensaje.CREDENCIALES -> R.string.signin_error_credentials
    InicioSesionMensaje.GENERICO, null -> R.string.account_generic_error
}
