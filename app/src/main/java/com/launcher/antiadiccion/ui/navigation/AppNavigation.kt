package com.launcher.antiadiccion.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.livedata.observeAsState
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.presentation.home.HomeUiState
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosUiState
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.ui.components.LauncherNavigationBar
import com.launcher.antiadiccion.ui.home.HomeScreen
import com.launcher.antiadiccion.ui.permissions.PermisosScreen
import com.launcher.antiadiccion.ui.settings.AjustesScreen

@Composable
fun AppNavigation(
    homeViewModel: HomeViewModel,
    permissionsViewModel: PermisosViewModel,
    settingsViewModel: AjustesViewModel,
    onRequestDefaultLauncher: () -> Unit,
) {
    val state by homeViewModel.uiState.observeAsState(HomeUiState.Loading)
    val permissionsState by permissionsViewModel.uiState.observeAsState(PermisosUiState.Loading)
    val settingsState by settingsViewModel.uiState.observeAsState(AjustesUiState.Loading)
    val selectedDestination by homeViewModel.selectedDestination.observeAsState(AppDestination.Home)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, homeViewModel, permissionsViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                homeViewModel.actualizarApps()
                permissionsViewModel.refrescarEstados()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        bottomBar = {
            LauncherNavigationBar(
                selectedDestination = selectedDestination.takeIf(AppDestination::isBottomNavigationItem)
                    ?: AppDestination.Home,
                onDestinationSelected = homeViewModel::navegar,
            )
        },
    ) { contentPadding ->
        when (selectedDestination) {
            AppDestination.Home -> HomeScreen(
                state = state,
                onOpenApp = homeViewModel::abrirApp,
                onInteractWithAlert = homeViewModel::interactuarConAviso,
                onOpenCalendar = homeViewModel::navegarCalendario,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Calendario -> DestinationPlaceholder(
                title = stringResource(AppDestination.Calendario.labelResId),
                destination = AppDestination.Calendario,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Permisos -> PermisosScreen(
                state = permissionsState,
                onRequestPermission = { permissionsViewModel.solicitarPermiso(it.id) },
                onRetry = permissionsViewModel::refrescarEstados,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Ajustes -> AjustesScreen(
                state = settingsState,
                onChangePreference = settingsViewModel::cambiarPreferencia,
                onRequestDeletion = settingsViewModel::solicitarBorrado,
                onConfirmDeletion = settingsViewModel::confirmarBorrado,
                onCancelDeletion = settingsViewModel::cancelarBorrado,
                onDismissDeletionResult = settingsViewModel::limpiarResultadoBorrado,
                onNavigateToPermissions = { homeViewModel.navegar(AppDestination.Permisos) },
                onRetry = settingsViewModel::cargar,
                modifier = Modifier.padding(contentPadding),
            )
            else -> DestinationPlaceholder(
                title = stringResource(selectedDestination.labelResId),
                destination = selectedDestination,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }
}

@Composable
private fun DestinationPlaceholder(
    title: String,
    destination: AppDestination,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title)
        if (destination != AppDestination.Home) {
            Text(text = stringResource(R.string.destination_not_available))
        }
    }
}
