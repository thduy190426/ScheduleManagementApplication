package com.clnl.schedulemanager.services;

import android.content.Context;
import timber.log.Timber;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import com.clnl.schedulemanager.utils.ReminderScheduler;

import java.util.List;

public class RescheduleWorker extends Worker {

    public RescheduleWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Timber.d("doWork: Rescheduling relevant alarms only!");

        try {
            Context context = getApplicationContext();
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            String today = DateTimeUtils.getCurrentDate(context);

            List<Schedule> futureSchedules = dbHelper.getFutureIncompleteSchedules(today);

            Timber.d("Found %d future schedules to reschedule.", futureSchedules.size());

            for (Schedule schedule : futureSchedules) {
                if (DateTimeUtils.isDateInPast(schedule.getDate(), schedule.getEndTime(), context)) {
                    continue;
                }
                ReminderScheduler.scheduleReminder(context, schedule);
            }

            return Result.success();
        } catch (Exception e) {
            Timber.e(e, "Error rescheduling alarms!");
            return Result.retry();
        }
    }
}
