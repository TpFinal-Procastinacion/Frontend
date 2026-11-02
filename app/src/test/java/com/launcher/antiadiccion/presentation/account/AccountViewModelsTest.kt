package com.launcher.antiadiccion.presentation.account

import android.os.Looper
import com.launcher.antiadiccion.data.account.DefaultAccountCoordinator
import com.launcher.antiadiccion.data.account.FakeAuthRepository
import com.launcher.antiadiccion.data.account.FakePerfilRepository
import com.launcher.antiadiccion.data.account.FakeRankingAccountCleanup
import com.launcher.antiadiccion.data.account.InMemoryProgressStore
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.AuthResult
import com.launcher.antiadiccion.domain.account.AuthSession
import com.launcher.antiadiccion.domain.account.Availability
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.OperationResult
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountViewModelsTest {
    private lateinit var auth: FakeAuthRepository
    private lateinit var perfiles: FakePerfilRepository
    private lateinit var coordinator: DefaultAccountCoordinator
    private val clock = Clock.fixed(Instant.parse("2026-11-02T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        auth = FakeAuthRepository()
        perfiles = FakePerfilRepository()
        coordinator = DefaultAccountCoordinator(auth, perfiles, FakeRankingAccountCleanup(), InMemoryProgressStore())
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun RegistroViewModel.fillValidForm() {
        editarCampo(CampoRegistro.NOMBRE, "Martina")
        editarCampo(CampoRegistro.APELLIDO, "Gómez")
        editarCampo(CampoRegistro.USERNAME, "martina.g")
        elegirGenero(Genero.FEMENINO)
        elegirPais("AR")
        elegirFecha(LocalDate.of(2010, 5, 20))
        editarCampo(CampoRegistro.CORREO, "martina@correo.com")
        editarCampo(CampoRegistro.CONTRASENA, "clave1234")
        editarCampo(CampoRegistro.CONFIRMACION, "clave1234")
        idle()
    }

    @Test
    fun registrationShowsAFriendlyErrorNextToEachInvalidField() {
        val viewModel = RegistroViewModel(coordinator, clock)

        viewModel.registrarse()
        idle()

        val errors = viewModel.uiState.value!!.errores
        assertEquals(CampoRegistro.entries.toSet(), errors.keys)
        assertTrue(auth.calls.isEmpty())
    }

    @Test
    fun mismatchedPasswordConfirmationNeverReachesTheNetwork() {
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()
        viewModel.editarCampo(CampoRegistro.CONFIRMACION, "otra1234")
        viewModel.registrarse()
        idle()

        assertEquals(
            ErrorCampo.CONFIRMACION_DISTINTA,
            viewModel.uiState.value!!.errores[CampoRegistro.CONFIRMACION],
        )
        assertTrue(auth.calls.isEmpty())
    }

    @Test
    fun ageOutsideTheTargetRangeIsReportedOnTheBirthDate() {
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()
        viewModel.elegirFecha(LocalDate.of(2000, 1, 1))
        viewModel.registrarse()
        idle()

        assertEquals(
            ErrorCampo.EDAD_FUERA_DE_RANGO,
            viewModel.uiState.value!!.errores[CampoRegistro.FECHA_NACIMIENTO],
        )
    }

    @Test
    fun validRegistrationEmitsASingleGoHomeEventAndDropsThePasswords() {
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()

        viewModel.registrarse()
        viewModel.registrarse()
        idle()

        assertEquals(listOf("create"), auth.calls)
        assertEquals(RegistroEvento.IR_HOME, viewModel.eventos.value?.contenido)
        assertEquals("", viewModel.uiState.value!!.contrasena)
        assertEquals("", viewModel.uiState.value!!.confirmacion)
        assertTrue(coordinator.currentSesion().isActiva)
    }

    @Test
    fun takenUsernameOnSubmitIsShownOnTheUsernameField() {
        perfiles.takenUsernames += "martina.g"
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()

        viewModel.registrarse()
        idle()

        assertEquals(
            ErrorCampo.USERNAME_NO_DISPONIBLE,
            viewModel.uiState.value!!.errores[CampoRegistro.USERNAME],
        )
        assertNull(viewModel.eventos.value)
    }

    @Test
    fun usernameAvailabilityIsIndicativeAndStaleAnswersAreIgnored() {
        perfiles.availability = Availability.UNAVAILABLE
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.editarCampo(CampoRegistro.USERNAME, "martina.g")
        viewModel.comprobarUsername()
        idle()

        assertEquals(UsernameEstado.NO_DISPONIBLE, viewModel.uiState.value!!.usernameEstado)
        assertEquals(
            ErrorCampo.USERNAME_NO_DISPONIBLE,
            viewModel.uiState.value!!.errores[CampoRegistro.USERNAME],
        )

        viewModel.editarCampo(CampoRegistro.USERNAME, "otro.nombre")
        idle()
        assertEquals(UsernameEstado.DESCONOCIDO, viewModel.uiState.value!!.usernameEstado)
    }

    @Test
    fun offlineRegistrationShowsTheOfflineStateAndKeepsTheData() {
        auth.createResult = AuthResult.failure(AccountError.OFFLINE)
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()

        viewModel.registrarse()
        idle()

        val state = viewModel.uiState.value!!
        assertEquals(RegistroEstado.SIN_CONEXION, state.estado)
        assertEquals("Martina", state.nombre)
    }

    @Test
    fun duplicateEmailShowsANeutralMessage() {
        auth.createResult = AuthResult.failure(AccountError.FIELD_INVALID)
        val viewModel = RegistroViewModel(coordinator, clock)
        viewModel.fillValidForm()

        viewModel.registrarse()
        idle()

        val state = viewModel.uiState.value!!
        assertEquals(RegistroEstado.ERROR, state.estado)
        assertTrue(state.errorGeneral)
        assertFalse(state.errores.containsKey(CampoRegistro.CORREO))
    }

    @Test
    fun signInValidatesLocallyThenAuthenticatesAndNavigatesHome() {
        perfiles.profiles["uid-1"] = com.launcher.antiadiccion.domain.account.Perfil(
            "uid-1", "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR",
            LocalDate.of(2010, 5, 20), com.launcher.antiadiccion.domain.account.Perfil.Estado.ACTIVO,
        )
        val viewModel = InicioSesionViewModel(coordinator)

        viewModel.iniciarSesion()
        idle()
        assertNotNull(viewModel.uiState.value!!.errorCorreo)
        assertTrue(auth.calls.isEmpty())

        viewModel.cambiarCorreo("martina@correo.com")
        viewModel.cambiarContrasena("clave1234")
        viewModel.iniciarSesion()
        idle()

        assertEquals(InicioSesionEvento.IR_HOME, viewModel.eventos.value?.contenido)
        assertEquals("", viewModel.uiState.value!!.contrasena)
    }

    @Test
    fun wrongCredentialsAndUnknownAccountsShowTheSameGenericMessage() {
        val viewModel = InicioSesionViewModel(coordinator)
        viewModel.cambiarCorreo("martina@correo.com")
        viewModel.cambiarContrasena("clave1234")

        auth.signInResult = AuthResult.failure(AccountError.INVALID_CREDENTIALS)
        viewModel.iniciarSesion()
        idle()
        val wrong = viewModel.uiState.value!!.mensaje

        auth.signInResult = AuthResult.failure(AccountError.FIELD_INVALID)
        viewModel.iniciarSesion()
        idle()

        assertEquals(InicioSesionMensaje.CREDENCIALES, wrong)
        assertEquals(wrong, viewModel.uiState.value!!.mensaje)
        assertEquals(InicioSesionEstado.ERROR, viewModel.uiState.value!!.estado)
    }

    @Test
    fun signInReportsOfflineAndRateLimitSeparately() {
        val viewModel = InicioSesionViewModel(coordinator)
        viewModel.cambiarCorreo("martina@correo.com")
        viewModel.cambiarContrasena("clave1234")

        auth.signInResult = AuthResult.failure(AccountError.OFFLINE)
        viewModel.iniciarSesion()
        idle()
        assertEquals(InicioSesionEstado.SIN_CONEXION, viewModel.uiState.value!!.estado)

        auth.signInResult = AuthResult.failure(AccountError.RATE_LIMITED)
        viewModel.iniciarSesion()
        idle()
        assertEquals(InicioSesionMensaje.LIMITE_INTENTOS, viewModel.uiState.value!!.mensaje)
    }

    @Test
    fun continuingWithoutAccountNavigatesHomeWithoutTouchingAuth() {
        val viewModel = InicioSesionViewModel(coordinator)

        viewModel.continuarSinCuenta()
        idle()

        assertEquals(InicioSesionEvento.IR_HOME, viewModel.eventos.value?.contenido)
        assertTrue(auth.calls.isEmpty())
        assertTrue(viewModel.uiState.value!!.puedeContinuarSinCuenta)
    }

    @Test
    fun navigationEventsAreConsumedOnce() {
        val viewModel = InicioSesionViewModel(coordinator)
        viewModel.irRegistro()
        idle()
        val event = viewModel.eventos.value!!
        assertEquals(InicioSesionEvento.IR_REGISTRO, event.contenido)

        viewModel.consumirEvento(event.id)

        assertNull(viewModel.eventos.value)
    }

    @Test
    fun passwordRecoveryShowsTheSameConfirmationRegardlessOfTheAccount() {
        val viewModel = RecuperarContrasenaViewModel(coordinator)

        viewModel.solicitarRecuperacion()
        idle()
        assertEquals(ErrorCampo.VACIO, viewModel.uiState.value!!.errorCorreo)
        assertTrue(auth.calls.isEmpty())

        viewModel.cambiarCorreo("alguien@correo.com")
        viewModel.solicitarRecuperacion()
        idle()
        assertEquals(RecuperarEstado.ENVIADO, viewModel.uiState.value!!.estado)

        auth.resetResult = OperationResult.failure(AccountError.OFFLINE)
        viewModel.cambiarCorreo("alguien@correo.com")
        viewModel.solicitarRecuperacion()
        idle()
        assertEquals(RecuperarEstado.SIN_CONEXION, viewModel.uiState.value!!.estado)
    }

    @Test
    fun accountSectionShowsNameAndUsernameAndCanSignOutKeepingLocalData() {
        coordinator.register(
            com.launcher.antiadiccion.domain.account.RegistrationDraft(
                "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
            ),
            "m@correo.com",
            com.launcher.antiadiccion.domain.account.Secret("clave1234"),
        ).toCompletableFuture().get()
        val viewModel = CuentaViewModel(coordinator)
        idle()

        val data = viewModel.uiState.value as CuentaUiState.ConDatos
        assertEquals("Martina", data.nombre)
        assertEquals("martina.g", data.username)

        viewModel.cerrarSesion()
        idle()

        assertTrue(viewModel.uiState.value is CuentaUiState.SinSesion)
    }

    @Test
    fun deletingAccountRequiresConfirmationAndCancelDoesNotMutate() {
        coordinator.register(
            com.launcher.antiadiccion.domain.account.RegistrationDraft(
                "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
            ),
            "m@correo.com",
            com.launcher.antiadiccion.domain.account.Secret("clave1234"),
        ).toCompletableFuture().get()
        val viewModel = CuentaViewModel(coordinator)
        idle()
        auth.calls.clear()

        viewModel.solicitarEliminarCuenta()
        idle()
        assertTrue(viewModel.uiState.value is CuentaUiState.ConfirmacionEliminar)

        viewModel.cancelarEliminacion()
        idle()
        assertTrue(viewModel.uiState.value is CuentaUiState.ConDatos)
        assertTrue(auth.calls.isEmpty())

        viewModel.solicitarEliminarCuenta()
        viewModel.confirmarEliminacion("clave1234")
        idle()

        assertTrue(viewModel.uiState.value is CuentaUiState.SinSesion)
        assertEquals(listOf("reauth", "deleteIdentity"), auth.calls)
    }

    @Test
    fun wrongPasswordWhenDeletingKeepsTheConfirmationOpen() {
        coordinator.register(
            com.launcher.antiadiccion.domain.account.RegistrationDraft(
                "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
            ),
            "m@correo.com",
            com.launcher.antiadiccion.domain.account.Secret("clave1234"),
        ).toCompletableFuture().get()
        val viewModel = CuentaViewModel(coordinator)
        idle()
        auth.reauthResult = OperationResult.failure(AccountError.INVALID_CREDENTIALS)

        viewModel.solicitarEliminarCuenta()
        viewModel.confirmarEliminacion("equivocada1")
        idle()

        val state = viewModel.uiState.value as CuentaUiState.ConfirmacionEliminar
        assertTrue(state.contrasenaIncorrecta)
        assertTrue(coordinator.currentSesion().isActiva)
    }

    @Test
    fun anonymousLegacyIdentityIsNeverShownAsAnActiveAccount() {
        auth.emit(AuthSession("anon-1", true, false))
        val viewModel = CuentaViewModel(coordinator)
        idle()

        assertTrue(viewModel.uiState.value is CuentaUiState.SinSesion)
    }
}
