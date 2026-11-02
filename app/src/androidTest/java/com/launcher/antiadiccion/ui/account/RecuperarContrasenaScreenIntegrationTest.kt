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

class RecuperarContrasenaScreenIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val sentMessage =
        "Si el correo está registrado, recibirás un enlace en unos minutos. Revisa también la carpeta de spam."

    @Test
    fun isReachableOnlyFromSignInAndGoesBack() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.InicioSesion)

        composeRule.onNodeWithText("Olvidé mi contraseña").performScrollTo().performClick()
        composeRule.onNodeWithText("Recupera tu acceso").assertIsDisplayed()
        composeRule.onNodeWithText("Volver a iniciar sesión").performScrollTo().performClick()
        composeRule.onNodeWithText("Entra a tu cuenta").assertIsDisplayed()
    }

    @Test
    fun invalidEmailShowsAFieldErrorWithoutUsingTheNetwork() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.RecuperarContrasena)

        composeRule.runOnUiThread { app.recuperar.cambiarCorreo("sin-arroba") }
        composeRule.onNodeWithText("Enviar enlace").performScrollTo().performClick()

        composeRule.onNodeWithText("Escribe un correo válido, por ejemplo nombre@correo.com.").assertIsDisplayed()
        assertTrue(app.auth.calls.isEmpty())
    }

    @Test
    fun existingAndUnknownEmailsShowTheSameConfirmation() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.RecuperarContrasena)

        for (email in listOf("existente@correo.com", "inexistente@correo.com")) {
            composeRule.runOnUiThread { app.recuperar.cambiarCorreo(email) }
            composeRule.onNodeWithText("Enviar enlace").performScrollTo().performClick()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText(sentMessage).fetchSemanticsNodes().isNotEmpty()
            }
        }
        assertEquals(listOf("reset", "reset"), app.auth.calls)
    }
}
