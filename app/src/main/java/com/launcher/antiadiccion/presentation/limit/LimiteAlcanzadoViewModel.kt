package com.launcher.antiadiccion.presentation.limit

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.usage.LimiteAlcanzadoRepository
import kotlinx.coroutines.Job
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

sealed interface LimiteAlcanzadoNavigationAction {
    data object Close : LimiteAlcanzadoNavigationAction
    data class OpenAlternative(val packageName: String) : LimiteAlcanzadoNavigationAction
}

class LimiteAlcanzadoViewModel(
    private val repository: LimiteAlcanzadoRepository?,
) : ViewModel() {
    private val _uiState =
        MutableLiveData<LimiteAlcanzadoUiState>(LimiteAlcanzadoUiState.Loading)
    val uiState: LiveData<LimiteAlcanzadoUiState> = _uiState
    private val _navigationAction = MutableLiveData<LimiteAlcanzadoNavigationAction?>(null)
    val navigationAction: LiveData<LimiteAlcanzadoNavigationAction?> = _navigationAction
    private var packageName: String? = null
    private var loadJob: Job? = null
    private var emergencyJob: Job? = null

    fun cargar(packageName: String) {
        loadJob?.cancel()
        emergencyJob?.cancel()
        this.packageName = packageName
        if (packageName.isBlank()) {
            _uiState.value = LimiteAlcanzadoUiState.Error
            return
        }
        val repository = repository
        if (repository == null) {
            _uiState.value = LimiteAlcanzadoUiState.Error
            return
        }
        loadJob = viewModelScope.launch {
            _uiState.value = LimiteAlcanzadoUiState.Loading
            _uiState.value = try {
                repository.cargarBloqueo(packageName).let { bloqueo ->
                    LimiteAlcanzadoUiState.Data(
                        limite = bloqueo.limite,
                        app = bloqueo.app,
                        causasBloqueo = bloqueo.causas,
                        prioridadMostrada = bloqueo.prioridadMostrada,
                        remainingSeconds = bloqueo.remainingSeconds,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                LimiteAlcanzadoUiState.Error
            } catch (_: IllegalArgumentException) {
                LimiteAlcanzadoUiState.Error
            }
        }
    }

    fun reintentar() {
        cargar(packageName.orEmpty())
    }

    fun solicitarEmergencia() {
        val current = _uiState.value as? LimiteAlcanzadoUiState.Data ?: return
        if (current.limite?.emergenciaDisponible != true || current.emergenciaEnProceso) return
        _uiState.value = current.copy(confirmacionVisible = true, errorEmergencia = false)
    }

    fun confirmarEmergencia() {
        val current = _uiState.value as? LimiteAlcanzadoUiState.Data ?: return
        if (!current.confirmacionVisible || current.emergenciaEnProceso) return
        val packageToUpdate = packageName ?: return
        val repository = repository
        if (repository == null) {
            _uiState.value = current.copy(
                confirmacionVisible = false,
                emergenciaEnProceso = false,
                errorEmergencia = true,
            )
            return
        }
        _uiState.value = current.copy(
            confirmacionVisible = false,
            emergenciaEnProceso = true,
            errorEmergencia = false,
        )
        emergencyJob = viewModelScope.launch {
            try {
                val grantedMinutes = repository.concederMinutosExtra(packageToUpdate)
                require(grantedMinutes > 0)
                updateData {
                    it.copy(
                        emergenciaEnProceso = false,
                        minutosExtraConcedidos = grantedMinutes,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                updateData {
                    it.copy(
                        confirmacionVisible = false,
                        emergenciaEnProceso = false,
                        errorEmergencia = true,
                    )
                }
            } catch (_: IllegalArgumentException) {
                updateData {
                    it.copy(
                        confirmacionVisible = false,
                        emergenciaEnProceso = false,
                        errorEmergencia = true,
                    )
                }
            }
        }
    }

    fun cancelarEmergencia() {
        updateData { it.copy(confirmacionVisible = false) }
    }

    fun cerrar() {
        _navigationAction.value = LimiteAlcanzadoNavigationAction.Close
    }

    fun abrirAlternativa(packageName: String) {
        require(packageName.isNotBlank())
        _navigationAction.value = LimiteAlcanzadoNavigationAction.OpenAlternative(packageName)
    }

    fun consumirAccionNavegacion() {
        _navigationAction.value = null
    }

    private fun updateData(
        transform: (LimiteAlcanzadoUiState.Data) -> LimiteAlcanzadoUiState.Data,
    ) {
        val current = _uiState.value as? LimiteAlcanzadoUiState.Data ?: return
        _uiState.value = transform(current)
    }
}
