package com.clnl.schedulemanager.repository;

import android.content.Context;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.models.SubTask;
import com.clnl.schedulemanager.models.Attachment;
import com.clnl.schedulemanager.models.CustomCategory;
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

    public void updatePositions(List<Schedule> schedules) {
        dbHelper.updatePositions(schedules);
    }

    public void deleteSchedule(long id) {
        dbHelper.deleteSchedule(id);
    }

    public void deleteSchedules(java.util.Collection<Long> ids) {
        for (long id : ids) {
            dbHelper.deleteSchedule(id);
        }
    }

    public void updateSchedulesCompletion(java.util.Collection<Long> ids, boolean completed) {
        for (long id : ids) {
            dbHelper.updateScheduleCompletion(id, completed);
        }
    }

    public void updateSchedulesCategory(java.util.Collection<Long> ids, com.clnl.schedulemanager.models.Category category) {
        for (long id : ids) {
            dbHelper.updateScheduleCategory(id, category);
        }
    }

    public void restoreSchedule(long id) {
        dbHelper.restoreSchedule(id);
    }

    public void deleteForever(long id) {
        dbHelper.deleteForever(id);
    }

    public void clearAllTrash() {
        dbHelper.clearAllTrash();
    }

    public List<Schedule> getTrashSchedules() {
        return dbHelper.getTrashSchedules();
    }

    public void saveSubTasks(long scheduleId, List<SubTask> subTasks) {
        dbHelper.saveSubTasks(scheduleId, subTasks);
    }

    public void saveAttachments(long scheduleId, List<Attachment> attachments) {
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
