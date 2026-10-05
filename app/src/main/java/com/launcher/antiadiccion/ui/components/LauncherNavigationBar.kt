package com.launcher.antiadiccion.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun LauncherNavigationBar(
    selectedDestination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigationDescription = stringResource(com.launcher.antiadiccion.R.string.a11y_navigation_bar)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LauncherTokens.Colors.navigation,
        contentColor = LauncherTokens.Colors.onDarkSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .semantics { contentDescription = navigationDescription }
                .padding(horizontal = LauncherTokens.Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppDestination.entries
                .filter(AppDestination::isBottomNavigationItem)
                .forEach { destination ->
                    val selected = destination == selectedDestination
                    Text(
                        text = stringResource(destination.labelResId),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = LauncherTokens.Spacing.touchTarget)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { onDestinationSelected(destination) },
                            )
                            .padding(horizontal = LauncherTokens.Spacing.xSmall),
                        color = if (selected) {
                            LauncherTokens.Colors.onDarkSurface
                        } else {
                            LauncherTokens.Colors.onDarkSurface.copy(
                                alpha = LauncherTokens.Opacity.inactiveNavigation,
                            )
                        },
                        style = if (selected) {
                            MaterialTheme.typography.labelLarge
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                    )
                }
        }
    }
}
