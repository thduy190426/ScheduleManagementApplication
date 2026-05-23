package com.example.schedulemanager.utils;

import android.content.Context;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.models.Attachment;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.models.SubTask;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;

public class BackupManager {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final Gson gson;

    public BackupManager(Context context) {
        this.context = context;
        this.dbHelper = DatabaseHelper.getInstance(context);
        this.gson = new Gson();
    }

    public String exportToJSON() throws IOException {
        List<Schedule> schedules = dbHelper.getAllSchedules();
        return gson.toJson(schedules);
    }

    public void importFromJSON(String json) throws IOException {
        Type listType = new TypeToken<List<Schedule>>() {}.getType();
        List<Schedule> schedules = gson.fromJson(json, listType);

        if (schedules != null) {
            android.database.sqlite.SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                for (Schedule schedule : schedules) {
                    long scheduleId;
                    if (dbHelper.getScheduleById(schedule.getId()) != null) {
                        dbHelper.updateSchedule(schedule);
                        scheduleId = schedule.getId();
                    } else {
                        scheduleId = dbHelper.insertSchedule(schedule);
                    }

                    if (schedule.getSubTasks() != null) {
                        dbHelper.saveSubTasks((int) scheduleId, schedule.getSubTasks());
                    }

                    if (schedule.getAttachments() != null) {
                        dbHelper.saveAttachments((int) scheduleId, schedule.getAttachments());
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
}
