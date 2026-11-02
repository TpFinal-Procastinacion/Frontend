package com.launcher.antiadiccion.presentation.account

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.RegistrationValidator

class RecuperarContrasenaViewModel(
    private val coordinator: AccountCoordinator,
) : ViewModel() {
    private val lock = Any()
    private var state = RecuperarContrasenaUiState()
    private val _uiState = MutableLiveData(state)
    val uiState: LiveData<RecuperarContrasenaUiState> = _uiState
    private val _eventos = MutableLiveData<EventoUnico<RecuperarEvento>?>(null)
    val eventos: LiveData<EventoUnico<RecuperarEvento>?> = _eventos

    fun cambiarCorreo(valor: String) {
        synchronized(lock) {
            if (state.estado == RecuperarEstado.CARGANDO) return
            state = RecuperarContrasenaUiState(
                estado = if (valor.isEmpty()) RecuperarEstado.VACIO else RecuperarEstado.CON_DATOS,
                correo = valor,
            )
            _uiState.postValue(state)
        }
    }

    fun solicitarRecuperacion() {
        val correo: String
        synchronized(lock) {
            if (state.estado == RecuperarEstado.CARGANDO) return
            val error = RegistrationValidator.validarCorreo(state.correo)
            if (error != null) {
                state = state.copy(estado = RecuperarEstado.CON_DATOS, errorCorreo = error)
                _uiState.postValue(state)
                return
            }
            correo = state.correo.trim()
            state = state.copy(estado = RecuperarEstado.CARGANDO, errorCorreo = null)
            _uiState.postValue(state)
        }
        coordinator.requestPasswordReset(correo).whenComplete { result, failure ->
            val error = when {
                failure != null -> AccountError.UNEXPECTED
                result.isSuccess -> null
                else -> result.error()
            }
            synchronized(lock) {
                state = state.copy(
                    estado = when (error) {
                        null -> RecuperarEstado.ENVIADO
                        AccountError.OFFLINE -> RecuperarEstado.SIN_CONEXION
                        else -> RecuperarEstado.ERROR
                    },
                )
                _uiState.postValue(state)
            }
        }
    }

    fun volverInicioSesion() {
        _eventos.postValue(EventoUnico(RecuperarEvento.VOLVER_INICIO_SESION))
    }

    fun consumirEvento(id: Long) {
        if (_eventos.value?.id == id) _eventos.value = null
    }
}
