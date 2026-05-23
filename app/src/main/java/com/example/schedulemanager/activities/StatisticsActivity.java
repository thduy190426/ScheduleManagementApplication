package com.example.schedulemanager.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityStatisticsBinding;
import com.example.schedulemanager.models.Category;
import com.example.schedulemanager.viewmodels.StatisticsViewModel;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class StatisticsActivity extends BaseActivity {

    private ActivityStatisticsBinding binding;
    private StatisticsViewModel viewModel;
    private StatisticsViewModel.StatisticsData currentStats;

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
                binding.toolbar.getNavigationIcon().setTint(ContextCompat.getColor(this, R.color.white));
            }
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(StatisticsViewModel.class);

        observeViewModel();

        binding.cgPieToggle.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (currentStats == null) return;
            if (checkedIds.contains(R.id.chipCount)) {
                setupPieChart(currentStats.categoryCountStats, false);
            } else if (checkedIds.contains(R.id.chipTime)) {
                setupPieChart(currentStats.categoryTimeStats, true);
            }
        });

        binding.cgBarToggle.setOnCheckedStateChangeListener((group, checkedIds) -> {
            viewModel.loadTrendData(checkedIds.contains(R.id.chipMonth) ? 30 : 7);
        });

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
        int textColor = isDarkMode() ? Color.WHITE : Color.BLACK;
        binding.tvPercentage.setTextColor(textColor);
        binding.tvCount.setTextColor(textColor);
        binding.tvTotalFocusTime.setTextColor(textColor);

        if (data.totalSchedules > 0) {
            int percentage = (data.completedSchedules * 100) / data.totalSchedules;
            binding.progressBar.setProgress(percentage);
            binding.tvPercentage.setText(String.format(Locale.getDefault(), "%d%%", percentage));
            binding.tvCount.setText(getString(R.string.completed_vs_total, data.completedSchedules, data.totalSchedules));
        } else {
            binding.progressBar.setProgress(0);
            binding.tvPercentage.setText("0%");
            binding.tvCount.setText(getString(R.string.no_data));
        }

        binding.tvTotalFocusTime.setText(getString(R.string.minutes_unit, data.totalFocusTime));

        if (binding.cgPieToggle.getCheckedChipId() == R.id.chipTime) {
            setupPieChart(data.categoryTimeStats, true);
        } else {
            setupPieChart(data.categoryCountStats, false);
        }
        setupFocusAnalytics(data.weeklyFocusStats);
    }

    private void setupFocusAnalytics(Map<String, Integer> weeklyFocus) {
        if (weeklyFocus == null || weeklyFocus.isEmpty()) {
            binding.focusLineChart.setVisibility(View.GONE);
            return;
        }
        binding.focusLineChart.setVisibility(View.VISIBLE);

        java.util.ArrayList<com.github.mikephil.charting.data.Entry> entries = new java.util.ArrayList<>();
        final java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        
        int index = 0;
        for (Map.Entry<String, Integer> entry : weeklyFocus.entrySet()) {
            entries.add(new com.github.mikephil.charting.data.Entry(index, entry.getValue()));
            labels.add(entry.getKey().substring(5)); 
            index++;
        }

        int textColor = isDarkMode() ? Color.WHITE : Color.BLACK;

        com.github.mikephil.charting.data.LineDataSet dataSet = new com.github.mikephil.charting.data.LineDataSet(entries, "");
        dataSet.setColor(ContextCompat.getColor(this, R.color.primary));
        dataSet.setCircleColor(ContextCompat.getColor(this, R.color.primary));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(false);
        dataSet.setMode(com.github.mikephil.charting.data.LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(ContextCompat.getColor(this, R.color.primary_container));

        com.github.mikephil.charting.data.LineData lineData = new com.github.mikephil.charting.data.LineData(dataSet);
        binding.focusLineChart.setData(lineData);

        binding.focusLineChart.getDescription().setEnabled(false);
        binding.focusLineChart.getLegend().setEnabled(false);
        
        com.github.mikephil.charting.components.XAxis xAxis = binding.focusLineChart.getXAxis();
        xAxis.setPosition(com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        xAxis.setYOffset(10f);
        xAxis.setValueFormatter(new com.github.mikephil.charting.formatter.IndexAxisValueFormatter(labels));
        
        binding.focusLineChart.getAxisRight().setEnabled(false);
        binding.focusLineChart.getAxisLeft().setAxisMinimum(0f);
        binding.focusLineChart.getAxisLeft().setGranularity(1f);
        binding.focusLineChart.getAxisLeft().setXOffset(10f);
        binding.focusLineChart.getAxisLeft().setTextColor(textColor);
        binding.focusLineChart.getAxisLeft().setGridColor(isDarkMode() ? Color.parseColor("#444444") : Color.parseColor("#DDDDDD"));

        binding.focusLineChart.animateX(1000);
        binding.focusLineChart.invalidate();
    }

    private boolean isDarkMode() {
        int nightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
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

        int textColor = isDarkMode() ? Color.WHITE : Color.BLACK;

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

        com.github.mikephil.charting.components.Legend legend = binding.pieChart.getLegend();
        legend.setTextColor(textColor);
        legend.setVerticalAlignment(com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setWordWrapEnabled(true);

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

        int textColor = isDarkMode() ? Color.WHITE : Color.BLACK;

        com.github.mikephil.charting.data.BarDataSet dataSet = new com.github.mikephil.charting.data.BarDataSet(entries, "");
        dataSet.setColors(
            ContextCompat.getColor(this, R.color.primary),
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
        binding.barChart.setData(barData);

        binding.barChart.getDescription().setEnabled(false);
        binding.barChart.getLegend().setEnabled(true);
        binding.barChart.getLegend().setTextColor(textColor);
        binding.barChart.setDrawGridBackground(false);
        binding.barChart.setDrawBarShadow(false);
        binding.barChart.setScaleEnabled(false);
        binding.barChart.setPinchZoom(false);

        com.github.mikephil.charting.components.XAxis xAxis = binding.barChart.getXAxis();
        xAxis.setPosition(com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(textColor);
        xAxis.setYOffset(10f);
        xAxis.setValueFormatter(new com.github.mikephil.charting.formatter.IndexAxisValueFormatter(labels));

        binding.barChart.getAxisLeft().setDrawGridLines(true);
        binding.barChart.getAxisLeft().setAxisMinimum(0f);
        binding.barChart.getAxisLeft().setGranularity(1f);
        binding.barChart.getAxisLeft().setXOffset(10f);
        binding.barChart.getAxisLeft().setTextColor(textColor);
        binding.barChart.getAxisLeft().setGridColor(isDarkMode() ? Color.parseColor("#444444") : Color.parseColor("#DDDDDD"));
        binding.barChart.getAxisRight().setEnabled(false);

        binding.barChart.animateY(1000);
        binding.barChart.invalidate();
    }
}
