package com.launcher.antiadiccion.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.livedata.observeAsState
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.presentation.home.HomeUiState
import com.launcher.antiadiccion.presentation.home.HomeViewModel
import com.launcher.antiadiccion.presentation.focus.ModoFocusConfigUiState
import com.launcher.antiadiccion.presentation.focus.ModoFocusViewModel
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoNavigationAction
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoUiState
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoViewModel
import com.launcher.antiadiccion.presentation.permissions.PermisosUiState
import com.launcher.antiadiccion.presentation.permissions.PermisosViewModel
import com.launcher.antiadiccion.presentation.settings.AjustesUiState
import com.launcher.antiadiccion.presentation.settings.AjustesViewModel
import com.launcher.antiadiccion.presentation.usage.UsoUiState
import com.launcher.antiadiccion.presentation.usage.UsoViewModel
import com.launcher.antiadiccion.presentation.calendar.CalendarioUiState
import com.launcher.antiadiccion.presentation.calendar.CalendarioViewModel
import com.launcher.antiadiccion.presentation.ranking.AmigosUiState
import com.launcher.antiadiccion.presentation.ranking.AmigosViewModel
import com.launcher.antiadiccion.presentation.account.AccountViewModels
import com.launcher.antiadiccion.presentation.account.CuentaEvento
import com.launcher.antiadiccion.presentation.account.InicioSesionEvento
import com.launcher.antiadiccion.presentation.account.InicioSesionUiState
import com.launcher.antiadiccion.presentation.account.CuentaUiState
import com.launcher.antiadiccion.presentation.account.RecuperarContrasenaUiState
import com.launcher.antiadiccion.presentation.account.RecuperarEvento
import com.launcher.antiadiccion.presentation.account.RegistroEvento
import com.launcher.antiadiccion.presentation.account.RegistroUiState
import com.launcher.antiadiccion.ui.account.CuentaSection
import com.launcher.antiadiccion.ui.account.InicioSesionScreen
import com.launcher.antiadiccion.ui.account.RecuperarContrasenaScreen
import com.launcher.antiadiccion.ui.account.RegistroScreen
import com.launcher.antiadiccion.ui.components.LauncherNavigationBar
import com.launcher.antiadiccion.ui.calendar.CalendarioScreen
import com.launcher.antiadiccion.ui.ranking.AmigosScreen
import com.launcher.antiadiccion.ui.home.HomeScreen
import com.launcher.antiadiccion.ui.focus.ModoFocusConfigScreen
import com.launcher.antiadiccion.ui.limit.LimiteAlcanzadoScreen
import com.launcher.antiadiccion.ui.permissions.PermisosScreen
import com.launcher.antiadiccion.ui.settings.AjustesScreen
import com.launcher.antiadiccion.ui.usage.UsoScreen

@Composable
fun AppNavigation(
    homeViewModel: HomeViewModel,
    permissionsViewModel: PermisosViewModel,
    settingsViewModel: AjustesViewModel,
    usageViewModel: UsoViewModel,
    focusViewModel: ModoFocusViewModel,
    limitViewModel: LimiteAlcanzadoViewModel,
    calendarViewModel: CalendarioViewModel,
    amigosViewModel: AmigosViewModel,
    onRequestDefaultLauncher: () -> Unit,
    account: AccountViewModels? = null,
) {
    val context = LocalContext.current
    val accountDestinations = setOf(
        AppDestination.InicioSesion,
        AppDestination.Registro,
        AppDestination.RecuperarContrasena,
    )
    val state by homeViewModel.uiState.observeAsState(HomeUiState.Loading)
    val permissionsState by permissionsViewModel.uiState.observeAsState(PermisosUiState.Loading)
    val settingsState by settingsViewModel.uiState.observeAsState(AjustesUiState.Loading)
    val usageState by usageViewModel.uiState.observeAsState(UsoUiState.Loading)
    val focusState by focusViewModel.uiState.observeAsState(ModoFocusConfigUiState.Loading)
    val limitState by limitViewModel.uiState.observeAsState(LimiteAlcanzadoUiState.Loading)
    val calendarState by calendarViewModel.uiState.observeAsState(CalendarioUiState.Loading)
    val amigosState by amigosViewModel.uiState.observeAsState(AmigosUiState.Cargando)
    val limitAction by limitViewModel.navigationAction.observeAsState()
    val selectedDestination by homeViewModel.selectedDestination.observeAsState(AppDestination.Home)
    val lifecycleOwner = LocalLifecycleOwner.current

    val sesion = account?.sesion?.sesion?.observeAsState()?.value
    LaunchedEffect(sesion?.avisoRevocada()) {
        if (sesion?.avisoRevocada() == true) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.account_session_revoked),
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }
    // Al iniciar sesión desde cualquier pantalla de cuenta se vuelve a Home.
    LaunchedEffect(sesion?.isActiva, selectedDestination) {
        if (sesion?.isActiva == true && selectedDestination in accountDestinations) {
            homeViewModel.navegar(AppDestination.Home)
        }
    }
    LaunchedEffect(limitAction) {
        when (val action = limitAction) {
            LimiteAlcanzadoNavigationAction.Close -> homeViewModel.navegar(AppDestination.Home)
            is LimiteAlcanzadoNavigationAction.OpenAlternative -> {
                homeViewModel.abrirApp(action.packageName)
                homeViewModel.navegar(AppDestination.Home)
            }
            null -> Unit
        }
        if (limitAction != null) limitViewModel.consumirAccionNavegacion()
    }
    LaunchedEffect(selectedDestination) {
        if (selectedDestination == AppDestination.Uso) {
            usageViewModel.refrescar()
        }
        if (selectedDestination == AppDestination.ModoFocus) {
            focusViewModel.refrescar()
        }
        if (selectedDestination == AppDestination.Calendario) {
            calendarViewModel.refrescar()
        }
        if (selectedDestination == AppDestination.Amigos) {
            amigosViewModel.refrescar()
        }
    }

    DisposableEffect(lifecycleOwner, homeViewModel, permissionsViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                homeViewModel.actualizarApps()
                permissionsViewModel.refrescarEstados()
                if (homeViewModel.selectedDestination.value == AppDestination.Calendario) {
                    calendarViewModel.refrescar()
                }
                if (homeViewModel.selectedDestination.value == AppDestination.Amigos) {
                    amigosViewModel.refrescar()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        bottomBar = {
            if (selectedDestination != AppDestination.LimiteAlcanzado &&
                selectedDestination !in accountDestinations
            ) {
                LauncherNavigationBar(
                    selectedDestination = selectedDestination
                        .takeIf(AppDestination::isBottomNavigationItem)
                        ?: AppDestination.Home,
                    onDestinationSelected = homeViewModel::navegar,
                )
            }
        },
    ) { contentPadding ->
        when (selectedDestination) {
            AppDestination.Home -> HomeScreen(
                state = state,
                onOpenApp = homeViewModel::abrirApp,
                onInteractWithAlert = homeViewModel::interactuarConAviso,
                onOpenCalendar = homeViewModel::navegarCalendario,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                todayUsageMinutes = (usageState as? UsoUiState.Data)?.resumen?.minutosTotalesHoy,
                onOpenUsage = { homeViewModel.navegar(AppDestination.Uso) },
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Calendario -> CalendarioScreen(
                state = calendarState,
                onSelectDay = calendarViewModel::seleccionarDia,
                onToggleTask = calendarViewModel::alternarHecha,
                onOpenPermissions = { homeViewModel.navegar(AppDestination.Permisos) },
                onRetry = calendarViewModel::refrescar,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Amigos -> AmigosScreen(
                state = amigosState,
                onRetry = amigosViewModel::refrescar,
                onSelectMetric = amigosViewModel::seleccionarMetrica,
                onGenerateInvitation = amigosViewModel::generarInvitacion,
                onJoinWithCode = amigosViewModel::unirseConCodigo,
                onOpenSignIn = { homeViewModel.navegar(AppDestination.InicioSesion) },
                onShareInvitation = { invitation ->
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, invitation)
                    }
                    context.startActivity(
                        android.content.Intent.createChooser(intent, null),
                    )
                },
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
                onRetryCloudDeletion = settingsViewModel::reintentarBorradoNube,
                onMoveLimit = settingsViewModel::onMoverDeslizador,
                onExpandMoreApps = settingsViewModel::onExpandirVerMasApps,
                onNavigateToFocus = { homeViewModel.navegar(AppDestination.ModoFocus) },
                accountSection = account?.let { vms ->
                    {
                        val cuentaState by vms.cuenta.uiState.observeAsState(CuentaUiState.SinSesion)
                        val cuentaEvent by vms.cuenta.eventos.observeAsState()
                        LaunchedEffect(cuentaEvent?.id) {
                            val event = cuentaEvent ?: return@LaunchedEffect
                            if (event.contenido == CuentaEvento.IR_INICIO_SESION) {
                                homeViewModel.navegar(AppDestination.InicioSesion)
                            }
                            vms.cuenta.consumirEvento(event.id)
                        }
                        CuentaSection(
                            state = cuentaState,
                            onSignIn = vms.cuenta::irInicioSesion,
                            onSignOut = vms.cuenta::cerrarSesion,
                            onRequestDelete = vms.cuenta::solicitarEliminarCuenta,
                            onConfirmDelete = vms.cuenta::confirmarEliminacion,
                            onCancelDelete = vms.cuenta::cancelarEliminacion,
                            onRetryDelete = vms.cuenta::reintentarEliminacion,
                            onReauthenticate = vms.cuenta::reautenticar,
                        )
                    }
                },
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.ModoFocus -> ModoFocusConfigScreen(
                state = focusState,
                onToggleApp = focusViewModel::alternarSeleccionApp,
                onSelectDuration = focusViewModel::seleccionarDuracionManual,
                onAddSchedule = focusViewModel::agregarHorario,
                onEditSchedule = focusViewModel::editarHorario,
                onDeleteSchedule = focusViewModel::eliminarHorario,
                onSelectPriority = focusViewModel::seleccionarPrioridad,
                onActivateManually = focusViewModel::activarManualmente,
                onRetry = focusViewModel::refrescar,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.Uso -> UsoScreen(
                state = usageState,
                onRefresh = usageViewModel::refrescar,
                onSelectApp = usageViewModel::seleccionarApp,
                onOpenPermissions = { homeViewModel.navegar(AppDestination.Permisos) },
                onCloseAppDetails = usageViewModel::cerrarDetalleApp,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.LimiteAlcanzado -> LimiteAlcanzadoScreen(
                state = limitState,
                onRetry = limitViewModel::reintentar,
                onRequestEmergency = limitViewModel::solicitarEmergencia,
                onConfirmEmergency = limitViewModel::confirmarEmergencia,
                onCancelEmergency = limitViewModel::cancelarEmergencia,
                onClose = limitViewModel::cerrar,
                onOpenAlternative = limitViewModel::abrirAlternativa,
                modifier = Modifier.padding(contentPadding),
            )
            AppDestination.InicioSesion -> if (account != null) {
                val loginState by account.inicioSesion.uiState.observeAsState(InicioSesionUiState())
                val loginEvent by account.inicioSesion.eventos.observeAsState()
                LaunchedEffect(loginEvent?.id) {
                    val event = loginEvent ?: return@LaunchedEffect
                    when (event.contenido) {
                        InicioSesionEvento.IR_HOME -> homeViewModel.navegar(AppDestination.Home)
                        InicioSesionEvento.IR_REGISTRO -> homeViewModel.navegar(AppDestination.Registro)
                        InicioSesionEvento.IR_RECUPERACION ->
                            homeViewModel.navegar(AppDestination.RecuperarContrasena)
                    }
                    account.inicioSesion.consumirEvento(event.id)
                }
                InicioSesionScreen(
                    state = loginState,
                    onEmailChange = account.inicioSesion::cambiarCorreo,
                    onPasswordChange = account.inicioSesion::cambiarContrasena,
                    onTogglePasswordVisibility = account.inicioSesion::alternarMostrarContrasena,
                    onSignIn = account.inicioSesion::iniciarSesion,
                    onGoRegister = account.inicioSesion::irRegistro,
                    onGoRecover = account.inicioSesion::irRecuperacion,
                    onContinueWithoutAccount = account.inicioSesion::continuarSinCuenta,
                    modifier = Modifier.padding(contentPadding),
                )
            } else {
                DestinationPlaceholder(
                    title = stringResource(selectedDestination.labelResId),
                    destination = selectedDestination,
                    modifier = Modifier.padding(contentPadding),
                )
            }
            AppDestination.Registro -> if (account != null) {
                val registerState by account.registro.uiState.observeAsState(RegistroUiState())
                val registerEvent by account.registro.eventos.observeAsState()
                LaunchedEffect(registerEvent?.id) {
                    val event = registerEvent ?: return@LaunchedEffect
                    when (event.contenido) {
                        RegistroEvento.IR_HOME -> homeViewModel.navegar(AppDestination.Home)
                        RegistroEvento.IR_INICIO_SESION -> homeViewModel.navegar(AppDestination.InicioSesion)
                    }
                    account.registro.consumirEvento(event.id)
                }
                RegistroScreen(
                    state = registerState,
                    onFieldChange = account.registro::editarCampo,
                    onGenderSelected = account.registro::elegirGenero,
                    onCountrySelected = account.registro::elegirPais,
                    onTogglePasswordVisibility = account.registro::alternarMostrarContrasena,
                    onUsernameFocusLost = account.registro::comprobarUsername,
                    onRegister = account.registro::registrarse,
                    onGoSignIn = account.registro::irInicioSesion,
                    modifier = Modifier.padding(contentPadding),
                )
            } else {
                DestinationPlaceholder(
                    title = stringResource(selectedDestination.labelResId),
                    destination = selectedDestination,
                    modifier = Modifier.padding(contentPadding),
                )
            }
            AppDestination.RecuperarContrasena -> if (account != null) {
                val recoverState by account.recuperar.uiState.observeAsState(RecuperarContrasenaUiState())
                val recoverEvent by account.recuperar.eventos.observeAsState()
                LaunchedEffect(recoverEvent?.id) {
                    val event = recoverEvent ?: return@LaunchedEffect
                    if (event.contenido == RecuperarEvento.VOLVER_INICIO_SESION) {
                        homeViewModel.navegar(AppDestination.InicioSesion)
                    }
                    account.recuperar.consumirEvento(event.id)
                }
                RecuperarContrasenaScreen(
                    state = recoverState,
                    onEmailChange = account.recuperar::cambiarCorreo,
                    onRequestRecovery = account.recuperar::solicitarRecuperacion,
                    onBackToSignIn = account.recuperar::volverInicioSesion,
                    modifier = Modifier.padding(contentPadding),
                )
            } else {
                DestinationPlaceholder(
                    title = stringResource(selectedDestination.labelResId),
                    destination = selectedDestination,
                    modifier = Modifier.padding(contentPadding),
                )
            }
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
