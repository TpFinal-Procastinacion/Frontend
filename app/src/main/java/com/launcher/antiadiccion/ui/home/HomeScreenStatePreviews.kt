package com.launcher.antiadiccion.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import com.launcher.antiadiccion.ui.theme.LauncherTheme

@Composable
private fun HomeScreenStatePreviewContent(state: HomePreviewState) {
    LauncherTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LauncherTokens.Spacing.standard),
            verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        ) {
            when (state) {
                HomePreviewState.Loading -> Text(stringResource(R.string.home_loading))
                HomePreviewState.Data -> {
                    Text(
                        text = stringResource(R.string.home_preview_greeting),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    LauncherCard {
                        Text(stringResource(R.string.home_preview_near_limit))
                    }
                    LauncherCard {
                        Text(stringResource(R.string.home_preview_focus))
                    }
                    Text(
                        text = stringResource(R.string.home_social_apps),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.home_apps))
                }
                HomePreviewState.Empty -> {
                    Text(
                        text = stringResource(R.string.home_apps),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(stringResource(R.string.home_empty_apps))
                }
                HomePreviewState.Error -> Text(stringResource(R.string.home_error))
                HomePreviewState.MissingPermission -> {
                    LauncherCard {
                        Text(stringResource(R.string.home_permission_missing))
                    }
                    Text(stringResource(R.string.home_apps))
                }
            }
        }
    }
}

private enum class HomePreviewState {
    Loading,
    Data,
    Empty,
    Error,
    MissingPermission,
}

@Preview(name = "HomeScreen - Cargando", showBackground = true)
@Composable
private fun HomeLoadingPreview() {
    HomeScreenStatePreviewContent(HomePreviewState.Loading)
}

@Preview(name = "HomeScreen - Con datos", showBackground = true)
@Composable
private fun HomeDataPreview() {
    HomeScreenStatePreviewContent(HomePreviewState.Data)
}

@Preview(name = "HomeScreen - Vacío", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    HomeScreenStatePreviewContent(HomePreviewState.Empty)
}

@Preview(name = "HomeScreen - Error", showBackground = true)
@Composable
private fun HomeErrorPreview() {
    HomeScreenStatePreviewContent(HomePreviewState.Error)
}

@Preview(name = "HomeScreen - Sin permiso", showBackground = true)
@Composable
private fun HomeMissingPermissionPreview() {
    HomeScreenStatePreviewContent(HomePreviewState.MissingPermission)
}
