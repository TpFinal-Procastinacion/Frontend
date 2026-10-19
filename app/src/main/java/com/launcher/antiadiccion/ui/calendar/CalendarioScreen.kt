package com.launcher.antiadiccion.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.components.LauncherPanel
import com.launcher.antiadiccion.ui.components.LauncherScreenHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.TareaCalendario
import com.launcher.antiadiccion.presentation.calendar.CalendarioUiState
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun CalendarioScreen(
    state: CalendarioUiState,
    onSelectDay: (LocalDate) -> Unit,
    onToggleTask: (IdentidadTareaCalendario) -> Unit,
    onOpenPermissions: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = LauncherTokens.Spacing.standard)
            .padding(bottom = LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.standard),
    ) {
        LauncherScreenHeader(
            title = stringResource(R.string.destination_calendar),
            eyebrow = stringResource(R.string.calendar_eyebrow),
        )
        when (state) {
            CalendarioUiState.Loading -> Text(stringResource(R.string.calendar_loading))
            CalendarioUiState.Error -> CalendarMessage(
                message = stringResource(R.string.calendar_error),
                action = stringResource(R.string.retry),
                onAction = onRetry,
            )
            CalendarioUiState.SinPermiso -> CalendarMessage(
                message = stringResource(R.string.calendar_permission_missing),
                action = stringResource(R.string.calendar_open_permissions),
                onAction = onOpenPermissions,
            )
            is CalendarioUiState.ConDatos -> CalendarWeekAndTasks(
                week = state.semana,
                selectedDay = state.diaSeleccionado,
                tasks = state.tareas,
                onSelectDay = onSelectDay,
                onToggleTask = onToggleTask,
            )
            is CalendarioUiState.Vacio -> {
                CalendarWeek(
                    week = state.semana,
                    selectedDay = state.diaSeleccionado,
                    onSelectDay = onSelectDay,
                )
                Text(
                    text = if (state.diaSeleccionado == state.semana.hoy) {
                        stringResource(R.string.calendar_today_tasks)
                    } else {
                        stringResource(R.string.calendar_selected_day_tasks)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.calendar_empty))
            }
        }
    }
}

@Composable
private fun CalendarWeekAndTasks(
    week: com.launcher.antiadiccion.domain.calendar.SemanaCalendario,
    selectedDay: LocalDate,
    tasks: List<TareaCalendario>,
    onSelectDay: (LocalDate) -> Unit,
    onToggleTask: (IdentidadTareaCalendario) -> Unit,
) {
    CalendarWeek(week, selectedDay, onSelectDay)
    LauncherPanel(
        title = if (selectedDay == week.hoy) {
            stringResource(R.string.calendar_today_tasks)
        } else {
            stringResource(R.string.calendar_selected_day_tasks)
        },
    ) {
        tasks.forEach { task ->
            CalendarTaskRow(task, onToggleTask)
        }
    }
}

@Composable
private fun CalendarWeek(
    week: com.launcher.antiadiccion.domain.calendar.SemanaCalendario,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val dayFormatter = DateTimeFormatter.ofPattern("EE", locale)
    LauncherPanel {
    LauncherCard {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.xSmall),
    ) {
        week.dias.forEach { day ->
            val dayName = day.format(dayFormatter)
            val description = if (day == week.hoy) {
                stringResource(R.string.calendar_day_today_description, dayName, day.dayOfMonth)
            } else {
                stringResource(R.string.calendar_day_description, dayName, day.dayOfMonth)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = LauncherTokens.Spacing.touchTarget)
                    .background(
                        color = if (day == selectedDay) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            androidx.compose.ui.graphics.Color.Transparent
                        },
                        shape = LauncherTokens.shapes.small,
                    )
                    .clickable { onSelectDay(day) }
                    .semantics {
                        contentDescription = description
                        selected = day == selectedDay
                    }
                    .testTag("calendar-day-$day")
                    .padding(LauncherTokens.Spacing.xSmall),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = dayName,
                    color = when {
                        day == selectedDay -> MaterialTheme.colorScheme.onPrimary
                        day == week.hoy -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = day.dayOfMonth.toString(),
                    color = when {
                        day == selectedDay -> MaterialTheme.colorScheme.onPrimary
                        day == week.hoy -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
    }
    }
}

@Composable
private fun CalendarTaskRow(
    task: TareaCalendario,
    onToggleTask: (IdentidadTareaCalendario) -> Unit,
) {
    val title = task.title.ifBlank { stringResource(R.string.calendar_untitled_task) }
    val toggleDescription = stringResource(
        if (task.isCompleted) R.string.calendar_mark_incomplete else R.string.calendar_mark_complete,
        title,
    )
    val time = if (task.allDay) {
        stringResource(R.string.calendar_all_day)
    } else {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(LocalConfiguration.current.locales[0] ?: Locale.getDefault())
            .format(task.startTime.atZone(ZoneId.systemDefault()))
    }
    LauncherCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(text = time, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(LauncherTokens.Spacing.small))
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggleTask(task.identidad) },
                modifier = Modifier.semantics { contentDescription = toggleDescription },
            )
        }
    }
}

@Composable
private fun CalendarMessage(
    message: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onAction) {
            Text(action)
        }
    }
}
