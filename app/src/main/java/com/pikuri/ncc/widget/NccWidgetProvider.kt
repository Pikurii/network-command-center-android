package com.pikuri.ncc.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.pikuri.ncc.MainActivity
import com.pikuri.ncc.R
import com.pikuri.ncc.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NccWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllWidgets(context)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, NccWidgetProvider::class.java))
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val snap = SettingsStore(context).getWidgetSnapshot()
                val status = snap["status"] ?: "ok"
                val dotColor = when (status) {
                    "critical", "offline" -> Color.parseColor("#E5484D")
                    "warning" -> Color.parseColor("#E5A93C")
                    else -> Color.parseColor("#4CC38A")
                }

                val openIntent = Intent(context, MainActivity::class.java)
                val pending = PendingIntent.getActivity(
                    context,
                    0,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                for (id in ids) {
                    val views = RemoteViews(context.packageName, R.layout.widget_ncc)
                    views.setTextColor(R.id.widget_status_dot, dotColor)
                    views.setTextViewText(R.id.widget_ping, snap["ping"] ?: "- ms")
                    views.setTextViewText(R.id.widget_sla, snap["sla"] ?: "- %")
                    views.setTextViewText(R.id.widget_speed, snap["speed"] ?: "- / -")
                    views.setTextViewText(R.id.widget_updated, snap["updated"] ?: "--:--")
                    views.setOnClickPendingIntent(R.id.widget_root, pending)
                    mgr.updateAppWidget(id, views)
                }
            }
        }
    }
}
