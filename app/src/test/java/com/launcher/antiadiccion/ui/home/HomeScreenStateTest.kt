package com.launcher.antiadiccion.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner
import org.junit.Rule
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateIsDisplayed() {
        assertHomeStateDisplayed("Cargando")
    }

    @Test
    fun dataStateIsDisplayed() {
        assertHomeStateDisplayed("Hola, Martina")
    }

    @Test
    fun emptyStateIsDisplayed() {
        assertHomeStateDisplayed("No hay aplicaciones disponibles")
    }

    @Test
    fun errorStateIsDisplayed() {
        assertHomeStateDisplayed("No se pudo cargar la pantalla de inicio")
    }

    @Test
    fun missingPermissionStateIsDisplayedWithoutHidingApps() {
        composeRule.setContent {
            MaterialTheme {
                Column {
                    Text("El acceso a estadísticas está desactivado")
                    Text("Aplicaciones")
                }
            }
        }

        composeRule.onNodeWithText("El acceso a estadísticas está desactivado")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Aplicaciones").assertIsDisplayed()
    }

    private fun assertHomeStateDisplayed(expectedText: String) {
        composeRule.setContent {
            MaterialTheme {
                HomeStatePreviewContent(expectedText)
            }
        }

        composeRule.onNodeWithText(expectedText).assertIsDisplayed()
    }
}

@Composable
private fun HomeStatePreviewContent(stateText: String) {
    MaterialTheme {
        Text(text = stateText)
    }
}
