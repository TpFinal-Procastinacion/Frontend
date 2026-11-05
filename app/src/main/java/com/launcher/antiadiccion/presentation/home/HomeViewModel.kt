package com.launcher.antiadiccion.presentation.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.launcher.antiadiccion.domain.account.Sesion
import com.launcher.antiadiccion.presentation.account.AccountSessionObserver
import com.launcher.antiadiccion.data.apps.AppCatalogRepository
import com.launcher.antiadiccion.data.apps.DefaultLauncherManager
import com.launcher.antiadiccion.ui.navigation.AppDestination
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class HomeViewModel(
    private val appCatalogRepository: AppCatalogRepository,
    private val defaultLauncherManager: DefaultLauncherManager,
    private val sessionObserver: AccountSessionObserver? = null,
) : ViewModel() {
    private val _uiState = MutableLiveData<HomeUiState>(HomeUiState.Loading)
    val uiState: LiveData<HomeUiState> = _uiState

    private var apps = emptyList<com.launcher.antiadiccion.data.apps.AppShortcut>()
    private val _selectedDestination = MutableLiveData(AppDestination.Home)
    val selectedDestination: LiveData<AppDestination> = _selectedDestination
    private var loading = true
    private var hasError = false
    private var alerts = emptyList<HomeAlert>()
    private var accountName: String? = null
    private val sessionLiveObserver = Observer<Sesion> { sesion ->
        val name = sesion.nombre()?.takeIf { sesion.isActiva }
        if (name != accountName) {
            accountName = name
            publishState()
        }
    }
    private val packageChangeRegistration =
        appCatalogRepository.registerPackageChangeListener(::actualizarApps)

    init {
        sessionObserver?.sesion?.observeForever(sessionLiveObserver)
        actualizarApps()
    }

    fun actualizarApps() {
        viewModelScope.launch {
                try {
                    apps = appCatalogRepository.getLaunchableApps()
                    loading = false
                    hasError = false
                    publishState()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    loading = false
                    hasError = true
                    _uiState.value = HomeUiState.Error
                }
        }
    }

    fun abrirApp(packageName: String) {
        viewModelScope.launch {
                try {
                    appCatalogRepository.launchApp(packageName)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    hasError = true
                    _uiState.value = HomeUiState.Error
                }
        }
    }

    fun navegarCalendario() {
        navegar(AppDestination.Calendario)
    }

    fun crearIntentLauncherPredeterminado(): Intent? =
        defaultLauncherManager.createRequestRoleIntent()

    fun navegar(destination: AppDestination) {
        _selectedDestination.value = destination
        publishState()
    }

    fun interactuarConAviso(alertId: String) {
        if (alertId.isBlank()) return
        // Alert actions are supplied by the corresponding usage/focus feature.
    }

    fun actualizarAvisos(avisos: List<HomeAlert>) {
        require(avisos.map(HomeAlert::id).distinct().size == avisos.size)
        alerts = avisos
        publishState()
    }

    private fun publishState() {
        if (loading) {
            _uiState.value = HomeUiState.Loading
            return
        }

        if (hasError) {
            _uiState.value = HomeUiState.Error
            return
        }

        // Con sesión se usa Data (que también muestra «sin apps») para poder saludar por el nombre.
        if (apps.isEmpty() && alerts.isEmpty() && accountName == null) {
            _uiState.value = HomeUiState.Empty
            return
        }

        _uiState.value = HomeUiState.Data(
            greeting = null,
            alerts = alerts,
            socialApps = apps.filter { it.isSocial },
            apps = apps,
            isDefaultLauncher = defaultLauncherManager.isDefaultLauncher(),
            selectedDestination = _selectedDestination.value ?: AppDestination.Home,
            nombreCuenta = accountName,
        )
    }

    override fun onCleared() {
        sessionObserver?.sesion?.removeObserver(sessionLiveObserver)
        packageChangeRegistration.close()
        super.onCleared()
    }
}
