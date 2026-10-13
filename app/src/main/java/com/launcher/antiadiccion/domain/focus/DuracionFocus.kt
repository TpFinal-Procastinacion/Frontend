package com.launcher.antiadiccion.domain.focus

data class DuracionFocus(val minutes: Int) {
    init {
        require(minutes > 0) { "minutes must be positive" }
    }
}
