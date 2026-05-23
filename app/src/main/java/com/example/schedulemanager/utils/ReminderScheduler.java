package com.example.schedulemanager.utils;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.receivers.ReminderReceiver;

import java.util.Calendar;

public class ReminderScheduler {

    private static final String TAG = "ReminderScheduler";

    @SuppressLint("ScheduleExactAlarm")
    public static void scheduleReminder(Context context, Schedule schedule) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Calendar calendar = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getStartTime(), context);
        long eventStartTime = calendar.getTimeInMillis();
        long currentTime = System.currentTimeMillis();

        // 1. Schedule Main Event Notification (at start time)
        if (eventStartTime > currentTime) {
            Intent mainIntent = new Intent(context, ReminderReceiver.class);
            mainIntent.putExtra(IntentKeys.EXTRA_SCHEDULE_ID, schedule.getId());
            mainIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
            mainIntent.putExtra("is_reminder", false);

            int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            PendingIntent mainPendingIntent = PendingIntent.getBroadcast(context, schedule.getId(), mainIntent, flags);
            scheduleAlarm(alarmManager, eventStartTime, mainPendingIntent);
            Log.d(TAG, "Scheduled main notification for ID " + schedule.getId() + " at " + new java.util.Date(eventStartTime));
        }

        // 2. Schedule Pre-event Reminder (x minutes before)
        if (schedule.getReminderMinutes() > 0) {
            long notifyTime = eventStartTime - (schedule.getReminderMinutes() * 60000L);
            if (notifyTime > currentTime) {
                Intent reminderIntent = new Intent(context, ReminderReceiver.class);
                reminderIntent.putExtra(IntentKeys.EXTRA_SCHEDULE_ID, schedule.getId());
                reminderIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
                reminderIntent.putExtra("is_reminder", true);

                int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
                // Use a different request code for the reminder
                PendingIntent reminderPendingIntent = PendingIntent.getBroadcast(context, schedule.getId() + 5000, reminderIntent, flags);
                scheduleAlarm(alarmManager, notifyTime, reminderPendingIntent);
                Log.d(TAG, "Scheduled pre-reminder for ID " + schedule.getId() + " at " + new java.util.Date(notifyTime));
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    public static void scheduleCustomReminder(Context context, Schedule schedule, long timeInMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(IntentKeys.EXTRA_SCHEDULE_ID, schedule.getId());
        intent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        intent.putExtra("is_reminder", schedule.getReminderMinutes() > 0);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                schedule.getId(),
                intent,
                flags
        );

        scheduleAlarm(alarmManager, timeInMillis, pendingIntent);
        Log.d(TAG, "Scheduled custom reminder for ID " + schedule.getId() + " at " + timeInMillis);
    }

    @SuppressLint("ScheduleExactAlarm")
    private static void scheduleAlarm(AlarmManager alarmManager, long triggerTime, PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(triggerTime, pendingIntent);
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
                Log.d(TAG, "Scheduled absolute exact alarm (setAlarmClock)");
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            Log.e(TAG, "Fallback to setAndAllowWhileIdle due to permission", e);
        }
    }

    public static void cancelReminder(Context context, int scheduleId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                scheduleId,
                intent,
                flags
        );

        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "Cancelled reminder for ID " + scheduleId);
    }
}
