package com.launcher.antiadiccion.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.launcher.antiadiccion.R
import com.launcher.antiadiccion.domain.apps.AppInstalada
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.HorarioFocus
import com.launcher.antiadiccion.domain.focus.PrioridadFocus
import com.launcher.antiadiccion.domain.focus.SesionModoFocus
import com.launcher.antiadiccion.presentation.focus.ModoFocusConfigUiState
import com.launcher.antiadiccion.ui.components.LauncherCard
import com.launcher.antiadiccion.ui.theme.LauncherTokens
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeParseException

@Composable
fun ModoFocusConfigScreen(
    state: ModoFocusConfigUiState,
    onToggleApp: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onAddSchedule: (Set<DayOfWeek>, LocalTime, Int) -> Unit,
    onEditSchedule: (String, Set<DayOfWeek>, LocalTime, Int) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSelectPriority: (PrioridadFocus) -> Unit,
    onActivateManually: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        ModoFocusConfigUiState.Loading -> FocusMessage(
            message = stringResource(R.string.focus_loading),
            loading = true,
            modifier = modifier,
        )
        is ModoFocusConfigUiState.Error -> {
            val message = when {
                state.message != null -> state.message
                state.messageResource != null -> stringResource(state.messageResource)
                else -> stringResource(R.string.focus_error_generic)
            }
            FocusMessage(
                message = message,
                retryable = state.retryable,
                onRetry = onRetry,
                modifier = modifier,
            )
        }
        is ModoFocusConfigUiState.Data -> FocusContent(
            state = state,
            onToggleApp = onToggleApp,
            onSelectDuration = onSelectDuration,
            onAddSchedule = onAddSchedule,
            onEditSchedule = onEditSchedule,
            onDeleteSchedule = onDeleteSchedule,
            onSelectPriority = onSelectPriority,
            onActivateManually = onActivateManually,
            modifier = modifier,
        )
    }
}

@Composable
private fun FocusMessage(
    message: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    retryable: Boolean = false,
    onRetry: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loading) CircularProgressIndicator()
        Text(message)
        if (retryable) {
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun FocusContent(
    state: ModoFocusConfigUiState.Data,
    onToggleApp: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onAddSchedule: (Set<DayOfWeek>, LocalTime, Int) -> Unit,
    onEditSchedule: (String, Set<DayOfWeek>, LocalTime, Int) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSelectPriority: (PrioridadFocus) -> Unit,
    onActivateManually: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scheduleBeingEdited by remember { mutableStateOf<HorarioFocus?>(null) }
    var showScheduleEditor by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(LauncherTokens.Spacing.standard),
        verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.medium),
    ) {
        Text(
            text = stringResource(R.string.focus_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.focus_apps_title),
            style = MaterialTheme.typography.titleMedium,
        )
        for (app in state.apps) {
            FocusAppRow(
                app = app,
                selected = app.packageName in state.config.selectedPackageNames,
                enabled = !state.isSaving && !state.isActivating,
                onClick = { onToggleApp(app.packageName) },
            )
        }
        Text(
            text = stringResource(R.string.focus_manual_duration),
            style = MaterialTheme.typography.titleMedium,
        )
        Column(Modifier.selectableGroup()) {
            for (duration in state.config.availableManualDurations) {
                DurationOption(
                    duration = duration,
                    selected = duration.minutes == state.config.manualDuration.minutes,
                    enabled = !state.isSaving && !state.isActivating,
                    onSelect = { onSelectDuration(duration.minutes) },
                )
            }
        }
        Text(
            text = stringResource(R.string.focus_schedules_title),
            style = MaterialTheme.typography.titleMedium,
        )
        if (state.config.schedules.isEmpty()) {
            Text(stringResource(R.string.focus_schedules_empty))
        } else {
            for (schedule in state.config.schedules) {
                ScheduleRow(
                    schedule = schedule,
                    enabled = !state.isSaving && !state.isActivating,
                    onEdit = {
                        scheduleBeingEdited = schedule
                        showScheduleEditor = true
                    },
                    onDelete = { onDeleteSchedule(schedule.id) },
                )
            }
        }
        TextButton(
            enabled = !state.isSaving && !state.isActivating,
            onClick = {
                scheduleBeingEdited = null
                showScheduleEditor = true
            },
            modifier = Modifier.testTag("focus-add-schedule"),
        ) {
            Text(stringResource(R.string.focus_schedule_add))
        }
        Text(
            text = stringResource(R.string.focus_priority_title),
            style = MaterialTheme.typography.titleMedium,
        )
        PriorityOption(
            label = stringResource(R.string.focus_priority_focus),
            tag = "focus-priority-focus",
            selected = state.config.priority == PrioridadFocus.Focus,
            enabled = !state.isSaving && !state.isActivating,
            onSelect = { onSelectPriority(PrioridadFocus.Focus) },
        )
        PriorityOption(
            label = stringResource(R.string.focus_priority_limit),
            tag = "focus-priority-limit",
            selected = state.config.priority == PrioridadFocus.LimiteDiario,
            enabled = !state.isSaving && !state.isActivating,
            onSelect = { onSelectPriority(PrioridadFocus.LimiteDiario) },
        )
        state.activeSession?.let { session ->
            ActiveSession(session)
        }
        if (state.isSaving || state.isActivating) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(
                    stringResource(
                        if (state.isActivating) R.string.focus_activating else R.string.focus_saving,
                    ),
                )
            }
        }
        Button(
            enabled = state.config.selectedPackageNames.isNotEmpty() &&
                state.config.availableManualDurations.isNotEmpty() &&
                !state.isSaving &&
                !state.isActivating,
            onClick = { onActivateManually(state.config.manualDuration.minutes) },
        ) {
            Text(stringResource(R.string.focus_activate))
        }
    }

    if (showScheduleEditor) {
        ScheduleEditorDialog(
            schedule = scheduleBeingEdited,
            availableDurations = state.config.availableManualDurations,
            onDismiss = { showScheduleEditor = false },
            onSave = { days, time, minutes ->
                val existing = scheduleBeingEdited
                if (existing == null) {
                    onAddSchedule(days, time, minutes)
                } else {
                    onEditSchedule(existing.id, days, time, minutes)
                }
                showScheduleEditor = false
            },
        )
    }
}

@Composable
private fun FocusAppRow(
    app: AppInstalada,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val selectionDescription = stringResource(R.string.focus_app_selection, app.displayName)
    val iconDescription = stringResource(R.string.a11y_app_icon, app.displayName)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .testTag("focus-app-${app.packageName}")
            .semantics {
                contentDescription = selectionDescription
            }
            .padding(vertical = LauncherTokens.Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
    ) {
        Text(
            text = app.displayName.take(1),
            modifier = Modifier
                .padding(LauncherTokens.Spacing.small)
                .semantics {
                    contentDescription = iconDescription
                },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = app.displayName,
            modifier = Modifier.weight(1f),
        )
        Checkbox(checked = selected, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun DurationOption(
    duration: DuracionFocus,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .testTag("focus-duration-${duration.minutes}")
            .padding(vertical = LauncherTokens.Spacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(stringResource(R.string.focus_duration_minutes, duration.minutes))
    }
}

@Composable
private fun PriorityOption(
    label: String,
    tag: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .testTag(tag)
            .padding(vertical = LauncherTokens.Spacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label)
    }
}

@Composable
private fun ScheduleRow(
    schedule: HorarioFocus,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    LauncherCard {
        Column(verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
            Text(scheduleDescription(schedule), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small)) {
                TextButton(
                    onClick = onEdit,
                    enabled = enabled,
                    modifier = Modifier.testTag("focus-schedule-edit-${schedule.id}"),
                ) {
                    Text(stringResource(R.string.focus_schedule_edit))
                }
                TextButton(
                    onClick = onDelete,
                    enabled = enabled,
                    modifier = Modifier.testTag("focus-schedule-delete-${schedule.id}"),
                ) {
                    Text(stringResource(R.string.focus_schedule_remove))
                }
            }
        }
    }
}

@Composable
private fun scheduleDescription(schedule: HorarioFocus): String {
    val dayLabels = mutableListOf<String>()
    for (day in schedule.daysOfWeek.sortedBy { it.value }) {
        dayLabels += stringResource(day.labelResource())
    }
    return stringResource(
        R.string.focus_schedule_description,
        dayLabels.joinToString(),
        schedule.startTime.toString(),
        schedule.duration.minutes,
    )
}

@Composable
private fun ActiveSession(session: SesionModoFocus) {
    Text(
        stringResource(
            R.string.focus_active_session,
            (session.remainingSeconds + 59) / 60,
        ),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun ScheduleEditorDialog(
    schedule: HorarioFocus?,
    availableDurations: List<DuracionFocus>,
    onDismiss: () -> Unit,
    onSave: (Set<DayOfWeek>, LocalTime, Int) -> Unit,
) {
    var selectedDays by remember(schedule?.id) {
        mutableStateOf(schedule?.daysOfWeek.orEmpty())
    }
    var timeText by remember(schedule?.id) {
        mutableStateOf(schedule?.startTime?.toString() ?: "09:00")
    }
    var durationText by remember(schedule?.id, availableDurations) {
        mutableStateOf(
            (
                schedule?.duration?.minutes
                    ?: availableDurations.firstOrNull()?.minutes
            )?.toString().orEmpty(),
        )
    }
    var invalidTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (schedule == null) {
                        R.string.focus_schedule_dialog_add_title
                    } else {
                        R.string.focus_schedule_dialog_edit_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LauncherTokens.Spacing.small),
            ) {
                Text(stringResource(R.string.focus_schedule_days))
                DayOfWeek.values().forEach { day ->
                    FilterChip(
                        selected = day in selectedDays,
                        onClick = {
                            selectedDays = if (day in selectedDays) {
                                selectedDays - day
                            } else {
                                selectedDays + day
                            }
                        },
                        label = { Text(stringResource(day.labelResource())) },
                        modifier = Modifier.testTag("focus-schedule-day-$day"),
                    )
                }
                OutlinedTextField(
                    value = timeText,
                    onValueChange = {
                        timeText = it
                        invalidTime = false
                    },
                    label = { Text(stringResource(R.string.focus_schedule_time)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus-schedule-time"),
                )
                if (invalidTime) {
                    Text(
                        stringResource(R.string.focus_schedule_invalid_time),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    label = { Text(stringResource(R.string.focus_schedule_duration)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus-schedule-duration"),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = selectedDays.isNotEmpty() &&
                    durationText.toIntOrNull()?.let { it > 0 } == true,
                onClick = {
                    try {
                        val durationMinutes = durationText.toIntOrNull()
                        if (durationMinutes == null || durationMinutes <= 0) {
                            return@Button
                        }
                        onSave(selectedDays, LocalTime.parse(timeText), durationMinutes)
                    } catch (_: DateTimeParseException) {
                        invalidTime = true
                    }
                },
                modifier = Modifier.testTag("focus-schedule-save"),
            ) {
                Text(stringResource(R.string.focus_schedule_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun DayOfWeek.labelResource(): Int = when (this) {
    DayOfWeek.MONDAY -> R.string.focus_day_monday
    DayOfWeek.TUESDAY -> R.string.focus_day_tuesday
    DayOfWeek.WEDNESDAY -> R.string.focus_day_wednesday
    DayOfWeek.THURSDAY -> R.string.focus_day_thursday
    DayOfWeek.FRIDAY -> R.string.focus_day_friday
    DayOfWeek.SATURDAY -> R.string.focus_day_saturday
    DayOfWeek.SUNDAY -> R.string.focus_day_sunday
}
