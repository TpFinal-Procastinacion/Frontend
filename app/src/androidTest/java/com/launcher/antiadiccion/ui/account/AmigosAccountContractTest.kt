package com.launcher.antiadiccion.ui.account

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.domain.ranking.ResultadoRanking
import com.launcher.antiadiccion.ui.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AmigosAccountContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun withoutSessionFriendsOnlyInvitesToSignInAndNeverBreaks() {
        val app = AccountAppHarness(composeRule)
        app.ranking.ranking.value = ResultadoRanking.SinSesion
        app.show()

        app.navigate(AppDestination.Amigos)

        composeRule.onNodeWithText("Inicia sesión para ver a tus amigos").assertIsDisplayed()
        assertEquals(ResultadoRanking.SinSesion, app.ranking.ranking.value)
    }

    @Test
    fun theSignInActionOpensTheSignInScreen() {
        val app = AccountAppHarness(composeRule)
        app.ranking.ranking.value = ResultadoRanking.SinSesion
        app.show()
        app.navigate(AppDestination.Amigos)

        composeRule.onNodeWithText("Iniciar sesión").performClick()

        composeRule.onNodeWithText("Entra a tu cuenta").assertIsDisplayed()
    }

    @Test
    fun withAnActiveAccountTheRankingFlowIsAvailableAgain() {
        val app = AccountAppHarness(composeRule)
        app.ranking.ranking.value = ResultadoRanking.Vacio
        app.show()

        app.navigate(AppDestination.Amigos)

        composeRule.onNodeWithText(
            "Aún no tienes amigos en el ranking. Puedes crear una invitación o unirte con un código.",
        ).assertIsDisplayed()
    }
}
