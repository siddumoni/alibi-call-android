package com.siddumoni.fakecall.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.callers.CallerPreset
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.RecurrenceRules
import com.siddumoni.fakecall.routines.RecurringCall
import com.siddumoni.fakecall.routines.RoutineMessage
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.UUID

private val WEEKDAYS =
    setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

/** The week in the order the phone's language starts it. */
private fun orderedDays(locale: Locale): List<DayOfWeek> {
    val first = WeekFields.of(locale).firstDayOfWeek
    return (0L..6L).map { first.plus(it) }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun RepeatingCallsScreen(
    repeating: List<RecurringCall>,
    scenarios: List<CallScenario>,
    callers: List<CallerPreset>,
    message: RoutineMessage,
    notificationsAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    onSave: (RecurringCall) -> Unit,
    onEnabledChanged: (String, Boolean) -> Unit,
    onSkipNext: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = repeating.firstOrNull { it.id == editingId }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    val dateTimeFormat = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMMjm"), locale)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("repeating-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.repeating_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RoutineNotices(message, notificationsAllowed, exactAlarmAllowed, onRequestNotifications, onRequestExactAlarms)
        Button(
            onClick = {
                editingId = null
                creating = true
            },
            enabled = callers.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().testTag("repeating-add"),
        ) {
            Text(stringResource(R.string.repeating_add))
        }
        if (callers.isEmpty()) Text(stringResource(R.string.schedule_requires_caller))
        if (repeating.isEmpty()) Text(stringResource(R.string.repeating_empty))
        repeating.forEach { rule ->
            val scenario = scenarios.firstOrNull { it.id == rule.scenarioId }
            val caller = callers.firstOrNull { it.id == (scenario?.callerPresetId ?: rule.callerPresetId) }
            val callerName = caller?.displayName ?: stringResource(R.string.schedule_caller_missing)
            val title = "${daysText(rule.days, locale)} · ${rule.time.format(timeFormat)}"
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onEnabledChanged(rule.id, it) },
                            modifier =
                                Modifier
                                    .testTag("repeating-enabled-${rule.id}")
                                    .semantics { contentDescription = title },
                        )
                    }
                    Text(
                        if (scenario == null) callerName else "${scenario.name} · $callerName",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val next =
                        if (rule.enabled) RecurrenceRules.nextOccurrence(rule, Instant.now(), zone) else null
                    Text(
                        if (next == null) {
                            stringResource(R.string.repeating_paused)
                        } else {
                            stringResource(R.string.repeating_next, next.atZone(zone).format(dateTimeFormat))
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    rule.lastMissedEpochMillis?.let { missed ->
                        Text(
                            stringResource(
                                R.string.repeating_missed,
                                Instant.ofEpochMilli(missed).atZone(zone).format(dateTimeFormat),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            onClick = { onSkipNext(rule.id) },
                            enabled = rule.enabled,
                            modifier = Modifier.testTag("repeating-skip-${rule.id}"),
                        ) {
                            Text(stringResource(R.string.repeating_skip))
                        }
                        TextButton(
                            onClick = {
                                creating = false
                                editingId = rule.id
                            },
                            modifier = Modifier.testTag("repeating-edit-${rule.id}"),
                        ) {
                            Text(stringResource(R.string.edit))
                        }
                        TextButton(
                            onClick = { deletingId = rule.id },
                            modifier = Modifier.testTag("repeating-delete-${rule.id}"),
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        RepeatingEditor(
            existing = editing,
            scenarios = scenarios,
            callers = callers,
            is24Hour = DateFormat.is24HourFormat(context),
            onDismiss = {
                creating = false
                editingId = null
            },
            onSave = {
                onSave(it)
                creating = false
                editingId = null
            },
        )
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.repeating_delete_title),
            message = stringResource(R.string.repeating_delete_message),
            onConfirm = {
                onDelete(id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }
}

@Composable
private fun daysText(
    days: Set<DayOfWeek>,
    locale: Locale,
): String =
    when {
        days.size == 7 -> stringResource(R.string.repeating_every_day)
        days == WEEKDAYS -> stringResource(R.string.repeating_every_weekday)
        else ->
            orderedDays(locale)
                .filter { it in days }
                .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
    }

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun RepeatingEditor(
    existing: RecurringCall?,
    scenarios: List<CallScenario>,
    callers: List<CallerPreset>,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (RecurringCall) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val key = existing?.id
    // One bit per day, Monday first, so the choice survives rotation.
    var dayBits by rememberSaveable(key) {
        mutableIntStateOf(existing?.days.orEmpty().fold(0) { bits, day -> bits or (1 shl day.ordinal) })
    }
    var time by rememberSaveable(key) { mutableStateOf(existing?.time ?: LocalTime.of(17, 30)) }
    var callerId by rememberSaveable(key) {
        mutableStateOf(existing?.callerPresetId ?: callers.firstOrNull()?.id.orEmpty())
    }
    var scenarioId by rememberSaveable(key) { mutableStateOf(existing?.scenarioId) }
    var invalid by rememberSaveable(key) { mutableStateOf(false) }
    val newId = rememberSaveable(key) { existing?.id ?: UUID.randomUUID().toString() }
    val days = DayOfWeek.values().filter { dayBits and (1 shl it.ordinal) != 0 }.toSet()
    val scenario = scenarios.firstOrNull { it.id == scenarioId }
    val caller = callers.firstOrNull { it.id == (scenario?.callerPresetId ?: callerId) }
    val noScenario = stringResource(R.string.repeating_no_scenario)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.repeating_add else R.string.repeating_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.repeating_days), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    orderedDays(locale).forEach { day ->
                        FilterChip(
                            selected = day in days,
                            onClick = { dayBits = dayBits xor (1 shl day.ordinal) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                            modifier = Modifier.testTag("repeating-day-${day.name}"),
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> time = LocalTime.of(hour, minute) },
                            time.hour,
                            time.minute,
                            is24Hour,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("repeating-time"),
                ) {
                    val formatted = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
                    Text(stringResource(R.string.schedule_time, formatted))
                }
                if (scenarios.isNotEmpty()) {
                    ChoiceMenu(
                        label = scenario?.name ?: noScenario,
                        options = listOf<Pair<String?, String>>(null to noScenario) + scenarios.map { it.id to it.name },
                        onSelect = { scenarioId = it },
                        tag = "repeating-scenario",
                    )
                }
                if (scenario == null) {
                    ChoiceMenu(
                        label = caller?.displayName ?: stringResource(R.string.schedule_select_caller),
                        options = callers.map { it.id to it.displayName },
                        onSelect = { callerId = it.orEmpty() },
                        tag = "repeating-caller",
                    )
                }
                if (invalid) {
                    Text(stringResource(R.string.repeating_invalid), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (days.isEmpty() || caller == null) {
                        invalid = true
                    } else {
                        onSave(
                            RecurringCall(
                                id = newId,
                                callerPresetId = caller.id,
                                days = days,
                                time = time,
                                scenarioId = scenario?.id,
                                enabled = existing?.enabled ?: true,
                                lastMissedEpochMillis = existing?.lastMissedEpochMillis,
                            ),
                        )
                    }
                },
                modifier = Modifier.testTag("repeating-save"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
