package com.siddumoni.fakecall.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.routines.RoutineMessage

/** A button showing the current choice, which opens a menu of the others. */
@Composable
internal fun ChoiceMenu(
    label: String,
    options: List<Pair<String?, String>>,
    onSelect: (String?) -> Unit,
    tag: String,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().testTag(tag)) {
            Text(label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("routine-delete-confirm")) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Permission prompts and the result of the last action, shared by both routine screens. */
@Composable
internal fun RoutineNotices(
    message: RoutineMessage,
    notificationsAllowed: Boolean,
    exactAlarmAllowed: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit,
) {
    if (!notificationsAllowed) {
        PermissionNotice(
            message = stringResource(R.string.schedule_notifications_required),
            actionLabel = stringResource(R.string.schedule_enable_notifications),
            onAction = onRequestNotifications,
        )
    }
    if (!exactAlarmAllowed) {
        PermissionNotice(
            message = stringResource(R.string.routine_exact_required),
            actionLabel = stringResource(R.string.schedule_open_exact_settings),
            onAction = onRequestExactAlarms,
        )
    }
    val result =
        when (message) {
            RoutineMessage.SCENARIO_STARTED -> R.string.scenario_started
            RoutineMessage.CALLER_MISSING -> R.string.schedule_caller_missing
            RoutineMessage.FAILED -> R.string.routine_failed
            else -> null
        }
    if (result != null) {
        Text(
            text = stringResource(result),
            color =
                if (message == RoutineMessage.SCENARIO_STARTED) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
        )
    }
}

/** "45 s", "5 min" or "1 min 30 s". */
@Composable
internal fun durationText(seconds: Int): String =
    when {
        seconds < 60 -> stringResource(R.string.duration_seconds, seconds)
        seconds % 60 == 0 -> stringResource(R.string.duration_minutes, seconds / 60)
        else -> stringResource(R.string.duration_minutes_seconds, seconds / 60, seconds % 60)
    }
