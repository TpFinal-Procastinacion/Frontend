package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import com.launcher.antiadiccion.domain.account.Secret
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T004: la ruta de migración de la identidad anónima de 005, con el código real de la app. */
class LegacyIdentityLinkFirebaseIntegrationTest {
    @Test
    fun linkingTheLegacyAnonymousIdentityKeepsItsUidAndMakesItARegisteredAccount() {
        val emulator = FirebaseEmulatorSupport()
        val auth = emulator.authRepository()
        val legacyUid = emulator.signInLegacyAnonymously()
        assertTrue(auth.currentSession().legacyAnonymous())
        assertFalse(auth.currentSession().hasRegisteredIdentity())

        val linked = await(auth.linkLegacyIdentity("migrada@escuela.edu.ar", Secret("clave1234")))

        assertTrue(linked.isSuccess)
        assertEquals(legacyUid, linked.uid())
        assertFalse(auth.currentSession().legacyAnonymous())
        assertTrue(auth.currentSession().hasRegisteredIdentity())
    }

    @Test
    fun registeringFromALegacyIdentityKeepsTheUidAndCreatesTheProfile() {
        val emulator = FirebaseEmulatorSupport()
        val legacyUid = emulator.signInLegacyAnonymously()
        val coordinator = emulator.newCoordinator()

        val result = await(coordinator.register(emulator.draft("migrada.2"), "migrada2@escuela.edu.ar", emulator.password()))

        assertTrue(result.isSuccess)
        val deadline = System.currentTimeMillis() + 15_000
        while (!coordinator.currentSesion().isActiva && System.currentTimeMillis() < deadline) Thread.sleep(100)
        assertEquals(legacyUid, coordinator.currentSesion().uid())
    }
}
