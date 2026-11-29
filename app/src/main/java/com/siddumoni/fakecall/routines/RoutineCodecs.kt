package com.siddumoni.fakecall.routines

import java.nio.charset.StandardCharsets
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Base64
import java.util.UUID

/** Versioned, delimiter-safe storage encodings. Unreadable or invalid records are ignored. */
object RoutineCodecs {
    private const val VERSION = "1"

    fun encode(scenario: CallScenario): String =
        listOf(
            VERSION,
            scenario.id,
            text(scenario.name),
            scenario.callerPresetId,
            scenario.delaySeconds.toString(),
            scenario.ringSeconds.toString(),
            scenario.talkSeconds.toString(),
            scenario.followUpMinutes.toString(),
            text(scenario.followUpNote),
        ).joinToString("|")

    fun decodeScenario(raw: String): CallScenario? =
        decode(raw, size = 9) { parts ->
            CallScenario(
                id = uuid(parts[1]),
                name = plain(parts[2]),
                callerPresetId = uuid(parts[3]),
                delaySeconds = parts[4].toInt(),
                ringSeconds = parts[5].toInt(),
                talkSeconds = parts[6].toInt(),
                followUpMinutes = parts[7].toInt(),
                followUpNote = plain(parts[8]),
            ).takeIf { it.isValid }
        }

    fun encode(call: RecurringCall): String =
        listOf(
            VERSION,
            call.id,
            call.callerPresetId,
            call.days.sorted().joinToString(",") { it.value.toString() },
            call.time.toSecondOfDay().toString(),
            call.scenarioId.orEmpty(),
            call.enabled.toString(),
            call.lastHandledDate?.toString().orEmpty(),
            call.lastMissedEpochMillis?.toString().orEmpty(),
        ).joinToString("|")

    fun decodeRecurring(raw: String): RecurringCall? =
        decode(raw, size = 9) { parts ->
            RecurringCall(
                id = uuid(parts[1]),
                callerPresetId = uuid(parts[2]),
                days = parts[3].split(",").map { DayOfWeek.of(it.toInt()) }.toSet(),
                time = LocalTime.ofSecondOfDay(parts[4].toLong()),
                scenarioId = parts[5].ifEmpty { null }?.let(::uuid),
                enabled = parts[6].toBooleanStrict(),
                lastHandledDate = parts[7].ifEmpty { null }?.let(LocalDate::parse),
                lastMissedEpochMillis = parts[8].ifEmpty { null }?.toLong(),
            )
        }

    fun encode(followUp: FollowUp): String =
        listOf(
            VERSION,
            followUp.id,
            followUp.dueEpochMillis.toString(),
            text(followUp.title),
            text(followUp.note),
        ).joinToString("|")

    fun decodeFollowUp(raw: String): FollowUp? =
        decode(raw, size = 5) { parts ->
            FollowUp(
                id = uuid(parts[1]),
                dueEpochMillis = parts[2].toLong(),
                title = plain(parts[3]),
                note = plain(parts[4]),
            )
        }

    private fun <T> decode(
        raw: String,
        size: Int,
        build: (List<String>) -> T?,
    ): T? {
        val parts = raw.split("|")
        if (parts.size != size || parts[0] != VERSION) return null
        return runCatching { build(parts) }.getOrNull()
    }

    private fun text(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun plain(value: String): String = String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    private fun uuid(value: String): String {
        require(UUID.fromString(value).toString() == value.lowercase())
        return value
    }
}
