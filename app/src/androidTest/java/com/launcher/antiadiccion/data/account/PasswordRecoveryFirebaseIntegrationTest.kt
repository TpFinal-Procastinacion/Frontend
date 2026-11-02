package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.account.FirebaseEmulatorSupport
import com.launcher.antiadiccion.account.FirebaseEmulatorSupport.Companion.await
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordRecoveryFirebaseIntegrationTest {
    @Test
    fun existingAndUnknownEmailsGetTheSameSuccessfulResult() {
        val emulator = FirebaseEmulatorSupport()
        val coordinator = emulator.newCoordinator()
        await(coordinator.register(emulator.draft("recupera"), "recupera@correo.com", emulator.password()))
        await(coordinator.signOut())

        val existing = await(coordinator.requestPasswordReset("recupera@correo.com"))
        val unknown = await(coordinator.requestPasswordReset("inexistente@correo.com"))

        assertTrue(existing.isSuccess)
        assertTrue(unknown.isSuccess)
    }
}
