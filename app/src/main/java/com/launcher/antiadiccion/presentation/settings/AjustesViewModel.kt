package com.launcher.antiadiccion.presentation.settings

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.settings.LocalDataDeletionCoordinator
import com.launcher.antiadiccion.data.settings.PreferencesRepository
import com.launcher.antiadiccion.domain.settings.ErasureFailure
import com.launcher.antiadiccion.domain.settings.Preferencia
import com.launcher.antiadiccion.domain.settings.PreferenciaValor
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val deletionCoordinator: LocalDataDeletionCoordinator,
) : ViewModel() {
    private val _uiState = MutableLiveData<AjustesUiState>(AjustesUiState.Loading)
    val uiState: LiveData<AjustesUiState> = _uiState
    private var preferencesJob: Job? = null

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
                        ?: AjustesUiState.Data(preferences = preferences)
                }
            } catch (_: IOException) {
                _uiState.value = AjustesUiState.Error
            } catch (_: IllegalArgumentException) {
                _uiState.value = AjustesUiState.Error
            }
        }
    }

    fun cambiarPreferencia(preferencia: Preferencia, valor: PreferenciaValor) {
        viewModelScope.launch {
            try {
                preferencesRepository.update(preferencia, valor)
            } catch (_: IOException) {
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

    fun limpiarResultadoBorrado() {
        updateData { it.copy(deletionState = EstadoBorradoLocal.Inactive) }
    }

    private fun updateData(transform: (AjustesUiState.Data) -> AjustesUiState.Data) {
        val current = _uiState.value as? AjustesUiState.Data ?: return
        _uiState.value = transform(current)
    }
}
