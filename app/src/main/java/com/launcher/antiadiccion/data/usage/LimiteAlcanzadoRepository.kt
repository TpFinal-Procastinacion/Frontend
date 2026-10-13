package com.launcher.antiadiccion.data.usage

import com.launcher.antiadiccion.domain.focus.BloqueoApp
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.domain.usage.LimiteAlcanzado

interface LimiteAlcanzadoRepository {
    suspend fun cargar(packageName: String): LimiteAlcanzado

    suspend fun cargarBloqueo(packageName: String): BloqueoApp {
        val limite = cargar(packageName)
        return BloqueoApp(
            app = limite.app,
            limite = limite,
            causas = setOf(CausaBloqueoApp.LimiteDiario),
            prioridadMostrada = CausaBloqueoApp.LimiteDiario,
            remainingSeconds = null,
        )
    }

    suspend fun concederMinutosExtra(packageName: String): Int
}
