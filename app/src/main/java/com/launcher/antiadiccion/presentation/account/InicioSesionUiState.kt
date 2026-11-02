package com.launcher.antiadiccion.presentation.account

import com.launcher.antiadiccion.domain.account.ErrorCampo

enum class InicioSesionEstado {
    VACIO,
    CON_DATOS,
    CARGANDO,
    ERROR,
    SIN_CONEXION,
}

enum class InicioSesionMensaje {
    CREDENCIALES,
    LIMITE_INTENTOS,
    PERFIL_INCOMPLETO,
    CUENTA_ELIMINANDO,
    GENERICO,
}

enum class InicioSesionEvento {
    IR_HOME,
    IR_REGISTRO,
    IR_RECUPERACION,
}

data class InicioSesionUiState(
    val estado: InicioSesionEstado = InicioSesionEstado.VACIO,
    val correo: String = "",
    val contrasena: String = "",
    val contrasenaVisible: Boolean = false,
    val errorCorreo: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val mensaje: InicioSesionMensaje? = null,
    val puedeContinuarSinCuenta: Boolean = true,
) {
    val enviando: Boolean get() = estado == InicioSesionEstado.CARGANDO

    // La contraseña nunca debe aparecer en logs ni mensajes de error.
    override fun toString(): String =
        "InicioSesionUiState(estado=$estado, correo=<oculto>, contrasena=<oculta>, mensaje=$mensaje)"
}
