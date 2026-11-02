package com.launcher.antiadiccion.presentation.account

enum class CuentaOperacion {
    PREPARANDO,
    CERRANDO_SESION,
    ELIMINANDO,
}

enum class CuentaAviso {
    ERROR,
    SIN_CONEXION,
}

/** Sección "Cuenta" de AjustesScreen. */
sealed interface CuentaUiState {
    data object SinSesion : CuentaUiState

    data class ConDatos(
        val nombre: String,
        val username: String,
        val aviso: CuentaAviso? = null,
    ) : CuentaUiState

    data class Cargando(val operacion: CuentaOperacion) : CuentaUiState

    data class ConfirmacionEliminar(val contrasenaIncorrecta: Boolean = false) : CuentaUiState

    /** Borrado interrumpido: las funciones online están en pausa hasta completarlo. */
    data class Eliminando(val aviso: CuentaAviso? = null) : CuentaUiState

    data class ReautenticacionRequerida(val contrasenaIncorrecta: Boolean = false) : CuentaUiState
}

enum class CuentaEvento {
    IR_INICIO_SESION,
}
