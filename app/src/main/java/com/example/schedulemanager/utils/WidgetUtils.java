package com.example.schedulemanager.utils;

import android.content.Context;
import android.content.Intent;

import com.example.schedulemanager.widgets.ScheduleWidgetProvider;

public class WidgetUtils {
    public static void updateWidget(Context context) {
        Intent intent = new Intent(context, ScheduleWidgetProvider.class);
        intent.setAction(ScheduleWidgetProvider.ACTION_REFRESH);
        context.sendBroadcast(intent);
    }
}
