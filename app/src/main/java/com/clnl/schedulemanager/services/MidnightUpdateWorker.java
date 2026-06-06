package com.clnl.schedulemanager.services;

import android.content.Context;
import timber.log.Timber;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.clnl.schedulemanager.utils.WidgetUtils;

public class MidnightUpdateWorker extends Worker {

    public MidnightUpdateWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Timber.d("doWork: Running midnight update task");

        try {
            Context context = getApplicationContext();

            WidgetUtils.updateWidget(context);

            Timber.d("Midnight update completed successfully");
            return Result.success();

        } catch (Exception e) {
            Timber.e(e, "Error during midnight update!");
            return Result.retry();
        }
    }
}
