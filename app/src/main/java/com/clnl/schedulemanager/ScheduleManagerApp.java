package com.clnl.schedulemanager;

import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.clnl.schedulemanager.utils.LocaleHelper;
import com.clnl.schedulemanager.utils.NotificationHelper;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.jakewharton.threetenabp.AndroidThreeTen;

import timber.log.Timber;

public class ScheduleManagerApp extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.onAttach(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        
        Timber.plant();
        
        AndroidThreeTen.init(this);
        NotificationHelper.createNotificationChannel(this);
        com.clnl.schedulemanager.receivers.MidnightUpdateReceiver.scheduleNextUpdate(this);

        PreferenceManager prefManager = new PreferenceManager(this);
        com.clnl.schedulemanager.utils.QuickAddParser.preDownloadModel(prefManager.getLanguage());

        applyTheme();
    }

    private void applyTheme() {
        PreferenceManager prefManager = new PreferenceManager(this);
        int themeMode = prefManager.getThemeMode();
        if (themeMode != -1) {
            AppCompatDelegate.setDefaultNightMode(themeMode);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}
