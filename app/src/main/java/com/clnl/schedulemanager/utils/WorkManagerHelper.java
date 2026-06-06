package com.clnl.schedulemanager.utils;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.clnl.schedulemanager.services.DataCleanupWorker;
import com.clnl.schedulemanager.services.MidnightUpdateWorker;
import com.clnl.schedulemanager.services.RescheduleWorker;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

import timber.log.Timber;

public class WorkManagerHelper {
    
    private static final String MIDNIGHT_UPDATE_WORK = "midnight_update_work";
    private static final String DATA_CLEANUP_WORK = "data_cleanup_work";
    private static final String RESCHEDULE_WORK = "reschedule_work";

    public static void scheduleAllPeriodicTasks(Context context) {
        scheduleMidnightUpdate(context);
        scheduleDataCleanup(context);
    }

    public static void scheduleMidnightUpdate(Context context) {
        try {
            Calendar calendar = Calendar.getInstance();
            int currentHour = calendar.get(Calendar.HOUR_OF_DAY);
            int currentMinute = calendar.get(Calendar.MINUTE);
            
            long initialDelay;
            if (currentHour == 0 && currentMinute < 30) {
                initialDelay = 0;
            } else {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                initialDelay = calendar.getTimeInMillis() - System.currentTimeMillis();
            }

            Constraints constraints = new Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build();

            PeriodicWorkRequest midnightWork = new PeriodicWorkRequest.Builder(
                    MidnightUpdateWorker.class,
                    24, TimeUnit.HOURS,
                    30, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                    .build();

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    MIDNIGHT_UPDATE_WORK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    midnightWork
            );

            Timber.d("Midnight update work scheduled with initial delay: %d minutes", 
                    initialDelay / 1000 / 60);
                    
        } catch (Exception e) {
            Timber.e(e, "Failed to schedule midnight update work");
        }
    }

    public static void scheduleDataCleanup(Context context) {
        try {
            Constraints constraints = new Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .setRequiresDeviceIdle(true)
                    .build();

            PeriodicWorkRequest cleanupWork = new PeriodicWorkRequest.Builder(
                    DataCleanupWorker.class,
                    7, TimeUnit.DAYS,
                    1, TimeUnit.DAYS)
                    .setConstraints(constraints)
                    .build();

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    DATA_CLEANUP_WORK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    cleanupWork
            );

            Timber.d("Data cleanup work scheduled (weekly)");
            
        } catch (Exception e) {
            Timber.e(e, "Failed to schedule data cleanup work");
        }
    }

    public static void scheduleRescheduleWork(Context context) {
        try {
            OneTimeWorkRequest rescheduleWork = new OneTimeWorkRequest.Builder(RescheduleWorker.class)
                    .build();

            WorkManager.getInstance(context).enqueueUniqueWork(
                    RESCHEDULE_WORK,
                    ExistingWorkPolicy.REPLACE,
                    rescheduleWork
            );

            Timber.d("Reschedule work enqueued");
            
        } catch (Exception e) {
            Timber.e(e, "Failed to schedule reschedule work");
        }
    }

    public static void cancelAllPeriodicWork(Context context) {
        try {
            WorkManager workManager = WorkManager.getInstance(context);
            workManager.cancelUniqueWork(MIDNIGHT_UPDATE_WORK);
            workManager.cancelUniqueWork(DATA_CLEANUP_WORK);
            
            Timber.d("All periodic work cancelled");
            
        } catch (Exception e) {
            Timber.e(e, "Failed to cancel periodic work");
        }
    }

    public static void logWorkStatus(Context context) {
        try {
            WorkManager workManager = WorkManager.getInstance(context);
            
            workManager.getWorkInfosForUniqueWork(MIDNIGHT_UPDATE_WORK)
                    .addListener(() -> Timber.d("Midnight update work status checked"),
                            Runnable::run);
                            
            workManager.getWorkInfosForUniqueWork(DATA_CLEANUP_WORK)
                    .addListener(() -> Timber.d("Data cleanup work status checked"),
                            Runnable::run);
                            
        } catch (Exception e) {
            Timber.e(e, "Failed to get work status");
        }
    }
}
