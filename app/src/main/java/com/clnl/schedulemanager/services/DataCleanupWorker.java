package com.clnl.schedulemanager.services;

import android.content.Context;
import timber.log.Timber;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.utils.DateTimeUtils;

import java.util.Calendar;


public class DataCleanupWorker extends Worker {
    private static final int TRASH_RETENTION_DAYS = 7;

    public DataCleanupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Timber.d("doWork: Running data cleanup task");
        
        try {
            Context context = getApplicationContext();
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, -TRASH_RETENTION_DAYS);
            String cutoffDate = DateTimeUtils.formatDate(calendar.getTime());
            
            int deletedCount = dbHelper.deleteOldTrashedSchedules(cutoffDate);
            Timber.d("Deleted %d old trashed items", deletedCount);

            Timber.d("Data cleanup completed successfully");
            return Result.success();

        } catch (Exception e) {
            Timber.e(e, "Error during data cleanup!");
            return Result.retry();
        }
    }
}
