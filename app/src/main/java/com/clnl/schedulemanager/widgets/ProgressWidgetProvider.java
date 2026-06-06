package com.clnl.schedulemanager.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Schedule;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProgressWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        com.clnl.schedulemanager.utils.PreferenceManager prefManager = new com.clnl.schedulemanager.utils.PreferenceManager(context);
        java.util.TimeZone tz = prefManager.getActualTimeZone();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setTimeZone(tz);
        String today = sdf.format(new Date());
        
        List<Schedule> schedules = dbHelper.getSchedulesByDate(today);
        int total = schedules.size();
        int completed = 0;
        for (Schedule s : schedules) {
            if (s.isCompleted()) completed++;
        }

        int progress = total > 0 ? (completed * 100) / total : 0;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_progress);
        views.setTextViewText(R.id.widget_progress_text, progress + "%");
        views.setProgressBar(R.id.widget_progress_bar, 100, progress, false);
        views.setTextViewText(R.id.widget_status_text, completed + "/" + total + " " + context.getString(R.string.status_completed).toLowerCase());

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ScheduleWidgetProvider.ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new android.content.ComponentName(context, ProgressWidgetProvider.class));
            for (int id : ids) {
                updateAppWidget(context, mgr, id);
            }
        }
    }
}
