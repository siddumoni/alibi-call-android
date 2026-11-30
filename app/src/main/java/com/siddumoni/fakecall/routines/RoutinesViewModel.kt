package com.siddumoni.fakecall.routines

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.siddumoni.fakecall.data.preferences.CallerPresetRepository
import com.siddumoni.fakecall.data.preferences.RoutineRepository
import com.siddumoni.fakecall.scheduling.RecurrenceCoordinator
import com.siddumoni.fakecall.scheduling.ScheduleAlarmResult
import com.siddumoni.fakecall.scheduling.ScheduledCallAlarmScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RoutineMessage {
    NONE,
    SCENARIO_STARTED,
    NOTIFICATIONS_REQUIRED,
    EXACT_ALARMS_REQUIRED,
    CALLER_MISSING,
    FAILED,
}

class RoutinesViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val routines = RoutineRepository(application)
    private val callers = CallerPresetRepository(application)
    private val coordinator = RecurrenceCoordinator(application)

    val scenarios: StateFlow<List<CallScenario>> =
        routines.scenarios.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val recurring: StateFlow<List<RecurringCall>> =
        routines.recurring.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _message = MutableStateFlow(RoutineMessage.NONE)
    val message: StateFlow<RoutineMessage> = _message.asStateFlow()

    fun saveScenario(scenario: CallScenario) =
        change {
            routines.saveScenario(scenario)
            // Repeating calls that use it may need a different caller.
            sync()
        }

    fun deleteScenario(id: String) =
        change {
            routines.deleteScenario(id)
            sync()
        }

    fun startScenario(id: String) =
        change {
            val scenario = routines.scenario(id)
            if (scenario == null || callers.presets.first().none { it.id == scenario.callerPresetId }) {
                _message.value = RoutineMessage.CALLER_MISSING
                return@change
            }
            _message.value =
                when (ScenarioStarter(getApplication()).start(scenario)) {
                    ScenarioStartResult.STARTED -> RoutineMessage.SCENARIO_STARTED
                    ScenarioStartResult.NOTIFICATIONS_BLOCKED -> RoutineMessage.NOTIFICATIONS_REQUIRED
                    ScenarioStartResult.EXACT_ALARMS_BLOCKED -> RoutineMessage.EXACT_ALARMS_REQUIRED
                    ScenarioStartResult.FAILED -> RoutineMessage.FAILED
                }
        }

    /** Saving an edit starts the repeating call afresh, so a changed time can still ring today. */
    fun saveRecurring(call: RecurringCall) =
        change {
            routines.saveRecurring(call.copy(lastHandledDate = null))
            sync()
        }

    fun setRecurringEnabled(
        id: String,
        enabled: Boolean,
    ) = change {
        val saved = routines.recurring.first().firstOrNull { it.id == id } ?: return@change
        routines.saveRecurring(saved.copy(enabled = enabled))
        sync()
    }

    fun deleteRecurring(id: String) =
        change {
            routines.deleteRecurring(id)
            sync()
        }

    fun skipNext(id: String) = change { coordinator.skipNext(id) }

    fun clearMessage() {
        _message.value = RoutineMessage.NONE
    }

    private suspend fun sync() {
        val scheduler = ScheduledCallAlarmScheduler(getApplication())
        val allowed = scheduler.canScheduleExactAlarms()
        if (coordinator.sync(scheduleAlarms = allowed) == ScheduleAlarmResult.EXACT_ALARM_PERMISSION_REQUIRED) {
            _message.value = RoutineMessage.EXACT_ALARMS_REQUIRED
        }
    }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = RoutineMessage.NONE
            try {
                block()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                _message.value = RoutineMessage.FAILED
            }
        }
    }
}
