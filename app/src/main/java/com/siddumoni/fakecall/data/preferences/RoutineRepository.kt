package com.siddumoni.fakecall.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.siddumoni.fakecall.routines.CallScenario
import com.siddumoni.fakecall.routines.FollowUp
import com.siddumoni.fakecall.routines.RecurringCall
import com.siddumoni.fakecall.routines.RoutineCodecs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import java.util.Locale

private val Context.routinesDataStore: DataStore<Preferences> by
    preferencesDataStore(
        name = "routines",
        corruptionHandler = recoverCorruptPreferences(),
    )

/** App-private persistence for scenarios, repeating calls and pending reminders. */
class RoutineRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.routinesDataStore

    private val data: Flow<Preferences> =
        dataStore.data.catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }

    val scenarios: Flow<List<CallScenario>> =
        data.map { preferences ->
            preferences[SCENARIOS_KEY]
                .orEmpty()
                .mapNotNull(RoutineCodecs::decodeScenario)
                .sortedBy { it.name.lowercase(Locale.ROOT) }
        }

    val recurring: Flow<List<RecurringCall>> =
        data.map { preferences ->
            preferences[RECURRING_KEY]
                .orEmpty()
                .mapNotNull(RoutineCodecs::decodeRecurring)
                .sortedWith(compareBy({ it.time }, { it.id }))
        }

    val followUps: Flow<List<FollowUp>> =
        data.map { preferences ->
            preferences[FOLLOW_UPS_KEY].orEmpty().mapNotNull(RoutineCodecs::decodeFollowUp)
        }

    suspend fun scenario(id: String?): CallScenario? = id?.let { wanted -> scenarios.first().firstOrNull { it.id == wanted } }

    suspend fun saveScenario(scenario: CallScenario) {
        require(scenario.isValid) { "Invalid scenario." }
        replace(SCENARIOS_KEY, RoutineCodecs::decodeScenario, { it.id }, scenario.id, RoutineCodecs.encode(scenario))
    }

    suspend fun deleteScenario(id: String) {
        replace(SCENARIOS_KEY, RoutineCodecs::decodeScenario, { it.id }, id, null)
    }

    suspend fun saveRecurring(call: RecurringCall) {
        require(call.days.isNotEmpty()) { "Choose at least one day." }
        replace(RECURRING_KEY, RoutineCodecs::decodeRecurring, { it.id }, call.id, RoutineCodecs.encode(call))
    }

    suspend fun deleteRecurring(id: String) {
        replace(RECURRING_KEY, RoutineCodecs::decodeRecurring, { it.id }, id, null)
    }

    /** Records that [date] is dealt with, and when it was missed if it was. Unknown IDs are ignored. */
    suspend fun markHandled(
        id: String,
        date: LocalDate,
        missedAtEpochMillis: Long? = null,
    ) {
        dataStore.edit { preferences ->
            val entries = preferences[RECURRING_KEY].orEmpty()
            preferences[RECURRING_KEY] =
                entries
                    .mapNotNull(RoutineCodecs::decodeRecurring)
                    .map { saved ->
                        if (saved.id != id) {
                            saved
                        } else {
                            saved.copy(
                                lastHandledDate = maxOf(date, saved.lastHandledDate ?: date),
                                lastMissedEpochMillis = missedAtEpochMillis ?: saved.lastMissedEpochMillis,
                            )
                        }
                    }.mapTo(mutableSetOf()) { RoutineCodecs.encode(it) }
        }
    }

    suspend fun saveFollowUp(followUp: FollowUp) {
        replace(FOLLOW_UPS_KEY, RoutineCodecs::decodeFollowUp, { it.id }, followUp.id, RoutineCodecs.encode(followUp))
    }

    /** Removes and returns the reminder, so that it can only be shown once. */
    suspend fun takeFollowUp(id: String): FollowUp? {
        var taken: FollowUp? = null
        dataStore.edit { preferences ->
            val records = preferences[FOLLOW_UPS_KEY].orEmpty().mapNotNull(RoutineCodecs::decodeFollowUp)
            taken = records.firstOrNull { it.id == id }
            preferences[FOLLOW_UPS_KEY] =
                records.filterNot { it.id == id }.mapTo(mutableSetOf()) { RoutineCodecs.encode(it) }
        }
        return taken
    }

    private suspend fun <T> replace(
        key: Preferences.Key<Set<String>>,
        decode: (String) -> T?,
        idOf: (T) -> String,
        id: String,
        encoded: String?,
    ) {
        dataStore.edit { preferences ->
            val kept =
                preferences[key]
                    .orEmpty()
                    .filter { raw -> decode(raw)?.let { idOf(it) != id } == true }
                    .toMutableSet()
            encoded?.let(kept::add)
            preferences[key] = kept
        }
    }

    private companion object {
        val SCENARIOS_KEY = stringSetPreferencesKey("scenarios")
        val RECURRING_KEY = stringSetPreferencesKey("recurring")
        val FOLLOW_UPS_KEY = stringSetPreferencesKey("follow_ups")
    }
}
