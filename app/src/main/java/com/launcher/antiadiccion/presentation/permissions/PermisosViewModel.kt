package com.launcher.antiadiccion.presentation.permissions

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.launcher.antiadiccion.data.permissions.CapabilityGrantAction
import com.launcher.antiadiccion.data.permissions.CapabilityRepository
import com.launcher.antiadiccion.domain.permissions.CapabilityId

class PermisosViewModel(
    private val capabilityRepository: CapabilityRepository,
) : ViewModel() {
    private val _uiState = MutableLiveData<PermisosUiState>(PermisosUiState.Loading)
    val uiState: LiveData<PermisosUiState> = _uiState

    private val _grantAction = MutableLiveData<CapabilityGrantAction?>()
    val grantAction: LiveData<CapabilityGrantAction?> = _grantAction

    init {
        refrescarEstados()
    }

    fun refrescarEstados() {
        _uiState.value = try {
            PermisosUiState.Data(capabilityRepository.getCapabilities())
        } catch (_: RuntimeException) {
            PermisosUiState.Error
        }
    }

    fun solicitarPermiso(id: CapabilityId) {
        _grantAction.value = try {
            capabilityRepository.getGrantAction(id)
        } catch (_: RuntimeException) {
            _uiState.value = PermisosUiState.Error
            null
        }
    }

    fun consumirAccion() {
        _grantAction.value = null
    }
}
