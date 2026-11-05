package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.launcher.antiadiccion.ui.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroScreenIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun invalidFormShowsErrorsNextToFieldsWithoutCallingTheNetwork() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.Registro)

        composeRule.onNodeWithText("Crear cuenta").performScrollTo().performClick()

        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Completa este campo.").fetchSemanticsNodes().isNotEmpty())
        assertTrue(app.auth.calls.isEmpty())
    }

    @Test
    fun mismatchedConfirmationNeverReachesAuth() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.Registro)
        app.fillValidRegistration()
        composeRule.runOnUiThread {
            app.registro.editarCampo(com.launcher.antiadiccion.domain.account.CampoRegistro.CONFIRMACION, "otra1234")
        }

        composeRule.onNodeWithText("Crear cuenta").performScrollTo().performClick()

        composeRule.onNodeWithText("Las contraseñas no coinciden.").performScrollTo().assertIsDisplayed()
        assertTrue(app.auth.calls.isEmpty())
    }

    @Test
    fun validRegistrationCreatesTheAccountAndGreetsByName() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.Registro)
        app.fillValidRegistration()

        composeRule.onNodeWithText("Crear cuenta").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Hola, Martina").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("create"), app.auth.calls)
        assertEquals("martina.g", app.perfiles.profiles.values.single().username())
    }

    @Test
    fun takenUsernameKeepsTheFormAndExplainsTheProblemOnTheUsernameField() {
        val app = AccountAppHarness(composeRule)
        app.perfiles.takenUsernames += "martina.g"
        app.show()
        app.navigate(AppDestination.Registro)
        app.fillValidRegistration()

        composeRule.onNodeWithText("Crear cuenta").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Ese nombre de usuario ya está en uso. Prueba con otro.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ese nombre de usuario ya está en uso. Prueba con otro.")
            .performScrollTo().assertIsDisplayed()
        assertTrue(app.perfiles.profiles.isEmpty())
    }
}
