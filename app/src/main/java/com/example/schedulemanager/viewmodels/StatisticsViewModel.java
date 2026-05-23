package com.example.schedulemanager.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.schedulemanager.repository.ScheduleRepository;
import com.example.schedulemanager.utils.AppExecutors;
import java.util.Map;

public class StatisticsViewModel extends AndroidViewModel {
    private final ScheduleRepository repository;
    
    private final MutableLiveData<StatisticsData> statisticsData = new MutableLiveData<>();
    private final MutableLiveData<Map<String, int[]>> trendData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    public StatisticsViewModel(@NonNull Application application) {
        super(application);
        repository = new ScheduleRepository(application);
    }

    public LiveData<StatisticsData> getStatisticsData() {
        return statisticsData;
    }

    public LiveData<Map<String, int[]>> getTrendData() {
        return trendData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void loadStatistics() {
        isLoading.setValue(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            StatisticsData data = new StatisticsData();
            data.totalSchedules = repository.getTotalSchedulesCount();
            data.completedSchedules = repository.getCompletedSchedulesCount();
            data.totalFocusTime = repository.getTotalFocusTime();
            data.weeklyFocusStats = repository.getWeeklyFocusStats();
            data.categoryCountStats = repository.getCategoryStatistics();
            data.categoryTimeStats = repository.getCategoryTimeStatistics();
            data.weeklyCompletionTrend = repository.getCompletionTrend(7);
            
            AppExecutors.getInstance().mainThread().execute(() -> {
                statisticsData.setValue(data);
                trendData.setValue(data.weeklyCompletionTrend);
                isLoading.setValue(false);
            });
        });
    }

    public void loadTrendData(int days) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            Map<String, int[]> data = repository.getCompletionTrend(days);
            AppExecutors.getInstance().mainThread().execute(() -> {
                trendData.setValue(data);
            });
        });
    }

    public static class StatisticsData {
        public int totalSchedules;
        public int completedSchedules;
        public int totalFocusTime;
        public Map<String, Integer> weeklyFocusStats;
        public Map<String, Integer> categoryCountStats;
        public Map<String, Integer> categoryTimeStats;
        public Map<String, int[]> weeklyCompletionTrend;
    }
}
