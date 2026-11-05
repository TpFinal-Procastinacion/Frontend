package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import com.launcher.antiadiccion.domain.account.Sesion
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T039: persistencia tras reinicio REAL del dispositivo. Se ejecuta en dos fases con `adb reboot`
 * entre ambas (ver quickstart): la fase 1 registra, la fase 2 comprueba la sesión sin volver a iniciarla.
 */
class SessionRebootPersistenceTest {
    /** Solo corre cuando se pasa `-e rebootPhase 1|2` (ver quickstart); en una ejecución normal se omite. */
    private fun requirePhase(expected: String) = org.junit.Assume.assumeTrue(
        "Prueba en dos fases con adb reboot: pasar -e rebootPhase $expected",
        androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("rebootPhase") == expected,
    )

    @Test
    fun phase1_registerAndStayWithSessionOpen() {
        requirePhase("1")
        val emulator = FirebaseEmulatorSupport(clear = true)
        val coordinator = emulator.newCoordinator()
        assertEquals(true, await(coordinator.register(emulator.draft("sobrevive"), "sobrevive@correo.com", emulator.password())).isSuccess)
        waitFor(coordinator, Sesion.Estado.ACTIVA)
        assertEquals("sobrevive", coordinator.currentSesion().username())
    }

    @Test
    fun phase2_sessionIsStillOpenAfterTheDeviceRestarted() {
        requirePhase("2")
        val emulator = FirebaseEmulatorSupport(clear = false)
        val coordinator = emulator.newCoordinator()

        waitFor(coordinator, Sesion.Estado.ACTIVA)

        assertEquals(Sesion.Estado.ACTIVA, coordinator.currentSesion().estado())
        assertEquals("sobrevive", coordinator.currentSesion().username())
    }

    private fun waitFor(
        coordinator: com.launcher.antiadiccion.domain.account.AccountCoordinator,
        expected: Sesion.Estado,
    ) {
        val deadline = System.currentTimeMillis() + 20_000
        while (coordinator.currentSesion().estado() != expected && System.currentTimeMillis() < deadline) {
            Thread.sleep(100)
        }
    }
}
