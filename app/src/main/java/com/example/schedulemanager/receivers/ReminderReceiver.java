package com.example.schedulemanager.receivers;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.PowerManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.schedulemanager.R;
import com.example.schedulemanager.activities.DetailActivity;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.models.Recurrence;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.utils.DateTimeUtils;
import com.example.schedulemanager.utils.IntentKeys;
import com.example.schedulemanager.utils.NotificationHelper;
import com.example.schedulemanager.utils.PreferenceManager;
import com.example.schedulemanager.utils.ReminderScheduler;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        context = com.example.schedulemanager.utils.LocaleHelper.onAttach(context);
        String action = intent.getAction();
        Schedule schedule = intent.getParcelableExtra(IntentKeys.EXTRA_SCHEDULE);
        
        if (IntentKeys.ACTION_MARK_COMPLETED.equals(action)) {
            handleMarkCompleted(context, schedule);
            return;
        } else if (IntentKeys.ACTION_SNOOZE.equals(action)) {
            handleSnooze(context, schedule);
            return;
        } else if (IntentKeys.ACTION_DELETE.equals(action)) {
            handleDelete(context, schedule);
            return;
        }

        if (schedule == null) {
            int scheduleId = intent.getIntExtra(IntentKeys.EXTRA_SCHEDULE_ID, -1);
            if (scheduleId != -1) {
                schedule = DatabaseHelper.getInstance(context).getScheduleById(scheduleId);
            }
        }
        
        if (schedule == null) return;

        Log.d(TAG, "Received reminder for: " + schedule.getTitle());

        PreferenceManager prefManager = new PreferenceManager(context);
        
        Intent detailIntent = new Intent(context, DetailActivity.class);
        detailIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                schedule.getId(),
                detailIntent,
                flags
        );

        boolean soundEnabled = prefManager.isReminderSoundEnabled();
        String channelId = soundEnabled ? NotificationHelper.CHANNEL_ID : NotificationHelper.CHANNEL_ID_SILENT;

        android.graphics.Bitmap largeIcon = android.graphics.BitmapFactory.decodeResource(context.getResources(), R.mipmap.ic_launcher);

        List<com.example.schedulemanager.models.Attachment> attachments = schedule.getAttachments();
        String description = schedule.getDescription();
        if (description == null || description.isEmpty()) {
            description = context.getString(R.string.no_description);
        }
        
        String contentText = description;
        if (attachments != null && !attachments.isEmpty()) {
            contentText = "[" + attachments.size() + " " + context.getString(R.string.attachments_label) + "] " + contentText;
        }

        boolean isReminder = intent.getBooleanExtra("is_reminder", false);
        String subText = null;
        if (isReminder && schedule.getReminderMinutes() > 0) {
            subText = context.getString(R.string.notification_pre_reminder_label, schedule.getReminderMinutes());
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setLargeIcon(largeIcon)
                .setContentTitle(schedule.getTitle())
                .setContentText(contentText)
                .setSubText(subText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setNumber(1)
                .setColor(context.getColor(R.color.primary))
                .setContentIntent(pendingIntent);
        
        if (attachments != null && !attachments.isEmpty()) {
            com.example.schedulemanager.models.Attachment firstAtt = attachments.get(0);
            
            if ("image".equals(firstAtt.getFileType())) {
                try {
                    android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    android.graphics.BitmapFactory.decodeFile(firstAtt.getFilePath(), options);
                    
                    options.inSampleSize = calculateInSampleSize(options, 512, 512);
                    options.inJustDecodeBounds = false;
                    
                    android.graphics.Bitmap attachedBitmap = android.graphics.BitmapFactory.decodeFile(firstAtt.getFilePath(), options);
                    if (attachedBitmap != null) {
                        builder.setStyle(new NotificationCompat.BigPictureStyle()
                                .bigPicture(attachedBitmap)
                                .bigLargeIcon((android.graphics.Bitmap) null) 
                                .setBigContentTitle(schedule.getTitle())
                                .setSummaryText(description));
                        builder.setLargeIcon(attachedBitmap); 
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading attachment bitmap!", e);
                }
            } else {
                String info = context.getString(R.string.attachments_label) + ": " + attachments.size() + " file(s)";
                if ("pdf".equals(firstAtt.getFileType())) {
                    info = "PDF: " + new java.io.File(firstAtt.getFilePath()).getName();
                } else if ("audio".equals(firstAtt.getFileType())) {
                    info = "Audio: " + new java.io.File(firstAtt.getFilePath()).getName();
                }

                builder.setStyle(new NotificationCompat.BigTextStyle().setBigContentTitle(schedule.getTitle()).bigText(info + "\n\n" + description));
                
                int iconRes = R.drawable.ic_category;
                if ("pdf".equals(firstAtt.getFileType())) iconRes = android.R.drawable.ic_menu_edit;
                builder.setLargeIcon(android.graphics.BitmapFactory.decodeResource(context.getResources(), iconRes));
            }
            
            try {
                android.net.Uri fileUri = androidx.core.content.FileProvider.getUriForFile(context, 
                        context.getPackageName() + ".provider", 
                        new java.io.File(firstAtt.getFilePath()));
                
                Intent viewIntent = new Intent(Intent.ACTION_VIEW);
                viewIntent.setDataAndType(fileUri, context.getContentResolver().getType(fileUri));
                viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                
                PendingIntent viewPendingIntent = PendingIntent.getActivity(context, schedule.getId() + 4000, 
                        viewIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                
                builder.addAction(R.drawable.ic_category, context.getString(R.string.attachment_preview), viewPendingIntent);
            } catch (Exception e) {
                Log.e(TAG, "Error creating view intent!", e);
            }
        } else {
            builder.setStyle(new NotificationCompat.BigTextStyle()
                    .setBigContentTitle(schedule.getTitle())
                    .bigText(description));
        }
        
        Intent completeIntent = new Intent(context, ReminderReceiver.class);
        completeIntent.setAction(IntentKeys.ACTION_MARK_COMPLETED);
        completeIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent completePendingIntent = PendingIntent.getBroadcast(context, schedule.getId() + 2000, completeIntent, flags);
        builder.addAction(R.drawable.ic_check, context.getString(R.string.notification_action_done), completePendingIntent);
        
        Intent snoozeIntent = new Intent(context, ReminderReceiver.class);
        snoozeIntent.setAction(IntentKeys.ACTION_SNOOZE);
        snoozeIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(context, schedule.getId() + 1000, snoozeIntent, flags);
        builder.addAction(R.drawable.ic_edit, context.getString(R.string.notification_action_snooze), snoozePendingIntent);
        
        Intent deleteIntent = new Intent(context, ReminderReceiver.class);
        deleteIntent.setAction(IntentKeys.ACTION_DELETE);
        deleteIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent deletePendingIntent = PendingIntent.getBroadcast(context, schedule.getId() + 3000, deleteIntent, flags);
        builder.addAction(R.drawable.ic_delete, context.getString(R.string.delete), deletePendingIntent);

        if (soundEnabled) {
            String soundUriStr = prefManager.getReminderSoundUri();
            Uri alarmSound = (soundUriStr != null && !soundUriStr.isEmpty()) 
                    ? Uri.parse(soundUriStr) 
                    : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            builder.setSound(alarmSound);
            builder.setDefaults(NotificationCompat.DEFAULT_ALL);
        }

        wakeUpScreen(context);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(schedule.getId(), builder.build());
        } catch (SecurityException e) {
            Log.e(TAG, "Notification permission not granted", e);
        }

        if (schedule.getRecurrence() != null && schedule.getRecurrence() != Recurrence.NONE) {
            handleRecurrence(context, schedule);
        }
    }

    private void wakeUpScreen(Context context) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) {
            PowerManager.WakeLock wakeLock = pm.newWakeLock(PowerManager.FULL_WAKE_LOCK |
                    PowerManager.ACQUIRE_CAUSES_WAKEUP |
                    PowerManager.ON_AFTER_RELEASE, "ScheduleManager:WakeupScreen");
            wakeLock.acquire(5000); 
        }
    }

    private void handleDelete(Context context, Schedule schedule) {
        if (schedule == null) return;
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        dbHelper.deleteSchedule(schedule.getId());
        ReminderScheduler.cancelReminder(context, schedule.getId());
        
        NotificationManagerCompat.from(context).cancel(schedule.getId());
        
        Intent updateWidgetIntent = new Intent("com.example.schedulemanager.widgets.ACTION_REFRESH");
        context.sendBroadcast(updateWidgetIntent);
    }

    private void handleMarkCompleted(Context context, Schedule schedule) {
        if (schedule == null) return;
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        schedule.setCompleted(true);
        dbHelper.updateSchedule(schedule);
        
        NotificationManagerCompat.from(context).cancel(schedule.getId());
        Log.d(TAG, "Schedule marked as completed: " + schedule.getId());
        
        Intent updateWidgetIntent = new Intent("com.example.schedulemanager.widgets.ACTION_REFRESH");
        context.sendBroadcast(updateWidgetIntent);
    }

    private void handleSnooze(Context context, Schedule schedule) {
        if (schedule == null) return;
        
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 15);
        
        ReminderScheduler.scheduleCustomReminder(context, schedule, calendar.getTimeInMillis());
        
        NotificationManagerCompat.from(context).cancel(schedule.getId());
        Log.d(TAG, "Snoozed reminder for 15 minutes: " + schedule.getId());
    }

    private void handleRecurrence(Context context, Schedule schedule) {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        Calendar nextDate = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getStartTime(), context);
        
        if (schedule.getRecurrence() == Recurrence.CUSTOM) {
            calculateNextCustomDate(nextDate, schedule);
        } else {
            switch (schedule.getRecurrence()) {
                case DAILY:
                    nextDate.add(Calendar.DAY_OF_YEAR, 1);
                    break;
                case WEEKLY:
                    nextDate.add(Calendar.WEEK_OF_YEAR, 1);
                    break;
                case MONTHLY:
                    nextDate.add(Calendar.MONTH, 1);
                    break;
                default:
                    return;
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String nextDateStr = sdf.format(nextDate.getTime());

        Schedule nextSchedule = new Schedule.Builder()
                .title(schedule.getTitle())
                .description(schedule.getDescription())
                .date(nextDateStr)
                .startTime(schedule.getStartTime())
                .endTime(schedule.getEndTime())
                .priority(schedule.getPriority())
                .category(schedule.getCategory())
                .customCategory(schedule.getCustomCategory())
                .recurrence(schedule.getRecurrence())
                .recurrenceInterval(schedule.getRecurrenceInterval())
                .recurrenceDays(schedule.getRecurrenceDays())
                .reminderMinutes(schedule.getReminderMinutes())
                .isCompleted(false)
                .createdAt(DateTimeUtils.getCurrentDateTime(context))
                .build();

        long id = dbHelper.insertSchedule(nextSchedule);
        nextSchedule.setId((int) id);
        ReminderScheduler.scheduleReminder(context, nextSchedule);
        
        Log.d(TAG, "Recurring schedule created for date: " + nextDateStr);
    }

    private void calculateNextCustomDate(Calendar current, Schedule schedule) {
        String daysStr = schedule.getRecurrenceDays();
        if (daysStr == null || daysStr.isEmpty()) {
            current.add(Calendar.WEEK_OF_YEAR, schedule.getRecurrenceInterval());
            return;
        }

        String[] daysArray = daysStr.split(",");
        java.util.Set<Integer> targetDays = new java.util.HashSet<>();
        
        for (String day : daysArray) {
            targetDays.add(Integer.parseInt(day));
        }

        int startDayOfWeek = current.get(Calendar.DAY_OF_WEEK);
        
        for (int i = 1; i <= 7; i++) {
            current.add(Calendar.DAY_OF_YEAR, 1);
            int dayOfWeek = current.get(Calendar.DAY_OF_WEEK);
            
            if (targetDays.contains(dayOfWeek)) {
                if (dayOfWeek < startDayOfWeek || (dayOfWeek == startDayOfWeek && i == 7)) {
                    if (schedule.getRecurrenceInterval() > 1) {
                        current.add(Calendar.WEEK_OF_YEAR, schedule.getRecurrenceInterval() - 1);
                    }
                }
                
                return;
            }
        }
    }

    private int calculateInSampleSize(android.graphics.BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
