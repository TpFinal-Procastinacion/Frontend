package com.launcher.antiadiccion.ui.permissions

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.domain.permissions.CapabilityCatalog
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.CapabilityStatus
import com.launcher.antiadiccion.presentation.home.HomeUiState
import com.launcher.antiadiccion.presentation.permissions.PermisosUiState
import com.launcher.antiadiccion.ui.home.HomeScreen
import com.launcher.antiadiccion.ui.permissions.PermisosScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PermissionsContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun explanationPrecedesGrantActionAndStateRefreshIsReflected() {
        val definition = CapabilityCatalog.all.first { it.id == CapabilityId.DefaultLauncher }
        var capability by mutableStateOf(definition.toPermission(CapabilityStatus.Denied))
        var grantRequested = false

        composeRule.setContent {
            PermisosScreen(
                state = PermisosUiState.Data(listOf(capability)),
                onRequestPermission = {
                    grantRequested = true
                    capability = definition.toPermission(CapabilityStatus.Granted)
                },
                onRetry = {},
            )
        }

        composeRule.onNodeWithText("Ver cómo habilitar").performClick()
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.permission_home_role_purpose),
        ).assertIsDisplayed()
        assertEquals(false, grantRequested)

        composeRule.onNodeWithText("Continuar").performClick()
        assertEquals(true, grantRequested)
        composeRule.onNodeWithText("Concedido").assertIsDisplayed()
    }

    @Test
    fun unavailableFeaturesExplainTheirStatusWithoutOfferingARequest() {
        val definition = CapabilityCatalog.all.first { it.id == CapabilityId.ReadCalendar }
        composeRule.setContent {
            PermisosScreen(
                state = PermisosUiState.Data(
                    listOf(definition.toPermission(CapabilityStatus.NotAvailableInThisVersion)),
                ),
                onRequestPermission = { error("Unavailable permission must not be requested") },
                onRetry = {},
            )
        }

        composeRule.onNodeWithText(
            "No disponible en esta versión",
            useUnmergedTree = true,
            substring = false,
        ).assertIsDisplayed()
    }

    @Test
    fun missingUnrelatedPermissionDoesNotBlockOpeningAnAppFromHome() {
        val apps = listOf(
            AppShortcut(
                packageName = "com.example.allowed",
                activityName = "com.example.allowed.MainActivity",
                displayName = "Aplicación disponible",
            ),
        )
        var openedPackage: String? = null

        composeRule.setContent {
            HomeScreen(
                state = HomeUiState.MissingPermission(
                    message = "Acceso de uso no concedido",
                    apps = apps,
                    selectedDestination = com.launcher.antiadiccion.ui.navigation.AppDestination.Home,
                ),
                onOpenApp = { openedPackage = it },
                onInteractWithAlert = {},
                onOpenCalendar = {},
                onRequestDefaultLauncher = {},
            )
        }

        composeRule.onNodeWithText("Acceso de uso no concedido").assertIsDisplayed()
        composeRule.onNodeWithText("Aplicación disponible").performClick()
        assertEquals("com.example.allowed", openedPackage)
    }
}

private fun com.launcher.antiadiccion.domain.permissions.CapabilityDefinition.toPermission(
    status: CapabilityStatus,
) = com.launcher.antiadiccion.domain.permissions.EstadoPermiso(
    id = id,
    titleResId = titleResId,
    purposeResId = purposeResId,
    dependentFeatureResId = dependentFeatureResId,
    status = status,
    kind = kind,
    isAvailableInVersion = isAvailableInVersion,
)
