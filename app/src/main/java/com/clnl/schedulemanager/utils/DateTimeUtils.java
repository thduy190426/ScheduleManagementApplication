package com.clnl.schedulemanager.utils;

import android.content.Context;

import com.clnl.schedulemanager.R;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

public final class DateTimeUtils {

    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String TIME_FORMAT = "HH:mm";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm";

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_FORMAT, Locale.US);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(TIME_FORMAT, Locale.US);
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_FORMAT, Locale.US);

    private static ZoneId cachedZoneId;
    private static String lastTzId;

    private DateTimeUtils() {}

    private static ZoneId getZoneId(Context context) {
        String currentTzId = new PreferenceManager(context).getTimezone();
        if (cachedZoneId == null || !currentTzId.equals(lastTzId)) {
            lastTzId = currentTzId;
            if ("system".equals(currentTzId)) {
                cachedZoneId = ZoneId.systemDefault();
            } else {
                cachedZoneId = ZoneId.of(currentTzId);
            }
        }
        return cachedZoneId;
    }

    public static String getCurrentDate(Context context) {
        return LocalDate.now(getZoneId(context)).format(DATE_FORMATTER);
    }

    public static String getCurrentDateTime(Context context) {
        return LocalDateTime.now(getZoneId(context)).format(DATETIME_FORMATTER);
    }

    public static String formatDate(java.util.Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FORMATTER);
    }

    public static String formatDisplayDate(String dateStr) {
        try {
            LocalDate date = LocalDate.parse(dateStr, DATE_FORMATTER);
            return date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault()));
        } catch (Exception e) {
            return dateStr;
        }
    }

    @Deprecated
    public static Calendar getCalendar(String date, String time, Context context) {
        try {
            LocalDate localDate = LocalDate.parse(date, DATE_FORMATTER);
            LocalTime localTime = LocalTime.parse(time, TIME_FORMATTER);
            ZonedDateTime zdt = ZonedDateTime.of(localDate, localTime, getZoneId(context));
            return GregorianCalendar.from(zdt);
        } catch (Exception e) {
            return Calendar.getInstance(TimeZone.getTimeZone(getZoneId(context)));
        }
    }

    public static boolean isTimeBefore(String time1, String time2) {
        try {
            LocalTime t1 = LocalTime.parse(time1, TIME_FORMATTER);
            LocalTime t2 = LocalTime.parse(time2, TIME_FORMATTER);
            return t1.isBefore(t2);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isDateInPast(String date, String time, Context context) {
        try {
            LocalDate localDate = LocalDate.parse(date, DATE_FORMATTER);
            LocalTime localTime = LocalTime.parse(time, TIME_FORMATTER);
            ZonedDateTime target = ZonedDateTime.of(localDate, localTime, getZoneId(context));
            ZonedDateTime now = ZonedDateTime.now(getZoneId(context)).withSecond(0).withNano(0);
            return target.isBefore(now);
        } catch (Exception e) {
            return false;
        }
    }

    public static String formatReminderTime(Context context, int minutes) {
        if (minutes <= 0) {
            return context.getString(R.string.reminder_none);
        }

        if (minutes >= 1440 && minutes % 1440 == 0) {
            int days = minutes / 1440;
            return context.getString(R.string.reminder_days_before, days);
        } else if (minutes >= 60 && minutes % 60 == 0) {
            int hours = minutes / 60;
            return context.getString(R.string.reminder_hours_before, hours);
        } else {
            return context.getString(R.string.reminder_minutes_before, minutes);
        }
    }
}
