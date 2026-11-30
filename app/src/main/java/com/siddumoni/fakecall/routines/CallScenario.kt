package com.siddumoni.fakecall.routines

import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import com.siddumoni.fakecall.settings.CallSettings

/** A saved way of calling: who, when, how long it rings and talks, and what to remind afterwards. */
data class CallScenario(
    val id: String,
    val name: String,
    val callerPresetId: String,
    val delaySeconds: Int = DEFAULT_DELAY_SECONDS,
    val ringSeconds: Int = DEFAULT_RING_SECONDS,
    /** Zero keeps an answered call going until the user ends it. */
    val talkSeconds: Int = 0,
    /** Zero means no reminder. */
    val followUpMinutes: Int = 0,
    val followUpNote: String = "",
) {
    val isValid: Boolean
        get() =
            name.isNotBlank() &&
                name.length <= MAX_NAME_LENGTH &&
                delaySeconds in CallSettings.MIN_DELAY_SECONDS..CallSettings.MAX_DELAY_SECONDS &&
                ringSeconds in MIN_RING_SECONDS..MAX_RING_SECONDS &&
                (talkSeconds == 0 || talkSeconds in MIN_TALK_SECONDS..MAX_TALK_SECONDS) &&
                followUpMinutes in 0..MAX_FOLLOW_UP_MINUTES &&
                followUpNote.length <= MAX_NOTE_LENGTH

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val MAX_NOTE_LENGTH = 80
        const val DEFAULT_DELAY_SECONDS = 5 * 60
        const val DEFAULT_RING_SECONDS = (ScheduledCallAlarmScheduler.RING_TIMEOUT_MILLIS / 1_000L).toInt()
        const val MIN_RING_SECONDS = 5
        const val MAX_RING_SECONDS = 60
        const val MIN_TALK_SECONDS = 5
        const val MAX_TALK_SECONDS = 60 * 60
        const val MAX_FOLLOW_UP_MINUTES = 24 * 60

        /** How long a call rings: the scenario's choice, otherwise the standard ring. */
        fun ringMillis(scenario: CallScenario?): Long =
            scenario?.let { it.ringSeconds * 1_000L } ?: ScheduledCallAlarmScheduler.RING_TIMEOUT_MILLIS
    }
}
