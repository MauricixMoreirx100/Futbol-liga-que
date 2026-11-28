package bo.futbol.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import bo.futbol.app.MainActivity
import bo.futbol.app.R
import bo.futbol.app.data.MatchRepository

class MatchesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MatchesWidgetProvider::class.java)
            )
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_matches)
            val favTeam = MatchRepository.getFavoriteTeam(context)
            val top3 = MatchRepository.getTodayTopThreeForWidget(context)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val rows = listOf(
                Triple(R.id.row_1, Triple(R.id.row1_home, R.id.row1_time, R.id.row1_away), 0),
                Triple(R.id.row_2, Triple(R.id.row2_home, R.id.row2_time, R.id.row2_away), 1),
                Triple(R.id.row_3, Triple(R.id.row3_home, R.id.row3_time, R.id.row3_away), 2)
            )

            for ((rowId, textIds, index) in rows) {
                val match = top3.getOrNull(index)
                if (match == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    val isFav = MatchRepository.isFavoriteMatch(match, favTeam)
                    views.setInt(
                        rowId,
                        "setBackgroundResource",
                        if (isFav) R.drawable.widget_row_fav_bg else R.drawable.widget_row_bg
                    )
                    views.setTextViewText(textIds.first, match.home)
                    views.setTextViewText(textIds.second, if (isFav) "★ ${match.time}" else match.time)
                    views.setTextViewText(textIds.third, match.away)
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
