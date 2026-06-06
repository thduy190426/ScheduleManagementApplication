package com.clnl.schedulemanager.utils;

import android.content.Context;
import com.clnl.schedulemanager.BuildConfig;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Schedule;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.List;

public class BackupManager {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final Gson gson;

    public static class BackupData {
        public int versionCode;
        public long backupTimestamp;
        public List<Schedule> schedules;
    }

    public static class VersionMismatchException extends Exception {
        public VersionMismatchException(String message) {
            super(message);
        }
    }

    public static class BackupCorruptedException extends IOException {
        public BackupCorruptedException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public BackupManager(Context context) {
        this.context = context;
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.gson = new Gson();
    }

    private void ensureNotMainThread() {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            throw new IllegalStateException("Cannot access backup manager on the main thread as it may block the UI.");
        }
    }

    public String exportToJSON() throws IOException {
        ensureNotMainThread();
        BackupData data = new BackupData();
        data.versionCode = BuildConfig.VERSION_CODE;
        data.backupTimestamp = System.currentTimeMillis();
        data.schedules = dbHelper.getAllSchedules();
        return gson.toJson(data);
    }

    public void importFromJSON(String json) throws IOException, VersionMismatchException {
        ensureNotMainThread();
        try {
            BackupData data = gson.fromJson(json, BackupData.class);

            if (data == null || data.schedules == null) {
                // Thử định dạng cũ (Legacy format - List<Schedule> trực tiếp)
                try {
                    java.lang.reflect.Type listType = new com.google.gson.reflect.TypeToken<List<Schedule>>() {
                    }.getType();
                    List<Schedule> legacySchedules = gson.fromJson(json, listType);
                    if (legacySchedules != null) {
                        performImport(legacySchedules);
                        return;
                    }
                } catch (Exception ignored) {
                }
                throw new BackupCorruptedException("Định dạng file backup không hợp lệ", null);
            }

            if (data.versionCode > BuildConfig.VERSION_CODE) {
                throw new VersionMismatchException("Không thể khôi phục bản sao lưu từ phiên bản ứng dụng mới hơn (v" + data.versionCode + ")");
            }

            performImport(data.schedules);
        } catch (com.google.gson.JsonSyntaxException e) {
            throw new BackupCorruptedException("File backup bị hỏng hoặc không đúng định dạng JSON", e);
        }
    }

    private void performImport(List<Schedule> schedules) {
        android.database.sqlite.SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (Schedule schedule : schedules) {
                long scheduleId = dbHelper.upsertSchedule(schedule);

                if (schedule.getSubTasks() != null) {
                    dbHelper.saveSubTasks(scheduleId, schedule.getSubTasks());
                }

                if (schedule.getAttachments() != null) {
                    dbHelper.saveAttachments(scheduleId, schedule.getAttachments());
                }

                if (!schedule.isCompleted()) {
                    ReminderScheduler.scheduleReminder(context, schedule);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
