package com.example.schedulemanager.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

public class NotificationHelper {

    public static final String CHANNEL_ID = "schedule_reminders";
    public static final String CHANNEL_NAME = "Schedule Reminders";
    public static final String CHANNEL_DESC = "Notifications for upcoming schedules";

    public static final String CHANNEL_ID_SILENT = "schedule_reminders_silent";
    public static final String CHANNEL_NAME_SILENT = "Schedule Reminders (Silent)";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            PreferenceManager prefManager = new PreferenceManager(context);
            String soundUriStr = prefManager.getReminderSoundUri();
            Uri soundUri = (soundUriStr != null && !soundUriStr.isEmpty()) ? Uri.parse(soundUriStr) : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

            AudioAttributes audioAttributes = new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setUsage(AudioAttributes.USAGE_NOTIFICATION).build();

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(CHANNEL_DESC);
            channel.setShowBadge(true);
            channel.setSound(soundUri, audioAttributes);
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);

            NotificationChannel silentChannel = new NotificationChannel(CHANNEL_ID_SILENT, CHANNEL_NAME_SILENT, NotificationManager.IMPORTANCE_HIGH);
            silentChannel.setDescription(CHANNEL_DESC);
            silentChannel.setShowBadge(true);
            silentChannel.setSound(null, null);
            silentChannel.enableVibration(false);
            manager.createNotificationChannel(silentChannel);

            NotificationChannel exportChannel = new NotificationChannel("export_channel", "File Export Notifications", NotificationManager.IMPORTANCE_DEFAULT);
            exportChannel.setDescription("Notifications for file export status");
            manager.createNotificationChannel(exportChannel);
        }
    }

    public static void showExportSuccessNotification(Context context, Uri fileUri, String fileName) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(fileUri, context.getContentResolver().getType(fileUri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
        }

        android.app.PendingIntent pendingIntent = android.app.PendingIntent.getActivity(context, 0, intent, flags);

        androidx.core.app.NotificationCompat.Builder builder = new androidx.core.app.NotificationCompat.Builder(context, "export_channel")
                .setSmallIcon(com.example.schedulemanager.R.drawable.ic_check)
                .setContentTitle(context.getString(com.example.schedulemanager.R.string.export_success))
                .setContentText(fileName)
                .setAutoCancel(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .addAction(com.example.schedulemanager.R.drawable.ic_category, "Mở file", pendingIntent);

        androidx.core.app.NotificationManagerCompat notificationManager = androidx.core.app.NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(999, builder.build());
        } catch (SecurityException ignored) {}
    }

    public static void showBackupSuccessNotification(Context context, String msg) {
        androidx.core.app.NotificationCompat.Builder builder = new androidx.core.app.NotificationCompat.Builder(context, "export_channel")
                .setSmallIcon(com.example.schedulemanager.R.drawable.ic_check)
                .setContentTitle("Sao lưu/Khôi phục thành công!")
                .setContentText(msg)
                .setAutoCancel(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT);

        androidx.core.app.NotificationManagerCompat notificationManager = androidx.core.app.NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(888, builder.build());
        } catch (SecurityException ignored) {}
    }
}
