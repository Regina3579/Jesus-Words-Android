package com.iregina.jesuswords.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * Keeps every placed widget on today's verse: an alarm at each local midnight, plus a
 * refresh whenever the app opens, the phone restarts, the app updates or the clock changes.
 * (`updatePeriodMillis` in the widget info is a further fallback.)
 */
object WidgetUpdater {
    private const val REQUEST_CODE = 9100

    /**
     * The alarm may fire up to this long after midnight. It is not a wake-up alarm: on a
     * sleeping phone it runs as soon as the screen comes on, which is when the widget is seen.
     */
    private const val WINDOW_MILLIS = 10 * 60 * 1000L

    private val receivers = listOf(
        SmallVerseWidgetReceiver::class.java,
        MediumVerseWidgetReceiver::class.java,
        LargeVerseWidgetReceiver::class.java,
    )

    /** The ids of all placed Jesus Words widgets (every size). */
    fun widgetIds(context: Context): List<Int> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        return receivers.flatMap { manager.getAppWidgetIds(ComponentName(context, it)).asList() }
    }

    /** Re-draws every placed widget and schedules the next midnight refresh. */
    suspend fun refreshAll(context: Context, widget: GlanceAppWidget = VerseWidget()) {
        val ids = widgetIds(context)
        if (ids.isNotEmpty()) {
            val glance = GlanceAppWidgetManager(context)
            ids.forEach { id -> runCatching { widget.update(context, glance.getGlanceIdBy(id)) } }
        }
        scheduleMidnight(context)
    }

    /** Schedules the next local-midnight refresh, or cancels it when no widget is placed. */
    fun scheduleMidnight(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        if (widgetIds(context).isEmpty()) {
            alarms.cancel(midnightIntent(context))
            return
        }
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
        alarms.setWindow(AlarmManager.RTC, nextMidnight, WINDOW_MILLIS, midnightIntent(context))
    }

    private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, WidgetMidnightReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Fired by the midnight alarm: shows the new day's verse and background. */
class WidgetMidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WidgetUpdater.refreshAll(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

/** The three picker entries share one widget; only their default size differs. */
open class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdater.scheduleMidnight(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // Cancels the alarm once the last widget of any size is removed.
        WidgetUpdater.scheduleMidnight(context)
    }
}

class SmallVerseWidgetReceiver : VerseWidgetReceiver()
class MediumVerseWidgetReceiver : VerseWidgetReceiver()
class LargeVerseWidgetReceiver : VerseWidgetReceiver()
