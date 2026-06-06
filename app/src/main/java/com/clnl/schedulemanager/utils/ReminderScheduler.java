package com.clnl.schedulemanager.utils;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import timber.log.Timber;

import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.receivers.ReminderReceiver;

import java.util.Calendar;

public class ReminderScheduler {

    @SuppressLint("ScheduleExactAlarm")
    public static void scheduleReminder(Context context, Schedule schedule) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Calendar calendar = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getStartTime(), context);
        long eventStartTime = calendar.getTimeInMillis();
        long currentTime = System.currentTimeMillis();

        
        if (eventStartTime > currentTime) {
            Intent mainIntent = new Intent(context, ReminderReceiver.class);
            mainIntent.putExtra(IntentKeys.EXTRA_SCHEDULE_ID, schedule.getId());
            mainIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
            mainIntent.putExtra("is_reminder", false);

            int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            PendingIntent mainPendingIntent = PendingIntent.getBroadcast(context, (int) schedule.getId(), mainIntent, flags);
            scheduleAlarm(alarmManager, eventStartTime, mainPendingIntent);
            Timber.d("Scheduled main notification for ID %d at %s", schedule.getId(), new java.util.Date(eventStartTime));
        }

        
        if (schedule.getReminderMinutes() > 0) {
            long notifyTime = eventStartTime - (schedule.getReminderMinutes() * 60000L);
            if (notifyTime > currentTime) {
                Intent reminderIntent = new Intent(context, ReminderReceiver.class);
                reminderIntent.putExtra(IntentKeys.EXTRA_SCHEDULE_ID, schedule.getId());
                reminderIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
                reminderIntent.putExtra("is_reminder", true);

                int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
                
                PendingIntent reminderPendingIntent = PendingIntent.getBroadcast(context, (int) (schedule.getId() + 5000), reminderIntent, flags);
                scheduleAlarm(alarmManager, notifyTime, reminderPendingIntent);
                Timber.d("Scheduled pre-reminder for ID %d at %s", schedule.getId(), new java.util.Date(notifyTime));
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
                (int) schedule.getId(),
                intent,
                flags
        );

        scheduleAlarm(alarmManager, timeInMillis, pendingIntent);
        Timber.d("Scheduled custom reminder for ID %d at %d", schedule.getId(), timeInMillis);
    }

    @SuppressLint("ScheduleExactAlarm")
    private static void scheduleAlarm(AlarmManager alarmManager, long triggerTime, PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(triggerTime, pendingIntent);
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
                Timber.d("Scheduled absolute exact alarm (setAlarmClock)");
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            Timber.e(e, "Fallback to setAndAllowWhileIdle due to permission");
        }
    }

    public static void cancelReminder(Context context, long scheduleId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        
        PendingIntent mainPendingIntent = PendingIntent.getBroadcast(context, (int) scheduleId, intent, flags);
        alarmManager.cancel(mainPendingIntent);

        
        PendingIntent prePendingIntent = PendingIntent.getBroadcast(context, (int) (scheduleId + 5000), intent, flags);
        alarmManager.cancel(prePendingIntent);

        Timber.d("Cancelled reminders (main & pre) for ID %d", scheduleId);
    }
}
