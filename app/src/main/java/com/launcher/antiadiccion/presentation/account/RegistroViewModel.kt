package com.launcher.antiadiccion.presentation.account

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.Availability
import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.RegistrationDraft
import com.launcher.antiadiccion.domain.account.RegistrationForm
import com.launcher.antiadiccion.domain.account.RegistrationValidator
import com.launcher.antiadiccion.domain.account.Secret
import com.launcher.antiadiccion.domain.account.Username
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeParseException

class RegistroViewModel(
    private val coordinator: AccountCoordinator,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val lock = Any()
    private var state = RegistroUiState()
    private var intentoDeEnvio = false
    private val tocados = mutableSetOf<CampoRegistro>()
    private var usernameConsulta = 0L
    private val _uiState = MutableLiveData(state)
    val uiState: LiveData<RegistroUiState> = _uiState
    private val _eventos = MutableLiveData<EventoUnico<RegistroEvento>?>(null)
    val eventos: LiveData<EventoUnico<RegistroEvento>?> = _eventos

    fun editarCampo(campo: CampoRegistro, valor: String) {
        mutate {
            tocados += campo
            when (campo) {
                CampoRegistro.NOMBRE -> copy(nombre = valor)
                CampoRegistro.APELLIDO -> copy(apellido = valor)
                CampoRegistro.USERNAME -> {
                    usernameConsulta++
                    copy(username = valor, usernameEstado = UsernameEstado.DESCONOCIDO)
                }
                CampoRegistro.PAIS -> copy(pais = valor)
                CampoRegistro.FECHA_NACIMIENTO -> copy(fechaNacimiento = valor)
                CampoRegistro.CORREO -> copy(correo = valor)
                CampoRegistro.CONTRASENA -> copy(contrasena = valor)
                CampoRegistro.CONFIRMACION -> copy(confirmacion = valor)
                CampoRegistro.GENERO -> this
            }
        }
    }

    fun elegirGenero(genero: Genero) = mutate {
        tocados += CampoRegistro.GENERO
        copy(genero = genero)
    }

    fun elegirPais(codigo: String) = mutate {
        tocados += CampoRegistro.PAIS
        copy(pais = codigo)
    }

    fun elegirFecha(fecha: LocalDate) = editarCampo(CampoRegistro.FECHA_NACIMIENTO, fecha.toString())

    fun alternarMostrarContrasena() = mutate { copy(contrasenaVisible = !contrasenaVisible) }

    fun comprobarUsername() {
        val consulta: Long
        val username: String
        synchronized(lock) {
            if (state.enviando || RegistrationValidator.validarUsername(state.username) != null) return
            consulta = ++usernameConsulta
            username = Username.normalizar(state.username)
            state = state.copy(usernameEstado = UsernameEstado.COMPROBANDO)
            _uiState.postValue(state)
        }
        coordinator.checkUsername(username).whenComplete { result, failure ->
            synchronized(lock) {
                if (consulta != usernameConsulta) return@synchronized
                val estado = when {
                    failure != null -> UsernameEstado.DESCONOCIDO
                    result == Availability.AVAILABLE -> UsernameEstado.DISPONIBLE
                    result == Availability.UNAVAILABLE -> UsernameEstado.NO_DISPONIBLE
                    else -> UsernameEstado.DESCONOCIDO
                }
                state = state.copy(usernameEstado = estado)
                publish()
            }
        }
    }

    fun registrarse() {
        val draft: RegistrationDraft
        val correo: String
        val secret: Secret
        synchronized(lock) {
            if (state.enviando) return
            intentoDeEnvio = true
            val errores = validarTodo(state)
            if (errores.isNotEmpty()) {
                state = state.copy(errores = errores, estado = RegistroEstado.CON_DATOS, errorGeneral = false)
                _uiState.postValue(state)
                return
            }
            draft = RegistrationDraft(
                state.nombre.trim(),
                state.apellido.trim(),
                Username.normalizar(state.username),
                requireNotNull(state.genero),
                state.pais.trim(),
                LocalDate.parse(state.fechaNacimiento.trim()),
            )
            correo = state.correo.trim()
            secret = Secret(state.contrasena)
            state = state.copy(estado = RegistroEstado.CARGANDO, errores = emptyMap(), errorGeneral = false)
            _uiState.postValue(state)
        }
        coordinator.register(draft, correo, secret).whenComplete { result, failure ->
            val error = when {
                failure != null -> AccountError.UNEXPECTED
                result.isSuccess -> null
                else -> result.error()
            }
            synchronized(lock) {
                when (error) {
                    null -> {
                        state = state.copy(
                            estado = RegistroEstado.CON_DATOS,
                            contrasena = "",
                            confirmacion = "",
                        )
                        _uiState.postValue(state)
                        _eventos.postValue(EventoUnico(RegistroEvento.IR_HOME))
                    }
                    AccountError.USERNAME_UNAVAILABLE -> {
                        state = state.copy(
                            estado = RegistroEstado.CON_DATOS,
                            usernameEstado = UsernameEstado.NO_DISPONIBLE,
                            errores = mapOf(CampoRegistro.USERNAME to ErrorCampo.USERNAME_NO_DISPONIBLE),
                        )
                        _uiState.postValue(state)
                    }
                    AccountError.OFFLINE -> {
                        state = state.copy(estado = RegistroEstado.SIN_CONEXION)
                        _uiState.postValue(state)
                    }
                    else -> {
                        // Mensaje neutro: no revela si el correo ya tenía cuenta.
                        state = state.copy(estado = RegistroEstado.ERROR, errorGeneral = true)
                        _uiState.postValue(state)
                    }
                }
            }
        }
    }

    fun irInicioSesion() {
        _eventos.postValue(EventoUnico(RegistroEvento.IR_INICIO_SESION))
    }

    fun consumirEvento(id: Long) {
        if (_eventos.value?.id == id) _eventos.value = null
    }

    private fun mutate(block: RegistroUiState.() -> RegistroUiState) {
        synchronized(lock) {
            if (state.enviando) return
            state = state.block().copy(estado = RegistroEstado.CON_DATOS, errorGeneral = false)
            publish()
        }
    }

    private fun publish() {
        val visibles = validarTodo(state).filterKeys { intentoDeEnvio || it in tocados }
        val conUsername = if (state.usernameEstado == UsernameEstado.NO_DISPONIBLE &&
            CampoRegistro.USERNAME !in visibles
        ) {
            visibles + (CampoRegistro.USERNAME to ErrorCampo.USERNAME_NO_DISPONIBLE)
        } else {
            visibles
        }
        state = state.copy(errores = conUsername)
        _uiState.postValue(state)
    }

    private fun validarTodo(actual: RegistroUiState): Map<CampoRegistro, ErrorCampo> {
        val fecha = parsearFecha(actual.fechaNacimiento)
        val errores = RegistrationValidator.validar(
            RegistrationForm(
                actual.nombre,
                actual.apellido,
                actual.username,
                actual.genero,
                actual.pais,
                fecha,
                actual.correo,
                actual.contrasena,
                actual.confirmacion,
            ),
            clock,
        ).toMutableMap()
        if (fecha == null && actual.fechaNacimiento.isNotBlank()) {
            errores[CampoRegistro.FECHA_NACIMIENTO] = ErrorCampo.FECHA_INVALIDA
        }
        return errores
    }

    private fun parsearFecha(texto: String): LocalDate? = try {
        if (texto.isBlank()) null else LocalDate.parse(texto.trim())
    } catch (_: DateTimeParseException) {
        null
    }
}
