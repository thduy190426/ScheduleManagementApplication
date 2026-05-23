package com.example.schedulemanager.repository;

import android.content.Context;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.models.SubTask;
import com.example.schedulemanager.models.Attachment;
import com.example.schedulemanager.models.CustomCategory;
import java.util.List;
import java.util.Map;

public class ScheduleRepository {
    private final DatabaseHelper dbHelper;

    public ScheduleRepository(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
    }

    public List<Schedule> getSchedules(String query, int categoryId, int status, int priority, String sortBy, String date) {
        return dbHelper.searchSchedules(query, categoryId, status, priority, sortBy, date);
    }

    public long addSchedule(Schedule schedule) {
        return dbHelper.addSchedule(schedule);
    }

    public int updateSchedule(Schedule schedule) {
        return dbHelper.updateSchedule(schedule);
    }

    public void deleteSchedule(int id) {
        dbHelper.deleteSchedule(id);
    }

    public void restoreSchedule(int id) {
        dbHelper.restoreSchedule(id);
    }

    public void deleteForever(int id) {
        dbHelper.deleteForever(id);
    }

    public void clearAllTrash() {
        dbHelper.clearAllTrash();
    }

    public List<Schedule> getTrashSchedules() {
        return dbHelper.getTrashSchedules();
    }

    public void saveSubTasks(int scheduleId, List<SubTask> subTasks) {
        dbHelper.saveSubTasks(scheduleId, subTasks);
    }

    public void saveAttachments(int scheduleId, List<Attachment> attachments) {
        dbHelper.saveAttachments(scheduleId, attachments);
    }

    public List<CustomCategory> getAllCustomCategories() {
        return dbHelper.getAllCustomCategories();
    }

    public int getTotalSchedulesCount() {
        return dbHelper.getTotalSchedulesCount();
    }

    public int getCompletedSchedulesCount() {
        return dbHelper.getCompletedSchedulesCount();
    }

    public int getTotalFocusTime() {
        return dbHelper.getTotalFocusTime();
    }

    public Map<String, Integer> getWeeklyFocusStats() {
        return dbHelper.getWeeklyFocusStats();
    }

    public Map<String, Integer> getCategoryStatistics() {
        return dbHelper.getCategoryStatistics();
    }

    public Map<String, Integer> getCategoryTimeStatistics() {
        return dbHelper.getCategoryTimeStatistics();
    }

    public Map<String, int[]> getCompletionTrend(int days) {
        return dbHelper.getCompletionTrend(days);
    }
}
