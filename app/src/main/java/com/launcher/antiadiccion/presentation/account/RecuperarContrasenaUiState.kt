package com.launcher.antiadiccion.presentation.account

import com.launcher.antiadiccion.domain.account.ErrorCampo

enum class RecuperarEstado {
    VACIO,
    CON_DATOS,
    CARGANDO,
    ERROR,
    SIN_CONEXION,
    ENVIADO,
}

enum class RecuperarEvento {
    VOLVER_INICIO_SESION,
}

data class RecuperarContrasenaUiState(
    val estado: RecuperarEstado = RecuperarEstado.VACIO,
    val correo: String = "",
    val errorCorreo: ErrorCampo? = null,
)
