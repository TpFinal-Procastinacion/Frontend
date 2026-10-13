package com.launcher.antiadiccion.ui.navigation

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.MainActivity
import org.junit.Rule
import org.junit.Test

class MainActivityLimitIntentTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun explicitBackendLimitIntentOpensTheNormalLimitScreen() {
        val backendIntent = Intent()
            .setAction(MainActivity.ACTION_LIMIT_REACHED)
            .putExtra(MainActivity.EXTRA_LIMIT_PACKAGE_NAME, "com.example.video")
        composeRule.activity.runOnUiThread {
            composeRule.activity.abrirPantallaDeLimite(backendIntent)
        }

        composeRule.onNodeWithText("No se pudo cargar la información del límite")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Cerrar").performClick()
        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
    }
}
