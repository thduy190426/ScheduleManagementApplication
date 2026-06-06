package com.clnl.schedulemanager.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.repository.ScheduleRepository;
import com.clnl.schedulemanager.utils.AppExecutors;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import java.util.List;

public class ScheduleViewModel extends AndroidViewModel {
    private final ScheduleRepository repository;
    private final MutableLiveData<List<Schedule>> schedules = new MutableLiveData<>();
    private final MutableLiveData<List<Schedule>> trashSchedules = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    public ScheduleViewModel(@NonNull Application application) {
        super(application);
        repository = new ScheduleRepository(application);
    }

    public LiveData<List<Schedule>> getSchedules() {
        return schedules;
    }

    public LiveData<List<Schedule>> getTrashSchedules() {
        return trashSchedules;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void loadTodaySchedules(String query, int categoryId, int status, int priority, String sortBy) {
        loadSchedules(query, categoryId, status, priority, sortBy, DateTimeUtils.getCurrentDate(getApplication()));
    }

    public void loadAllSchedules(String query, int categoryId, int status, int priority, String sortBy) {
        loadSchedules(query, categoryId, status, priority, sortBy, null);
    }

    public void loadTrashSchedules() {
        isLoading.postValue(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> data = repository.getTrashSchedules();
            trashSchedules.postValue(data);
            isLoading.postValue(false);
        });
    }

    public void loadSchedules(String query, int categoryId, int status, int priority, String sortBy, String date) {
        isLoading.postValue(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> data = repository.getSchedules(query, categoryId, status, priority, sortBy, date);
            schedules.postValue(data);
            isLoading.postValue(false);
        });
    }

    public void updateSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.clnl.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
            }
            repository.updateSchedule(schedule);
        });
    }

    public void updatePositions(List<Schedule> schedules) {
        AppExecutors.getInstance().diskIO().execute(() -> repository.updatePositions(schedules));
    }

    public void deleteSchedule(long id) {

        AppExecutors.getInstance().diskIO().execute(() -> repository.deleteSchedule(id));
    }

    public void deleteSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.clnl.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), schedule.getCalendarEventId());
            repository.deleteSchedule(schedule.getId());
        });
    }

    public void deleteSchedules(java.util.Collection<Long> ids) {
        AppExecutors.getInstance().diskIO().execute(() -> repository.deleteSchedules(ids));
    }

    public void updateSchedulesCompletion(java.util.Collection<Long> ids, boolean completed) {
        AppExecutors.getInstance().diskIO().execute(() -> repository.updateSchedulesCompletion(ids, completed));
    }

    public void updateSchedulesCategory(java.util.Collection<Long> ids, com.clnl.schedulemanager.models.Category category) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            repository.updateSchedulesCategory(ids, category);
        });
    }

    public void addSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.clnl.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
            }
            repository.addSchedule(schedule);
        });
    }

    public void restoreSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.clnl.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
                repository.updateSchedule(schedule);
            }
            repository.restoreSchedule(schedule.getId());
            loadTrashSchedules();
        });
    }

    public void deleteForever(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.clnl.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), schedule.getCalendarEventId());
            repository.deleteForever(schedule.getId());
            loadTrashSchedules();
        });
    }

    public void clearAllTrash() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> trash = repository.getTrashSchedules();
            for (Schedule s : trash) {
                com.clnl.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), s.getCalendarEventId());
            }
            repository.clearAllTrash();
            loadTrashSchedules();
        });
    }
}
