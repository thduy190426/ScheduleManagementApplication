package com.example.schedulemanager.services;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.utils.DateTimeUtils;
import com.example.schedulemanager.utils.ReminderScheduler;

import java.util.List;

public class RescheduleWorker extends Worker {
    private static final String TAG = "RescheduleWorker";

    public RescheduleWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "doWork: Rescheduling relevant alarms only");
        
        try {
            Context context = getApplicationContext();
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            String today = DateTimeUtils.getCurrentDate(context);

            List<Schedule> futureSchedules = dbHelper.getFutureIncompleteSchedules(today);
            
            Log.d(TAG, "Found " + futureSchedules.size() + " future schedules to reschedule.");

            for (Schedule schedule : futureSchedules) {
                if (DateTimeUtils.isDateInPast(schedule.getDate(), schedule.getEndTime(), context)) {
                    continue;
                }
                ReminderScheduler.scheduleReminder(context, schedule);
            }

            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Error rescheduling alarms!", e);
            return Result.retry();
        }
    }
}
