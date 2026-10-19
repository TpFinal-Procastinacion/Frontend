package com.launcher.antiadiccion.ui.usage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.usage.UsoDia
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import java.time.format.DateTimeFormatter

@Composable
fun UsoChart(
    days: List<UsoDia>,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val labels = days.map { day ->
        day.fechaLocal.format(DateTimeFormatter.ofPattern("EE", locale))
    }
    val description = stringResource(R.string.usage_chart_description)
    val barColor = LauncherTokens.colors.barFill
    val trackColor = LauncherTokens.colors.barTrack
    val todayBrush = LauncherTokens.colors.todayBarGradient
    val barCornerRadius = with(LocalDensity.current) { 9.dp.toPx() }

    Column(
        modifier = modifier
            .height(LauncherTokens.Visualization.usageChartHeight)
            .semantics { contentDescription = description },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("usage-chart"),
        ) {
            if (days.isNotEmpty()) {
                val maximumMinutes = days.maxOf { it.minutosTotales }.coerceAtLeast(1)
                val slotWidth = size.width / days.size
                val barWidth = slotWidth * 0.5f
                days.forEachIndexed { index, day ->
                    val barHeight = size.height * day.minutosTotales / maximumMinutes
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    val corner = androidx.compose.ui.geometry.CornerRadius(barCornerRadius)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = androidx.compose.ui.geometry.Offset(left, 0f),
                        size = androidx.compose.ui.geometry.Size(barWidth, size.height),
                        cornerRadius = corner,
                    )
                    val fillTop = androidx.compose.ui.geometry.Offset(left, size.height - barHeight)
                    val fillSize = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                    if (index == days.lastIndex) {
                        drawRoundRect(
                            brush = todayBrush,
                            topLeft = fillTop,
                            size = fillSize,
                            cornerRadius = corner,
                        )
                    } else {
                        drawRoundRect(
                            color = barColor,
                            topLeft = fillTop,
                            size = fillSize,
                            cornerRadius = corner,
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            for (index in labels.indices) {
                val label = labels[index]
                val dayDescription = stringResource(
                    R.string.usage_chart_day_description,
                    label,
                    days[index].minutosTotales,
                )
                Text(
                    text = label,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("usage-chart-day")
                        .semantics { contentDescription = dayDescription },
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
