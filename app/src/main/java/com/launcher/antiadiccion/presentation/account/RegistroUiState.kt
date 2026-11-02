package com.launcher.antiadiccion.presentation.account

import com.launcher.antiadiccion.domain.account.CampoRegistro
import com.launcher.antiadiccion.domain.account.ErrorCampo
import com.launcher.antiadiccion.domain.account.Genero

enum class RegistroEstado {
    VACIO,
    CON_DATOS,
    CARGANDO,
    ERROR,
    SIN_CONEXION,
}

enum class UsernameEstado {
    DESCONOCIDO,
    COMPROBANDO,
    DISPONIBLE,
    NO_DISPONIBLE,
}

enum class RegistroEvento {
    IR_HOME,
    IR_INICIO_SESION,
}

data class RegistroUiState(
    val estado: RegistroEstado = RegistroEstado.VACIO,
    val nombre: String = "",
    val apellido: String = "",
    val username: String = "",
    val genero: Genero? = null,
    val pais: String = "",
    val fechaNacimiento: String = "",
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val contrasenaVisible: Boolean = false,
    val usernameEstado: UsernameEstado = UsernameEstado.DESCONOCIDO,
    val errores: Map<CampoRegistro, ErrorCampo> = emptyMap(),
    val errorGeneral: Boolean = false,
) {
    val enviando: Boolean get() = estado == RegistroEstado.CARGANDO

    // Datos personales y contraseñas nunca deben aparecer en logs ni mensajes de error.
    override fun toString(): String =
        "RegistroUiState(estado=$estado, usernameEstado=$usernameEstado, errores=${errores.keys}, datos=<ocultos>)"
}
