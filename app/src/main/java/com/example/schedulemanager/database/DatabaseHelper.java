package com.example.schedulemanager.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.schedulemanager.database.ScheduleContract.ScheduleEntry;
import com.example.schedulemanager.models.Priority;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.models.SubTask;
import com.example.schedulemanager.models.Attachment;
import com.example.schedulemanager.models.CustomCategory;
import com.example.schedulemanager.models.Category;
import com.example.schedulemanager.models.Recurrence;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "schedule_manager.db";
    private static final int DATABASE_VERSION = 14;

    private static final String TABLE_CUSTOM_CATEGORIES = "custom_categories";
    private static final String TABLE_SCHEDULES_FTS = "schedules_fts";
    private static final String COLUMN_CAT_ID = "_id";
    private static final String COLUMN_CAT_NAME = "name";
    private static final String COLUMN_CAT_ICON = "icon";
    private static final String COLUMN_CAT_COLOR = "color";

    private static DatabaseHelper instance;

    private final Context mContext;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.mContext = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String SQL_CREATE_SCHEDULES_TABLE = "CREATE TABLE " + ScheduleEntry.TABLE_NAME + " ("
                + ScheduleEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ScheduleEntry.COLUMN_TITLE + " TEXT NOT NULL, "
                + ScheduleEntry.COLUMN_DESCRIPTION + " TEXT, "
                + ScheduleEntry.COLUMN_DATE + " TEXT NOT NULL, "
                + ScheduleEntry.COLUMN_START_TIME + " TEXT NOT NULL, "
                + ScheduleEntry.COLUMN_END_TIME + " TEXT NOT NULL, "
                + ScheduleEntry.COLUMN_PRIORITY + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_CATEGORY + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_RECURRENCE + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_RECURRENCE_INTERVAL + " INTEGER NOT NULL DEFAULT 1, "
                + ScheduleEntry.COLUMN_RECURRENCE_DAYS + " TEXT, "
                + ScheduleEntry.COLUMN_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_REMINDER_MINUTES + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_CREATED_AT + " TEXT, "
                + ScheduleEntry.COLUMN_CUSTOM_CATEGORY + " TEXT, "
                + ScheduleEntry.COLUMN_ATTACHMENT_PATH + " TEXT, "
                + ScheduleEntry.COLUMN_CALENDAR_EVENT_ID + " INTEGER DEFAULT -1, "
                + ScheduleEntry.COLUMN_IS_DELETED + " INTEGER NOT NULL DEFAULT 0, "
                + ScheduleEntry.COLUMN_DELETED_AT + " TEXT);";

        db.execSQL(SQL_CREATE_SCHEDULES_TABLE);

        String SQL_CREATE_CUSTOM_CATEGORIES = "CREATE TABLE " + TABLE_CUSTOM_CATEGORIES + " ("
                + COLUMN_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_CAT_NAME + " TEXT NOT NULL UNIQUE, "
                + COLUMN_CAT_ICON + " TEXT, "
                + COLUMN_CAT_COLOR + " INTEGER DEFAULT 0);";
        db.execSQL(SQL_CREATE_CUSTOM_CATEGORIES);

        String SQL_CREATE_SUBTASKS_TABLE = "CREATE TABLE " + ScheduleContract.SubTaskEntry.TABLE_NAME + " ("
                + ScheduleContract.SubTaskEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                + ScheduleContract.SubTaskEntry.COLUMN_TITLE + " TEXT NOT NULL, "
                + ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY (" + ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
        db.execSQL(SQL_CREATE_SUBTASKS_TABLE);

        String SQL_CREATE_FOCUS_SESSIONS_TABLE = "CREATE TABLE " + ScheduleContract.FocusSessionEntry.TABLE_NAME + " ("
                + ScheduleContract.FocusSessionEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ScheduleContract.FocusSessionEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                + ScheduleContract.FocusSessionEntry.COLUMN_DURATION + " INTEGER NOT NULL, "
                + ScheduleContract.FocusSessionEntry.COLUMN_TIMESTAMP + " INTEGER NOT NULL, "
                + "FOREIGN KEY (" + ScheduleContract.FocusSessionEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
        db.execSQL(SQL_CREATE_FOCUS_SESSIONS_TABLE);

        String SQL_CREATE_ATTACHMENTS_TABLE = "CREATE TABLE " + ScheduleContract.AttachmentEntry.TABLE_NAME + " ("
                + ScheduleContract.AttachmentEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                + ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH + " TEXT NOT NULL, "
                + ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE + " TEXT, "
                + "FOREIGN KEY (" + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
        db.execSQL(SQL_CREATE_ATTACHMENTS_TABLE);

        db.execSQL("CREATE INDEX idx_schedule_date ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_DATE + ");");
        db.execSQL("CREATE INDEX idx_schedule_deleted ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_IS_DELETED + ");");
        db.execSQL("CREATE INDEX idx_schedule_completed ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_IS_COMPLETED + ");");

        db.execSQL("CREATE VIRTUAL TABLE " + TABLE_SCHEDULES_FTS + " USING fts4("
                + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + ");");

        db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_ai AFTER INSERT ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                "INSERT INTO " + TABLE_SCHEDULES_FTS + "(rowid, " + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + ") " +
                "VALUES (new." + ScheduleEntry._ID + ", new." + ScheduleEntry.COLUMN_TITLE + ", new." + ScheduleEntry.COLUMN_DESCRIPTION + "); END;");

        db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_ad AFTER DELETE ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                "DELETE FROM " + TABLE_SCHEDULES_FTS + " WHERE rowid = old." + ScheduleEntry._ID + "; END;");

        db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_au AFTER UPDATE ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                "UPDATE " + TABLE_SCHEDULES_FTS + " SET " + ScheduleEntry.COLUMN_TITLE + " = new." + ScheduleEntry.COLUMN_TITLE + ", " +
                ScheduleEntry.COLUMN_DESCRIPTION + " = new." + ScheduleEntry.COLUMN_DESCRIPTION + " WHERE rowid = old." + ScheduleEntry._ID + "; END;");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_CUSTOM_CATEGORY + " TEXT");
        }
        if (oldVersion < 4) {
            String SQL_CREATE_CUSTOM_CATEGORIES = "CREATE TABLE " + TABLE_CUSTOM_CATEGORIES + " ("
                    + COLUMN_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COLUMN_CAT_NAME + " TEXT NOT NULL UNIQUE, "
                    + COLUMN_CAT_ICON + " TEXT, "
                    + COLUMN_CAT_COLOR + " INTEGER DEFAULT 0);";
            db.execSQL(SQL_CREATE_CUSTOM_CATEGORIES);
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_IS_DELETED + " INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_DELETED_AT + " TEXT");
        }
        if (oldVersion < 6) {
            String SQL_CREATE_SUBTASKS_TABLE = "CREATE TABLE " + ScheduleContract.SubTaskEntry.TABLE_NAME + " ("
                    + ScheduleContract.SubTaskEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                    + ScheduleContract.SubTaskEntry.COLUMN_TITLE + " TEXT NOT NULL, "
                    + ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                    + "FOREIGN KEY (" + ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                    + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
            db.execSQL(SQL_CREATE_SUBTASKS_TABLE);
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_ATTACHMENT_PATH + " TEXT");
        }
        if (oldVersion < 8) {
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_RECURRENCE_INTERVAL + " INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_RECURRENCE_DAYS + " TEXT");
        }
        if (oldVersion < 9) {
            String SQL_CREATE_FOCUS_SESSIONS_TABLE = "CREATE TABLE " + ScheduleContract.FocusSessionEntry.TABLE_NAME + " ("
                    + ScheduleContract.FocusSessionEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ScheduleContract.FocusSessionEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                    + ScheduleContract.FocusSessionEntry.COLUMN_DURATION + " INTEGER NOT NULL, "
                    + ScheduleContract.FocusSessionEntry.COLUMN_TIMESTAMP + " INTEGER NOT NULL, "
                    + "FOREIGN KEY (" + ScheduleContract.FocusSessionEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                    + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
            db.execSQL(SQL_CREATE_FOCUS_SESSIONS_TABLE);
        }
        if (oldVersion < 10) {
            String SQL_CREATE_ATTACHMENTS_TABLE = "CREATE TABLE " + ScheduleContract.AttachmentEntry.TABLE_NAME + " ("
                    + ScheduleContract.AttachmentEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                    + ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH + " TEXT NOT NULL, "
                    + ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE + " TEXT, "
                    + "FOREIGN KEY (" + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                    + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
            db.execSQL(SQL_CREATE_ATTACHMENTS_TABLE);
        }
        if (oldVersion < 11) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_schedule_date ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_DATE + ");");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_schedule_deleted ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_IS_DELETED + ");");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_schedule_completed ON " + ScheduleEntry.TABLE_NAME + " (" + ScheduleEntry.COLUMN_IS_COMPLETED + ");");
        }
        if (oldVersion < 12) {
            String SQL_CREATE_ATTACHMENTS_TABLE = "CREATE TABLE IF NOT EXISTS " + ScheduleContract.AttachmentEntry.TABLE_NAME + " ("
                    + ScheduleContract.AttachmentEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " INTEGER NOT NULL, "
                    + ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH + " TEXT NOT NULL, "
                    + ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE + " TEXT, "
                    + "FOREIGN KEY (" + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + ") REFERENCES "
                    + ScheduleContract.ScheduleEntry.TABLE_NAME + " (" + ScheduleContract.ScheduleEntry._ID + ") ON DELETE CASCADE);";
            db.execSQL(SQL_CREATE_ATTACHMENTS_TABLE);
        }
        if (oldVersion < 13) {
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS " + TABLE_SCHEDULES_FTS + " USING fts4("
                    + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + ");");
            db.execSQL("INSERT INTO " + TABLE_SCHEDULES_FTS + "(rowid, " + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + ") " +
                    "SELECT " + ScheduleEntry._ID + ", " + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + " FROM " + ScheduleEntry.TABLE_NAME);
            
            db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_ai AFTER INSERT ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                    "INSERT INTO " + TABLE_SCHEDULES_FTS + "(rowid, " + ScheduleEntry.COLUMN_TITLE + ", " + ScheduleEntry.COLUMN_DESCRIPTION + ") " +
                    "VALUES (new." + ScheduleEntry._ID + ", new." + ScheduleEntry.COLUMN_TITLE + ", new." + ScheduleEntry.COLUMN_DESCRIPTION + "); END;");

            db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_ad AFTER DELETE ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                    "DELETE FROM " + TABLE_SCHEDULES_FTS + " WHERE rowid = old." + ScheduleEntry._ID + "; END;");

            db.execSQL("CREATE TRIGGER IF NOT EXISTS schedules_au AFTER UPDATE ON " + ScheduleEntry.TABLE_NAME + " BEGIN " +
                    "UPDATE " + TABLE_SCHEDULES_FTS + " SET " + ScheduleEntry.COLUMN_TITLE + " = new." + ScheduleEntry.COLUMN_TITLE + ", " +
                    ScheduleEntry.COLUMN_DESCRIPTION + " = new." + ScheduleEntry.COLUMN_DESCRIPTION + " WHERE rowid = old." + ScheduleEntry._ID + "; END;");
        }
        if (oldVersion < 14) {
            db.execSQL("ALTER TABLE " + ScheduleEntry.TABLE_NAME + " ADD COLUMN " + ScheduleEntry.COLUMN_CALENDAR_EVENT_ID + " INTEGER DEFAULT -1");
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    public long insertSchedule(Schedule schedule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = scheduleToContentValues(schedule);
        return db.insert(ScheduleEntry.TABLE_NAME, null, values);
    }

    public long addSchedule(Schedule schedule) {
        return insertSchedule(schedule);
    }

    public int updateSchedule(Schedule schedule) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = scheduleToContentValues(schedule);
        return db.update(ScheduleEntry.TABLE_NAME, values, ScheduleEntry._ID + " = ?",
                new String[]{String.valueOf(schedule.getId())});
    }

    public void deleteSchedule(int id) {
        softDeleteSchedule(id);
    }

    public void softDeleteSchedule(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ScheduleEntry.COLUMN_IS_DELETED, 1);
        values.put(ScheduleEntry.COLUMN_DELETED_AT, String.valueOf(System.currentTimeMillis()));
        db.update(ScheduleEntry.TABLE_NAME, values, ScheduleEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void restoreSchedule(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ScheduleEntry.COLUMN_IS_DELETED, 0);
        values.put(ScheduleEntry.COLUMN_DELETED_AT, (String) null);
        db.update(ScheduleEntry.TABLE_NAME, values, ScheduleEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    public List<Schedule> getTrashSchedules() {
        List<Schedule> schedules = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = ScheduleEntry.COLUMN_IS_DELETED + " = 1";
        String orderBy = ScheduleEntry.COLUMN_DELETED_AT + " DESC";
        
        try (Cursor cursor = db.query(ScheduleEntry.TABLE_NAME, null, selection, null, null, null, orderBy)) {
            if (cursor != null && cursor.moveToFirst()) {
                List<Integer> ids = new ArrayList<>();
                do {
                    Schedule s = cursorToSchedule(cursor);
                    schedules.add(s);
                    ids.add(s.getId());
                } while (cursor.moveToNext());
                loadSubItemsBatch(schedules, ids);
            }
        }
        return schedules;
    }

    private void loadSubItemsBatch(List<Schedule> schedules, List<Integer> ids) {
        if (ids.isEmpty()) return;
        
        List<SubTask> allSubTasks = getAllSubTasksForSchedules(ids);
        List<Attachment> allAttachments = getAllAttachmentsForSchedules(ids);

        java.util.Map<Integer, List<SubTask>> subTaskMap = new java.util.HashMap<>();
        for (SubTask st : allSubTasks) {
            if (!subTaskMap.containsKey(st.getScheduleId())) {
                subTaskMap.put(st.getScheduleId(), new ArrayList<>());
            }
            subTaskMap.get(st.getScheduleId()).add(st);
        }

        java.util.Map<Integer, List<Attachment>> attachmentMap = new java.util.HashMap<>();
        for (Attachment att : allAttachments) {
            if (!attachmentMap.containsKey(att.getScheduleId())) {
                attachmentMap.put(att.getScheduleId(), new ArrayList<>());
            }
            attachmentMap.get(att.getScheduleId()).add(att);
        }

        for (Schedule s : schedules) {
            if (subTaskMap.containsKey(s.getId())) s.setSubTasks(subTaskMap.get(s.getId()));
            if (attachmentMap.containsKey(s.getId())) s.setAttachments(attachmentMap.get(s.getId()));
        }
    }

    public void deleteForever(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(ScheduleEntry.TABLE_NAME, ScheduleEntry._ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void clearAllTrash() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(ScheduleEntry.TABLE_NAME, ScheduleEntry.COLUMN_IS_DELETED + " = 1", null);
    }

    public void clearOldTrash() {
        SQLiteDatabase db = this.getWritableDatabase();
        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L);
        db.delete(ScheduleEntry.TABLE_NAME, 
                ScheduleEntry.COLUMN_IS_DELETED + " = 1 AND " + ScheduleEntry.COLUMN_DELETED_AT + " < ?", 
                new String[]{String.valueOf(sevenDaysAgo)});
    }

    public Schedule getScheduleById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(ScheduleEntry.TABLE_NAME, null, ScheduleEntry._ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                Schedule schedule = cursorToSchedule(cursor);
                schedule.setSubTasks(getSubTasksForSchedule(id));
                schedule.setAttachments(getAttachmentsForSchedule(id));
                return schedule;
            }
        }
        return null;
    }

    public List<Schedule> getConflictingSchedules(String date, String startTime, String endTime, int excludeId) {
        List<Schedule> conflicts = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String selection = ScheduleEntry.COLUMN_DATE + " = ? AND " +
                          ScheduleEntry.COLUMN_IS_DELETED + " = 0 AND " +
                          ScheduleEntry._ID + " != ? AND " +
                          ScheduleEntry.COLUMN_START_TIME + " < ? AND " +
                          ScheduleEntry.COLUMN_END_TIME + " > ?";
        
        String[] selectionArgs = {date, String.valueOf(excludeId), endTime, startTime};

        try (Cursor cursor = db.query(ScheduleEntry.TABLE_NAME, null, selection, selectionArgs, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    conflicts.add(cursorToSchedule(cursor));
                } while (cursor.moveToNext());
            }
        }
        return conflicts;
    }

    public boolean isScheduleDuplicate(String title, String description, int excludeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = ScheduleEntry.COLUMN_TITLE + " = ? AND " + ScheduleEntry.COLUMN_DESCRIPTION + " = ? AND " + ScheduleEntry._ID + " != ? AND " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
        String[] selectionArgs = {title, description, String.valueOf(excludeId)};

        try (Cursor cursor = db.query(ScheduleEntry.TABLE_NAME, null, selection, selectionArgs, null, null, null)) {
            return cursor != null && cursor.getCount() > 0;
        }
    }

    public List<Schedule> getFutureIncompleteSchedules(String todayDate) {
        List<Schedule> schedules = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String selection = ScheduleEntry.TABLE_NAME + "." + ScheduleEntry.COLUMN_IS_COMPLETED + " = 0 AND " +
                          ScheduleEntry.TABLE_NAME + "." + ScheduleEntry.COLUMN_IS_DELETED + " = 0 AND " +
                          ScheduleEntry.TABLE_NAME + "." + ScheduleEntry.COLUMN_DATE + " >= ?";
        
        String[] selectionArgs = {todayDate};

        String rawQuery = "SELECT s.*, c." + COLUMN_CAT_COLOR + ", c." + COLUMN_CAT_ICON + " " +
                "FROM " + ScheduleEntry.TABLE_NAME + " s " +
                "LEFT JOIN " + TABLE_CUSTOM_CATEGORIES + " c ON s." + ScheduleEntry.COLUMN_CUSTOM_CATEGORY + " = c." + COLUMN_CAT_NAME + " " +
                "WHERE " + selection + " " +
                "ORDER BY s." + ScheduleEntry.COLUMN_DATE + " ASC, s." + ScheduleEntry.COLUMN_START_TIME + " ASC";

        try (Cursor cursor = db.rawQuery(rawQuery, selectionArgs)) {
            if (cursor != null && cursor.moveToFirst()) {
                List<Integer> ids = new ArrayList<>();
                do {
                    Schedule s = cursorToSchedule(cursor);
                    if (s != null) {
                        schedules.add(s);
                        ids.add(s.getId());
                    }
                } while (cursor.moveToNext());
                loadSubItemsBatch(schedules, ids);
            }
        }
        return schedules;
    }

    public List<Schedule> getAllSchedules() {
        return searchSchedules(null, -1, -1, -1, "time", null);
    }

    public int getCompletedSchedulesCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + ScheduleEntry.TABLE_NAME + 
                      " WHERE " + ScheduleEntry.COLUMN_IS_COMPLETED + " = 1 AND " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public int getTotalSchedulesCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + ScheduleEntry.TABLE_NAME + 
                      " WHERE " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public java.util.Map<String, Integer> getCategoryStatistics() {
        java.util.Map<String, Integer> stats = new java.util.HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT " + ScheduleEntry.COLUMN_CATEGORY + ", " + ScheduleEntry.COLUMN_CUSTOM_CATEGORY + ", COUNT(*) " +
                       "FROM " + ScheduleEntry.TABLE_NAME + 
                       " WHERE " + ScheduleEntry.COLUMN_IS_DELETED + " = 0 " +
                       "GROUP BY " + ScheduleEntry.COLUMN_CATEGORY + ", " + ScheduleEntry.COLUMN_CUSTOM_CATEGORY;
        
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int catOrdinal = cursor.getInt(0);
                    String customName = cursor.getString(1);
                    int count = cursor.getInt(2);
                    
                    String label;
                    if (catOrdinal == Category.OTHER.ordinal() && customName != null) {
                        label = customName;
                    } else {
                        label = Category.values()[catOrdinal].name();
                    }
                    stats.put(label, count);
                } while (cursor.moveToNext());
            }
        }
        return stats;
    }

    public java.util.Map<String, int[]> getCompletionTrend(int days) {
        java.util.Map<String, int[]> stats = new java.util.LinkedHashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        long now = System.currentTimeMillis();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        
        for (int i = days - 1; i >= 0; i--) {
            String date = sdf.format(new java.util.Date(now - (i * 24 * 60 * 60 * 1000L)));
            String query = "SELECT " +
                           "SUM(CASE WHEN " + ScheduleEntry.COLUMN_IS_COMPLETED + " = 1 THEN 1 ELSE 0 END), " +
                           "COUNT(*) " +
                           "FROM " + ScheduleEntry.TABLE_NAME + 
                           " WHERE " + ScheduleEntry.COLUMN_DATE + " = ? AND " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
            
            try (Cursor cursor = db.rawQuery(query, new String[]{date})) {
                if (cursor != null && cursor.moveToFirst()) {
                    int completed = cursor.getInt(0);
                    int total = cursor.getInt(1);
                    stats.put(date, new int[]{completed, total});
                } else {
                    stats.put(date, new int[]{0, 0});
                }
            }
        }
        return stats;
    }

    public java.util.Map<String, int[]> getWeeklyCompletionTrend() {
        return getCompletionTrend(7);
    }

    public java.util.Map<String, Integer> getCategoryTimeStatistics() {
        java.util.Map<String, Integer> stats = new java.util.HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT " + ScheduleEntry.COLUMN_CATEGORY + ", " + 
                       ScheduleEntry.COLUMN_CUSTOM_CATEGORY + ", " + 
                       ScheduleEntry.COLUMN_START_TIME + ", " + 
                       ScheduleEntry.COLUMN_END_TIME + " " +
                       "FROM " + ScheduleEntry.TABLE_NAME + 
                       " WHERE " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
        
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int catOrdinal = cursor.getInt(0);
                    String customName = cursor.getString(1);
                    String startTime = cursor.getString(2);
                    String endTime = cursor.getString(3);
                    
                    int duration = calculateDuration(startTime, endTime);
                    
                    String label;
                    if (catOrdinal == Category.OTHER.ordinal() && customName != null) {
                        label = customName;
                    } else {
                        label = Category.values()[catOrdinal].name();
                    }
                    
                    int currentDuration = stats.containsKey(label) ? stats.get(label) : 0;
                    stats.put(label, currentDuration + duration);
                } while (cursor.moveToNext());
            }
        }
        return stats;
    }

    private int calculateDuration(String start, String end) {
        try {
            String[] sParts = start.split(":");
            String[] eParts = end.split(":");
            int sMin = Integer.parseInt(sParts[0]) * 60 + Integer.parseInt(sParts[1]);
            int eMin = Integer.parseInt(eParts[0]) * 60 + Integer.parseInt(eParts[1]);
            return Math.max(0, eMin - sMin);
        } catch (Exception e) {
            return 0;
        }
    }

    public java.util.Map<String, Integer> getWeeklyTrends() {
        java.util.Map<String, Integer> stats = new java.util.LinkedHashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        long now = System.currentTimeMillis();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        
        for (int i = 6; i >= 0; i--) {
            String date = sdf.format(new java.util.Date(now - (i * 24 * 60 * 60 * 1000L)));
            String query = "SELECT COUNT(*) FROM " + ScheduleEntry.TABLE_NAME + 
                           " WHERE " + ScheduleEntry.COLUMN_DATE + " = ? AND " + ScheduleEntry.COLUMN_IS_DELETED + " = 0";
            try (Cursor cursor = db.rawQuery(query, new String[]{date})) {
                if (cursor != null && cursor.moveToFirst()) {
                    stats.put(date, cursor.getInt(0));
                } else {
                    stats.put(date, 0);
                }
            }
        }
        return stats;
    }

    public List<Schedule> searchSchedules(String query, int categoryId, int status, String sortBy) {
        return searchSchedules(query, categoryId, status, -1, sortBy, null);
    }

    public List<Schedule> searchSchedules(String query, int categoryId, int status, int priority, String sortBy, String date) {
        List<Schedule> schedules = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        StringBuilder selection = new StringBuilder();
        List<String> selectionArgs = new ArrayList<>();

        selection.append("s.").append(ScheduleEntry.COLUMN_IS_DELETED).append(" = 0");

        if (query != null && !query.trim().isEmpty()) {
            String trimmedQuery = query.trim().toLowerCase();
            
            if (trimmedQuery.startsWith("p:") || trimmedQuery.startsWith("priority:")) {
                String[] parts = trimmedQuery.split(":", 2);
                if (parts.length > 1) {
                    String pValue = parts[1].trim();
                    int pInt = -1;
                    if (pValue.contains("cao") || pValue.contains("high")) pInt = 2;
                    else if (pValue.contains("trung") || pValue.contains("medium")) pInt = 1;
                    else if (pValue.contains("thấp") || pValue.contains("low")) pInt = 0;
                    
                    if (pInt != -1) {
                        selection.append(" AND s.").append(ScheduleEntry.COLUMN_PRIORITY).append(" = ?");
                        selectionArgs.add(String.valueOf(pInt));
                    }
                }
            } else if (trimmedQuery.startsWith("d:") || trimmedQuery.startsWith("date:")) {
                String[] parts = trimmedQuery.split(":", 2);
                if (parts.length > 1) {
                    String dValue = parts[1].trim();
                    selection.append(" AND s.").append(ScheduleEntry.COLUMN_DATE).append(" LIKE ?");
                    selectionArgs.add("%" + dValue + "%");
                }
            } else {
                selection.append(" AND s.").append(ScheduleEntry._ID).append(" IN (SELECT rowid FROM ").append(TABLE_SCHEDULES_FTS)
                        .append(" WHERE ").append(TABLE_SCHEDULES_FTS).append(" MATCH ?)");
                selectionArgs.add(query.trim() + "*");
            }
        }

        if (date != null && !date.isEmpty() && !selection.toString().contains(ScheduleEntry.COLUMN_DATE)) {
            selection.append(" AND s.").append(ScheduleEntry.COLUMN_DATE).append(" = ?");
            selectionArgs.add(date);
        }

        if (categoryId != -1) {
            selection.append(" AND s.").append(ScheduleEntry.COLUMN_CATEGORY).append(" = ?");
            selectionArgs.add(String.valueOf(categoryId));
        }

        if (status != -1) {
            selection.append(" AND s.").append(ScheduleEntry.COLUMN_IS_COMPLETED).append(" = ?");
            selectionArgs.add(String.valueOf(status));
        }

        if (priority != -1) {
            selection.append(" AND s.").append(ScheduleEntry.COLUMN_PRIORITY).append(" = ?");
            selectionArgs.add(String.valueOf(priority));
        }

        String selectionStr = selection.toString();
        String[] selectionArgsArr = selectionArgs.toArray(new String[0]);

        if (sortBy == null) sortBy = "time";
        String orderBy;
        switch (sortBy) {
            case "priority":
                orderBy = "s." + ScheduleEntry.COLUMN_PRIORITY + " DESC, s." + ScheduleEntry.COLUMN_DATE + " ASC";
                break;
            case "smart":
                orderBy = "s." + ScheduleEntry.COLUMN_DATE + " ASC, s." + ScheduleEntry.COLUMN_PRIORITY + " DESC, s." + ScheduleEntry.COLUMN_START_TIME + " ASC";
                break;
            case "title":
                orderBy = "s." + ScheduleEntry.COLUMN_TITLE + " COLLATE NOCASE ASC";
                break;
            case "time":
            default:
                orderBy = "s." + ScheduleEntry.COLUMN_DATE + " ASC, s." + ScheduleEntry.COLUMN_START_TIME + " ASC";
                break;
        }

        String rawQuery = "SELECT s.*, c." + COLUMN_CAT_COLOR + ", c." + COLUMN_CAT_ICON + " " +
                "FROM " + ScheduleEntry.TABLE_NAME + " s " +
                "LEFT JOIN " + TABLE_CUSTOM_CATEGORIES + " c ON s." + ScheduleEntry.COLUMN_CUSTOM_CATEGORY + " = c." + COLUMN_CAT_NAME + " " +
                "WHERE " + selectionStr + " " +
                "ORDER BY " + orderBy;

        try (Cursor cursor = db.rawQuery(rawQuery, selectionArgsArr)) {
            if (cursor != null && cursor.moveToFirst()) {
                List<Integer> ids = new ArrayList<>();
                do {
                    Schedule s = cursorToSchedule(cursor);
                    if (s != null) {
                        schedules.add(s);
                        ids.add(s.getId());
                    }
                } while (cursor.moveToNext());
                loadSubItemsBatch(schedules, ids);
            }
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Search error: " + e.getMessage());
        }
        return schedules;
    }

    public List<Schedule> getSchedulesByDate(String date) {
        return searchSchedules(null, -1, -1, -1, "time", date);
    }

    public List<String> getDatesWithSchedules() {
        List<String> dates = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(true, ScheduleEntry.TABLE_NAME, 
                new String[]{ScheduleEntry.COLUMN_DATE},
                ScheduleEntry.COLUMN_IS_DELETED + " = 0", 
                null, null, null, null, null)) {

            if (cursor != null && cursor.moveToFirst()) {
                do {
                    dates.add(cursor.getString(0));
                } while (cursor.moveToNext());
            }
        }
        return dates;
    }

    public long insertCustomCategory(CustomCategory category) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_CAT_NAME, category.getName());
        values.put(COLUMN_CAT_ICON, category.getIconName());
        values.put(COLUMN_CAT_COLOR, category.getColor());
        return db.insert(TABLE_CUSTOM_CATEGORIES, null, values);
    }

    public int updateCustomCategory(CustomCategory category, String oldName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_CAT_NAME, category.getName());
        values.put(COLUMN_CAT_ICON, category.getIconName());
        values.put(COLUMN_CAT_COLOR, category.getColor());
        return db.update(TABLE_CUSTOM_CATEGORIES, values, COLUMN_CAT_NAME + " = ?", new String[]{oldName});
    }

    public boolean isCustomCategoryExists(String name, String excludeName) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection;
        String[] selectionArgs;
        if (excludeName != null) {
            selection = COLUMN_CAT_NAME + " = ? AND " + COLUMN_CAT_NAME + " != ?";
            selectionArgs = new String[]{name, excludeName};
        } else {
            selection = COLUMN_CAT_NAME + " = ?";
            selectionArgs = new String[]{name};
        }
        try (Cursor cursor = db.query(TABLE_CUSTOM_CATEGORIES, null, selection, selectionArgs, null, null, null)) {
            return cursor != null && cursor.getCount() > 0;
        }
    }

    public void deleteCustomCategory(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_CUSTOM_CATEGORIES, COLUMN_CAT_NAME + " = ?", new String[]{name});
    }

    public CustomCategory getCustomCategoryByName(String name) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_CUSTOM_CATEGORIES, null, COLUMN_CAT_NAME + " = ?",
                new String[]{name}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                CustomCategory cat = new CustomCategory();
                cat.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CAT_ID)));
                cat.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAT_NAME)));
                cat.setIconName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAT_ICON)));
                cat.setColor(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CAT_COLOR)));
                return cat;
            }
        }
        return null;
    }

    public List<CustomCategory> getAllCustomCategories() {
        List<CustomCategory> categories = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_CUSTOM_CATEGORIES, null, null, null, null, null, COLUMN_CAT_NAME + " ASC")) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    CustomCategory cat = new CustomCategory();
                    cat.setId(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CAT_ID)));
                    cat.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAT_NAME)));
                    cat.setIconName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CAT_ICON)));
                    cat.setColor(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CAT_COLOR)));
                    categories.add(cat);
                } while (cursor.moveToNext());
            }
        }
        return categories;
    }

    public void saveSubTasks(int scheduleId, List<SubTask> subTasks) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(ScheduleContract.SubTaskEntry.TABLE_NAME, 
                    ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + " = ?", 
                    new String[]{String.valueOf(scheduleId)});

            for (SubTask st : subTasks) {
                if (st.getTitle() != null && !st.getTitle().trim().isEmpty()) {
                    ContentValues values = new ContentValues();
                    values.put(ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID, scheduleId);
                    values.put(ScheduleContract.SubTaskEntry.COLUMN_TITLE, st.getTitle());
                    values.put(ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED, st.isCompleted() ? 1 : 0);
                    db.insert(ScheduleContract.SubTaskEntry.TABLE_NAME, null, values);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void saveAttachments(int scheduleId, List<Attachment> attachments) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(ScheduleContract.AttachmentEntry.TABLE_NAME, 
                    ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " = ?", 
                    new String[]{String.valueOf(scheduleId)});

            for (Attachment att : attachments) {
                ContentValues values = new ContentValues();
                values.put(ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID, scheduleId);
                values.put(ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH, att.getFilePath());
                values.put(ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE, att.getFileType());
                db.insert(ScheduleContract.AttachmentEntry.TABLE_NAME, null, values);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public int updateSubTask(SubTask subTask) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ScheduleContract.SubTaskEntry.COLUMN_TITLE, subTask.getTitle());
        values.put(ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED, subTask.isCompleted() ? 1 : 0);
        return db.update(ScheduleContract.SubTaskEntry.TABLE_NAME, values, ScheduleContract.SubTaskEntry._ID + " = ?",
                new String[]{String.valueOf(subTask.getId())});
    }

    public void deleteSubTask(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(ScheduleContract.SubTaskEntry.TABLE_NAME, ScheduleContract.SubTaskEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public List<SubTask> getSubTasksForSchedule(int scheduleId) {
        List<SubTask> subTasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(ScheduleContract.SubTaskEntry.TABLE_NAME, null,
                ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + " = ?",
                new String[]{String.valueOf(scheduleId)}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    SubTask st = new SubTask();
                    st.setId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry._ID)));
                    st.setScheduleId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID)));
                    st.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_TITLE)));
                    st.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED)) == 1);
                    subTasks.add(st);
                } while (cursor.moveToNext());
            }
        }
        return subTasks;
    }

    public long insertAttachment(com.example.schedulemanager.models.Attachment attachment) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID, attachment.getScheduleId());
        values.put(ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH, attachment.getFilePath());
        values.put(ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE, attachment.getFileType());
        return db.insert(ScheduleContract.AttachmentEntry.TABLE_NAME, null, values);
    }

    public void deleteAttachmentsForSchedule(int scheduleId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(ScheduleContract.AttachmentEntry.TABLE_NAME, 
                ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " = ?", 
                new String[]{String.valueOf(scheduleId)});
    }

    public List<com.example.schedulemanager.models.Attachment> getAttachmentsForSchedule(int scheduleId) {
        List<com.example.schedulemanager.models.Attachment> attachments = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(ScheduleContract.AttachmentEntry.TABLE_NAME, null,
                ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " = ?",
                new String[]{String.valueOf(scheduleId)}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    com.example.schedulemanager.models.Attachment att = new com.example.schedulemanager.models.Attachment();
                    att.setId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry._ID)));
                    att.setScheduleId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID)));
                    att.setFilePath(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH)));
                    att.setFileType(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE)));
                    attachments.add(att);
                } while (cursor.moveToNext());
            }
        }
        return attachments;
    }

    public long insertFocusSession(int scheduleId, int durationMinutes) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ScheduleContract.FocusSessionEntry.COLUMN_SCHEDULE_ID, scheduleId);
        values.put(ScheduleContract.FocusSessionEntry.COLUMN_DURATION, durationMinutes);
        values.put(ScheduleContract.FocusSessionEntry.COLUMN_TIMESTAMP, System.currentTimeMillis());
        return db.insert(ScheduleContract.FocusSessionEntry.TABLE_NAME, null, values);
    }

    public int getTotalFocusTime() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(" + ScheduleContract.FocusSessionEntry.COLUMN_DURATION + ") FROM " + ScheduleContract.FocusSessionEntry.TABLE_NAME;
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public java.util.Map<String, Integer> getWeeklyFocusStats() {
        java.util.Map<String, Integer> stats = new java.util.LinkedHashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();
        long now = System.currentTimeMillis();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);

        for (int i = 6; i >= 0; i--) {
            long dayStart = getDayStart(now - (i * 24 * 60 * 60 * 1000L));
            long dayEnd = dayStart + (24 * 60 * 60 * 1000L);
            String dateLabel = sdf.format(new java.util.Date(dayStart));
            
            String query = "SELECT SUM(" + ScheduleContract.FocusSessionEntry.COLUMN_DURATION + ") FROM " + 
                           ScheduleContract.FocusSessionEntry.TABLE_NAME + 
                           " WHERE " + ScheduleContract.FocusSessionEntry.COLUMN_TIMESTAMP + " >= ? AND " +
                           ScheduleContract.FocusSessionEntry.COLUMN_TIMESTAMP + " < ?";
            
            try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(dayStart), String.valueOf(dayEnd)})) {
                if (cursor != null && cursor.moveToFirst()) {
                    stats.put(dateLabel, cursor.getInt(0));
                } else {
                    stats.put(dateLabel, 0);
                }
            }
        }
        return stats;
    }

    private long getDayStart(long timestamp) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private ContentValues scheduleToContentValues(Schedule schedule) {
        ContentValues values = new ContentValues();
        values.put(ScheduleEntry.COLUMN_TITLE, schedule.getTitle());
        values.put(ScheduleEntry.COLUMN_DESCRIPTION, schedule.getDescription());
        values.put(ScheduleEntry.COLUMN_DATE, schedule.getDate());
        values.put(ScheduleEntry.COLUMN_START_TIME, schedule.getStartTime());
        values.put(ScheduleEntry.COLUMN_END_TIME, schedule.getEndTime());
        values.put(ScheduleEntry.COLUMN_PRIORITY, schedule.getPriority().ordinal());
        values.put(ScheduleEntry.COLUMN_CATEGORY, schedule.getCategory().ordinal());
        values.put(ScheduleEntry.COLUMN_RECURRENCE, schedule.getRecurrence().ordinal()); 
        values.put(ScheduleEntry.COLUMN_RECURRENCE_INTERVAL, schedule.getRecurrenceInterval());
        values.put(ScheduleEntry.COLUMN_RECURRENCE_DAYS, schedule.getRecurrenceDays());
        values.put(ScheduleEntry.COLUMN_IS_COMPLETED, schedule.isCompleted() ? 1 : 0);
        values.put(ScheduleEntry.COLUMN_REMINDER_MINUTES, schedule.getReminderMinutes());
        values.put(ScheduleEntry.COLUMN_CREATED_AT, schedule.getCreatedAt());
        values.put(ScheduleEntry.COLUMN_CUSTOM_CATEGORY, schedule.getCustomCategory());
        values.put(ScheduleEntry.COLUMN_ATTACHMENT_PATH, schedule.getAttachmentPath());
        values.put(ScheduleEntry.COLUMN_CALENDAR_EVENT_ID, schedule.getCalendarEventId());
        return values;
    }

    private Schedule cursorToSchedule(Cursor cursor) {
        Schedule schedule = new Schedule();
        schedule.setId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry._ID)));
        schedule.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_TITLE)));
        schedule.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_DESCRIPTION)));
        schedule.setDate(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_DATE)));
        schedule.setStartTime(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_START_TIME)));
        schedule.setEndTime(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_END_TIME)));
        
        int priorityOrdinal = cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_PRIORITY));
        if (priorityOrdinal >= 0 && priorityOrdinal < Priority.values().length) {
            schedule.setPriority(Priority.values()[priorityOrdinal]);
        } else {
            schedule.setPriority(Priority.LOW);
        }

        int categoryInt = cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_CATEGORY));
        schedule.setCategory(Category.fromInt(categoryInt));

        int recurrenceOrdinal = cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_RECURRENCE));
        if (recurrenceOrdinal >= 0 && recurrenceOrdinal < Recurrence.values().length) {
            schedule.setRecurrence(Recurrence.values()[recurrenceOrdinal]);
        } else {
            schedule.setRecurrence(Recurrence.NONE);
        }

        schedule.setRecurrenceInterval(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_RECURRENCE_INTERVAL)));
        schedule.setRecurrenceDays(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_RECURRENCE_DAYS)));
        schedule.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_IS_COMPLETED)) == 1);
        schedule.setReminderMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_REMINDER_MINUTES)));
        schedule.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_CREATED_AT)));
        schedule.setCustomCategory(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_CUSTOM_CATEGORY)));
        
        int colorIdx = cursor.getColumnIndex(COLUMN_CAT_COLOR);
        if (colorIdx != -1) {
            schedule.setCategoryColor(cursor.getInt(colorIdx));
        }
        int iconIdx = cursor.getColumnIndex(COLUMN_CAT_ICON);
        if (iconIdx != -1) {
            schedule.setCategoryIcon(cursor.getString(iconIdx));
        }

        schedule.setAttachmentPath(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_ATTACHMENT_PATH)));
        schedule.setCalendarEventId(cursor.getLong(cursor.getColumnIndexOrThrow(ScheduleEntry.COLUMN_CALENDAR_EVENT_ID)));
        
        if (!schedule.isCompleted()) {
            schedule.setOverdue(com.example.schedulemanager.utils.DateTimeUtils.isDateInPast(
                    schedule.getDate(), schedule.getEndTime(), mContext));
        }

        return schedule;
    }

    public List<SubTask> getAllSubTasksForSchedules(List<Integer> scheduleIds) {
        List<SubTask> subTasks = new ArrayList<>();
        if (scheduleIds == null || scheduleIds.isEmpty()) return subTasks;

        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder inClause = new StringBuilder();
        for (int i = 0; i < scheduleIds.size(); i++) {
            inClause.append("?");
            if (i < scheduleIds.size() - 1) inClause.append(",");
        }

        String query = "SELECT * FROM " + ScheduleContract.SubTaskEntry.TABLE_NAME +
                " WHERE " + ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID + " IN (" + inClause + ")";
        String[] args = new String[scheduleIds.size()];
        for (int i = 0; i < scheduleIds.size(); i++) args[i] = String.valueOf(scheduleIds.get(i));

        try (Cursor cursor = db.rawQuery(query, args)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    SubTask st = new SubTask();
                    st.setId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry._ID)));
                    st.setScheduleId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_SCHEDULE_ID)));
                    st.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_TITLE)));
                    st.setCompleted(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.SubTaskEntry.COLUMN_IS_COMPLETED)) == 1);
                    subTasks.add(st);
                } while (cursor.moveToNext());
            }
        }
        return subTasks;
    }

    public List<Attachment> getAllAttachmentsForSchedules(List<Integer> scheduleIds) {
        List<Attachment> attachments = new ArrayList<>();
        if (scheduleIds == null || scheduleIds.isEmpty()) return attachments;

        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder inClause = new StringBuilder();
        for (int i = 0; i < scheduleIds.size(); i++) {
            inClause.append("?");
            if (i < scheduleIds.size() - 1) inClause.append(",");
        }

        String query = "SELECT * FROM " + ScheduleContract.AttachmentEntry.TABLE_NAME +
                " WHERE " + ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID + " IN (" + inClause + ")";
        String[] args = new String[scheduleIds.size()];
        for (int i = 0; i < scheduleIds.size(); i++) args[i] = String.valueOf(scheduleIds.get(i));

        try (Cursor cursor = db.rawQuery(query, args)) {
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    Attachment att = new Attachment();
                    att.setId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry._ID)));
                    att.setScheduleId(cursor.getInt(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_SCHEDULE_ID)));
                    att.setFilePath(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_FILE_PATH)));
                    att.setFileType(cursor.getString(cursor.getColumnIndexOrThrow(ScheduleContract.AttachmentEntry.COLUMN_FILE_TYPE)));
                    attachments.add(att);
                } while (cursor.moveToNext());
            }
        }
        return attachments;
    }
}
