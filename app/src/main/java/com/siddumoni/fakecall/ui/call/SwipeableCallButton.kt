package com.siddumoni.fakecall.ui.call

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

private val SWIPE_DISTANCE = 72.dp

/**
 * A round call button that can be tapped, or dragged along [orientation] until it triggers. With a
 * vertical orientation only an upward drag counts.
 */
@Composable
internal fun SwipeableCallButton(
    @DrawableRes icon: Int,
    description: String,
    color: Color,
    orientation: Orientation,
    tag: String,
    onTrigger: () -> Unit,
) {
    val distance = with(LocalDensity.current) { SWIPE_DISTANCE.toPx() }
    var offset by remember { mutableFloatStateOf(0f) }
    val vertical = orientation == Orientation.Vertical
    CallActionButton(
        icon = icon,
        description = description,
        color = color,
        onClick = onTrigger,
        modifier =
            Modifier
                .absoluteOffset {
                    if (vertical) IntOffset(0, offset.roundToInt()) else IntOffset(offset.roundToInt(), 0)
                }.size(80.dp)
                .testTag(tag)
                .draggable(
                    orientation = orientation,
                    state =
                        rememberDraggableState { delta ->
                            val upperLimit = if (vertical) 0f else distance
                            offset = (offset + delta).coerceIn(-distance, upperLimit)
                        },
                    onDragStopped = {
                        if (abs(offset) >= distance * 0.8f) {
                            offset = 0f
                            onTrigger()
                        } else {
                            animate(offset, 0f) { value, _ -> offset = value }
                        }
                    },
                ),
    )
}
