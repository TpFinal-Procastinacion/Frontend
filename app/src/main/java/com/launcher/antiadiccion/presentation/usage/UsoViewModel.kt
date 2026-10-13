package com.launcher.antiadiccion.presentation.usage

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.usage.UsoRepository
import com.launcher.antiadiccion.domain.usage.ResultadoConsultaUso
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class UsoViewModel(
    private val usoRepository: UsoRepository?,
) : ViewModel() {
    private val _uiState = MutableLiveData<UsoUiState>(UsoUiState.Loading)
    val uiState: LiveData<UsoUiState> = _uiState

    init {
        refrescar()
    }

    fun refrescar() {
        viewModelScope.launch {
            _uiState.value = UsoUiState.Loading
            val repository = usoRepository
            if (repository == null) {
                _uiState.value = UsoUiState.Error
                return@launch
            }
            _uiState.value = try {
                when (val result = repository.cargarResumen()) {
                    is ResultadoConsultaUso.Disponible -> UsoUiState.Data(result.resumen)
                    ResultadoConsultaUso.Vacio -> UsoUiState.Empty
                    ResultadoConsultaUso.SinPermiso -> UsoUiState.MissingPermission
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: IOException) {
                UsoUiState.Error
            } catch (_: IllegalArgumentException) {
                UsoUiState.Error
            }
        }
    }

    fun seleccionarApp(packageName: String) {
        require(packageName.isNotBlank())
        val current = _uiState.value as? UsoUiState.Data ?: return
        val selectedApp = current.resumen.apps.firstOrNull { it.app.packageName == packageName }
            ?: return
        _uiState.value = current.copy(appSeleccionada = selectedApp)
    }

    fun cerrarDetalleApp() {
        val current = _uiState.value as? UsoUiState.Data ?: return
        _uiState.value = current.copy(appSeleccionada = null)
    }
}
