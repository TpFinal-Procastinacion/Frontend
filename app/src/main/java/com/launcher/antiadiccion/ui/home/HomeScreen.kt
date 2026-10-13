package com.launcher.antiadiccion.ui.home

import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.data.apps.AppShortcut
import com.launcher.antiadiccion.presentation.home.HomeUiState
import com.launcher.antiadiccion.presentation.home.HomeAlert
import com.launcher.antiadiccion.presentation.home.HomeAlertType
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenApp: (String) -> Unit,
    onInteractWithAlert: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        HomeUiState.Loading -> HomeMessage(
            stringResource(R.string.home_loading),
            modifier = modifier,
        )
        HomeUiState.Empty -> HomeContent(
            greeting = stringResource(R.string.home_greeting_neutral),
            alerts = emptyList(),
            socialApps = emptyList(),
            apps = emptyList(),
            emptyAppsMessage = stringResource(R.string.home_empty_apps),
            permissionMessage = null,
            onOpenApp = onOpenApp,
            onInteractWithAlert = onInteractWithAlert,
            onOpenCalendar = onOpenCalendar,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            modifier = modifier,
        )
        HomeUiState.Error -> HomeMessage(stringResource(R.string.home_error), modifier)
        is HomeUiState.MissingPermission -> HomeContent(
            greeting = stringResource(R.string.home_greeting_neutral),
            alerts = emptyList(),
            socialApps = emptyList(),
            apps = state.apps,
            permissionMessage = state.message,
            onOpenApp = onOpenApp,
            onInteractWithAlert = onInteractWithAlert,
            onOpenCalendar = onOpenCalendar,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            modifier = modifier,
        )
        is HomeUiState.Data -> HomeContent(
            greeting = state.greeting ?: stringResource(R.string.home_greeting_neutral),
            alerts = state.alerts,
            socialApps = state.socialApps,
            apps = state.apps,
            emptyAppsMessage = if (state.apps.isEmpty()) {
                stringResource(R.string.home_empty_apps)
            } else {
                null
            },
            permissionMessage = null,
            onOpenApp = onOpenApp,
            onInteractWithAlert = onInteractWithAlert,
            onOpenCalendar = onOpenCalendar,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            showDefaultLauncherAction = !state.isDefaultLauncher,
            modifier = modifier,
        )
    }
}

@Composable
private fun HomeContent(
    greeting: String,
    alerts: List<HomeAlert>,
    socialApps: List<AppShortcut>,
    apps: List<AppShortcut>,
    emptyAppsMessage: String? = null,
    permissionMessage: String?,
    onOpenApp: (String) -> Unit,
    onInteractWithAlert: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    showDefaultLauncherAction: Boolean = false,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            vertical = LauncherTokens.Spacing.medium,
        ),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(greeting, style = MaterialTheme.typography.headlineSmall)
                IconButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier.testTag("open-calendar"),
                ) {
                    Text(stringResource(R.string.destination_calendar))
                }
            }
        }

        if (showDefaultLauncherAction) {
            item {
                androidx.compose.material3.TextButton(onClick = onRequestDefaultLauncher) {
                    Text(stringResource(R.string.set_default_launcher))
                }
            }
        }

        if (permissionMessage != null) {
            item { LauncherCard { Text(permissionMessage) } }
        }

        if (alerts.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_alerts),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(alerts, key = HomeAlert::id) { alert ->
                LauncherCard(onClick = { onInteractWithAlert(alert.id) }) {
                    Text(
                        when (alert.type) {
                            HomeAlertType.NearLimit -> stringResource(
                                R.string.home_alert_near_limit,
                                alert.displayName,
                            )
                            HomeAlertType.LimitReached -> stringResource(
                                R.string.home_alert_limit_reached,
                                alert.displayName,
                            )
                        },
                    )
                }
            }
        }

        if (socialApps.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_social_apps),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(socialApps, key = { "social-${it.packageName}" }) { app ->
                AppRow(app = app, onClick = { onOpenApp(app.packageName) })
            }
        }

        if (emptyAppsMessage == null) {
            item {
                Text(
                    text = stringResource(R.string.home_apps),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(apps, key = AppShortcut::packageName) { app ->
                AppRow(app = app, onClick = { onOpenApp(app.packageName) })
            }
        } else {
            item { Text(emptyAppsMessage) }
        }
    }
}

@Composable
private fun HomeMessage(message: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message)
    }
}

@Composable
private fun AppRow(app: AppShortcut, onClick: () -> Unit) {
    LauncherCard(
        onClick = onClick,
        modifier = Modifier.testTag("app-${app.packageName}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LauncherTokens.Spacing.touchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        ) {
            if (app.icon != null) {
                AndroidView(
                    factory = { context -> ImageView(context) },
                    update = { imageView ->
                        imageView.contentDescription =
                            imageView.context.getString(R.string.a11y_app_icon, app.displayName)
                        imageView.setImageDrawable(app.icon)
                    },
                    modifier = Modifier
                        .heightIn(min = LauncherTokens.Spacing.large)
                        .weight(0.15f),
                )
            }
            Text(
                text = app.displayName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
