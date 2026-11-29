package com.siddumoni.fakecall.trigger

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.siddumoni.fakecall.R

/** The entries shown on long-pressing the app icon; each can be dragged to the home screen. */
object QuickCallShortcuts {
    private data class Entry(
        val id: String,
        val label: Int,
        val delaySeconds: Int,
    )

    private val ENTRIES =
        listOf(
            Entry("call_10s", R.string.shortcut_call_10_seconds, 10),
            Entry("call_1m", R.string.shortcut_call_1_minute, 60),
            Entry("call_5m", R.string.shortcut_call_5_minutes, 300),
        )

    fun publish(context: Context) {
        val shortcuts =
            ENTRIES.mapIndexed { index, entry ->
                ShortcutInfo
                    .Builder(context, entry.id)
                    .setShortLabel(context.getString(entry.label))
                    .setIcon(Icon.createWithResource(context, R.drawable.ic_shortcut_call))
                    .setIntent(QuickCallActivity.intent(context, entry.delaySeconds))
                    .setRank(index)
                    .build()
            }
        // Returns false when rate limited; the previous shortcuts then stay in place.
        context.getSystemService(ShortcutManager::class.java).setDynamicShortcuts(shortcuts)
    }
}
