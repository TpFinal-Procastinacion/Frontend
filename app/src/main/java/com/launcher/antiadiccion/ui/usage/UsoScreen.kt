package com.launcher.antiadiccion.ui.usage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import com.launcher.antiadiccion.ui.components.LauncherPanel
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.usage.LimiteDiario
import com.launcher.antiadiccion.domain.usage.UsoApp
import com.launcher.antiadiccion.presentation.usage.UsoUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun UsoScreen(
    state: UsoUiState,
    onRefresh: () -> Unit,
    onSelectApp: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onCloseAppDetails: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (state) {
        UsoUiState.Loading -> UsageMessage(
            message = stringResource(R.string.usage_loading),
            modifier = modifier,
        )
        UsoUiState.Empty -> UsageMessage(
            message = stringResource(R.string.usage_empty),
            modifier = modifier,
        )
        UsoUiState.Error -> UsageMessage(
            message = stringResource(R.string.usage_error),
            actionLabel = stringResource(R.string.retry),
            onAction = onRefresh,
            modifier = modifier,
        )
        UsoUiState.MissingPermission -> UsageMessage(
            message = stringResource(R.string.usage_permission_missing),
            actionLabel = stringResource(R.string.usage_open_permissions),
            onAction = onOpenPermissions,
            modifier = modifier,
        )
        is UsoUiState.Data -> UsageContent(
            state = state,
            onRefresh = onRefresh,
            onSelectApp = onSelectApp,
            onCloseAppDetails = onCloseAppDetails,
            modifier = modifier,
        )
    }
}

@Composable
private fun UsageContent(
    state: UsoUiState.Data,
    onRefresh: () -> Unit,
    onSelectApp: (String) -> Unit,
    onCloseAppDetails: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LauncherTokens.Spacing.standard)
            .padding(bottom = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
    ) {
        LauncherScreenHeader(
            title = stringResource(R.string.usage_title),
            eyebrow = stringResource(R.string.usage_eyebrow),
        )
        LauncherPanel {
            LauncherCard {
                Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.xSmall)) {
                    Text(
                        text = stringResource(R.string.usage_today_total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatUsageDuration(state.resumen.minutosTotalesHoy),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = formatDifference(state.resumen.variacionRespectoAyer),
                        style = MaterialTheme.typography.labelMedium,
                        color = LauncherTokens.colors.mint,
                    )
                }
            }
        }
        LauncherPanel {
            LauncherCard {
                Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                    Text(
                        text = stringResource(R.string.usage_weekly_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    UsoChart(
                        days = state.resumen.ultimosSieteDias,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        LauncherPanel(title = stringResource(R.string.usage_apps_title)) {
            if (state.resumen.apps.isEmpty()) {
                Text(text = stringResource(R.string.usage_no_limited_apps))
            } else {
                for (appUsage in state.resumen.apps) {
                    UsageAppCard(
                        usage = appUsage,
                        onClick = { onSelectApp(appUsage.app.packageName) },
                    )
                }
            }
        }
        TextButton(onClick = onRefresh) {
            Text(text = stringResource(R.string.usage_refresh))
        }
    }

    if (state.appSeleccionada != null) {
        AppUsageDetails(
            usage = state.appSeleccionada,
            onDismiss = onCloseAppDetails,
        )
    }
}

@Composable
private fun UsageAppCard(
    usage: UsoApp,
    onClick: () -> Unit,
) {
    val percentage = formatPercentage(usage.porcentajeConsumido)
    val percentageWithUnit = stringResource(R.string.usage_percent, percentage)
    val progressDescription = stringResource(
        R.string.usage_app_progress_description,
        usage.app.displayName,
        percentageWithUnit,
    )
    LauncherCard(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = progressDescription
        },
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
            ) {
                Text(
                    text = usage.app.displayName.take(1),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .size(39.dp)
                        .background(LauncherTokens.colors.softBlue, RoundedCornerShape(13.dp))
                        .wrapContentSize(Alignment.Center)
                        .semantics { contentDescription = usage.app.displayName },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = usage.app.displayName,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(text = formatUsageDuration(usage.minutosUsados))
                }
                Text(text = stringResource(R.string.usage_percent, percentage))
            }
            if (usage.limite is LimiteDiario.Limitada) {
                LinearProgressIndicator(
                    progress = { (usage.porcentajeConsumido / 100f).coerceIn(0f, 1f) },
                    color = LauncherTokens.colors.mint,
                    trackColor = LauncherTokens.colors.barTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = progressDescription
                        },
                )
            }
            Text(text = limitDescription(usage.limite))
        }
    }
}

@Composable
private fun AppUsageDetails(
    usage: UsoApp,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(usage.app.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                Text(
                    stringResource(
                        R.string.usage_app_details_time,
                        formatUsageDuration(usage.minutosUsados),
                    ),
                )
                Text(text = limitDescription(usage.limite))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun UsageMessage(
    message: String,
    modifier: Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            modifier = Modifier.weight(1f, fill = false),
            textAlign = TextAlign.Center,
        )
        when {
            actionLabel != null && onAction != null -> Button(onClick = onAction) {
                Text(actionLabel)
            }
            else -> Unit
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
private fun formatDifference(minutes: Int): String = when {
    minutes > 0 -> stringResource(R.string.usage_difference_more, minutes)
    minutes < 0 -> stringResource(R.string.usage_difference_less, -minutes)
    else -> stringResource(R.string.usage_difference_same)
}

@Composable
private fun formatPercentage(value: Float): String {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = configuration.locales[0]
    val formatted = remember(value, locale) {
        java.text.NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 1
        }.format(value)
    }
    return formatted
}

@Composable
private fun limitDescription(limit: LimiteDiario?): String = when (limit) {
    LimiteDiario.Bloqueada -> stringResource(R.string.usage_limit_blocked)
    is LimiteDiario.Limitada -> stringResource(
        R.string.usage_limit_daily_minutes,
        limit.minutos,
    )
    LimiteDiario.SinLimite, null -> stringResource(R.string.usage_limit_unlimited)
}
