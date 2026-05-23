package com.example.schedulemanager.utils;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.util.Log;

import com.example.schedulemanager.models.Schedule;

import java.util.Calendar;
import java.util.TimeZone;

public class CalendarSyncHelper {
    private static final String TAG = "CalendarSyncHelper";

    public static long syncToSystemCalendar(Context context, Schedule schedule) {
        try {
            ContentResolver cr = context.getContentResolver();
            long calId = getPrimaryCalendarId(context);
            if (calId == -1) return -1;

            Calendar startCal = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getStartTime(), context);
            Calendar endCal = DateTimeUtils.getCalendar(schedule.getDate(), schedule.getEndTime(), context);

            ContentValues values = new ContentValues();
            values.put(CalendarContract.Events.DTSTART, startCal.getTimeInMillis());
            values.put(CalendarContract.Events.DTEND, endCal.getTimeInMillis());
            values.put(CalendarContract.Events.TITLE, schedule.getTitle());
            values.put(CalendarContract.Events.DESCRIPTION, schedule.getDescription());
            values.put(CalendarContract.Events.CALENDAR_ID, calId);
            values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());

            if (schedule.getCalendarEventId() != -1) {
                Uri updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, schedule.getCalendarEventId());
                int rows = cr.update(updateUri, values, null, null);
                if (rows > 0) {
                    Log.d(TAG, "Event updated in calendar: " + schedule.getCalendarEventId());
                    return schedule.getCalendarEventId();
                } else {
                    Log.d(TAG, "Event not found for update, creating new");
                }
            }

            Uri uri = cr.insert(CalendarContract.Events.CONTENT_URI, values);
            if (uri != null) {
                long eventID = Long.parseLong(uri.getLastPathSegment());
                Log.d(TAG, "Event added to calendar with ID: " + eventID);
                return eventID;
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Permission denied for calendar sync", e);
        } catch (Exception e) {
            Log.e(TAG, "Error syncing to calendar", e);
        }
        return -1;
    }

    public static void deleteFromSystemCalendar(Context context, long eventId) {
        if (eventId == -1) return;
        try {
            ContentResolver cr = context.getContentResolver();
            Uri deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId);
            cr.delete(deleteUri, null, null);
            Log.d(TAG, "Event deleted from calendar: " + eventId);
        } catch (SecurityException e) {
            Log.e(TAG, "Permission denied for calendar delete", e);
        } catch (Exception e) {
            Log.e(TAG, "Error deleting from calendar", e);
        }
    }

    private static long getPrimaryCalendarId(Context context) {
        String[] projection = new String[]{
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.IS_PRIMARY
        };
        try (Cursor cursor = context.getContentResolver().query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    long id = cursor.getLong(0);
                    boolean isPrimary = cursor.getInt(1) != 0;
                    if (isPrimary) return id;
                } while (cursor.moveToNext());
                
                cursor.moveToFirst();
                return cursor.getLong(0);
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Permission denied for calendar query", e);
        }
        return -1;
    }
}
