package com.launcher.antiadiccion.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.presentation.account.CuentaAviso
import com.launcher.antiadiccion.presentation.account.CuentaOperacion
import com.launcher.antiadiccion.presentation.account.CuentaUiState
import com.launcher.antiadiccion.presentation.account.InicioSesionEstado
import com.launcher.antiadiccion.presentation.account.InicioSesionMensaje
import com.launcher.antiadiccion.presentation.account.InicioSesionUiState
import com.launcher.antiadiccion.presentation.account.RecuperarContrasenaUiState
import com.launcher.antiadiccion.presentation.account.RecuperarEstado
import com.launcher.antiadiccion.presentation.account.RegistroEstado
import com.launcher.antiadiccion.presentation.account.RegistroUiState
import com.launcher.antiadiccion.presentation.account.UsernameEstado
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Preview
@Composable
private fun SignInEmptyPreview() = SignInPreview(InicioSesionUiState())

@Preview
@Composable
private fun SignInDataPreview() =
    SignInPreview(
        InicioSesionUiState(
            estado = InicioSesionEstado.CON_DATOS,
            correo = "martina@correo.com",
            contrasena = "clave1234",
        ),
    )

@Preview
@Composable
private fun SignInLoadingPreview() = SignInPreview(InicioSesionUiState(estado = InicioSesionEstado.CARGANDO))

@Preview
@Composable
private fun SignInErrorPreview() =
    SignInPreview(
        InicioSesionUiState(estado = InicioSesionEstado.ERROR, mensaje = InicioSesionMensaje.CREDENCIALES),
    )

@Preview
@Composable
private fun SignInOfflinePreview() = SignInPreview(InicioSesionUiState(estado = InicioSesionEstado.SIN_CONEXION))

@Preview(fontScale = 1.6f)
@Composable
private fun SignInLargeFontPreview() = SignInPreview(InicioSesionUiState())

@Composable
private fun SignInPreview(state: InicioSesionUiState) {
    LauncherTheme {
        InicioSesionScreen(
            state = state,
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSignIn = {},
            onGoRegister = {},
            onGoRecover = {},
            onContinueWithoutAccount = {},
        )
    }
}

@Preview
@Composable
private fun RegisterEmptyPreview() = RegisterPreview(RegistroUiState())

@Preview
@Composable
private fun RegisterDataPreview() =
    RegisterPreview(
        RegistroUiState(
            estado = RegistroEstado.CON_DATOS,
            nombre = "Martina",
            apellido = "Gómez",
            username = "martina.g",
            usernameEstado = UsernameEstado.DISPONIBLE,
            genero = Genero.FEMENINO,
            pais = "AR",
            fechaNacimiento = "2010-05-20",
            correo = "martina@correo.com",
            contrasena = "clave1234",
            confirmacion = "clave1234",
        ),
    )

@Preview
@Composable
private fun RegisterFieldErrorsPreview() =
    RegisterPreview(
        RegistroUiState(
            estado = RegistroEstado.CON_DATOS,
            errores = mapOf(
                CampoRegistro.NOMBRE to ErrorCampo.VACIO,
                CampoRegistro.USERNAME to ErrorCampo.USERNAME_NO_DISPONIBLE,
                CampoRegistro.FECHA_NACIMIENTO to ErrorCampo.EDAD_FUERA_DE_RANGO,
                CampoRegistro.CONFIRMACION to ErrorCampo.CONFIRMACION_DISTINTA,
            ),
        ),
    )

@Preview
@Composable
private fun RegisterLoadingPreview() = RegisterPreview(RegistroUiState(estado = RegistroEstado.CARGANDO))

@Preview
@Composable
private fun RegisterErrorPreview() =
    RegisterPreview(RegistroUiState(estado = RegistroEstado.ERROR, errorGeneral = true))

@Preview
@Composable
private fun RegisterOfflinePreview() = RegisterPreview(RegistroUiState(estado = RegistroEstado.SIN_CONEXION))

@Composable
private fun RegisterPreview(state: RegistroUiState) {
    LauncherTheme {
        RegistroScreen(
            state = state,
            onFieldChange = { _, _ -> },
            onGenderSelected = {},
            onCountrySelected = {},
            onTogglePasswordVisibility = {},
            onUsernameFocusLost = {},
            onRegister = {},
            onGoSignIn = {},
        )
    }
}

@Preview
@Composable
private fun RecoverEmptyPreview() = RecoverPreview(RecuperarContrasenaUiState())

@Preview
@Composable
private fun RecoverSentPreview() =
    RecoverPreview(RecuperarContrasenaUiState(estado = RecuperarEstado.ENVIADO, correo = "a@b.co"))

@Preview
@Composable
private fun RecoverLoadingPreview() = RecoverPreview(RecuperarContrasenaUiState(estado = RecuperarEstado.CARGANDO))

@Preview
@Composable
private fun RecoverOfflinePreview() =
    RecoverPreview(RecuperarContrasenaUiState(estado = RecuperarEstado.SIN_CONEXION))

@Preview
@Composable
private fun RecoverErrorPreview() = RecoverPreview(RecuperarContrasenaUiState(estado = RecuperarEstado.ERROR))

@Composable
private fun RecoverPreview(state: RecuperarContrasenaUiState) {
    LauncherTheme {
        RecuperarContrasenaScreen(
            state = state,
            onEmailChange = {},
            onRequestRecovery = {},
            onBackToSignIn = {},
        )
    }
}

@Preview
@Composable
private fun AccountSignedOutPreview() = AccountPreview(CuentaUiState.SinSesion)

@Preview
@Composable
private fun AccountDataPreview() = AccountPreview(CuentaUiState.ConDatos("Martina", "martina.g"))

@Preview
@Composable
private fun AccountErrorPreview() =
    AccountPreview(CuentaUiState.ConDatos("Martina", "martina.g", CuentaAviso.ERROR))

@Preview
@Composable
private fun AccountWorkingPreview() = AccountPreview(CuentaUiState.Cargando(CuentaOperacion.CERRANDO_SESION))

@Preview
@Composable
private fun AccountDeletingPreview() = AccountPreview(CuentaUiState.Eliminando(CuentaAviso.SIN_CONEXION))

@Preview
@Composable
private fun AccountConfirmDeletePreview() = AccountPreview(CuentaUiState.ConfirmacionEliminar())

@Preview
@Composable
private fun AccountReauthPreview() = AccountPreview(CuentaUiState.ReautenticacionRequerida())

@Composable
private fun AccountPreview(state: CuentaUiState) {
    LauncherTheme {
        CuentaSection(
            state = state,
            onSignIn = {},
            onSignOut = {},
            onRequestDelete = {},
            onConfirmDelete = {},
            onCancelDelete = {},
            onRetryDelete = {},
            onReauthenticate = {},
        )
    }
}
