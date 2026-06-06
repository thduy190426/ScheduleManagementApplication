package com.clnl.schedulemanager.utils;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Build;

import androidx.annotation.RequiresApi;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.activities.MainActivity;

import java.util.ArrayList;
import java.util.List;

public class ShortcutHelper {

    public static final String ACTION_ADD_SCHEDULE = "com.clnl.schedulemanager.ADD_SCHEDULE";
    public static final String ACTION_VIEW_TODAY = "com.clnl.schedulemanager.VIEW_TODAY";
    public static final String ACTION_OPEN_CALENDAR = "com.clnl.schedulemanager.OPEN_CALENDAR";
    public static final String ACTION_SEARCH_SCHEDULES = "com.clnl.schedulemanager.SEARCH_SCHEDULES";
    public static final String ACTION_VIEW_STATISTICS = "com.clnl.schedulemanager.VIEW_STATISTICS";

    private final Context context;
    private final ShortcutManager shortcutManager;

    public ShortcutHelper(Context context) {
        this.context = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            this.shortcutManager = context.getSystemService(ShortcutManager.class);
        } else {
            this.shortcutManager = null;
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public void updateDynamicShortcuts() {
        if (shortcutManager == null) return;

        List<ShortcutInfo> shortcuts = new ArrayList<>();

        shortcuts.add(createShortcut(
                "add_schedule_dynamic",
                context.getString(R.string.shortcut_add_schedule_short),
                context.getString(R.string.shortcut_add_schedule_long),
                R.drawable.ic_add_schedule,
                ACTION_ADD_SCHEDULE,
                0
        ));

        shortcuts.add(createShortcut(
                "view_today_dynamic",
                context.getString(R.string.shortcut_today_short),
                context.getString(R.string.shortcut_today_long),
                R.drawable.ic_today,
                ACTION_VIEW_TODAY,
                1
        ));

        shortcuts.add(createShortcut(
                "statistics_dynamic",
                context.getString(R.string.shortcut_statistics_short),
                context.getString(R.string.shortcut_statistics_long),
                R.drawable.ic_statistics_shortcut,
                ACTION_VIEW_STATISTICS,
                2
        ));

        try {
            shortcutManager.setDynamicShortcuts(shortcuts);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    private ShortcutInfo createShortcut(String id, String shortLabel, String longLabel,
                                        int iconResId, String action, int rank) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setAction(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        return new ShortcutInfo.Builder(context, id)
                .setShortLabel(shortLabel)
                .setLongLabel(longLabel)
                .setIcon(Icon.createWithResource(context, iconResId))
                .setIntent(intent)
                .setRank(rank)
                .build();
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public void reportShortcutUsed(String shortcutId) {
        if (shortcutManager != null) {
            try {
                shortcutManager.reportShortcutUsed(shortcutId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public void addPinnedShortcut(String id, String shortLabel, String longLabel,
                                  int iconResId, String action) {
        if (shortcutManager == null) return;
        if (!shortcutManager.isRequestPinShortcutSupported()) return;

        Intent intent = new Intent(context, MainActivity.class);
        intent.setAction(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        ShortcutInfo pinShortcut = new ShortcutInfo.Builder(context, id)
                .setShortLabel(shortLabel)
                .setLongLabel(longLabel)
                .setIcon(Icon.createWithResource(context, iconResId))
                .setIntent(intent)
                .build();

        try {
            shortcutManager.requestPinShortcut(pinShortcut, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public void removeDynamicShortcuts(List<String> shortcutIds) {
        if (shortcutManager != null) {
            try {
                shortcutManager.removeDynamicShortcuts(shortcutIds);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public void removeAllDynamicShortcuts() {
        if (shortcutManager != null) {
            try {
                shortcutManager.removeAllDynamicShortcuts();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public int getMaxShortcutCountPerActivity() {
        if (shortcutManager != null) {
            return shortcutManager.getMaxShortcutCountPerActivity();
        }
        return 0;
    }

    public static String getActionFromIntent(Intent intent) {
        if (intent == null) return null;
        String action = intent.getAction();
        
        if (ACTION_ADD_SCHEDULE.equals(action) ||
            ACTION_VIEW_TODAY.equals(action) ||
            ACTION_OPEN_CALENDAR.equals(action) ||
            ACTION_SEARCH_SCHEDULES.equals(action) ||
            ACTION_VIEW_STATISTICS.equals(action)) {
            return action;
        }
        
        return null;
    }

    public static boolean isShortcutAction(String action) {
        return ACTION_ADD_SCHEDULE.equals(action) ||
               ACTION_VIEW_TODAY.equals(action) ||
               ACTION_OPEN_CALENDAR.equals(action) ||
               ACTION_SEARCH_SCHEDULES.equals(action) ||
               ACTION_VIEW_STATISTICS.equals(action);
    }
}
