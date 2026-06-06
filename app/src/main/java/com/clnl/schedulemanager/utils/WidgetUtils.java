package com.clnl.schedulemanager.utils;

import android.content.Context;
import android.content.Intent;

import com.clnl.schedulemanager.widgets.ScheduleWidgetProvider;

public class WidgetUtils {
    public static void updateWidget(Context context) {
        Intent intent = new Intent(ScheduleWidgetProvider.ACTION_REFRESH);

        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);

        sendRefreshBroadcast(context, com.clnl.schedulemanager.widgets.ScheduleWidgetProvider.class);
        sendRefreshBroadcast(context, com.clnl.schedulemanager.widgets.HighPriorityWidgetProvider.class);
        sendRefreshBroadcast(context, com.clnl.schedulemanager.widgets.ProgressWidgetProvider.class);
        sendRefreshBroadcast(context, com.clnl.schedulemanager.widgets.CalendarWidgetProvider.class);
    }

    private static void sendRefreshBroadcast(Context context, Class<?> cls) {
        Intent intent = new Intent(context, cls);
        intent.setAction(ScheduleWidgetProvider.ACTION_REFRESH);
        context.sendBroadcast(intent);
    }
}
