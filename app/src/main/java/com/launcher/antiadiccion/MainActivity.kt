package com.launcher.antiadiccion

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.launcher.antiadiccion.data.apps.AndroidAppCatalogRepository
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.data.permissions.AndroidCapabilityRepository
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.settings.DataStorePreferencesRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.ThemeMode
import com.launcher.antiadiccion.ui.navigation.AppNavigation
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeViewModel.navegar(AppDestination.Home)
        }
    }

    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        homeViewModel.actualizarApps()
    }

    private val runtimePermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        permissionsViewModel.refrescarEstados()
        permissionsViewModel.consumirAccion()
    }

    private val settingsPermissionRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        permissionsViewModel.refrescarEstados()
        permissionsViewModel.consumirAccion()
    }

    private val homeViewModel: HomeViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                    return HomeViewModel(
                        appCatalogRepository = AndroidAppCatalogRepository(applicationContext),
                        defaultLauncherManager = DefaultLauncherManager(applicationContext),
                    ) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    private val permissionsViewModel: PermisosViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(PermisosViewModel::class.java)) {
                    return PermisosViewModel(
                        capabilityRepository = AndroidCapabilityRepository(applicationContext),
                    ) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    private val settingsViewModel: AjustesViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AjustesViewModel::class.java)) {
                    val preferences = DataStorePreferencesRepository(applicationContext)
                    val erasers = listOf(
                        EmptyLocalDataEraser(LocalDataCategory.History),
                        EmptyLocalDataEraser(LocalDataCategory.Limits),
                        EmptyLocalDataEraser(LocalDataCategory.Schedules),
                        PreferencesLocalDataEraser(preferences),
                    )
                    return AjustesViewModel(
                        preferencesRepository = preferences,
                        deletionCoordinator = LocalDataDeletionCoordinator(erasers),
                    ) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionsViewModel.grantAction.observe(this) { action ->
            if (action != null) {
                when (action) {
                    is CapabilityGrantAction.RuntimePermission ->
                        runtimePermissionRequest.launch(action.permission)
                    is CapabilityGrantAction.SystemSettings ->
                        settingsPermissionRequest.launch(action.intent)
                }
                permissionsViewModel.consumirAccion()
            }
        }
        setContent {
            val settingsState by settingsViewModel.uiState.observeAsState(AjustesUiState.Loading)
            val darkTheme = (settingsState as? AjustesUiState.Data)
                ?.preferences
                ?.themeMode == ThemeMode.Dark
            LauncherTheme(darkTheme = darkTheme) {
                AppNavigation(
                    homeViewModel = homeViewModel,
                    permissionsViewModel = permissionsViewModel,
                    settingsViewModel = settingsViewModel,
                    onRequestDefaultLauncher = {
                        homeViewModel.crearIntentLauncherPredeterminado()?.let(homeRoleRequest::launch)
                    },
                )
            }
        }
    }
}
