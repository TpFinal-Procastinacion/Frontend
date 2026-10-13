package com.launcher.antiadiccion.ui.limit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.CausaBloqueoApp
import com.launcher.antiadiccion.presentation.limit.LimiteAlcanzadoUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import java.text.NumberFormat

@Composable
fun LimiteAlcanzadoScreen(
    state: LimiteAlcanzadoUiState,
    onRetry: () -> Unit,
    onRequestEmergency: () -> Unit,
    onConfirmEmergency: () -> Unit,
    onCancelEmergency: () -> Unit,
    onClose: () -> Unit,
    onOpenAlternative: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        LimiteAlcanzadoUiState.Loading -> LimitMessage(
            message = stringResource(R.string.limit_loading),
            modifier = modifier,
        )
        LimiteAlcanzadoUiState.Error -> LimitMessage(
            message = stringResource(R.string.limit_error),
            modifier = modifier,
            retryLabel = stringResource(R.string.retry),
            onRetry = onRetry,
            closeLabel = stringResource(R.string.close),
            onClose = onClose,
        )
        is LimiteAlcanzadoUiState.Data -> LimitContent(
            state = state,
            onRequestEmergency = onRequestEmergency,
            onConfirmEmergency = onConfirmEmergency,
            onCancelEmergency = onCancelEmergency,
            onClose = onClose,
            onOpenAlternative = onOpenAlternative,
            modifier = modifier,
        )
    }
}

@Composable
private fun LimitContent(
    state: LimiteAlcanzadoUiState.Data,
    onRequestEmergency: () -> Unit,
    onConfirmEmergency: () -> Unit,
    onCancelEmergency: () -> Unit,
    onClose: () -> Unit,
    onOpenAlternative: (String) -> Unit,
    modifier: Modifier,
) {
    val usage = state.limite
    val isFocusPrimary = state.prioridadMostrada == CausaBloqueoApp.ModoFocus
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
    ) {
        Text(
            text = stringResource(
                if (isFocusPrimary) R.string.focus_block_title else R.string.limit_title,
            ),
            style = MaterialTheme.typography.headlineSmall,
        )
        LauncherCard {
            Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                ) {
                    Text(
                        text = state.app.displayName.take(1),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.semantics {
                            contentDescription = state.app.displayName
                        },
                    )
                    Text(
                        text = state.app.displayName,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (isFocusPrimary) {
                    Text(stringResource(R.string.focus_block_active))
                    Text(
                        stringResource(
                            R.string.focus_block_remaining,
                            formatRemainingTime(state.remainingSeconds ?: 0),
                        ),
                    )
                } else if (usage != null) {
                    Text(
                        text = stringResource(
                            R.string.limit_usage_today,
                            formatUsageDuration(usage.minutosUsados),
                        ),
                    )
                    val percentage = formatPercentage(usage.porcentajeConsumido)
                    val progressDescription = stringResource(
                        R.string.limit_progress_description,
                        usage.app.displayName,
                        stringResource(R.string.usage_percent, percentage),
                    )
                    LinearProgressIndicator(
                        progress = { (usage.porcentajeConsumido / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = progressDescription
                            },
                    )
                    Text(text = stringResource(R.string.usage_percent, percentage))
                    Text(text = usage.mensaje)
                }
            }
        }
        if (usage?.alternativas?.isNotEmpty() == true) {
            Text(
                text = stringResource(R.string.limit_alternatives_title),
                style = MaterialTheme.typography.titleMedium,
            )
            for (alternative in usage.alternativas) {
                AlternativeRow(
                    app = alternative,
                    onClick = { onOpenAlternative(alternative.packageName) },
                )
            }
        }
        if (usage != null) {
            when {
                state.errorEmergencia -> {
                    Text(stringResource(R.string.limit_emergency_error))
                    if (usage.emergenciaDisponible) {
                        Button(onClick = onRequestEmergency) {
                            Text(stringResource(R.string.limit_emergency_action))
                        }
                    }
                }
                state.emergenciaEnProceso -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.limit_emergency_in_progress))
                    }
                }
                state.minutosExtraConcedidos != null -> Text(
                    stringResource(
                        R.string.limit_emergency_granted,
                        state.minutosExtraConcedidos,
                    ),
                )
                usage.emergenciaDisponible -> Button(onClick = onRequestEmergency) {
                    Text(stringResource(R.string.limit_emergency_action))
                }
                else -> Text(stringResource(R.string.limit_emergency_unavailable))
            }
        }
        TextButton(onClick = onClose) {
            Text(stringResource(R.string.limit_close))
        }

    }

    if (state.confirmacionVisible) {
        AlertDialog(
            onDismissRequest = onCancelEmergency,
            title = { Text(stringResource(R.string.limit_emergency_confirm_title)) },
            text = { Text(stringResource(R.string.limit_emergency_confirm_message)) },
            confirmButton = {
                Button(
                    enabled = !state.emergenciaEnProceso,
                    onClick = onConfirmEmergency,
                ) {
                    Text(stringResource(R.string.limit_emergency_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelEmergency) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun formatRemainingTime(remainingSeconds: Long): String {
    val totalMinutes = (remainingSeconds + 59) / 60
    return if (totalMinutes == 1L) {
        stringResource(R.string.focus_duration_one_minute)
    } else {
        stringResource(R.string.focus_duration_minutes, totalMinutes)
    }
}

@Composable
private fun AlternativeRow(
    app: AppInstalada,
    onClick: () -> Unit,
) {
    val description = stringResource(
        R.string.limit_alternative_description,
        app.displayName,
    )
    LauncherCard(
        modifier = Modifier.semantics {
            contentDescription = description
        },
        onClick = onClick,
    ) {
        Text(text = app.displayName)
    }
}

@Composable
private fun LimitMessage(
    message: String,
    modifier: Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    closeLabel: String? = null,
    onClose: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, textAlign = TextAlign.Center)
        if (retryLabel != null && onRetry != null) {
            Button(onClick = onRetry) {
                Text(retryLabel)
            }
        }
        if (closeLabel != null && onClose != null) {
            TextButton(onClick = onClose) {
                Text(closeLabel)
            }
        }
    }
}

@Composable
private fun formatUsageDuration(minutes: Int): String =
    if (minutes >= 60) {
        stringResource(
            R.string.usage_duration_hours_minutes,
            minutes / 60,
            minutes % 60,
        )
    } else {
        stringResource(R.string.usage_duration_minutes, minutes)
    }

@Composable
private fun formatPercentage(value: Float): String {
    val locale = LocalConfiguration.current.locales[0]
    return NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }.format(value)
}
