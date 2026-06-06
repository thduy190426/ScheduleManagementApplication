package com.clnl.schedulemanager.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import timber.log.Timber;

import com.clnl.schedulemanager.utils.WorkManagerHelper;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) ||
            Intent.ACTION_TIME_CHANGED.equals(action) ||
            Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            Timber.d("System event received: %s. Scheduling WorkManager tasks!", action);
            
            WorkManagerHelper.scheduleRescheduleWork(context);
            
            WorkManagerHelper.scheduleAllPeriodicTasks(context);
        }
    }
}
