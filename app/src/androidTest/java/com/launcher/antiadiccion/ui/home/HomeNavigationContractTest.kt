package com.launcher.antiadiccion.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.launcher.antiadiccion.data.apps.AppCatalogRepository
import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.permissions.CapabilityRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.PreferenciasUsuario
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import com.launcher.antiadiccion.domain.settings.actualizada
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.ui.navigation.AppNavigation
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class HomeNavigationContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun homeCalendarAndBottomNavigationWorkWithAnEmptyCatalog() {
        lateinit var home: HomeViewModel
        lateinit var permissions: PermisosViewModel
        lateinit var settings: AjustesViewModel
        composeRule.runOnUiThread {
            home = HomeViewModel(
                object : AppCatalogRepository {
                    override suspend fun getLaunchableApps(): List<AppShortcut> = emptyList()
                    override suspend fun launchApp(packageName: String) =
                        error("An empty catalog must not offer an app")
                    override fun registerPackageChangeListener(onPackagesChanged: () -> Unit) =
                        AutoCloseable {}
                },
                DefaultLauncherManager(composeRule.activity),
            )
            permissions = PermisosViewModel(object : CapabilityRepository {
                override fun getCapabilities(): List<EstadoPermiso> = emptyList()
                override fun getGrantAction(id: CapabilityId): CapabilityGrantAction? = null
            })
            val preferences = object : PreferencesRepository {
                override val preferences = MutableStateFlow(PreferenciasUsuario())
                override suspend fun update(preference: Preferencia, value: PreferenciaValor) {
                    preferences.value = preferences.value.actualizada(preference, value)
                }
                override suspend fun clear() {
                    preferences.value = PreferenciasUsuario()
                }
            }
            settings = AjustesViewModel(
                preferences,
                LocalDataDeletionCoordinator(
                    listOf(
                        EmptyLocalDataEraser(LocalDataCategory.History),
                        EmptyLocalDataEraser(LocalDataCategory.Limits),
                        EmptyLocalDataEraser(LocalDataCategory.Schedules),
                        PreferencesLocalDataEraser(preferences),
                    ),
                ),
            )
            composeRule.activity.viewModelStore.put("home", home)
            composeRule.activity.viewModelStore.put("permissions", permissions)
            composeRule.activity.viewModelStore.put("settings", settings)
        }
        composeRule.setContent {
            AppNavigation(home, permissions, settings, onRequestDefaultLauncher = {})
        }

        composeRule.onNodeWithText("No hay aplicaciones disponibles").assertIsDisplayed()
        composeRule.onNodeWithText("Calendario").performClick()
        composeRule.onNodeWithText("Esta sección todavía no está disponible.").assertIsDisplayed()
        composeRule.onNodeWithText("Inicio").performClick()
        composeRule.onNodeWithText("No hay aplicaciones disponibles").assertIsDisplayed()
        composeRule.onNodeWithText("Uso").performClick()
        composeRule.onNodeWithText("Esta sección todavía no está disponible.").assertIsDisplayed()
        composeRule.onNodeWithText("Amigos").performClick()
        composeRule.onNodeWithText("Esta sección todavía no está disponible.").assertIsDisplayed()
        composeRule.onNodeWithText("Ajustes").performClick()
        composeRule.waitUntil(10_000) {
            settings.uiState.value is com.launcher.antiadiccion.presentation.settings.AjustesUiState.Data
        }
        composeRule.onNodeWithText("Borrar mis datos").assertIsDisplayed()
        composeRule.onNodeWithText("Permisos y accesos").performClick()
        composeRule.onNodeWithText("Permisos y accesos").assertIsDisplayed()
    }
}
