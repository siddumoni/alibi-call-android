package com.siddumoni.fakecall.trigger

import android.app.PendingIntent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The Quick Settings button: one tap schedules a call with the saved caller and delay. */
class QuickCallTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            // A button, not a switch: it never looks "on".
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val appContext = applicationContext
        // Outlives the service, which Android may destroy as soon as the shade closes.
        scope.launch {
            val outcome = QuickCall.run(appContext)
            QuickCall.showMessage(appContext, outcome)
            val fix = QuickCall.fixIntent(appContext, outcome) ?: return@launch
            runCatching {
                startActivityAndCollapse(
                    PendingIntent.getActivity(
                        appContext,
                        0,
                        fix,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
