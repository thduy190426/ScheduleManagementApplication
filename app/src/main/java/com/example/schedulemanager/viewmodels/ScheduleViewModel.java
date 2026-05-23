package com.example.schedulemanager.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.repository.ScheduleRepository;
import com.example.schedulemanager.utils.AppExecutors;
import com.example.schedulemanager.utils.DateTimeUtils;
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
        isLoading.setValue(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> data = repository.getTrashSchedules();
            AppExecutors.getInstance().mainThread().execute(() -> {
                trashSchedules.setValue(data);
                isLoading.setValue(false);
            });
        });
    }

    public void loadSchedules(String query, int categoryId, int status, int priority, String sortBy, String date) {
        isLoading.setValue(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> data = repository.getSchedules(query, categoryId, status, priority, sortBy, date);
            AppExecutors.getInstance().mainThread().execute(() -> {
                schedules.setValue(data);
                isLoading.setValue(false);
            });
        });
    }

    public void updateSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.example.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
            }
            repository.updateSchedule(schedule);
        });
    }

    public void deleteSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.example.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), schedule.getCalendarEventId());
            repository.deleteSchedule(schedule.getId());
        });
    }

    public void addSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.example.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
            }
            repository.addSchedule(schedule);
        });
    }

    public void restoreSchedule(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(getApplication(), android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = com.example.schedulemanager.utils.CalendarSyncHelper.syncToSystemCalendar(getApplication(), schedule);
                schedule.setCalendarEventId(eventId);
                repository.updateSchedule(schedule);
            }
            repository.restoreSchedule(schedule.getId());
            loadTrashSchedules();
        });
    }

    public void deleteForever(Schedule schedule) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            com.example.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), schedule.getCalendarEventId());
            repository.deleteForever(schedule.getId());
            loadTrashSchedules();
        });
    }

    public void clearAllTrash() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> trash = repository.getTrashSchedules();
            for (Schedule s : trash) {
                com.example.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), s.getCalendarEventId());
            }
            repository.clearAllTrash();
            loadTrashSchedules();
        });
    }
}
