package com.launcher.antiadiccion.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.ui.theme.LauncherTokens

@Composable
fun LauncherCard(
    modifier: Modifier = Modifier,
    contentDescriptionResId: Int? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val description = contentDescriptionResId?.let { stringResource(it) }
    val describedModifier = if (description == null) {
        modifier
    } else {
        modifier.semantics { this.contentDescription = description }
    }
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    val border = BorderStroke(1.dp, LauncherTokens.colors.line)

    if (onClick == null) {
        Card(
            modifier = describedModifier.fillMaxWidth(),
            colors = colors,
            elevation = elevation,
            border = border,
            shape = LauncherTokens.shapes.medium,
        ) {
            CardContent(content)
        }
    } else {
        Card(
            onClick = onClick,
            modifier = describedModifier.fillMaxWidth(),
            colors = colors,
            elevation = elevation,
            border = border,
            shape = LauncherTokens.shapes.medium,
        ) {
            CardContent(content)
        }
    }
}

@Composable
private fun CardContent(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(LauncherTokens.Spacing.standard),
        content = content,
    )
}
