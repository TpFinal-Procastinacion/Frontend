package com.launcher.antiadiccion.ui.ranking

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.EntradaRanking
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.domain.ranking.PerfilAmigo
import com.launcher.antiadiccion.domain.ranking.RecompensaDia
import com.launcher.antiadiccion.presentation.ranking.AmigosUiState
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Preview
@Composable
private fun AmigosLoadingPreview() = AmigosPreview(AmigosUiState.Cargando)

@Preview
@Composable
private fun AmigosSignedOutPreview() = AmigosPreview(AmigosUiState.SinSesion)

@Preview
@Composable
private fun AmigosEmptyPreview() = AmigosPreview(AmigosUiState.Vacio(null, null))

@Preview
@Composable
private fun AmigosErrorPreview() =
    AmigosPreview(AmigosUiState.Error(codigoInvitacion = null))

@Preview
@Composable
private fun AmigosOfflinePreview() = AmigosPreview(AmigosUiState.SinConexion(null))

@Preview
@Composable
private fun AmigosDataPreview() {
    val profiles = listOf(
        PerfilAmigo("own", "Tú", AgregadosMiembro(900_000, 3, 5), "2026-10-14"),
        PerfilAmigo("friend", "Amigo", AgregadosMiembro(1_200_000, 2, 2), "2026-10-14"),
    )
    val ranking = profiles.mapIndexed { index, profile ->
        EntradaRanking(profile, profile.agregados.tiempoUsoMs, index + 1, profile.uid == "own")
    }
    AmigosPreview(
        AmigosUiState.ConDatos(
            metricaSeleccionada = MetricaRanking.MENOR_TIEMPO_USO,
            metricasDisponibles = MetricaRanking.entries,
            podio = ranking,
            recompensaDelDia = RecompensaDia("friends_daily_reward_placeholder", profiles.first()),
            clasificacion = ranking,
            codigoInvitacion = "ABCDEFGHJK",
            aviso = null,
        ),
    )
}

@Composable
private fun AmigosPreview(state: AmigosUiState) {
    LauncherTheme {
        AmigosScreen(
            state = state,
            onRetry = {},
            onSelectMetric = {},
            onGenerateInvitation = {},
            onJoinWithCode = {},
            onShareInvitation = {},
        )
    }
}
