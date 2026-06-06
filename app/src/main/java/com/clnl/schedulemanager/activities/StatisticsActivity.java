package com.clnl.schedulemanager.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.lifecycle.ViewModelProvider;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.TimeAllocationAdapter;
import com.clnl.schedulemanager.databinding.ActivityStatisticsBinding;
import com.clnl.schedulemanager.models.Category;
import com.clnl.schedulemanager.viewmodels.StatisticsViewModel;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class StatisticsActivity extends BaseActivity {

    private ActivityStatisticsBinding binding;
    private StatisticsViewModel viewModel;
    private StatisticsViewModel.StatisticsData currentStats;
    private TimeAllocationAdapter timeAllocationAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStatisticsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            if (binding.toolbar.getNavigationIcon() != null) {
                binding.toolbar.getNavigationIcon().setTint(getColorFromAttr(com.google.android.material.R.attr.colorOnPrimary));
            }
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(StatisticsViewModel.class);

        setupTimeAllocationRecyclerView();
        initChartDefaults();
        observeViewModel();

        binding.cgPieToggle.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (currentStats == null) return;
            if (checkedIds.contains(R.id.chipCount)) {
                setupPieChart(currentStats.categoryCountStats, false);
            } else if (checkedIds.contains(R.id.chipTime)) {
                setupPieChart(currentStats.categoryTimeStats, true);
            }
        });

        binding.cgBarToggle.setOnCheckedStateChangeListener((group, checkedIds) -> viewModel.loadTrendData(checkedIds.contains(R.id.chipMonth) ? 30 : 7));

        if (savedInstanceState == null) {
            viewModel.loadStatistics();
        }
    }

    private void observeViewModel() {
        viewModel.getStatisticsData().observe(this, data -> {
            currentStats = data;
            updateUI(data);
        });

        viewModel.getTrendData().observe(this, this::setupStackedBarChart);
    }

    private void updateUI(StatisticsViewModel.StatisticsData data) {
        if (data.totalSchedules == 0) {
            binding.nsvStatistics.setVisibility(View.GONE);
            binding.llEmptyState.setVisibility(View.VISIBLE);
            return;
        }

        binding.nsvStatistics.setVisibility(View.VISIBLE);
        binding.llEmptyState.setVisibility(View.GONE);

        int accentColor = getColorFromAttr(com.google.android.material.R.attr.colorPrimary);
        int secondaryTextColor = getColorFromAttr(android.R.attr.textColorSecondary);
        
        binding.tvPercentage.setTextColor(accentColor);
        binding.tvCount.setTextColor(secondaryTextColor);

        if (data.totalSchedules > 0) {
            int percentage = (data.completedSchedules * 100) / data.totalSchedules;
            binding.progressBar.setProgress(percentage);
            binding.tvPercentage.setText(String.format(Locale.getDefault(), "%d%%", percentage));
            binding.tvCount.setText(getString(R.string.completed_vs_total, data.completedSchedules, data.totalSchedules));
        }

        if (binding.cgPieToggle.getCheckedChipId() == R.id.chipTime) {
            setupPieChart(data.categoryTimeStats, true);
        } else {
            setupPieChart(data.categoryCountStats, false);
        }
        setupTimeAllocation(data.categoryTimeStats);
    }

    private void initChartDefaults() {
        int textColor = isDarkMode() ? Color.WHITE : Color.parseColor("#333333");
        String noDataText = getString(R.string.no_data);

        binding.pieChart.setNoDataText(noDataText);
        binding.pieChart.setNoDataTextColor(textColor);
        
        binding.barChart.setNoDataText(noDataText);
        binding.barChart.setNoDataTextColor(textColor);
    }

    private void setupPieChart(Map<String, Integer> catStats, boolean isTimeBased) {
        if (catStats == null || catStats.isEmpty()) {
            binding.pieChart.setVisibility(View.GONE);
            return;
        }
        binding.pieChart.setVisibility(View.VISIBLE);

        ArrayList<com.github.mikephil.charting.data.PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : catStats.entrySet()) {
            String label = entry.getKey();
            try {
                Category cat = Category.valueOf(label);
                label = getString(cat.getLabelResId());
            } catch (IllegalArgumentException ignored) {}
            
            float value = entry.getValue();
            if (value > 0) {
                entries.add(new com.github.mikephil.charting.data.PieEntry(value, label));
            }
        }

        if (entries.isEmpty()) {
            binding.pieChart.setVisibility(View.GONE);
            return;
        }

        com.github.mikephil.charting.data.PieDataSet dataSet = new com.github.mikephil.charting.data.PieDataSet(entries, "");
        
        int[] colors = {
            Color.parseColor("#4285F4"), Color.parseColor("#EA4335"),
            Color.parseColor("#FBBC05"), Color.parseColor("#34A853"),
            Color.parseColor("#8E24AA"), Color.parseColor("#00ACC1"),
            Color.parseColor("#F4511E"), Color.parseColor("#795548"),
            Color.parseColor("#455A64"), Color.parseColor("#5D4037")
        };
        dataSet.setColors(colors);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f);
        
        if (isTimeBased) {
            dataSet.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    int mins = (int) value;
                    if (mins >= 60) {
                        return String.format(Locale.getDefault(), "%dh%dm", mins / 60, mins % 60);
                    }
                    return mins + "m";
                }
            });
        } else {
            dataSet.setValueFormatter(new com.github.mikephil.charting.formatter.DefaultValueFormatter(0));
        }

        com.github.mikephil.charting.data.PieData pieData = new com.github.mikephil.charting.data.PieData(dataSet);
        binding.pieChart.setData(pieData);

        int textColor = isDarkMode() ? Color.WHITE : Color.parseColor("#333333");

        binding.pieChart.getDescription().setEnabled(false);
        binding.pieChart.setUsePercentValues(false);
        binding.pieChart.setHoleRadius(40f);
        binding.pieChart.setTransparentCircleRadius(45f);
        binding.pieChart.setHoleColor(Color.TRANSPARENT);
        binding.pieChart.setEntryLabelColor(textColor);
        binding.pieChart.setEntryLabelTextSize(11f);
        binding.pieChart.setDrawEntryLabels(false);
        
        if (isTimeBased) {
            binding.pieChart.setCenterText(getString(R.string.time));
        } else {
            binding.pieChart.setCenterText(getString(R.string.count));
        }
        binding.pieChart.setCenterTextColor(textColor);

        binding.pieChart.setExtraBottomOffset(15f);
        com.github.mikephil.charting.components.Legend legend = binding.pieChart.getLegend();
        legend.setTextColor(textColor);
        legend.setVerticalAlignment(com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setWordWrapEnabled(true);
        legend.setYOffset(5f);

        binding.pieChart.animateXY(800, 800);
        binding.pieChart.invalidate();
    }

    private void setupStackedBarChart(Map<String, int[]> trendStats) {
        if (trendStats == null || trendStats.isEmpty()) {
            binding.barChart.setVisibility(View.GONE);
            return;
        }
        binding.barChart.setVisibility(View.VISIBLE);

        java.util.ArrayList<com.github.mikephil.charting.data.BarEntry> entries = new java.util.ArrayList<>();
        final java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        
        int index = 0;
        int skip = trendStats.size() > 10 ? trendStats.size() / 7 : 1;

        for (Map.Entry<String, int[]> entry : trendStats.entrySet()) {
            int completed = entry.getValue()[0];
            int total = entry.getValue()[1];
            int pending = total - completed;
            
            entries.add(new com.github.mikephil.charting.data.BarEntry(index, new float[]{completed, pending}));
            
            if (index % skip == 0) {
                labels.add(entry.getKey().substring(5));
            } else {
                labels.add("");
            }
            index++;
        }

        int textColor = isDarkMode() ? Color.WHITE : Color.parseColor("#333333");
        int gridColor = isDarkMode() ? Color.parseColor("#444444") : Color.parseColor("#DDDDDD");

        com.github.mikephil.charting.data.BarDataSet dataSet = new com.github.mikephil.charting.data.BarDataSet(entries, "");
        dataSet.setColors(
            getColorFromAttr(com.google.android.material.R.attr.colorPrimary),
            isDarkMode() ? Color.parseColor("#444444") : Color.parseColor("#E0E0E0")
        );
        dataSet.setStackLabels(new String[]{getString(R.string.filter_completed), getString(R.string.filter_pending)});
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value > 0 ? String.valueOf((int) value) : "";
            }
        });

        com.github.mikephil.charting.data.BarData barData = new com.github.mikephil.charting.data.BarData(dataSet);
        
        // Cải thiện hiển thị khi có ít dữ liệu
        if (entries.size() <= 3) {
            barData.setBarWidth(0.3f);
        } else if (entries.size() <= 5) {
            barData.setBarWidth(0.5f);
        }
        
        binding.barChart.setData(barData);
        binding.barChart.setFitBars(true);

        binding.barChart.getDescription().setEnabled(false);
        com.github.mikephil.charting.components.Legend legend = binding.barChart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(textColor);
        legend.setVerticalAlignment(com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setYOffset(10f);
        legend.setXEntrySpace(15f);

        binding.barChart.setExtraBottomOffset(20f);
        binding.barChart.setDrawGridBackground(false);
        binding.barChart.setDrawBarShadow(false);
        binding.barChart.setScaleEnabled(false);
        binding.barChart.setPinchZoom(false);

        com.github.mikephil.charting.components.XAxis xAxis = binding.barChart.getXAxis();
        xAxis.setPosition(com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textColor);
        xAxis.setYOffset(5f);
        xAxis.setValueFormatter(new com.github.mikephil.charting.formatter.IndexAxisValueFormatter(labels));

        binding.barChart.getAxisLeft().setDrawGridLines(true);
        binding.barChart.getAxisLeft().setAxisMinimum(0f);
        binding.barChart.getAxisLeft().setGranularity(1f);
        binding.barChart.getAxisLeft().setXOffset(10f);
        binding.barChart.getAxisLeft().setTextColor(textColor);
        binding.barChart.getAxisLeft().setGridColor(gridColor);
        binding.barChart.getAxisRight().setEnabled(false);

        binding.barChart.animateY(1000);
        binding.barChart.invalidate();
    }

    private void setupTimeAllocationRecyclerView() {
        timeAllocationAdapter = new TimeAllocationAdapter();
        binding.rvTimeAllocation.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        binding.rvTimeAllocation.setAdapter(timeAllocationAdapter);
    }

    private void setupTimeAllocation(Map<String, Integer> categoryTimeStats) {
        if (categoryTimeStats == null || categoryTimeStats.isEmpty()) {
            binding.tvTimeAllocationSummary.setText(R.string.no_time_data);
            binding.rvTimeAllocation.setVisibility(View.GONE);
            return;
        }

        binding.rvTimeAllocation.setVisibility(View.VISIBLE);

        
        int totalMinutes = 0;
        for (Integer minutes : categoryTimeStats.values()) {
            totalMinutes += minutes;
        }

        if (totalMinutes == 0) {
            binding.tvTimeAllocationSummary.setText(R.string.no_time_data);
            binding.rvTimeAllocation.setVisibility(View.GONE);
            return;
        }

        
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        String summary = String.format(Locale.getDefault(),
            getString(R.string.total_time_tracked), hours, mins);
        binding.tvTimeAllocationSummary.setText(summary);

        
        java.util.List<TimeAllocationAdapter.TimeAllocationItem> items = new ArrayList<>();
        
        for (Map.Entry<String, Integer> entry : categoryTimeStats.entrySet()) {
            String categoryKey = entry.getKey();
            int minutes = entry.getValue();
            
            if (minutes == 0) continue;
            
            double percentage = (minutes * 100.0) / totalMinutes;
            
            
            String categoryName;
            int colorResId;
            
            try {
                Category category = Category.valueOf(categoryKey);
                categoryName = getString(category.getLabelResId());
                colorResId = category.getColorResId();
            } catch (IllegalArgumentException e) {
                categoryName = categoryKey;
                colorResId = R.color.category_other;
            }
            
            items.add(new TimeAllocationAdapter.TimeAllocationItem(
                categoryName, minutes, percentage, colorResId));
        }

        
        items.sort((a, b) -> Integer.compare(b.totalMinutes, a.totalMinutes));
        
        timeAllocationAdapter.setItems(items);
    }
}
