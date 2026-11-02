package com.launcher.antiadiccion

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.launcher.antiadiccion.data.account.AccountOfferStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** FR-015/FR-019: el launcher funciona sin cuenta, sin Firebase configurado y la oferta aparece una vez. */
class GuestLauncherAcceptanceTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun simulateFirstLaunch() = runBlocking {
        AccountOfferStore(context).reiniciarParaPruebas()
    }

    @Test
    fun firstLaunchOffersAccountAndContinuingWithoutOneLeavesAFullyUsableHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Entra a tu cuenta").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Continuar sin cuenta").performScrollTo().performClick()

            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("¡Hola!").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Uso").assertIsDisplayed()
            composeRule.onNodeWithText("Amigos").performClick()
            composeRule.onNodeWithText("Inicia sesión para ver a tus amigos").assertIsDisplayed()
            composeRule.onNodeWithText("Ajustes").performClick()
            composeRule.onNodeWithText("Cuenta").assertIsDisplayed()
        }
    }

    @Test
    fun theOfferIsNotRepeatedOnTheNextLaunch() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("Entra a tu cuenta").fetchSemanticsNodes().isNotEmpty()
            }
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithText("¡Hola!").fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(composeRule.onAllNodesWithText("Entra a tu cuenta").fetchSemanticsNodes().isEmpty())
        }
    }
}
