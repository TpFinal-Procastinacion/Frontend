package com.launcher.antiadiccion.presentation.account

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.domain.account.RegistrationValidator
import com.launcher.antiadiccion.domain.account.Secret

class InicioSesionViewModel(
    private val coordinator: AccountCoordinator,
) : ViewModel() {
    private val lock = Any()
    private var state = InicioSesionUiState()
    private val _uiState = MutableLiveData(state)
    val uiState: LiveData<InicioSesionUiState> = _uiState
    private val _eventos = MutableLiveData<EventoUnico<InicioSesionEvento>?>(null)
    val eventos: LiveData<EventoUnico<InicioSesionEvento>?> = _eventos

    fun cambiarCorreo(valor: String) = update {
        copy(correo = valor, errorCorreo = null, mensaje = null, estado = estadoEditable(valor, contrasena))
    }

    fun cambiarContrasena(valor: String) = update {
        copy(contrasena = valor, errorContrasena = null, mensaje = null, estado = estadoEditable(correo, valor))
    }

    fun alternarMostrarContrasena() = update { copy(contrasenaVisible = !contrasenaVisible) }

    fun iniciarSesion() {
        val secret: Secret
        val correo: String
        synchronized(lock) {
            if (state.enviando) return
            val errorCorreo = RegistrationValidator.validarCorreo(state.correo)
            val errorContrasena = if (state.contrasena.isEmpty()) ErrorCampo.VACIO else null
            if (errorCorreo != null || errorContrasena != null) {
                state = state.copy(
                    estado = InicioSesionEstado.CON_DATOS,
                    errorCorreo = errorCorreo,
                    errorContrasena = errorContrasena,
                )
                _uiState.postValue(state)
                return
            }
            correo = state.correo.trim()
            secret = Secret(state.contrasena)
            state = state.copy(estado = InicioSesionEstado.CARGANDO, mensaje = null)
            _uiState.postValue(state)
        }
        coordinator.signIn(correo, secret).whenComplete { result, failure ->
            val error = when {
                failure != null -> AccountError.UNEXPECTED
                result.isSuccess -> null
                else -> result.error()
            }
            synchronized(lock) {
                if (error == null) {
                    state = state.copy(estado = InicioSesionEstado.CON_DATOS, contrasena = "")
                    _uiState.postValue(state)
                    _eventos.postValue(EventoUnico(InicioSesionEvento.IR_HOME))
                } else {
                    state = state.copy(
                        estado = if (error == AccountError.OFFLINE) {
                            InicioSesionEstado.SIN_CONEXION
                        } else {
                            InicioSesionEstado.ERROR
                        },
                        mensaje = mensajePara(error),
                    )
                    _uiState.postValue(state)
                }
            }
        }
    }

    fun irRegistro() = emitir(InicioSesionEvento.IR_REGISTRO)

    fun irRecuperacion() = emitir(InicioSesionEvento.IR_RECUPERACION)

    fun continuarSinCuenta() = emitir(InicioSesionEvento.IR_HOME)

    fun consumirEvento(id: Long) {
        if (_eventos.value?.id == id) _eventos.value = null
    }

    private fun emitir(evento: InicioSesionEvento) {
        _eventos.postValue(EventoUnico(evento))
    }

    private fun estadoEditable(correo: String, contrasena: String) =
        if (correo.isEmpty() && contrasena.isEmpty()) InicioSesionEstado.VACIO else InicioSesionEstado.CON_DATOS

    private fun mensajePara(error: AccountError) = when (error) {
        AccountError.RATE_LIMITED -> InicioSesionMensaje.LIMITE_INTENTOS
        AccountError.PROFILE_INCOMPLETE -> InicioSesionMensaje.PERFIL_INCOMPLETO
        AccountError.DELETION_IN_PROGRESS -> InicioSesionMensaje.CUENTA_ELIMINANDO
        AccountError.OFFLINE -> null
        AccountError.INVALID_CREDENTIALS, AccountError.FIELD_INVALID -> InicioSesionMensaje.CREDENCIALES
        else -> InicioSesionMensaje.GENERICO
    }

    private fun update(block: InicioSesionUiState.() -> InicioSesionUiState) {
        synchronized(lock) {
            if (state.enviando) return
            state = state.block()
            _uiState.postValue(state)
        }
    }
}
