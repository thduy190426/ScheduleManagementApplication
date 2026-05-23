package com.example.schedulemanager.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {

    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_DEFAULT_REMINDER = "default_reminder";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_IS_FIRST_LAUNCH = "is_first_launch";
    private static final String KEY_LAST_OPENED_DATE = "last_opened_date";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_REMINDER_SOUND = "reminder_sound";
    private static final String KEY_REMINDER_SOUND_URI = "reminder_sound_uri";
    private static final String KEY_PIN_LOCK_ENABLED = "pin_lock_enabled";
    private static final String KEY_APP_PIN = "app_pin";
    private static final String KEY_PIN_LENGTH = "pin_length";
    private static final String KEY_DEFAULT_SORT = "default_sort_order";
    private static final String KEY_SEARCH_HISTORY = "search_history";

    private final SharedPreferences sharedPreferences;

    public PreferenceManager(Context context) {
        sharedPreferences = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        migrateIntToString();
    }

    private void migrateIntToString() {
        try {
            Object theme = sharedPreferences.getAll().get(KEY_THEME_MODE);
            if (theme instanceof Integer) {
                sharedPreferences.edit().putString(KEY_THEME_MODE, String.valueOf(theme)).apply();
            }
            
            Object reminder = sharedPreferences.getAll().get(KEY_DEFAULT_REMINDER);
            if (reminder instanceof Integer) {
                sharedPreferences.edit().putString(KEY_DEFAULT_REMINDER, String.valueOf(reminder)).apply();
            }
        } catch (Exception ignored) {}
    }

    public void setLanguage(String lang) {
        sharedPreferences.edit().putString(KEY_LANGUAGE, lang).apply();
    }

    public String getLanguage() {
        return sharedPreferences.getString(KEY_LANGUAGE, "en");
    }

    public void setUserName(String name) {
        sharedPreferences.edit().putString(KEY_USER_NAME, name).apply();
    }

    public String getUserName() {
        return sharedPreferences.getString(KEY_USER_NAME, "");
    }

    public void setDefaultReminder(int minutes) {
        sharedPreferences.edit().putString(KEY_DEFAULT_REMINDER, String.valueOf(minutes)).apply();
    }

    public int getDefaultReminder() {
        String val = sharedPreferences.getString(KEY_DEFAULT_REMINDER, "0");
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void setThemeMode(int mode) {
        sharedPreferences.edit().putString(KEY_THEME_MODE, String.valueOf(mode)).apply();
    }

    public int getThemeMode() {
        String val = sharedPreferences.getString(KEY_THEME_MODE, "-1");
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public void setFirstLaunch(boolean isFirst) {
        sharedPreferences.edit().putBoolean(KEY_IS_FIRST_LAUNCH, isFirst).apply();
    }

    public boolean isFirstLaunch() {
        return sharedPreferences.getBoolean(KEY_IS_FIRST_LAUNCH, true);
    }

    public void setLastOpenedDate(String date) {
        sharedPreferences.edit().putString(KEY_LAST_OPENED_DATE, date).apply();
    }

    public String getLastOpenedDate() {
        return sharedPreferences.getString(KEY_LAST_OPENED_DATE, "");
    }

    public boolean isReminderSoundEnabled() {
        return sharedPreferences.getBoolean(KEY_REMINDER_SOUND, true);
    }

    public void setReminderSoundEnabled(boolean enabled) {
        sharedPreferences.edit().putBoolean(KEY_REMINDER_SOUND, enabled).apply();
    }

    public String getReminderSoundUri() {
        return sharedPreferences.getString(KEY_REMINDER_SOUND_URI, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION).toString());
    }

    public void setReminderSoundUri(String uri) {
        sharedPreferences.edit().putString(KEY_REMINDER_SOUND_URI, uri).apply();
    }

    public boolean isPinLockEnabled() {
        return sharedPreferences.getBoolean(KEY_PIN_LOCK_ENABLED, false);
    }

    public void setPinLockEnabled(boolean enabled) {
        sharedPreferences.edit().putBoolean(KEY_PIN_LOCK_ENABLED, enabled).apply();
    }

    public String getAppPin() {
        return sharedPreferences.getString(KEY_APP_PIN, "");
    }

    public void setAppPin(String pin) {
        sharedPreferences.edit().putString(KEY_APP_PIN, pin).apply();
    }

    public void setPinLength(int length) {
        sharedPreferences.edit().putString(KEY_PIN_LENGTH, String.valueOf(length)).apply();
    }

    public int getPinLength() {
        String val = sharedPreferences.getString(KEY_PIN_LENGTH, "4");
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 4;
        }
    }

    public void setTimezone(String timezoneId) {
        sharedPreferences.edit().putString("timezone", timezoneId).apply();
    }

    public String getTimezone() {
        return sharedPreferences.getString("timezone", "system");
    }

    public java.util.TimeZone getActualTimeZone() {
        String tzId = getTimezone();
        if ("system".equals(tzId)) {
            return java.util.TimeZone.getDefault();
        }
        return java.util.TimeZone.getTimeZone(tzId);
    }

    public void setDefaultSortOrder(String sortOrder) {
        sharedPreferences.edit().putString(KEY_DEFAULT_SORT, sortOrder).apply();
    }

    public String getDefaultSortOrder() {
        return sharedPreferences.getString(KEY_DEFAULT_SORT, "smart");
    }

    public void addSearchQuery(String query) {
        if (query == null || query.trim().isEmpty()) return;
        java.util.List<String> history = getSearchHistory();
        history.remove(query);
        history.add(0, query);
        if (history.size() > 10) {
            history = history.subList(0, 10);
        }
        String json = new com.google.gson.Gson().toJson(history);
        sharedPreferences.edit().putString(KEY_SEARCH_HISTORY, json).apply();
    }

    public java.util.List<String> getSearchHistory() {
        String json = sharedPreferences.getString(KEY_SEARCH_HISTORY, null);
        if (json == null) return new java.util.ArrayList<>();
        java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<java.util.List<String>>() {}.getType();
        return new com.google.gson.Gson().fromJson(json, type);
    }

    public void clearSearchHistory() {
        sharedPreferences.edit().remove(KEY_SEARCH_HISTORY).apply();
    }
}
