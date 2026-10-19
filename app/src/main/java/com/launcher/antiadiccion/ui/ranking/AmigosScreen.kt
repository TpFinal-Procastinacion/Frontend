package com.launcher.antiadiccion.ui.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import com.launcher.antiadiccion.ui.components.LauncherGradientCard
import com.launcher.antiadiccion.ui.components.LauncherTag
import androidx.compose.ui.text.font.FontWeight
import com.launcher.antiadiccion.ui.components.LauncherPanel
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.ranking.EntradaRanking
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.presentation.ranking.AmigosAviso
import com.launcher.antiadiccion.presentation.ranking.AmigosUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun AmigosScreen(
    state: AmigosUiState,
    onRetry: () -> Unit,
    onSelectMetric: (MetricaRanking) -> Unit,
    onGenerateInvitation: () -> Unit,
    onJoinWithCode: (String) -> Unit,
    onChangeAlias: (String) -> Unit,
    onShareInvitation: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var groupCode by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LauncherTokens.Spacing.standard)
            .padding(bottom = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
    ) {
        LauncherGradientCard(
            brush = LauncherTokens.colors.challengeGradient,
            modifier = Modifier.padding(top = LauncherTokens.Spacing.large),
        ) {
            LauncherTag(text = stringResource(R.string.friends_eyebrow))
            Text(
                text = stringResource(R.string.friends_header_title),
                modifier = Modifier
                    .padding(top = LauncherTokens.Spacing.standard)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White,
            )
        }
        when (state) {
            AmigosUiState.Cargando -> {
                CircularProgressIndicator()
                Text(stringResource(R.string.friends_loading))
            }
            is AmigosUiState.SinConexion -> {
                Text(stringResource(R.string.friends_offline))
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
                InvitationForm(
                    groupCode = groupCode,
                    onGroupCodeChange = { groupCode = it },
                    alias = alias,
                    onAliasChange = { alias = it },
                    onJoin = { onJoinWithCode(groupCode) },
                    onCreate = onGenerateInvitation,
                    onSaveAlias = { onChangeAlias(alias) },
                )
                InvitationCode(state.codigoInvitacion, onShareInvitation)
            }
            is AmigosUiState.Error -> {
                Text(stringResource(R.string.friends_error))
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
                state.aviso
                    ?.takeUnless { it == AmigosAviso.GENERIC_ERROR }
                    ?.let { Notice(it) }
                InvitationForm(
                    groupCode = groupCode,
                    onGroupCodeChange = { groupCode = it },
                    alias = alias,
                    onAliasChange = { alias = it },
                    onJoin = { onJoinWithCode(groupCode) },
                    onCreate = onGenerateInvitation,
                    onSaveAlias = { onChangeAlias(alias) },
                )
                InvitationCode(state.codigoInvitacion, onShareInvitation)
            }
            is AmigosUiState.Vacio -> {
                Text(stringResource(R.string.friends_empty))
                state.aviso?.let { Notice(it) }
                InvitationForm(
                    groupCode = groupCode,
                    onGroupCodeChange = { groupCode = it },
                    alias = alias,
                    onAliasChange = { alias = it },
                    onJoin = { onJoinWithCode(groupCode) },
                    onCreate = onGenerateInvitation,
                    onSaveAlias = { onChangeAlias(alias) },
                )
                InvitationCode(state.codigoInvitacion, onShareInvitation)
            }
            is AmigosUiState.ConDatos -> {
                state.aviso?.let { Notice(it) }
                state.recompensaDelDia?.let { reward ->
                    LauncherPanel {
                        LauncherCard {
                            Text(
                                stringResource(R.string.friends_reward_title),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(stringResource(R.string.friends_reward_placeholder))
                            reward.ganador?.let { Text(it.alias) }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.friends_metric_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                    state.metricasDisponibles.forEach { metric ->
                        FilterChip(
                            selected = metric == state.metricaSeleccionada,
                            onClick = { onSelectMetric(metric) },
                            label = { Text(stringResource(metric.labelResource())) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                LauncherPanel(title = stringResource(R.string.friends_podium_title)) {
                    state.podio.forEach { entry -> RankingEntry(entry) }
                }
                LauncherPanel(title = stringResource(R.string.friends_ranking_title)) {
                    state.clasificacion.forEach { entry -> RankingEntry(entry) }
                }
                InvitationCode(state.codigoInvitacion, onShareInvitation)
                InvitationForm(
                    groupCode = groupCode,
                    onGroupCodeChange = { groupCode = it },
                    alias = alias,
                    onAliasChange = { alias = it },
                    onJoin = { onJoinWithCode(groupCode) },
                    onCreate = onGenerateInvitation,
                    onSaveAlias = { onChangeAlias(alias) },
                )
            }
        }
    }
}

@Composable
private fun InvitationForm(
    groupCode: String,
    onGroupCodeChange: (String) -> Unit,
    alias: String,
    onAliasChange: (String) -> Unit,
    onJoin: () -> Unit,
    onCreate: () -> Unit,
    onSaveAlias: () -> Unit,
) {
    LauncherCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
        ) {
            OutlinedTextField(
                value = groupCode,
                onValueChange = onGroupCodeChange,
                label = { Text(stringResource(R.string.friends_code_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Button(
                onClick = onJoin,
                enabled = groupCode.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.friends_join))
            }
            OutlinedTextField(
                value = alias,
                onValueChange = onAliasChange,
                label = { Text(stringResource(R.string.friends_alias_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            TextButton(
                onClick = onSaveAlias,
                enabled = alias.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.friends_save_alias))
            }
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.friends_create_invitation))
            }
        }
    }
}

@Composable
private fun InvitationCode(
    code: String?,
    onShare: (String) -> Unit,
) {
    if (code == null) return
    LauncherCard {
        Text(stringResource(R.string.friends_invitation_ready))
        Text(code, style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { onShare("antiadiccion://unirse/$code") }) {
            Text(stringResource(R.string.friends_share_invitation))
        }
    }
}

@Composable
private fun RankingEntry(entry: EntradaRanking) {
    val metricValue = entry.valor?.let { stringResource(R.string.friends_metric_value, it) }
        ?: stringResource(R.string.friends_unavailable)
    val description = stringResource(
        R.string.friends_entry_accessibility,
        entry.posicion,
        entry.perfil.alias,
        metricValue,
    )
    LauncherCard(
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.standard),
        ) {
            Text(
                text = stringResource(R.string.friends_position, entry.posicion),
                style = MaterialTheme.typography.titleMedium,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.perfil.alias, style = MaterialTheme.typography.titleMedium)
                if (entry.esPropia) Text(stringResource(R.string.friends_you))
            }
            Text(metricValue)
        }
    }
}

@Composable
private fun Notice(notice: AmigosAviso) {
    val resource = when (notice) {
        AmigosAviso.INVALID_GROUP_CODE -> R.string.friends_invalid_code
        AmigosAviso.INVALID_ALIAS -> R.string.friends_invalid_alias
        AmigosAviso.GROUP_FULL -> R.string.friends_group_full
        AmigosAviso.GROUP_LIMIT -> R.string.friends_group_limit
        AmigosAviso.NETWORK_ERROR -> R.string.friends_offline
        AmigosAviso.GENERIC_ERROR -> R.string.friends_error
    }
    Text(text = stringResource(resource), color = MaterialTheme.colorScheme.error)
}

private fun MetricaRanking.labelResource() = when (this) {
    MetricaRanking.MENOR_TIEMPO_USO -> R.string.friends_metric_usage
    MetricaRanking.MAS_TAREAS_COMPLETADAS -> R.string.friends_metric_tasks
    MetricaRanking.RACHA_LIMITES -> R.string.friends_metric_streak
}
