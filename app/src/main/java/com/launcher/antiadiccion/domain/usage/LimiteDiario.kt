package com.launcher.antiadiccion.domain.usage

sealed interface LimiteDiario {
    data object Bloqueada : LimiteDiario

    data class Limitada(val minutos: Int) : LimiteDiario {
        init {
            require(minutos >= 0)
        }
    }

    data object SinLimite : LimiteDiario
}
