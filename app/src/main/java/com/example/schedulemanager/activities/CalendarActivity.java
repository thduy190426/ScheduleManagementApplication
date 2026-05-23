package com.example.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.NumberPicker;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.schedulemanager.R;
import com.example.schedulemanager.adapters.ScheduleAdapter;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.databinding.ActivityCalendarBinding;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.utils.IntentKeys;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;
import com.prolificinteractive.materialcalendarview.spans.DotSpan;

import org.threeten.bp.LocalDate;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.app.ActivityOptionsCompat;

public class CalendarActivity extends BaseActivity implements ScheduleAdapter.OnScheduleClickListener {

    private static final String TAG = "CalendarActivity";

    private ActivityCalendarBinding binding;
    private ScheduleAdapter adapter;
    private DatabaseHelper dbHelper;
    private String selectedDate;

    private final androidx.activity.result.ActivityResultLauncher<Intent> addScheduleLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadSchedulesForDate(selectedDate);
                    highlightDatesWithSchedules();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            if (binding.toolbar.getNavigationIcon() != null) {
                binding.toolbar.getNavigationIcon().setTint(androidx.core.content.ContextCompat.getColor(this, R.color.white));
            }
        }

        binding.toolbar.setNavigationOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("OPEN_DRAWER", true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout, (v, windowInsets) -> {
            var insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dbHelper = DatabaseHelper.getInstance(this);

        adapter = new ScheduleAdapter(this);
        binding.recyclerView.setAdapter(adapter);

        setupSwipeToDelete();

        binding.calendarView.setOnDateChangedListener((widget, date, selected) -> {
            selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", 
                    date.getYear(), date.getMonth(), date.getDay());
            loadSchedulesForDate(selectedDate);
        });

        Calendar calendar = Calendar.getInstance();
        selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));
        
        binding.calendarView.setSelectedDate(LocalDate.now());
        loadSchedulesForDate(selectedDate);
        highlightDatesWithSchedules();

        binding.calendarView.setOnDateLongClickListener((widget, date) -> {
            String clickedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d",
                    date.getYear(), date.getMonth(), date.getDay());
            Intent intent = new Intent(this, AddEditScheduleActivity.class);
            intent.putExtra(IntentKeys.EXTRA_INITIAL_DATE, clickedDate);
            addScheduleLauncher.launch(intent);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.calendar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_jump_to_date) {
            showMonthYearPickerDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showMonthYearPickerDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_month_year_picker, null);
        NumberPicker monthPicker = dialogView.findViewById(R.id.monthPicker);
        NumberPicker yearPicker = dialogView.findViewById(R.id.yearPicker);

        CalendarDay current = binding.calendarView.getCurrentDate();
        
        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setValue(current.getMonth());
        
        String[] months = new String[12];
        java.text.DateFormatSymbols dfs = new java.text.DateFormatSymbols(Locale.getDefault());
        String[] shortMonths = dfs.getShortMonths();
        for (int i = 0; i < 12; i++) {
            months[i] = shortMonths[i];
        }
        monthPicker.setDisplayedValues(months);

        int currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        yearPicker.setMinValue(currentYear - 20);
        yearPicker.setMaxValue(currentYear + 50);
        yearPicker.setValue(current.getYear());

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.select_month_year)
                .setView(dialogView)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    CalendarDay newDate = CalendarDay.from(yearPicker.getValue(), monthPicker.getValue(), 1);
                    binding.calendarView.setCurrentDate(newDate);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void highlightDatesWithSchedules() {
        binding.calendarView.removeDecorators();
        
        List<String> dateStrings = dbHelper.getDatesWithSchedules();
        List<CalendarDay> calendarDays = new ArrayList<>();
        for (String dateStr : dateStrings) {
            try {
                String[] parts = dateStr.split("-");
                int year = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]);
                int day = Integer.parseInt(parts[2]);
                calendarDays.add(CalendarDay.from(year, month, day));
            } catch (Exception e) {
                Log.e(TAG, "Error parsing date: " + dateStr, e);
            }
        }
        binding.calendarView.addDecorator(new EventDecorator(androidx.core.content.ContextCompat.getColor(this, R.color.calendar_selection), calendarDays));
    }

    private class EventDecorator implements DayViewDecorator {
        private final int color;
        private final HashSet<CalendarDay> dates;

        public EventDecorator(int color, Collection<CalendarDay> dates) {
            this.color = color;
            this.dates = new HashSet<>(dates);
        }

        @Override
        public boolean shouldDecorate(CalendarDay day) {
            return dates.contains(day);
        }

        @Override
        public void decorate(DayViewFacade view) {
            view.addSpan(new DotSpan(8, color));
        }
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                int fromPosition = viewHolder.getBindingAdapterPosition();
                int toPosition = target.getBindingAdapterPosition();
                
                adapter.moveItem(fromPosition, toPosition);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                Schedule schedule = adapter.getCurrentList().get(position);

                dbHelper.deleteSchedule(schedule.getId());
                loadSchedulesForDate(selectedDate);
                highlightDatesWithSchedules();

                Snackbar.make(binding.recyclerView, R.string.schedule_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> {
                            dbHelper.addSchedule(schedule);
                            loadSchedulesForDate(selectedDate);
                            highlightDatesWithSchedules();
                        }).show();
            }
        });
        itemTouchHelper.attachToRecyclerView(binding.recyclerView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSchedulesForDate(selectedDate);
        highlightDatesWithSchedules();
    }

    private void loadSchedulesForDate(String date) {
        List<Schedule> schedules = dbHelper.getSchedulesByDate(date);
        adapter.submitList(schedules);
        binding.tvEmpty.setVisibility(schedules.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onScheduleClick(Schedule schedule, View view) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);

        ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                this, view, view.getTransitionName());
        startActivity(intent, options.toBundle());
    }

    @Override
    public void onScheduleCheckChanged(Schedule schedule, boolean isChecked) {
        com.example.schedulemanager.utils.AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.updateSchedule(schedule);
        });
    }
}
