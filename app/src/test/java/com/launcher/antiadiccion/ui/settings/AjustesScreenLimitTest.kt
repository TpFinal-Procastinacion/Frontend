package com.launcher.antiadiccion.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AjustesScreenLimitTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun limitSliderEmitsNormalizedPositionsOnRelease() {
        val positions = mutableListOf<Float>()
        setSettingsContent(
            initialApps = listOf(
                app(
                    packageName = "com.example.video",
                    name = "YouTube",
                    limit = LimiteDiario.Limitada(45),
                    position = 0.45f,
                    label = "45 min/día",
                ),
            ),
            onMoveLimit = { packageName, position ->
                assertEquals("com.example.video", packageName)
                positions += position
            },
        )

        val slider = composeRule.onNodeWithTag("app-limit-slider-com.example.video")
        for (position in listOf(0f, 0.5f, 1f)) {
            slider.performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
                assertTrue(setProgress(position))
            }
        }

        assertEquals(3, positions.size)
        assertEquals(0f, positions.first(), 0.08f)
        assertEquals(0.5f, positions[1], 0.08f)
        assertEquals(1f, positions.last(), 0.08f)
    }

    @Test
    fun showMoreAppsExpandsTheRemainingAppList() {
        val initialApp = app(
            packageName = "com.example.photo",
            name = "Instagram",
            limit = LimiteDiario.Limitada(60),
            position = 0.6f,
            label = "60 min/día",
        )
        val remainingApp = app(
            packageName = "com.example.video",
            name = "YouTube",
            limit = LimiteDiario.SinLimite,
            position = 1f,
            label = "Sin límite",
        )
        val expansionCallbackCount = AtomicInteger()
        setSettingsContent(
            initialApps = listOf(initialApp),
            remainingApps = listOf(remainingApp),
            onExpandMoreApps = { expansionCallbackCount.incrementAndGet() },
        )

        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeRule.onAllNodesWithText("YouTube").assertCountEquals(0)
        composeRule.onNodeWithTag("show-more-apps")
            .performSemanticsAction(SemanticsActions.OnClick) { onClick ->
                assertTrue(onClick())
            }
        assertEquals(1, expansionCallbackCount.get())
        composeRule.onAllNodesWithText("Ver más apps").assertCountEquals(0)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("YouTube").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("YouTube").performScrollTo().assertIsDisplayed()
    }

    private fun setSettingsContent(
        initialApps: List<AppConLimite>,
        remainingApps: List<AppConLimite> = emptyList(),
        onMoveLimit: (String, Float) -> Unit = { _, _ -> },
        onExpandMoreApps: () -> Unit = {},
    ) {
        composeRule.setContent {
            LauncherTheme {
                var state by remember {
                    mutableStateOf(
                        AjustesUiState.Data(
                            preferences = PreferenciasUsuario(),
                            appsEjemplo = initialApps,
                            appsRestantes = remainingApps,
                        ),
                    )
                }
                AjustesScreen(
                    state = state,
                    onChangePreference = { _, _ -> },
                    onRequestDeletion = {},
                    onConfirmDeletion = {},
                    onCancelDeletion = {},
                    onDismissDeletionResult = {},
                    onNavigateToPermissions = {},
                    onRetry = {},
                    onMoveLimit = onMoveLimit,
                    onExpandMoreApps = {
                        state = (state as AjustesUiState.Data).copy(
                            verMasAppsExpandido = true,
                        )
                        onExpandMoreApps()
                    },
                )
            }
        }
    }

    private fun app(
        packageName: String,
        name: String,
        limit: LimiteDiario,
        position: Float,
        label: String,
    ) = AppConLimite(
        packageName = packageName,
        displayName = name,
        dailyLimit = limit,
        sliderPosition = position,
        limitLabel = label,
    )
}
