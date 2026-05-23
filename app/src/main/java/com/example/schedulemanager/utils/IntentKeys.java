package com.example.schedulemanager.utils;

public final class IntentKeys {
    public static final String EXTRA_SCHEDULE = "extra_schedule";
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";
    public static final String EXTRA_MODE = "extra_mode";
    public static final String EXTRA_QUICK_ADD_TITLE = "extra_quick_add_title";
    public static final String EXTRA_QUICK_ADD_TIME = "extra_quick_add_time";
    public static final String EXTRA_QUICK_ADD_END_TIME = "extra_quick_add_end_time";
    public static final String EXTRA_QUICK_ADD_PRIORITY = "extra_quick_add_priority";
    public static final String EXTRA_INITIAL_DATE = "extra_initial_date";

    public static final String ACTION_SNOOZE = "com.example.schedulemanager.ACTION_SNOOZE";
    public static final String ACTION_MARK_COMPLETED = "com.example.schedulemanager.ACTION_MARK_COMPLETED";
    public static final String ACTION_DELETE = "com.example.schedulemanager.ACTION_DELETE";

    public static final int MODE_ADD = 0;
    public static final int MODE_EDIT = 1;

    private IntentKeys() {}
}
