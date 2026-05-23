package com.example.schedulemanager.utils;

import android.content.Context;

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

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_FORMAT);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(TIME_FORMAT);
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_FORMAT);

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
            return target.toInstant().isBefore(java.time.Instant.now());
        } catch (Exception e) {
            return false;
        }
    }
}
