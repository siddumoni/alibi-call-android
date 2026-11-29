package com.siddumoni.fakecall.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.callers.CallerPreset
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.RoutineMessage
import com.siddumoni.fakecall.settings.CallSettings
import java.util.UUID

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun ScenariosScreen(
    scenarios: List<CallScenario>,
    callers: List<CallerPreset>,
    message: RoutineMessage,
    notificationsAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    onSave: (CallScenario) -> Unit,
    onDelete: (String) -> Unit,
    onStart: (String) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = scenarios.firstOrNull { it.id == editingId }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("scenarios-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.scenarios_description),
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
            modifier = Modifier.fillMaxWidth().testTag("scenario-add"),
        ) {
            Text(stringResource(R.string.scenario_add))
        }
        if (callers.isEmpty()) Text(stringResource(R.string.schedule_requires_caller))
        if (scenarios.isEmpty()) Text(stringResource(R.string.scenarios_empty))
        scenarios.forEach { scenario ->
            val caller = callers.firstOrNull { it.id == scenario.callerPresetId }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(scenario.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        caller?.displayName ?: stringResource(R.string.schedule_caller_missing),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(scenarioSummary(scenario), style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onStart(scenario.id) },
                            enabled = caller != null,
                            modifier = Modifier.testTag("scenario-start-${scenario.id}"),
                        ) {
                            Text(stringResource(R.string.scenario_start))
                        }
                        TextButton(
                            onClick = {
                                creating = false
                                editingId = scenario.id
                            },
                            modifier = Modifier.testTag("scenario-edit-${scenario.id}"),
                        ) {
                            Text(stringResource(R.string.edit))
                        }
                        TextButton(
                            onClick = { deletingId = scenario.id },
                            modifier = Modifier.testTag("scenario-delete-${scenario.id}"),
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        ScenarioEditor(
            existing = editing,
            callers = callers,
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
            title = stringResource(R.string.scenario_delete_title),
            message = stringResource(R.string.scenario_delete_message),
            onConfirm = {
                onDelete(id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }
}

@Composable
private fun scenarioSummary(scenario: CallScenario): String {
    val parts =
        mutableListOf(
            stringResource(R.string.scenario_summary_delay, durationText(scenario.delaySeconds)),
            stringResource(R.string.scenario_summary_ring, durationText(scenario.ringSeconds)),
        )
    parts +=
        if (scenario.talkSeconds > 0) {
            stringResource(R.string.scenario_summary_talk, durationText(scenario.talkSeconds))
        } else {
            stringResource(R.string.scenario_summary_talk_open)
        }
    if (scenario.followUpMinutes > 0) {
        parts += stringResource(R.string.scenario_summary_follow_up, durationText(scenario.followUpMinutes * 60))
    }
    return parts.joinToString(" · ")
}

@Composable
private fun ScenarioEditor(
    existing: CallScenario?,
    callers: List<CallerPreset>,
    onDismiss: () -> Unit,
    onSave: (CallScenario) -> Unit,
) {
    val start =
        existing ?: CallScenario(
            id = "",
            name = "",
            callerPresetId = callers.firstOrNull()?.id.orEmpty(),
        )
    val key = existing?.id
    var name by rememberSaveable(key) { mutableStateOf(start.name) }
    var callerId by rememberSaveable(key) { mutableStateOf(start.callerPresetId) }
    var minutes by rememberSaveable(key) { mutableStateOf((start.delaySeconds / 60).toString()) }
    var seconds by rememberSaveable(key) { mutableStateOf((start.delaySeconds % 60).toString()) }
    var ring by rememberSaveable(key) { mutableStateOf(start.ringSeconds.toString()) }
    var talk by rememberSaveable(key) { mutableStateOf(start.talkSeconds.toString()) }
    var followUp by rememberSaveable(key) { mutableStateOf(start.followUpMinutes.toString()) }
    var note by rememberSaveable(key) { mutableStateOf(start.followUpNote) }
    var invalid by rememberSaveable(key) { mutableStateOf(false) }
    val newId = rememberSaveable(key) { existing?.id ?: UUID.randomUUID().toString() }
    val caller = callers.firstOrNull { it.id == callerId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.scenario_add else R.string.scenario_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(CallScenario.MAX_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.scenario_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("scenario-name"),
                )
                ChoiceMenu(
                    label = caller?.displayName ?: stringResource(R.string.schedule_select_caller),
                    options = callers.map { it.id to it.displayName },
                    onSelect = { callerId = it.orEmpty() },
                    tag = "scenario-caller",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        value = minutes,
                        onChange = { minutes = it },
                        label = stringResource(R.string.scenario_delay_minutes),
                        tag = "scenario-delay-minutes",
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = seconds,
                        onChange = { seconds = it },
                        label = stringResource(R.string.scenario_delay_seconds),
                        tag = "scenario-delay-seconds",
                        modifier = Modifier.weight(1f),
                    )
                }
                NumberField(ring, { ring = it }, stringResource(R.string.scenario_ring), "scenario-ring")
                NumberField(talk, { talk = it }, stringResource(R.string.scenario_talk), "scenario-talk")
                NumberField(followUp, { followUp = it }, stringResource(R.string.scenario_follow_up), "scenario-follow-up")
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(CallScenario.MAX_NOTE_LENGTH) },
                    label = { Text(stringResource(R.string.scenario_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("scenario-note"),
                )
                if (invalid) {
                    Text(stringResource(R.string.scenario_invalid), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val delay = CallSettings.delayFrom(minutes, seconds)
                    val scenario =
                        CallScenario(
                            id = newId,
                            name = name.trim(),
                            callerPresetId = caller?.id.orEmpty(),
                            delaySeconds = delay ?: 0,
                            ringSeconds = ring.toIntOrNull() ?: 0,
                            talkSeconds = if (talk.isBlank()) 0 else talk.toIntOrNull() ?: -1,
                            followUpMinutes = if (followUp.isBlank()) 0 else followUp.toIntOrNull() ?: -1,
                            followUpNote = note.trim(),
                        )
                    if (caller != null && scenario.isValid) onSave(scenario) else invalid = true
                },
                modifier = Modifier.testTag("scenario-save"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next -> onChange(next.filter(Char::isDigit).take(4)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth().testTag(tag),
    )
}
