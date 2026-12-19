package com.productivityhub.mobile.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.productivityhub.mobile.MainActivity
import com.productivityhub.mobile.R
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.data.RoutineRepository
import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.data.TasksRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File

class ProductivityWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, ProductivityWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val paths = SuitePaths(File(context.filesDir, "suite"))
            val enabled = runBlocking { FeaturePreferences(context).enabledModules.first() }

            val parts = mutableListOf<String>()
            if (FeatureModule.ROUTINE in enabled) {
                val routine = RoutineRepository(paths).loadState()
                parts.add("Routine: ${routine.done.size}/${routine.totalCount}")
            }
            if (FeatureModule.TASKS in enabled) {
                val pending = TasksRepository(paths).loadTasks().count { !it.done }
                parts.add("Tasks: $pending pending")
            }
            val summary = if (parts.isEmpty()) "Tap to open" else parts.joinToString(" · ")

            val openIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val views = RemoteViews(context.packageName, R.layout.widget_overview).apply {
                setTextViewText(R.id.widget_summary, summary)
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
