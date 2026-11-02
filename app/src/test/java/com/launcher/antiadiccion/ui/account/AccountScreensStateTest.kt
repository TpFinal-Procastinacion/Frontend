package com.launcher.antiadiccion.ui.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.ErrorCampo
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
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountScreensStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun signInShowsEveryStateAndAlwaysOffersContinuingWithoutAnAccount() {
        var state by mutableStateOf(InicioSesionUiState())
        var continued = 0
        composeRule.setContent {
            LauncherTheme {
                InicioSesionScreen(
                    state = state,
                    onEmailChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onSignIn = {},
                    onGoRegister = {},
                    onGoRecover = {},
                    onContinueWithoutAccount = { continued++ },
                )
            }
        }
        composeRule.onNodeWithText("Entra a tu cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("Continuar sin cuenta").performScrollTo().performClick()
        assertEquals(1, continued)

        composeRule.runOnUiThread { state = InicioSesionUiState(estado = InicioSesionEstado.CARGANDO) }
        composeRule.onNodeWithText("Entrando…").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = InicioSesionUiState(
                estado = InicioSesionEstado.ERROR,
                mensaje = InicioSesionMensaje.CREDENCIALES,
            )
        }
        composeRule.onNodeWithText(
            "No pudimos iniciar sesión con esos datos. Revisa tu correo y tu contraseña e inténtalo de nuevo.",
        ).assertIsDisplayed()

        composeRule.runOnUiThread { state = InicioSesionUiState(estado = InicioSesionEstado.SIN_CONEXION) }
        composeRule.onNodeWithText(
            "Parece que no hay conexión. Puedes seguir usando el launcher y probar de nuevo más tarde.",
        ).assertIsDisplayed()

        composeRule.runOnUiThread {
            state = InicioSesionUiState(
                estado = InicioSesionEstado.CON_DATOS,
                errorCorreo = ErrorCampo.CORREO_INVALIDO,
            )
        }
        composeRule.onNodeWithText("Escribe un correo válido, por ejemplo nombre@correo.com.").assertIsDisplayed()
    }

    @Test
    fun registrationShowsFriendlyErrorsNextToTheirFields() {
        var state by mutableStateOf(RegistroUiState())
        composeRule.setContent {
            LauncherTheme {
                RegistroScreen(
                    state = state,
                    onFieldChange = { _: CampoRegistro, _: String -> },
                    onGenderSelected = {},
                    onCountrySelected = {},
                    onTogglePasswordVisibility = {},
                    onUsernameFocusLost = {},
                    onRegister = {},
                    onGoSignIn = {},
                )
            }
        }
        composeRule.onNodeWithText("Crea tu cuenta").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = RegistroUiState(
                estado = RegistroEstado.CON_DATOS,
                errores = mapOf(
                    CampoRegistro.CONFIRMACION to ErrorCampo.CONFIRMACION_DISTINTA,
                    CampoRegistro.FECHA_NACIMIENTO to ErrorCampo.EDAD_FUERA_DE_RANGO,
                    CampoRegistro.USERNAME to ErrorCampo.USERNAME_NO_DISPONIBLE,
                ),
            )
        }
        composeRule.onNodeWithText("Las contraseñas no coinciden.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Esta app es para personas de 13 a 17 años.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Ese nombre de usuario ya está en uso. Prueba con otro.")
            .performScrollTo().assertIsDisplayed()

        composeRule.runOnUiThread { state = RegistroUiState(estado = RegistroEstado.CARGANDO) }
        composeRule.onNodeWithText("Creando tu cuenta…").performScrollTo().assertIsDisplayed()
        composeRule.runOnUiThread { state = RegistroUiState(estado = RegistroEstado.SIN_CONEXION) }
        composeRule.onNodeWithText(
            "Parece que no hay conexión. Puedes seguir usando el launcher y probar de nuevo más tarde.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun registrationOnlyAsksForTheAllowedPersonalData() {
        composeRule.setContent {
            LauncherTheme {
                RegistroScreen(
                    state = RegistroUiState(),
                    onFieldChange = { _: CampoRegistro, _: String -> },
                    onGenderSelected = {},
                    onCountrySelected = {},
                    onTogglePasswordVisibility = {},
                    onUsernameFocusLost = {},
                    onRegister = {},
                    onGoSignIn = {},
                )
            }
        }
        for (label in listOf(
            "Nombre", "Apellido", "Nombre de usuario", "Género", "Fecha de nacimiento",
            "Correo electrónico", "Contraseña", "Confirmar contraseña",
        )) {
            composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun recoveryAlwaysShowsTheSameGenericConfirmation() {
        composeRule.setContent {
            LauncherTheme {
                RecuperarContrasenaScreen(
                    state = RecuperarContrasenaUiState(estado = RecuperarEstado.ENVIADO, correo = "a@b.co"),
                    onEmailChange = {},
                    onRequestRecovery = {},
                    onBackToSignIn = {},
                )
            }
        }
        composeRule.onNodeWithText(
            "Si el correo está registrado, recibirás un enlace en unos minutos. Revisa también la carpeta de spam.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun accountSectionCoversSignedOutDataWorkingDeletingAndConfirmationStates() {
        var state by mutableStateOf<CuentaUiState>(CuentaUiState.SinSesion)
        var deleteRequests = 0
        composeRule.setContent {
            LauncherTheme {
                CuentaSection(
                    state = state,
                    onSignIn = {},
                    onSignOut = {},
                    onRequestDelete = { deleteRequests++ },
                    onConfirmDelete = {},
                    onCancelDelete = {},
                    onRetryDelete = {},
                    onReauthenticate = {},
                )
            }
        }
        composeRule.onNodeWithText("Iniciar sesión").assertIsDisplayed()

        composeRule.runOnUiThread { state = CuentaUiState.ConDatos("Martina", "martina.g") }
        composeRule.onNodeWithText("Martina").assertIsDisplayed()
        composeRule.onNodeWithText("martina.g").assertIsDisplayed()
        composeRule.onNodeWithText("Cerrar sesión").assertIsDisplayed()
        composeRule.onNodeWithText("Eliminar cuenta").performClick()
        assertEquals(1, deleteRequests)

        composeRule.runOnUiThread { state = CuentaUiState.Cargando(CuentaOperacion.ELIMINANDO) }
        composeRule.onNodeWithText("Un momento…").assertIsDisplayed()

        composeRule.runOnUiThread { state = CuentaUiState.Eliminando(CuentaAviso.SIN_CONEXION) }
        composeRule.onNodeWithText("Estamos eliminando tu cuenta. Las funciones online están en pausa.")
            .assertIsDisplayed()

        composeRule.runOnUiThread { state = CuentaUiState.ConfirmacionEliminar() }
        composeRule.onNodeWithText("¿Eliminar tu cuenta?").assertIsDisplayed()
    }
}
