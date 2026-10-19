package com.launcher.antiadiccion.presentation.settings

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.settings.AjustesLimitesRepository
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.AppConLimite
import com.launcher.antiadiccion.domain.settings.ErasureResult
import com.launcher.antiadiccion.domain.settings.LocalDataCategory
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val deletionCoordinator: LocalDataDeletionCoordinator,
    private val limitsRepository: AjustesLimitesRepository? = null,
) : ViewModel() {
    private val _uiState = MutableLiveData<AjustesUiState>(AjustesUiState.Loading)
    val uiState: LiveData<AjustesUiState> = _uiState
    private var preferencesJob: Job? = null
    private var limitsJob: Job? = null
    private var loadedLimitApps: List<AppConLimite> = emptyList()
    private var limitsLoading = limitsRepository != null
    private var limitLoadError = limitsRepository == null

    init {
        cargar()
    }

    fun cargar() {
        preferencesJob?.cancel()
        preferencesJob = viewModelScope.launch {
            try {
                preferencesRepository.preferences.collect { preferences ->
                    val current = _uiState.value as? AjustesUiState.Data
                    _uiState.value = current?.copy(preferences = preferences)
                        ?: AjustesUiState.Data(
                            preferences = preferences,
                            appsEjemplo = loadedLimitApps.take(INITIAL_LIMIT_APPS_COUNT),
                            appsRestantes = loadedLimitApps.drop(INITIAL_LIMIT_APPS_COUNT),
                            limitLoading = limitsLoading,
                            limitLoadError = limitLoadError,
                        )
                }
            } catch (_: IOException) {
                _uiState.value = AjustesUiState.Error
            } catch (_: IllegalArgumentException) {
                _uiState.value = AjustesUiState.Error
            }
        }
        cargarLimites()
    }

    fun cargarLimites() {
        val repository = limitsRepository
        if (repository == null) {
            limitsLoading = false
            limitLoadError = true
            updateData { it.copy(limitLoading = false, limitLoadError = true) }
            return
        }
        limitsLoading = true
        limitLoadError = false
        limitsJob?.cancel()
        updateData { it.copy(limitLoading = true, limitLoadError = false) }
        limitsJob = viewModelScope.launch {
            try {
                val apps = repository.cargarApps()
                loadedLimitApps = apps
                limitsLoading = false
                limitLoadError = false
                updateData { state ->
                    state.copy(
                        appsEjemplo = apps.take(INITIAL_LIMIT_APPS_COUNT),
                        appsRestantes = apps.drop(INITIAL_LIMIT_APPS_COUNT),
                        limitLoading = false,
                        limitLoadError = false,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                limitsLoading = false
                limitLoadError = true
                updateData { it.copy(limitLoading = false, limitLoadError = true) }
            } catch (_: IllegalArgumentException) {
                limitsLoading = false
                limitLoadError = true
                updateData { it.copy(limitLoading = false, limitLoadError = true) }
            }
        }
    }

    fun onMoverDeslizador(packageName: String, position: Float) {
        require(packageName.isNotBlank())
        require(position.isFinite() && position in 0f..1f)
        val current = _uiState.value as? AjustesUiState.Data ?: return
        val appExists = (current.appsEjemplo + current.appsRestantes)
            .any { it.packageName == packageName }
        require(appExists)
        if (current.limitSavingPackage != null) return
        val repository = limitsRepository
        if (repository == null) {
            _uiState.value = current.copy(
                limitSaveError = true,
                limitSaveGeneration = current.limitSaveGeneration + 1,
            )
            return
        }
        _uiState.value = current.copy(
            limitSavingPackage = packageName,
            limitSaveError = false,
        )
        viewModelScope.launch {
            try {
                val updatedApp = repository.actualizarPosicion(packageName, position)
                require(updatedApp.packageName == packageName)
                loadedLimitApps = loadedLimitApps.replaceApp(updatedApp)
                updateData { state ->
                    state.copy(
                        appsEjemplo = state.appsEjemplo.replaceApp(updatedApp),
                        appsRestantes = state.appsRestantes.replaceApp(updatedApp),
                        limitSavingPackage = null,
                        limitSaveError = false,
                        limitSaveGeneration = state.limitSaveGeneration + 1,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                updateData {
                    it.copy(
                        limitSavingPackage = null,
                        limitSaveError = true,
                        limitSaveGeneration = it.limitSaveGeneration + 1,
                    )
                }
            } catch (_: IllegalArgumentException) {
                updateData {
                    it.copy(
                        limitSavingPackage = null,
                        limitSaveError = true,
                        limitSaveGeneration = it.limitSaveGeneration + 1,
                    )
                }
            }
        }
    }

    fun onExpandirVerMasApps() {
        updateData { it.copy(verMasAppsExpandido = true) }
    }

    fun cambiarPreferencia(preferencia: Preferencia, valor: PreferenciaValor) {
        viewModelScope.launch {
            try {
                preferencesRepository.update(preferencia, valor)
            } catch (_: IOException) {
                _uiState.value = AjustesUiState.Error
            } catch (_: IllegalArgumentException) {
                _uiState.value = AjustesUiState.Error
            }
        }
    }

    fun solicitarBorrado() {
        updateData {
            if (it.deletionState == EstadoBorradoLocal.InProgress) it
            else it.copy(deletionState = EstadoBorradoLocal.ConfirmationRequired)
        }
    }

    fun cancelarBorrado() {
        updateData {
            if (it.deletionState == EstadoBorradoLocal.ConfirmationRequired) {
                it.copy(deletionState = EstadoBorradoLocal.Inactive)
            } else it
        }
    }

    fun confirmarBorrado() {
        val current = _uiState.value as? AjustesUiState.Data ?: return
        if (current.deletionState != EstadoBorradoLocal.ConfirmationRequired) return

        _uiState.value = current.copy(deletionState = EstadoBorradoLocal.InProgress)
        viewModelScope.launch {
            val failures = try {
                deletionCoordinator.eraseAll()
            } catch (_: IOException) {
                listOf(ErasureFailure(com.launcher.antiadiccion.domain.settings.LocalDataCategory.Configuration))
            }
            updateData { state ->
                state.copy(
                    deletionState = if (failures.isEmpty()) {
                        EstadoBorradoLocal.Completed
                    } else {
                        EstadoBorradoLocal.Error(failures)
                    },
                )
            }
        }
    }

    fun reintentarBorradoNube() {
        val current = _uiState.value as? AjustesUiState.Data ?: return
        val failed = current.deletionState as? EstadoBorradoLocal.Error ?: return
        if (failed.failures.none { it.category == LocalDataCategory.CloudRanking }) return

        _uiState.value = current.copy(deletionState = EstadoBorradoLocal.InProgress)
        viewModelScope.launch {
            val result = try {
                deletionCoordinator.retry(LocalDataCategory.CloudRanking)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                ErasureResult.Failure
            }
            updateData { state ->
                state.copy(
                    deletionState = if (result == ErasureResult.Success) {
                        EstadoBorradoLocal.Completed
                    } else {
                        EstadoBorradoLocal.Error(
                            listOf(ErasureFailure(LocalDataCategory.CloudRanking)),
                        )
                    },
                )
            }
        }
    }

    fun limpiarResultadoBorrado() {
        updateData { it.copy(deletionState = EstadoBorradoLocal.Inactive) }
    }

    private fun updateData(transform: (AjustesUiState.Data) -> AjustesUiState.Data) {
        val current = _uiState.value as? AjustesUiState.Data ?: return
        _uiState.value = transform(current)
    }

    private fun List<com.launcher.antiadiccion.domain.settings.AppConLimite>.replaceApp(
        replacement: com.launcher.antiadiccion.domain.settings.AppConLimite,
    ) = map { current ->
        if (current.packageName == replacement.packageName) replacement else current
    }

    private companion object {
        const val INITIAL_LIMIT_APPS_COUNT = 4
    }
}
