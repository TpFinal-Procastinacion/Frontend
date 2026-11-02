package com.launcher.antiadiccion.ui.home

import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.launcher.antiadiccion.ui.components.LauncherGradientCard
import com.launcher.antiadiccion.ui.components.LauncherTag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.ui.components.LauncherPanel
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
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
    todayUsageMinutes: Int? = null,
    onOpenUsage: () -> Unit = {},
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
            todayUsageMinutes = todayUsageMinutes,
            onOpenUsage = onOpenUsage,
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
            todayUsageMinutes = todayUsageMinutes,
            onOpenUsage = onOpenUsage,
            modifier = modifier,
        )
        is HomeUiState.Data -> HomeContent(
            greeting = state.nombreCuenta?.let { stringResource(R.string.home_greeting_named, it) }
                ?: state.greeting
                ?: stringResource(R.string.home_greeting_neutral),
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
            todayUsageMinutes = todayUsageMinutes,
            onOpenUsage = onOpenUsage,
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
    todayUsageMinutes: Int? = null,
    onOpenUsage: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            bottom = LauncherTokens.Spacing.medium,
        ),
    ) {
        item {
            LauncherScreenHeader(
                title = greeting,
                eyebrow = stringResource(R.string.home_eyebrow),
                trailing = {
                    IconButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier
                            .testTag("open-calendar")
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(15.dp),
                            )
                            .border(
                                width = 1.dp,
                                color = LauncherTokens.colors.line,
                                shape = RoundedCornerShape(15.dp),
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = stringResource(R.string.destination_open_calendar),
                            tint = LauncherTokens.colors.mint,
                        )
                    }
                },
            )
        }

        if (todayUsageMinutes != null) {
            item {
                LauncherGradientCard(brush = LauncherTokens.colors.heroGradient) {
                    LauncherTag(text = stringResource(R.string.home_hero_tag))
                    Row(
                        modifier = Modifier.padding(top = LauncherTokens.Spacing.large),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = todayUsageMinutes.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.home_hero_unit),
                            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_hero_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    TextButton(
                        onClick = onOpenUsage,
                        modifier = Modifier.testTag("open-usage"),
                    ) {
                        Text(
                            text = stringResource(R.string.home_hero_link),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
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
                LauncherPanel {
                    alerts.forEach { alert ->
                        key(alert.id) {
                            LauncherCard(onClick = { onInteractWithAlert(alert.id) }) {
                                Text(
                                    text = when (alert.type) {
                                        HomeAlertType.NearLimit -> stringResource(
                                            R.string.home_alert_near_limit,
                                            alert.displayName,
                                        )
                                        HomeAlertType.LimitReached -> stringResource(
                                            R.string.home_alert_limit_reached,
                                            alert.displayName,
                                        )
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (socialApps.isNotEmpty()) {
            item {
                LauncherPanel(title = stringResource(R.string.home_social_apps)) {
                    LauncherCard {
                        AppGrid(apps = socialApps, onOpenApp = onOpenApp, keyPrefix = "social")
                    }
                }
            }
        }

        if (emptyAppsMessage == null) {
            item {
                var expanded by rememberSaveable { mutableStateOf(false) }
                val canExpand = apps.size > COLLAPSED_APP_COUNT
                LauncherPanel(title = stringResource(R.string.home_apps)) {
                    LauncherCard {
                        AppGrid(
                            apps = if (expanded) apps else apps.take(COLLAPSED_APP_COUNT),
                            onOpenApp = onOpenApp,
                            keyPrefix = "app",
                        )
                        if (canExpand) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("toggle-more-apps"),
                            ) {
                                Text(
                                    stringResource(
                                        if (expanded) R.string.home_show_less else R.string.home_show_more,
                                    ),
                                )
                            }
                        }
                    }
                }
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

private const val GRID_COLUMNS = 4
private const val COLLAPSED_APP_COUNT = 8

@Composable
private fun AppGrid(apps: List<AppShortcut>, onOpenApp: (String) -> Unit, keyPrefix: String) {
    Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
        apps.chunked(GRID_COLUMNS).forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowApps.forEach { app ->
                    key("$keyPrefix-${app.packageName}") {
                        AppTile(
                            app = app,
                            onClick = { onOpenApp(app.packageName) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(GRID_COLUMNS - rowApps.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AppTile(app: AppShortcut, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .testTag("app-${app.packageName}")
            .clickable(onClick = onClick)
            .heightIn(min = LauncherTokens.Spacing.touchTarget)
            .padding(vertical = LauncherTokens.Spacing.xSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(51.dp)
                .background(LauncherTokens.colors.softBlue, RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                AndroidView(
                    factory = { context -> ImageView(context) },
                    update = { imageView ->
                        imageView.contentDescription =
                            imageView.context.getString(R.string.a11y_app_icon, app.displayName)
                        imageView.setImageDrawable(app.icon)
                    },
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        Text(
            text = app.displayName,
            modifier = Modifier.padding(top = LauncherTokens.Spacing.xSmall),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
