package com.launcher.antiadiccion.presentation.account

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.OperationResult
import com.launcher.antiadiccion.domain.account.Secret
import com.launcher.antiadiccion.domain.account.Sesion

/**
 * Cuenta dentro de Ajustes. Nunca toca datos locales de uso, límites, horarios ni configuración
 * (FR-014): solo delega en el coordinador de cuenta.
 */
class CuentaViewModel(
    private val coordinator: AccountCoordinator,
) : ViewModel() {
    private enum class Dialogo { NINGUNO, CONFIRMAR, REAUTENTICAR }

    private val lock = Any()
    private var sesion: Sesion = coordinator.currentSesion()
    private var operacion: CuentaOperacion? = null
    private var dialogo = Dialogo.NINGUNO
    private var contrasenaIncorrecta = false
    private var aviso: CuentaAviso? = null
    private val _uiState = MutableLiveData<CuentaUiState>(derivar())
    val uiState: LiveData<CuentaUiState> = _uiState
    private val _eventos = MutableLiveData<EventoUnico<CuentaEvento>?>(null)
    val eventos: LiveData<EventoUnico<CuentaEvento>?> = _eventos
    private val subscription = coordinator.observeAccount { nueva ->
        synchronized(lock) {
            sesion = nueva
            if (!nueva.isActiva && nueva.estado == Sesion.Estado.SIN_SESION) {
                dialogo = Dialogo.NINGUNO
                aviso = null
            }
            publicar()
        }
    }

    fun irInicioSesion() {
        _eventos.postValue(EventoUnico(CuentaEvento.IR_INICIO_SESION))
    }

    fun cerrarSesion() {
        synchronized(lock) {
            if (operacion != null || !sesion.isActiva) return
            operacion = CuentaOperacion.CERRANDO_SESION
            aviso = null
            publicar()
        }
        coordinator.signOut().whenComplete { result, failure ->
            synchronized(lock) {
                operacion = null
                if (failure != null || !result.isSuccess) aviso = CuentaAviso.ERROR
                publicar()
            }
        }
    }

    fun solicitarEliminarCuenta() {
        synchronized(lock) {
            if (operacion != null || !sesion.isActiva) return
            dialogo = Dialogo.CONFIRMAR
            contrasenaIncorrecta = false
            aviso = null
            publicar()
        }
    }

    /** Solo se puede cancelar antes de que empiece a modificar datos. */
    fun cancelarEliminacion() {
        synchronized(lock) {
            if (operacion != null || sesion.estado == Sesion.Estado.ELIMINANDO) return
            dialogo = Dialogo.NINGUNO
            contrasenaIncorrecta = false
            publicar()
        }
    }

    fun confirmarEliminacion(contrasena: String) = eliminar(contrasena)

    fun reautenticar(contrasena: String) = eliminar(contrasena)

    fun reintentarEliminacion() {
        synchronized(lock) {
            if (operacion != null) return
            operacion = CuentaOperacion.ELIMINANDO
            aviso = null
            publicar()
        }
        coordinator.resumeOperation().whenComplete { result, failure -> finalizar(result, failure) }
    }

    private fun eliminar(contrasena: String) {
        if (contrasena.isEmpty()) {
            synchronized(lock) {
                contrasenaIncorrecta = true
                publicar()
            }
            return
        }
        val secret = Secret(contrasena)
        synchronized(lock) {
            if (operacion != null) return
            operacion = CuentaOperacion.ELIMINANDO
            contrasenaIncorrecta = false
            aviso = null
            publicar()
        }
        coordinator.deleteAccount(secret).whenComplete { result, failure -> finalizar(result, failure) }
    }

    private fun finalizar(result: OperationResult?, failure: Throwable?) {
        synchronized(lock) {
            operacion = null
            val error = when {
                failure != null -> AccountError.UNEXPECTED
                result == null || result.isSuccess -> null
                else -> result.error()
            }
            when (error) {
                null -> dialogo = Dialogo.NINGUNO
                AccountError.INVALID_CREDENTIALS -> {
                    contrasenaIncorrecta = true
                    if (dialogo == Dialogo.NINGUNO) dialogo = Dialogo.REAUTENTICAR
                }
                AccountError.REQUIRES_RECENT_LOGIN -> {
                    dialogo = Dialogo.REAUTENTICAR
                    contrasenaIncorrecta = false
                }
                AccountError.OFFLINE -> aviso = CuentaAviso.SIN_CONEXION
                else -> aviso = CuentaAviso.ERROR
            }
            publicar()
        }
    }

    fun consumirEvento(id: Long) {
        if (_eventos.value?.id == id) _eventos.value = null
    }

    private fun publicar() {
        _uiState.postValue(derivar())
    }

    private fun derivar(): CuentaUiState = when {
        operacion != null -> CuentaUiState.Cargando(operacion!!)
        sesion.estado == Sesion.Estado.ELIMINANDO -> CuentaUiState.Eliminando(aviso)
        sesion.estado == Sesion.Estado.REQUIERE_REAUTENTICACION || dialogo == Dialogo.REAUTENTICAR ->
            CuentaUiState.ReautenticacionRequerida(contrasenaIncorrecta)
        dialogo == Dialogo.CONFIRMAR -> CuentaUiState.ConfirmacionEliminar(contrasenaIncorrecta)
        sesion.isActiva -> CuentaUiState.ConDatos(
            nombre = sesion.nombre().orEmpty(),
            username = sesion.username().orEmpty(),
            aviso = aviso,
        )
        sesion.estado == Sesion.Estado.AUTENTICANDO ||
            sesion.estado == Sesion.Estado.PREPARANDO_PERFIL -> CuentaUiState.Cargando(CuentaOperacion.PREPARANDO)
        else -> CuentaUiState.SinSesion
    }

    override fun onCleared() {
        subscription.cancel()
        super.onCleared()
    }
}
