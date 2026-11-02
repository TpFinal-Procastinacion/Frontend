package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.domain.account.Secret
import com.launcher.antiadiccion.ui.navigation.AppDestination
import org.junit.Rule
import org.junit.Test

class HomeAccountContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun signIn(app: AccountAppHarness, uid: String) {
        app.auth.signInResult = com.launcher.antiadiccion.domain.account.AuthResult.success(uid)
        app.coordinator.signIn("$uid@correo.com", Secret("clave1234")).toCompletableFuture().get()
    }

    @Test
    fun greetingIsNeutralWithoutAccountAndPersonalWithOne() {
        val app = AccountAppHarness(composeRule)
        app.seedAccount("uid-1", "Martina", "martina.g")
        app.show()

        composeRule.onNodeWithText("No hay aplicaciones disponibles").assertIsDisplayed()
        composeRule.onNodeWithText("¡Hola!").assertIsDisplayed()

        signIn(app, "uid-1")
        waitForText("Hola, Martina")
    }

    @Test
    fun signingOutReturnsToTheNeutralGreetingWithoutBlockingHome() {
        val app = AccountAppHarness(composeRule)
        app.seedAccount("uid-1", "Martina", "martina.g")
        signIn(app, "uid-1")
        app.show()
        waitForText("Hola, Martina")

        app.coordinator.signOut().toCompletableFuture().get()

        waitForText("¡Hola!")
        composeRule.onNodeWithText("No hay aplicaciones disponibles").assertIsDisplayed()
    }

    @Test
    fun switchingAccountsNeverShowsTheOldNameForTheNewAccount() {
        val app = AccountAppHarness(composeRule)
        app.seedAccount("uid-1", "Martina", "martina.g")
        app.seedAccount("uid-2", "Bruno", "bruno.m")
        signIn(app, "uid-1")
        app.show()
        waitForText("Hola, Martina")

        app.coordinator.signOut().toCompletableFuture().get()
        signIn(app, "uid-2")

        waitForText("Hola, Bruno")
        check(composeRule.onAllNodesWithText("Hola, Martina").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun homeStaysUsableWhenNavigatingToAccountScreensAndBack() {
        val app = AccountAppHarness(composeRule)
        app.show()

        app.navigate(AppDestination.InicioSesion)
        composeRule.onNodeWithText("Continuar sin cuenta").performClick()

        composeRule.onNodeWithText("No hay aplicaciones disponibles").assertIsDisplayed()
    }
}
