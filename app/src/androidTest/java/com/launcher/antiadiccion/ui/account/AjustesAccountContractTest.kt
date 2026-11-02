package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.ui.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AjustesAccountContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun signedInApp(): AccountAppHarness {
        val app = AccountAppHarness(composeRule)
        app.seedAccount("uid-1", "Martina", "martina.g")
        app.auth.signInResult = com.launcher.antiadiccion.domain.account.AuthResult.success("uid-1")
        app.coordinator.signIn("martina@correo.com", com.launcher.antiadiccion.domain.account.Secret("clave1234"))
            .toCompletableFuture().get()
        app.show()
        app.navigate(AppDestination.Ajustes)
        return app
    }

    @Test
    fun accountSectionShowsNameAndUsername() {
        signedInApp()

        composeRule.onNodeWithText("Cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("Martina").assertIsDisplayed()
        composeRule.onNodeWithText("martina.g").assertIsDisplayed()
    }

    @Test
    fun signingOutKeepsLocalPreferences() {
        val app = signedInApp()
        val before = app.preferences.value

        composeRule.onNodeWithText("Cerrar sesión").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(before, app.preferences.value)
        assertTrue(app.perfiles.profiles.containsKey("uid-1"))
    }

    @Test
    fun cancellingTheDeletionDialogChangesNothing() {
        val app = signedInApp()
        app.auth.calls.clear()

        composeRule.onNodeWithText("Eliminar cuenta").performClick()
        composeRule.onNodeWithText("¿Eliminar tu cuenta?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.onNodeWithText("martina.g").assertIsDisplayed()
        assertTrue(app.auth.calls.isEmpty())
    }

    @Test
    fun confirmingTheDeletionRemovesTheAccountButNotLocalData() {
        val app = signedInApp()
        app.auth.calls.clear()
        val before: PreferenciasUsuario = app.preferences.value

        composeRule.onNodeWithText("Eliminar cuenta").performClick()
        composeRule.onNodeWithText("Escribe tu contraseña para confirmar").performTextInput("clave1234")
        composeRule.onNodeWithText("Eliminar cuenta").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("reauth", "deleteIdentity"), app.auth.calls)
        assertTrue(app.perfiles.profiles.isEmpty())
        assertEquals(before, app.preferences.value)
    }
}
