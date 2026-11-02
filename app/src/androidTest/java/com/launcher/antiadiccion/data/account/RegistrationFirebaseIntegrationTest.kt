package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.Sesion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationFirebaseIntegrationTest {
    @Test
    fun registrationCreatesAuthProfileAndReservationAndStartsTheSession() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()

        val result = await(coordinator.register(emulator.draft("martina.g"), "martina@escuela.edu.ar", emulator.password()))

        assertTrue(result.isSuccess)
        assertEquals(Sesion.Estado.ACTIVA, awaitSession(coordinator, Sesion.Estado.ACTIVA).estado())
        assertEquals("martina.g", coordinator.currentSesion().username())
    }

    @Test
    fun twoClientsWithTheSameUsernameLeaveExactlyOneReservationAndNoOrphanIdentity() {
        val emulator = FirebaseEmulatorSupport()
        val first = emulator.newCoordinator()
        assertTrue(await(first.register(emulator.draft("repetido"), "uno@correo.com", emulator.password())).isSuccess)
        await(first.signOut())

        val second = emulator.newCoordinator()
        val result = await(second.register(emulator.draft("repetido"), "dos@correo.com", emulator.password()))

        assertEquals(AccountError.USERNAME_UNAVAILABLE, result.error())
        assertEquals(Sesion.Estado.SIN_SESION, second.currentSesion().estado())
        // La identidad de «dos» fue compensada: no puede iniciar sesión.
        val signIn = await(second.signIn("dos@correo.com", emulator.password()))
        assertEquals(AccountError.INVALID_CREDENTIALS, signIn.error())
    }

    private fun awaitSession(
        coordinator: com.launcher.antiadiccion.domain.account.AccountCoordinator,
        expected: Sesion.Estado,
    ): Sesion {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            val current = coordinator.currentSesion()
            if (current.estado() == expected) return current
            Thread.sleep(100)
        }
        return coordinator.currentSesion()
    }
}
