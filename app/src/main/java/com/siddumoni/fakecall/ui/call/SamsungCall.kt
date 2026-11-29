package com.siddumoni.fakecall.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.siddumoni.fakecall.R
import com.siddumoni.fakecall.ui.theme.CallPalette

/**
 * Layout following Samsung phone conventions: green and red buttons that are swiped sideways, and
 * in-call controls gathered in a rounded panel.
 */
@Composable
internal fun ColumnScope.SamsungCall(
    content: CallContent,
    actions: CallActions,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CallText(callStatus(content), 15, color = CallPalette.secondaryText)
        CallText(content.name, 32)
        if (content.number.isNotBlank()) CallText(content.number, 17, color = CallPalette.secondaryText)
    }
    Box(Modifier.padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        if (content.phase == CallPhase.ACTIVE && content.controls.keypadVisible) {
            CallKeypad(content.controls.dialed, actions.onKey)
        } else {
            CallerAvatar(content.name, 128.dp)
        }
    }
    when (content.phase) {
        CallPhase.INCOMING ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SwipeableCallButton(
                    icon = R.drawable.ic_call_handset,
                    description = stringResource(R.string.call_answer),
                    color = CallPalette.answer,
                    orientation = Orientation.Horizontal,
                    tag = "call-answer-swipe",
                    onTrigger = actions.onAnswer,
                )
                SwipeableCallButton(
                    icon = R.drawable.ic_call_end,
                    description = stringResource(R.string.call_decline),
                    color = CallPalette.decline,
                    orientation = Orientation.Horizontal,
                    tag = "call-decline-swipe",
                    onTrigger = actions.onHangUp,
                )
            }
        CallPhase.ACTIVE ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                SamsungControlPanel(content.controls, actions)
                CallActionButton(
                    icon = R.drawable.ic_call_end,
                    description = stringResource(R.string.call_end),
                    color = CallPalette.decline,
                    onClick = actions.onHangUp,
                )
            }
        CallPhase.ENDED -> Box(Modifier.size(76.dp))
    }
}

@Composable
private fun SamsungControlPanel(
    controls: CallControls,
    actions: CallActions,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(CallPalette.panel)
                .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            // Shown greyed out, as a phone does when the network does not offer them.
            CallControlButton(
                R.drawable.ic_call_add,
                stringResource(R.string.call_add),
                CircleShape,
                enabled = false,
                modifier = Modifier.weight(1f),
            )
            CallControlButton(
                R.drawable.ic_call_video,
                stringResource(R.string.call_video),
                CircleShape,
                enabled = false,
                modifier = Modifier.weight(1f),
            )
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_hold,
                label = stringResource(R.string.call_hold),
                shape = CircleShape,
                selected = controls.onHold,
                onClick = actions.onToggleHold,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_speaker,
                label = stringResource(R.string.call_speaker),
                shape = CircleShape,
                selected = controls.speaker,
                onClick = actions.onToggleSpeaker,
            )
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_mute,
                label = stringResource(R.string.call_mute),
                shape = CircleShape,
                selected = controls.muted,
                onClick = actions.onToggleMute,
            )
            CallControlButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_call_keypad,
                label = stringResource(if (controls.keypadVisible) R.string.call_hide_keypad else R.string.call_keypad),
                shape = CircleShape,
                onClick = actions.onToggleKeypad,
            )
        }
    }
}
