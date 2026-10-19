package com.launcher.antiadiccion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.ui.navigation.AppDestination
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun LauncherNavigationBar(
    selectedDestination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigationDescription = stringResource(com.launcher.antiadiccion.R.string.a11y_navigation_bar)
    val colors = LauncherTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.navigation,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .selectableGroup()
                    .semantics { contentDescription = navigationDescription }
                    .padding(horizontal = LauncherTokens.Spacing.small, vertical = LauncherTokens.Spacing.small),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppDestination.entries
                    .filter(AppDestination::isBottomNavigationItem)
                    .forEach { destination ->
                        val selected = destination == selectedDestination
                        val contentColor = if (selected) {
                            colors.mint
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = LauncherTokens.Spacing.touchTarget)
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = { onDestinationSelected(destination) },
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(39.dp)
                                    .height(33.dp)
                                    .background(
                                        color = if (selected) {
                                            colors.mint.copy(alpha = 0.14f)
                                        } else {
                                            androidx.compose.ui.graphics.Color.Transparent
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = destination.icon(),
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Text(
                                text = stringResource(destination.labelResId),
                                modifier = Modifier.padding(top = LauncherTokens.Spacing.xSmall),
                                color = contentColor,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
            }
        }
    }
}

private fun AppDestination.icon(): ImageVector = when (this) {
    AppDestination.Home -> Icons.Filled.Home
    AppDestination.Uso -> Icons.Filled.List
    AppDestination.Amigos -> Icons.Filled.Face
    else -> Icons.Filled.Settings
}
