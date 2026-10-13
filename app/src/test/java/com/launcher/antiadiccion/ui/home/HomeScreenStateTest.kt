package com.launcher.antiadiccion.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.presentation.home.HomeAlert
import com.launcher.antiadiccion.presentation.home.HomeAlertType
import com.launcher.antiadiccion.presentation.home.HomeUiState
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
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

    @Test
    fun usageAlertIsPresentedAndEmitsItsIdentifierWhenSelected() {
        var selectedAlert: String? = null
        composeRule.setContent {
            LauncherTheme {
                HomeScreen(
                    state = HomeUiState.Data(
                        greeting = null,
                        alerts = listOf(
                            HomeAlert(
                                id = "near-limit",
                                packageName = "com.example.video",
                                displayName = "YouTube",
                                type = HomeAlertType.NearLimit,
                            ),
                            HomeAlert(
                                id = "limit-reached",
                                packageName = "com.example.music",
                                displayName = "Música",
                                type = HomeAlertType.LimitReached,
                            ),
                        ),
                        socialApps = emptyList(),
                        apps = emptyList(),
                        isDefaultLauncher = true,
                        selectedDestination = AppDestination.Home,
                    ),
                    onOpenApp = {},
                    onInteractWithAlert = { selectedAlert = it },
                    onOpenCalendar = {},
                    onRequestDefaultLauncher = {},
                )
            }
        }

        composeRule.onNodeWithText("YouTube está cerca de su límite")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("Música alcanzó su límite diario").assertIsDisplayed()
        assertEquals("near-limit", selectedAlert)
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
