package com.launcher.antiadiccion.ui.focus

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.PrioridadFocus
import com.launcher.antiadiccion.presentation.focus.ModoFocusConfigUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModoFocusConfigScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateIsExplicit() {
        setContent(ModoFocusConfigUiState.Loading)
        composeRule.onNodeWithText("Cargando la configuración de Modo Focus…").assertIsDisplayed()
    }

    @Test
    fun errorStateOffersRetry() {
        setContent(ModoFocusConfigUiState.Error("No se pudo guardar la configuración", true))
        composeRule.onNodeWithText("No se pudo guardar la configuración").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
    }

    @Test
    fun dataShowsAppsDurationsSchedulesAndPriority() {
        setContent(dataState())

        composeRule.onNodeWithText("Video").assertIsDisplayed()
        composeRule.onNodeWithText("15 min").assertIsDisplayed()
        composeRule.onNodeWithText("30 min").assertIsDisplayed()
        composeRule.onNodeWithText("Horarios").assertIsDisplayed()
        composeRule.onNodeWithText("Modo Focus primero").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun appDurationAndPriorityActionsAreEmitted() {
        var toggledPackage: String? = null
        var selectedDuration: Int? = null
        var selectedPriority: PrioridadFocus? = null
        setContent(
            state = dataState(),
            onToggleApp = { toggledPackage = it },
            onSelectDuration = { selectedDuration = it },
            onSelectPriority = { selectedPriority = it },
        )

        composeRule.onNodeWithTag("focus-app-com.example.video").performScrollTo().performClick()
        composeRule.onNodeWithTag("focus-duration-15").performScrollTo().performClick()
        composeRule.onNodeWithTag("focus-priority-limit").performScrollTo().performClick()

        assertEquals("com.example.video", toggledPackage)
        assertEquals(15, selectedDuration)
        assertEquals(PrioridadFocus.LimiteDiario, selectedPriority)
    }

    @Test
    fun scheduleEditorEmitsSelectedDaysTimeAndDuration() {
        var addedSchedule: Triple<Set<java.time.DayOfWeek>, LocalTime, Int>? = null
        setContent(
            state = dataState(),
            onAddSchedule = { days, time, minutes ->
                addedSchedule = Triple(days, time, minutes)
            },
        )

        composeRule.onNodeWithTag("focus-add-schedule").performScrollTo().performClick()
        composeRule.onNodeWithTag("focus-schedule-day-MONDAY")
            .performScrollTo()
            .performClick()
        val timeField = composeRule.onNodeWithTag("focus-schedule-time").performScrollTo()
        timeField.performTextClearance()
        timeField.performTextInput("09:30")
        val durationField = composeRule.onNodeWithTag("focus-schedule-duration").performScrollTo()
        durationField.performTextClearance()
        durationField.performTextInput("30")
        composeRule.onNodeWithTag("focus-schedule-save").performClick()

        assertEquals(setOf(java.time.DayOfWeek.MONDAY), addedSchedule?.first)
        assertEquals(LocalTime.of(9, 30), addedSchedule?.second)
        assertEquals(30, addedSchedule?.third)
    }

    private fun setContent(
        state: ModoFocusConfigUiState,
        onToggleApp: (String) -> Unit = {},
        onSelectDuration: (Int) -> Unit = {},
        onAddSchedule: (Set<java.time.DayOfWeek>, LocalTime, Int) -> Unit = { _, _, _ -> },
        onEditSchedule: (String, Set<java.time.DayOfWeek>, LocalTime, Int) -> Unit =
            { _, _, _, _ -> },
        onDeleteSchedule: (String) -> Unit = {},
        onSelectPriority: (PrioridadFocus) -> Unit = {},
        onActivateManually: (Int) -> Unit = {},
        onRetry: () -> Unit = {},
    ) {
        composeRule.setContent {
            LauncherTheme {
                ModoFocusConfigScreen(
                    state = state,
                    onToggleApp = onToggleApp,
                    onSelectDuration = onSelectDuration,
                    onAddSchedule = onAddSchedule,
                    onEditSchedule = onEditSchedule,
                    onDeleteSchedule = onDeleteSchedule,
                    onSelectPriority = onSelectPriority,
                    onActivateManually = onActivateManually,
                    onRetry = onRetry,
                )
            }
        }
    }

    private fun dataState() = ModoFocusConfigUiState.Data(
        config = ModoFocusConfig(
            selectedPackageNames = setOf("com.example.video"),
            manualDuration = DuracionFocus(30),
            availableManualDurations = listOf(DuracionFocus(15), DuracionFocus(30)),
            schedules = emptyList(),
        ),
        apps = listOf(
            AppInstalada(
                packageName = "com.example.video",
                displayName = "Video",
                iconKey = "video",
                isSocial = false,
                launchable = true,
            ),
        ),
        activeSession = null,
    )
}
