package com.clnl.schedulemanager.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import timber.log.Timber;

import com.clnl.schedulemanager.utils.WidgetUtils;
import com.clnl.schedulemanager.utils.WorkManagerHelper;


@Deprecated
public class MidnightUpdateReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Timber.d("onReceive: Updating widget and scheduling WorkManager task");
        WidgetUtils.updateWidget(context);
        scheduleNextUpdate(context);
    }

    
    @Deprecated
    public static void scheduleNextUpdate(Context context) {
        try {
            Timber.d("scheduleNextUpdate: Delegating to WorkManager");
            WorkManagerHelper.scheduleMidnightUpdate(context);
        } catch (Exception e) {
            Timber.e(e, "Failed to schedule next midnight update!");
        }
    }
}
