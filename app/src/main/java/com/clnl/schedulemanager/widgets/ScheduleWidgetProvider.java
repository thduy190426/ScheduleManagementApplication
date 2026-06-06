package com.clnl.schedulemanager.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.activities.AddEditScheduleActivity;
import com.clnl.schedulemanager.activities.DetailActivity;
import com.clnl.schedulemanager.activities.MainActivity;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.IntentKeys;

public class ScheduleWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.clnl.schedulemanager.widgets.ACTION_REFRESH";
    public static final String ACTION_WIDGET_CLICK = "com.clnl.schedulemanager.widgets.ACTION_WIDGET_CLICK";
    
    public static final String EXTRA_ITEM_ACTION = "extra_item_action";
    public static final int ACTION_OPEN_DETAIL = 0;
    public static final int ACTION_TOGGLE_COMPLETE = 1;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.schedule_widget);

        Intent intent = new Intent(context, WidgetService.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
        views.setRemoteAdapter(R.id.widget_list, intent);
        views.setEmptyView(R.id.widget_list, R.id.widget_empty_view);

        Intent refreshIntent = new Intent(context, ScheduleWidgetProvider.class);
        refreshIntent.setAction(ACTION_REFRESH);
        PendingIntent refreshPendingIntent = PendingIntent.getBroadcast(context, 0, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent);

        Intent appIntent = new Intent(context, MainActivity.class);
        PendingIntent appPendingIntent = PendingIntent.getActivity(context, 0, appIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_title, appPendingIntent);

        Intent addIntent = new Intent(context, AddEditScheduleActivity.class);
        PendingIntent addPendingIntent = PendingIntent.getActivity(context, 1, addIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_add_new, addPendingIntent);

        Intent clickIntent = new Intent(context, ScheduleWidgetProvider.class);
        clickIntent.setAction(ACTION_WIDGET_CLICK);
        PendingIntent clickPendingIntent = PendingIntent.getBroadcast(context, 0, clickIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        views.setPendingIntentTemplate(R.id.widget_list, clickPendingIntent);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action)) {
            refreshWidget(context);
        } else if (ACTION_WIDGET_CLICK.equals(action)) {
            long scheduleId = intent.getLongExtra("schedule_id", -1);
            int itemAction = intent.getIntExtra(EXTRA_ITEM_ACTION, ACTION_OPEN_DETAIL);
            
            if (scheduleId == -1) return;

            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            Schedule schedule = dbHelper.getScheduleById(scheduleId);
            if (schedule == null) return;

            if (itemAction == ACTION_TOGGLE_COMPLETE) {
                schedule.setCompleted(!schedule.isCompleted());
                dbHelper.updateSchedule(schedule);
                com.clnl.schedulemanager.utils.WidgetUtils.updateWidget(context);
            } else {
                Intent detailIntent = new Intent(context, DetailActivity.class);
                detailIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
                detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(detailIntent);
            }
        }
    }

    private void refreshWidget(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, ScheduleWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        mgr.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
        for (int id : ids) {
            updateAppWidget(context, mgr, id);
        }
    }
}
