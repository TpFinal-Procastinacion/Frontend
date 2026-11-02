package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.Sesion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDeletionFirebaseIntegrationTest {
    @Test
    fun deletedAccountCannotSignInAndItsUsernameAndEmailAreFreeAgain() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()
        await(coordinator.register(emulator.draft("borrable"), "borrar@correo.com", emulator.password()))

        val deleted = await(coordinator.deleteAccount(emulator.password()))

        assertTrue(deleted.isSuccess)
        assertEquals(Sesion.Estado.SIN_SESION, coordinator.currentSesion().estado())
        val signIn = await(coordinator.signIn("borrar@correo.com", emulator.password()))
        assertEquals(AccountError.INVALID_CREDENTIALS, signIn.error())
        // Si el perfil o la reserva hubieran quedado, volver a registrarse fallaría.
        val again = await(coordinator.register(emulator.draft("borrable"), "borrar@correo.com", emulator.password()))
        assertTrue(again.isSuccess)
    }

    @Test
    fun wrongPasswordDoesNotMutateAnything() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()
        await(coordinator.register(emulator.draft("intacta"), "intacta@correo.com", emulator.password()))

        val denied = await(coordinator.deleteAccount(emulator.password("equivocada1")))

        assertEquals(AccountError.INVALID_CREDENTIALS, denied.error())
        assertEquals(Sesion.Estado.ACTIVA, coordinator.currentSesion().estado())
    }
}
