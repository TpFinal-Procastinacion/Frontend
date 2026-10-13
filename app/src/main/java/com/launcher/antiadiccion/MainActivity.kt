package com.launcher.antiadiccion

import android.Manifest
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.launcher.antiadiccion.data.calendar.AndroidCalendarioRepository
import com.launcher.antiadiccion.data.calendar.CalendarCompletionDatabase
import com.launcher.antiadiccion.data.settings.CalendarCompletionLocalDataEraser
import com.launcher.antiadiccion.data.apps.AndroidAppCatalogRepository
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.data.permissions.AndroidCapabilityRepository
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.settings.DataStorePreferencesRepository
import com.launcher.antiadiccion.data.settings.EmptyLocalDataEraser
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesLocalDataEraser
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.focus.ModoFocusViewModel
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.usage.UsoViewModel
import com.launcher.antiadiccion.presentation.calendar.CalendarioViewModel
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.ThemeMode
import com.launcher.antiadiccion.ui.navigation.AppNavigation
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.theme.LauncherTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState

class MainActivity : ComponentActivity() {
    private val calendarCompletionDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            CalendarCompletionDatabase::class.java,
            "calendar-completions.db",
        ).build()
    }

    private val calendarViewModel: CalendarioViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CalendarioViewModel::class.java)) {
                    val repository = AndroidCalendarioRepository(
                        contentResolver = contentResolver,
                        completionDao = calendarCompletionDatabase.completionDao(),
                        hasReadPermission = {
                            ContextCompat.checkSelfPermission(
                                applicationContext,
                                Manifest.permission.READ_CALENDAR,
                            ) == PackageManager.PERMISSION_GRANTED
                        },
                    )
                    return CalendarioViewModel(repository) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeViewModel.navegar(AppDestination.Home)
        }
        abrirPantallaDeLimite(intent)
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
                        CalendarCompletionLocalDataEraser(
                            calendarCompletionDatabase.completionDao()::deleteAll,
                        ),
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

    private val usageViewModel: UsoViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(UsoViewModel::class.java)) {
                    return UsoViewModel(usoRepository = null) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    private val focusViewModel: ModoFocusViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ModoFocusViewModel::class.java)) {
                    return ModoFocusViewModel(repository = null) as T
                }
                error("Unsupported ViewModel: ${modelClass.name}")
            }
        }
    }

    private val limitViewModel: LimiteAlcanzadoViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(LimiteAlcanzadoViewModel::class.java)) {
                    return LimiteAlcanzadoViewModel(repository = null) as T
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
        abrirPantallaDeLimite(intent)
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
                    usageViewModel = usageViewModel,
                    focusViewModel = focusViewModel,
                    limitViewModel = limitViewModel,
                    calendarViewModel = calendarViewModel,
                    onRequestDefaultLauncher = {
                        homeViewModel.crearIntentLauncherPredeterminado()?.let(homeRoleRequest::launch)
                    },
                )
            }
        }
    }

    internal fun abrirPantallaDeLimite(intent: Intent?) {
        if (intent?.action != ACTION_LIMIT_REACHED) return
        limitViewModel.cargar(intent.getStringExtra(EXTRA_LIMIT_PACKAGE_NAME).orEmpty())
        homeViewModel.navegar(AppDestination.LimiteAlcanzado)
    }

    companion object {
        const val ACTION_LIMIT_REACHED = "com.launcher.antiadiccion.action.LIMIT_REACHED"
        const val EXTRA_LIMIT_PACKAGE_NAME = "com.launcher.antiadiccion.extra.LIMIT_PACKAGE_NAME"
    }
}
