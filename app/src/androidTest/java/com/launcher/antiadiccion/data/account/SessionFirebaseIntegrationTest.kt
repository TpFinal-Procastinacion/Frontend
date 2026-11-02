package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.Sesion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SessionFirebaseIntegrationTest {
    private fun waitFor(
        coordinator: com.launcher.antiadiccion.domain.account.AccountCoordinator,
        expected: Sesion.Estado,
    ): Sesion {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            if (coordinator.currentSesion().estado() == expected) break
            Thread.sleep(100)
        }
        return coordinator.currentSesion()
    }

    @Test
    fun theSessionSurvivesARestartOfTheCoordinatorUntilTheUserSignsOut() {
        val emulator = FirebaseEmulatorSupport()
        await(emulator.newCoordinator().register(emulator.draft("persistente"), "p@correo.com", emulator.password()))

        val restarted = emulator.newCoordinator()

        assertEquals(Sesion.Estado.ACTIVA, waitFor(restarted, Sesion.Estado.ACTIVA).estado())
        await(restarted.signOut())
        assertEquals(Sesion.Estado.SIN_SESION, waitFor(restarted, Sesion.Estado.SIN_SESION).estado())
    }

    @Test
    fun wrongPasswordAndUnknownAccountFailWithTheSameError() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()
        await(coordinator.register(emulator.draft("conocida"), "c@correo.com", emulator.password()))
        await(coordinator.signOut())

        val wrong = await(coordinator.signIn("c@correo.com", emulator.password("incorrecta1")))
        val unknown = await(coordinator.signIn("nadie@correo.com", emulator.password()))

        assertEquals(AccountError.INVALID_CREDENTIALS, wrong.error())
        assertEquals(wrong.error(), unknown.error())
    }

    @Test
    fun switchingFromAccountAToAccountBNeverExposesTheFirstNameToTheSecond() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()
        await(coordinator.register(emulator.draft("cuenta.a"), "a@correo.com", emulator.password()))
        await(coordinator.signOut())
        await(coordinator.register(emulator.draft("cuenta.b").let {
            com.launcher.antiadiccion.domain.account.RegistrationDraft(
                "Bruno", it.apellido(), it.username(), it.genero(), it.pais(), it.fechaNacimiento(),
            )
        }, "b@correo.com", emulator.password()))

        val current = waitFor(coordinator, Sesion.Estado.ACTIVA)

        assertEquals("cuenta.b", current.username())
        assertNotEquals("Martina", current.nombre())
    }
}
