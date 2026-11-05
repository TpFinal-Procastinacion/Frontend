package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.AuthResult
import com.launcher.antiadiccion.domain.account.AuthSession
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.OperationResult
import com.launcher.antiadiccion.domain.account.ProgresoOperacion
import com.launcher.antiadiccion.domain.account.RegistrationDraft
import com.launcher.antiadiccion.domain.account.Secret
import com.launcher.antiadiccion.domain.account.Sesion
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultAccountCoordinatorTest {
    private lateinit var auth: FakeAuthRepository
    private lateinit var perfiles: FakePerfilRepository
    private lateinit var cleanup: FakeRankingAccountCleanup
    private lateinit var store: InMemoryProgressStore
    private lateinit var coordinator: DefaultAccountCoordinator

    private val draft = RegistrationDraft(
        "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
    )

    @Before
    fun setUp() {
        auth = FakeAuthRepository()
        perfiles = FakePerfilRepository()
        cleanup = FakeRankingAccountCleanup()
        store = InMemoryProgressStore()
        coordinator = DefaultAccountCoordinator(auth, perfiles, cleanup, store)
    }

    @Test
    fun registrationCreatesIdentityProfileAndActiveSession() {
        val password = Secret("clave1234")

        val result = coordinator.register(draft, "m@correo.com", password).toCompletableFuture().get()

        assertTrue(result.isSuccess)
        assertEquals(listOf("create"), auth.calls)
        val session = coordinator.currentSesion()
        assertEquals(Sesion.Estado.ACTIVA, session.estado())
        assertEquals("Martina", session.nombre())
        assertEquals("martina.g", session.username())
        assertEquals(0, password.length())
    }

    @Test
    fun takenUsernameCompensatesTheNewIdentityAndLeavesNoSession() {
        perfiles.takenUsernames += "martina.g"

        val result = coordinator.register(draft, "m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertEquals(AccountError.USERNAME_UNAVAILABLE, result.error())
        assertEquals(listOf("create", "deleteIdentity"), auth.calls)
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
    }

    @Test
    fun linkingALegacyIdentityBecomesActiveEvenWithoutAnAuthStateNotification() {
        auth.session = AuthSession("anon-1", true, false)
        auth.linkResult = AuthResult.success("anon-1")
        auth.emitOnLink = false

        val result = coordinator.register(draft, "m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertTrue(result.isSuccess)
        assertEquals(Sesion.Estado.ACTIVA, coordinator.currentSesion().estado())
        assertEquals("anon-1", coordinator.currentSesion().uid())
    }

    @Test
    fun registrationWithLegacyIdentityLinksAndKeepsItWhenProfileFails() {
        auth.session = AuthSession("anon-1", true, false)
        auth.linkResult = AuthResult.success("anon-1")
        perfiles.createResult = OperationResult.failure(AccountError.OFFLINE)

        val result = coordinator.register(draft, "m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertEquals(AccountError.OFFLINE, result.error())
        assertEquals(listOf("link"), auth.calls)
    }

    @Test
    fun authFailureNeverCreatesAProfile() {
        auth.createResult = AuthResult.failure(AccountError.OFFLINE)

        val result = coordinator.register(draft, "m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertEquals(AccountError.OFFLINE, result.error())
        assertTrue(perfiles.calls.isEmpty())
    }

    @Test
    fun signInWithoutProfileSignsOutAndReportsIncompleteAccount() {
        auth.signInResult = AuthResult.success("uid-9")

        val result = coordinator.signIn("m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertEquals(AccountError.PROFILE_INCOMPLETE, result.error())
        assertEquals(listOf("signIn", "signOut"), auth.calls)
    }

    @Test
    fun signInWithActiveProfileProducesActiveSession() {
        perfiles.profiles["uid-1"] = com.launcher.antiadiccion.domain.account.Perfil(
            "uid-1", "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR",
            LocalDate.of(2010, 5, 20), com.launcher.antiadiccion.domain.account.Perfil.Estado.ACTIVO,
        )

        val result = coordinator.signIn("m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertTrue(result.isSuccess)
        assertTrue(coordinator.currentSesion().isActiva)
    }

    @Test
    fun legacyAnonymousIdentityIsCleanedBeforeSigningInAndBlocksOnFailure() {
        auth.session = AuthSession("anon-1", true, false)
        cleanup.result = OperationResult.failure(AccountError.OFFLINE)

        val result = coordinator.signIn("m@correo.com", Secret("clave1234")).toCompletableFuture().get()

        assertEquals(AccountError.OFFLINE, result.error())
        assertEquals(listOf("anon-1"), cleanup.calls)
        assertFalse(auth.calls.contains("signIn"))
    }

    @Test
    fun deletionRunsEveryStageInOrderAndClearsProgress() {
        registerActiveAccount()

        val result = coordinator.deleteAccount(Secret("clave1234")).toCompletableFuture().get()

        assertTrue(result.isSuccess)
        assertEquals(listOf("reauth", "deleteIdentity"), auth.calls)
        assertEquals(listOf("markDeleting", "deleteProfile"), perfiles.calls)
        assertEquals(listOf("uid-1"), cleanup.calls)
        assertEquals(
            listOf(
                ProgresoOperacion.Etapa.PERFIL_MARCADO,
                ProgresoOperacion.Etapa.MEMBRESIAS_ELIMINADAS,
                ProgresoOperacion.Etapa.PERFIL_ELIMINADO,
            ),
            store.history,
        )
        assertNull(store.stored)
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
    }

    @Test
    fun deletionOfflineBeforeAnyMutationLeavesAccountAndNoProgress() {
        registerActiveAccount()
        perfiles.markResult = OperationResult.failure(AccountError.OFFLINE)

        val result = coordinator.deleteAccount(null).toCompletableFuture().get()

        assertEquals(AccountError.OFFLINE, result.error())
        assertNull(store.stored)
        assertTrue(coordinator.currentSesion().isActiva)
    }

    @Test
    fun interruptedDeletionKeepsProgressBlocksOnlineAndResumesWithoutRepeatingStages() {
        registerActiveAccount()
        cleanup.result = OperationResult.failure(AccountError.OFFLINE)

        val first = coordinator.deleteAccount(null).toCompletableFuture().get()

        assertEquals(AccountError.OFFLINE, first.error())
        assertEquals(ProgresoOperacion.Etapa.PERFIL_MARCADO, store.stored?.etapa())
        assertEquals(Sesion.Estado.ELIMINANDO, coordinator.currentSesion().estado())

        cleanup.result = OperationResult.SUCCESS
        val resumed = coordinator.resumeOperation().toCompletableFuture().get()

        assertTrue(resumed.isSuccess)
        assertEquals(1, perfiles.calls.count { it == "markDeleting" })
        assertNull(store.stored)
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
    }

    @Test
    fun recentLoginRequirementAsksForReauthenticationAndThenCompletes() {
        registerActiveAccount()
        auth.deleteResult = OperationResult.failure(AccountError.REQUIRES_RECENT_LOGIN)

        val first = coordinator.deleteAccount(null).toCompletableFuture().get()

        assertEquals(AccountError.REQUIRES_RECENT_LOGIN, first.error())
        assertEquals(Sesion.Estado.REQUIERE_REAUTENTICACION, coordinator.currentSesion().estado())

        auth.deleteResult = OperationResult.SUCCESS
        val second = coordinator.deleteAccount(Secret("clave1234")).toCompletableFuture().get()

        assertTrue(second.isSuccess)
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
    }

    @Test
    fun unexpectedSignOutOfARegisteredUserRaisesAFriendlyRevocationNotice() {
        registerActiveAccount()
        val notices = mutableListOf<Boolean>()
        coordinator.observeAccount { notices += it.avisoRevocada() }

        auth.emit(AuthSession.NONE)

        assertTrue(notices.contains(true))
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
    }

    @Test
    fun intentionalSignOutDoesNotRaiseARevocationNotice() {
        registerActiveAccount()
        val notices = mutableListOf<Boolean>()
        coordinator.observeAccount { notices += it.avisoRevocada() }

        coordinator.signOut().toCompletableFuture().get()

        assertFalse(notices.contains(true))
    }

    private fun registerActiveAccount() {
        coordinator.register(draft, "m@correo.com", Secret("clave1234")).toCompletableFuture().get()
        auth.calls.clear()
        perfiles.calls.clear()
    }
}
