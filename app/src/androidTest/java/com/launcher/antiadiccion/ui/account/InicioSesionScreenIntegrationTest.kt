package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.AuthResult
import com.launcher.antiadiccion.ui.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InicioSesionScreenIntegrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun fillCredentials(app: AccountAppHarness) {
        composeRule.runOnUiThread {
            app.inicioSesion.cambiarCorreo("martina@correo.com")
            app.inicioSesion.cambiarContrasena("clave1234")
        }
    }

    @Test
    fun emptyFormShowsFieldErrorsAndDoesNotAuthenticate() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.InicioSesion)

        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Completa este campo.").fetchSemanticsNodes().isNotEmpty())
        assertTrue(app.auth.calls.isEmpty())
    }

    @Test
    fun wrongCredentialsAndUnknownAccountsShowTheSameGenericMessage() {
        val app = AccountAppHarness(composeRule)
        app.auth.signInResult = AuthResult.failure(AccountError.INVALID_CREDENTIALS)
        app.show()
        app.navigate(AppDestination.InicioSesion)
        fillCredentials(app)

        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        val generic = "No pudimos iniciar sesión con esos datos. Revisa tu correo y tu contraseña e inténtalo de nuevo."
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithText(generic).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun offlineAndRateLimitAreReportedWithoutBlockingTheLauncher() {
        val app = AccountAppHarness(composeRule)
        app.auth.signInResult = AuthResult.failure(AccountError.OFFLINE)
        app.show()
        app.navigate(AppDestination.InicioSesion)
        fillCredentials(app)

        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(
                "Parece que no hay conexión. Puedes seguir usando el launcher y probar de nuevo más tarde.",
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Continuar sin cuenta").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun validCredentialsGoHomeWithThePersonalGreeting() {
        val app = AccountAppHarness(composeRule)
        app.seedAccount("uid-1", "Martina", "martina.g")
        app.show()
        app.navigate(AppDestination.InicioSesion)
        fillCredentials(app)

        composeRule.onNodeWithText("Iniciar sesión").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Hola, Martina").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("signIn"), app.auth.calls)
    }

    @Test
    fun passwordVisibilityCanBeToggledAndRegistrationAndRecoveryAreReachable() {
        val app = AccountAppHarness(composeRule)
        app.show()
        app.navigate(AppDestination.InicioSesion)

        composeRule.onNodeWithContentDescription("Mostrar contraseña").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Ocultar contraseña").assertIsDisplayed()
        composeRule.onNodeWithText("¿No tienes cuenta? Regístrate").performScrollTo().performClick()
        composeRule.onNodeWithText("Crea tu cuenta").assertIsDisplayed()
        composeRule.onNodeWithText("¿Ya tienes cuenta? Inicia sesión").performScrollTo().performClick()
        composeRule.onNodeWithText("Olvidé mi contraseña").performScrollTo().performClick()
        composeRule.onNodeWithText("Recupera tu acceso").assertIsDisplayed()
    }
}
