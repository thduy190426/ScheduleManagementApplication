package com.clnl.schedulemanager.receivers;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.PowerManager;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.activities.DetailActivity;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Recurrence;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.AppExecutors;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import com.clnl.schedulemanager.utils.IntentKeys;
import com.clnl.schedulemanager.utils.NotificationHelper;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.clnl.schedulemanager.utils.ReminderScheduler;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import timber.log.Timber;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final PendingResult pendingResult = goAsync();
        final Context appContext = context.getApplicationContext();
        
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                handleOnReceive(appContext, intent);
            } finally {
                pendingResult.finish();
            }
        });
    }

    private void handleOnReceive(final Context context, Intent intent) {
        Context localeContext = com.clnl.schedulemanager.utils.LocaleHelper.onAttach(context);
        String action = intent.getAction();
        Schedule schedule = intent.getParcelableExtra(IntentKeys.EXTRA_SCHEDULE);
        
        if (IntentKeys.ACTION_MARK_COMPLETED.equals(action)) {
            handleMarkCompleted(localeContext, schedule);
            return;
        } else if (IntentKeys.ACTION_SNOOZE.equals(action)) {
            handleSnooze(localeContext, schedule);
            return;
        } else if (IntentKeys.ACTION_DELETE.equals(action)) {
            handleDelete(localeContext, schedule);
            return;
        }

        if (schedule == null) {
            long scheduleId = intent.getLongExtra(IntentKeys.EXTRA_SCHEDULE_ID, -1);
            if (scheduleId != -1) {
                schedule = DatabaseHelper.getInstance(localeContext).getScheduleById(scheduleId);
            }
        }
        
        if (schedule == null) return;

        Timber.d("Received reminder for: %s", schedule.getTitle());

        PreferenceManager prefManager = new PreferenceManager(localeContext);
        
        Intent detailIntent = new Intent(localeContext, DetailActivity.class);
        detailIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        PendingIntent pendingIntent = PendingIntent.getActivity(
                localeContext,
                (int) schedule.getId(),
                detailIntent,
                flags
        );

        boolean soundEnabled = prefManager.isReminderSoundEnabled();
        String channelId = soundEnabled ? NotificationHelper.CHANNEL_ID : NotificationHelper.CHANNEL_ID_SILENT;

        android.graphics.Bitmap largeIcon = android.graphics.BitmapFactory.decodeResource(localeContext.getResources(), R.mipmap.ic_launcher);

        List<com.clnl.schedulemanager.models.Attachment> attachments = schedule.getAttachments();
        String description = schedule.getDescription();
        if (description == null || description.isEmpty()) {
            description = localeContext.getString(R.string.no_description);
        }
        
        String contentText = description;
        if (attachments != null && !attachments.isEmpty()) {
            contentText = "[" + attachments.size() + " " + localeContext.getString(R.string.attachments_label) + "] " + contentText;
        }

        boolean isReminder = intent.getBooleanExtra("is_reminder", false);
        String subText = null;
        if (isReminder && schedule.getReminderMinutes() > 0) {
            subText = localeContext.getString(R.string.notification_pre_reminder_label, schedule.getReminderMinutes());
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(localeContext, channelId)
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
                .setColor(localeContext.getColor(R.color.primary))
                .setContentIntent(pendingIntent);
        
        if (attachments != null && !attachments.isEmpty()) {
            com.clnl.schedulemanager.models.Attachment firstAtt = attachments.get(0);
            
            if ("image".equals(firstAtt.getFileType())) {
                try {
                    android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    android.graphics.BitmapFactory.decodeFile(firstAtt.getFilePath(), options);
                    
                    options.inSampleSize = calculateInSampleSize(options);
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
                    Timber.e(e, "Error loading attachment bitmap!");
                }
            } else {
                String info = localeContext.getString(R.string.attachments_label) + ": " + attachments.size() + " file(s)";
                if ("pdf".equals(firstAtt.getFileType())) {
                    info = "PDF: " + new java.io.File(firstAtt.getFilePath()).getName();
                } else if ("audio".equals(firstAtt.getFileType())) {
                    info = "Audio: " + new java.io.File(firstAtt.getFilePath()).getName();
                }

                builder.setStyle(new NotificationCompat.BigTextStyle().setBigContentTitle(schedule.getTitle()).bigText(info + "\n\n" + description));
                
                int iconRes = R.drawable.ic_category;
                if ("pdf".equals(firstAtt.getFileType())) iconRes = android.R.drawable.ic_menu_edit;
                builder.setLargeIcon(android.graphics.BitmapFactory.decodeResource(localeContext.getResources(), iconRes));
            }
            
            try {
                android.net.Uri fileUri = androidx.core.content.FileProvider.getUriForFile(localeContext, 
                        localeContext.getPackageName() + ".provider", 
                        new java.io.File(firstAtt.getFilePath()));
                
                Intent viewIntent = new Intent(Intent.ACTION_VIEW);
                viewIntent.setDataAndType(fileUri, localeContext.getContentResolver().getType(fileUri));
                viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                
                PendingIntent viewPendingIntent = PendingIntent.getActivity(localeContext, (int) (schedule.getId() + 4000), 
                        viewIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                
                builder.addAction(R.drawable.ic_category, localeContext.getString(R.string.attachment_preview), viewPendingIntent);
            } catch (Exception e) {
                Timber.e(e, "Error creating view intent!");
            }
        } else {
            builder.setStyle(new NotificationCompat.BigTextStyle()
                    .setBigContentTitle(schedule.getTitle())
                    .bigText(description));
        }
        
        Intent completeIntent = new Intent(localeContext, ReminderReceiver.class);
        completeIntent.setAction(IntentKeys.ACTION_MARK_COMPLETED);
        completeIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent completePendingIntent = PendingIntent.getBroadcast(localeContext, (int) (schedule.getId() + 2000), completeIntent, flags);
        builder.addAction(R.drawable.ic_check, localeContext.getString(R.string.notification_action_done), completePendingIntent);
        
        Intent snoozeIntent = new Intent(localeContext, ReminderReceiver.class);
        snoozeIntent.setAction(IntentKeys.ACTION_SNOOZE);
        snoozeIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(localeContext, (int) (schedule.getId() + 1000), snoozeIntent, flags);
        builder.addAction(R.drawable.ic_edit, localeContext.getString(R.string.notification_action_snooze), snoozePendingIntent);
        
        Intent deleteIntent = new Intent(localeContext, ReminderReceiver.class);
        deleteIntent.setAction(IntentKeys.ACTION_DELETE);
        deleteIntent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
        PendingIntent deletePendingIntent = PendingIntent.getBroadcast(localeContext, (int) (schedule.getId() + 3000), deleteIntent, flags);
        builder.addAction(R.drawable.ic_delete, localeContext.getString(R.string.delete), deletePendingIntent);

        if (soundEnabled) {
            String soundUriStr = prefManager.getReminderSoundUri();
            Uri alarmSound = (soundUriStr != null && !soundUriStr.isEmpty()) 
                    ? Uri.parse(soundUriStr) 
                    : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            builder.setSound(alarmSound);
            builder.setDefaults(NotificationCompat.DEFAULT_ALL);
        }

        final NotificationCompat.Builder finalBuilder = builder;
        final Schedule finalSchedule = schedule;
        
        AppExecutors.getInstance().mainThread().execute(() -> {
            wakeUpScreen(context);
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            try {
                notificationManager.notify((int) finalSchedule.getId(), finalBuilder.build());
            } catch (SecurityException e) {
                Timber.e(e, "Notification permission not granted");
            }
        });

        if (schedule.getRecurrence() != null && schedule.getRecurrence() != Recurrence.NONE) {
            handleRecurrence(localeContext, schedule);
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
        
        NotificationManagerCompat.from(context).cancel((int) schedule.getId());
        
        Intent updateWidgetIntent = new Intent("com.clnl.schedulemanager.widgets.ACTION_REFRESH");
        context.sendBroadcast(updateWidgetIntent);
    }

    private void handleMarkCompleted(Context context, Schedule schedule) {
        if (schedule == null) return;
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        schedule.setCompleted(true);
        dbHelper.updateSchedule(schedule);
        
        NotificationManagerCompat.from(context).cancel((int) schedule.getId());
        Timber.d("Schedule marked as completed: %d", schedule.getId());
        
        Intent updateWidgetIntent = new Intent("com.clnl.schedulemanager.widgets.ACTION_REFRESH");
        context.sendBroadcast(updateWidgetIntent);
    }

    private void handleSnooze(Context context, Schedule schedule) {
        if (schedule == null) return;
        
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 15);
        
        ReminderScheduler.scheduleCustomReminder(context, schedule, calendar.getTimeInMillis());
        
        NotificationManagerCompat.from(context).cancel((int) schedule.getId());
        Timber.d("Snoozed reminder for 15 minutes: %d", schedule.getId());
    }

    private void handleRecurrence(Context context, Schedule schedule) {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        Calendar nextDate = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getStartTime(), context);
        
        switch (schedule.getRecurrence()) {
            case DAILY:
                nextDate.add(Calendar.DAY_OF_YEAR, 1);
                break;
            case WEEKLY:
                calculateNextWeeklyDate(nextDate, schedule);
                break;
            case MONTHLY:
                calculateNextMonthlyDate(nextDate, schedule);
                break;
            default:
                return;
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
        nextSchedule.setId(id);
        ReminderScheduler.scheduleReminder(context, nextSchedule);
        
        Timber.d("Recurring schedule created for date: %s", nextDateStr);
    }

    private void calculateNextWeeklyDate(Calendar current, Schedule schedule) {
        String daysStr = schedule.getRecurrenceDays();
        if (daysStr == null || daysStr.isEmpty()) {
            current.add(Calendar.WEEK_OF_YEAR, 1);
            return;
        }

        String[] daysArray = daysStr.split(",");
        java.util.Set<Integer> targetDays = new java.util.HashSet<>();
        for (String day : daysArray) {
            try {
                targetDays.add(Integer.parseInt(day));
            } catch (NumberFormatException ignored) {}
        }

        if (targetDays.isEmpty()) {
            current.add(Calendar.WEEK_OF_YEAR, 1);
            return;
        }

        for (int i = 1; i <= 7; i++) {
            current.add(Calendar.DAY_OF_YEAR, 1);
            if (targetDays.contains(current.get(Calendar.DAY_OF_WEEK))) {
                return;
            }
        }
    }

    private void calculateNextMonthlyDate(Calendar current, Schedule schedule) {
        String dayStr = schedule.getRecurrenceDays();
        current.add(Calendar.MONTH, 1);
        
        if (dayStr != null && !dayStr.isEmpty()) {
            try {
                int targetDay = Integer.parseInt(dayStr);
                int maxDay = current.getActualMaximum(Calendar.DAY_OF_MONTH);
                current.set(Calendar.DAY_OF_MONTH, Math.min(targetDay, maxDay));
            } catch (NumberFormatException ignored) {}
        }
    }

    private int calculateInSampleSize(BitmapFactory.Options options) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > 512 || width > 512) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= 512 && (halfWidth / inSampleSize) >= 512) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
