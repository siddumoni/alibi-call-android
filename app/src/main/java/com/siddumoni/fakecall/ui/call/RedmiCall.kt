package com.siddumoni.fakecall.ui.call

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.ui.theme.CallPalette

/**
 * Layout following Redmi phone conventions: the caller at the top, buttons swiped upwards to act,
 * and rounded-square in-call controls.
 */
@Composable
internal fun ColumnScope.RedmiCall(
    content: CallContent,
    actions: CallActions,
) {
    Column(
        modifier = Modifier.padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CallerAvatar(content.name, 88.dp)
        CallText(content.name, 30)
        if (content.number.isNotBlank()) CallText(content.number, 15, color = CallPalette.secondaryText)
        CallText(callStatus(content), 15, color = CallPalette.secondaryText)
    }
    Box(Modifier.padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        if (content.phase == CallPhase.ACTIVE) {
            if (content.controls.keypadVisible) {
                CallKeypad(content.controls.dialed, actions.onKey)
            } else {
                RedmiControlGrid(content.controls, actions)
            }
        }
    }
    when (content.phase) {
        CallPhase.INCOMING ->
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                CallText(stringResource(R.string.call_swipe_up), 13, color = CallPalette.secondaryText)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SwipeableCallButton(
                        icon = R.drawable.ic_call_end,
                        description = stringResource(R.string.call_decline),
                        color = CallPalette.decline,
                        orientation = Orientation.Vertical,
                        tag = "call-decline-swipe",
                        onTrigger = actions.onHangUp,
                    )
                    SwipeableCallButton(
                        icon = R.drawable.ic_call_handset,
                        description = stringResource(R.string.call_answer),
                        color = CallPalette.answer,
                        orientation = Orientation.Vertical,
                        tag = "call-answer-swipe",
                        onTrigger = actions.onAnswer,
                    )
                }
            }
        CallPhase.ACTIVE ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CallActionButton(
                    icon = R.drawable.ic_call_end,
                    description = stringResource(R.string.call_end),
                    color = CallPalette.decline,
                    onClick = actions.onHangUp,
                )
                if (content.controls.keypadVisible) {
                    CallControlButton(
                        icon = R.drawable.ic_call_keypad,
                        label = stringResource(R.string.call_hide_keypad),
                        shape = RoundedCornerShape(20.dp),
                        onClick = actions.onToggleKeypad,
                    )
                }
            }
        CallPhase.ENDED -> Box(Modifier.size(76.dp))
    }
}

@Composable
private fun RedmiControlGrid(
    controls: CallControls,
    actions: CallActions,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_hold,
                label = stringResource(R.string.call_hold),
                shape = shape,
                selected = controls.onHold,
                onClick = actions.onToggleHold,
            )
            // Shown greyed out, as a phone does when the network does not offer them.
            CallControlButton(
                R.drawable.ic_call_add,
                stringResource(R.string.call_add),
                shape,
                enabled = false,
                modifier = Modifier.weight(1f),
            )
            CallControlButton(
                R.drawable.ic_call_video,
                stringResource(R.string.call_video),
                shape,
                enabled = false,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_mute,
                label = stringResource(R.string.call_mute),
                shape = shape,
                selected = controls.muted,
                onClick = actions.onToggleMute,
            )
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_keypad,
                label = stringResource(R.string.call_keypad),
                shape = shape,
                onClick = actions.onToggleKeypad,
            )
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_speaker,
                label = stringResource(R.string.call_speaker),
                shape = shape,
                selected = controls.speaker,
                onClick = actions.onToggleSpeaker,
            )
        }
    }
}
