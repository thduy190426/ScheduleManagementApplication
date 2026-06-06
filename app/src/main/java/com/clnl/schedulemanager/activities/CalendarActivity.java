package com.clnl.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;
import timber.log.Timber;
import android.view.View;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.NumberPicker;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.ScheduleAdapter;
import com.clnl.schedulemanager.adapters.TimelineAdapter;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.databinding.ActivityCalendarBinding;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.IntentKeys;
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

public class CalendarActivity extends BaseActivity implements ScheduleAdapter.OnScheduleClickListener, TimelineAdapter.OnTimelineItemClickListener {

    private ActivityCalendarBinding binding;
    private ScheduleAdapter adapter;
    private TimelineAdapter timelineAdapter;
    private DatabaseHelper dbHelper;
    private String selectedDate;
    private boolean isTimelineMode = false;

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

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout, (v, windowInsets) -> {
            var insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dbHelper = DatabaseHelper.getInstance(this);

        adapter = new ScheduleAdapter(this);
        binding.recyclerView.setAdapter(adapter);

        timelineAdapter = new TimelineAdapter(this, this);
        binding.timelineRecyclerView.setAdapter(timelineAdapter);

        setupSwipeToDelete();
        setupTimelineDragAndDrop();

        binding.calendarView.setOnDateChangedListener((widget, date, selected) -> {
            selectedDate = String.format(Locale.US, "%04d-%02d-%02d", 
                    date.getYear(), date.getMonth(), date.getDay());
            loadSchedulesForDate(selectedDate);
        });

        Calendar calendar = Calendar.getInstance();
        selectedDate = String.format(Locale.US, "%04d-%02d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));
        
        binding.calendarView.setSelectedDate(LocalDate.now());
        loadSchedulesForDate(selectedDate);
        highlightDatesWithSchedules();
        highlightSpecialDays();

        binding.calendarView.setOnDateLongClickListener((widget, date) -> {
            String clickedDate = String.format(Locale.US, "%04d-%02d-%02d",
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
        int id = item.getItemId();
        if (id == R.id.action_jump_to_date) {
            showMonthYearPickerDialog();
            return true;
        } else if (id == R.id.action_toggle_view) {
            toggleViewMode(item);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void toggleViewMode(MenuItem item) {
        isTimelineMode = !isTimelineMode;
        
        if (isTimelineMode) {
            binding.calendarView.setVisibility(View.GONE);
            binding.recyclerView.setVisibility(View.GONE);
            binding.timelineRecyclerView.setVisibility(View.VISIBLE);
            item.setTitle(R.string.switch_to_calendar);
            item.setIcon(R.drawable.ic_calendar_view);
        } else {
            binding.calendarView.setVisibility(View.VISIBLE);
            binding.recyclerView.setVisibility(View.VISIBLE);
            binding.timelineRecyclerView.setVisibility(View.GONE);
            item.setTitle(R.string.switch_to_timeline);
            item.setIcon(R.drawable.ic_history);
        }
        
        loadSchedulesForDate(selectedDate);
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
        highlightSpecialDays();
        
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
                Timber.e(e, "Error parsing date: %s", dateStr);
            }
        }
        binding.calendarView.addDecorator(new EventDecorator(androidx.core.content.ContextCompat.getColor(this, R.color.calendar_selection), calendarDays));
    }

    private void highlightSpecialDays() {
        List<Schedule> allSchedules = dbHelper.getAllSchedules();
        List<CalendarDay> specialDays = new ArrayList<>();
        for (Schedule s : allSchedules) {
            if (s.isSpecialDay()) {
                try {
                    String[] parts = s.getDate().split("-");
                    specialDays.add(CalendarDay.from(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
                } catch (Exception ignored) {}
            }
        }
        if (!specialDays.isEmpty()) {
            binding.calendarView.addDecorator(new SpecialDayDecorator(specialDays));
        }
    }

    private class SpecialDayDecorator implements DayViewDecorator {
        private final HashSet<CalendarDay> dates;

        public SpecialDayDecorator(Collection<CalendarDay> dates) {
            this.dates = new HashSet<>(dates);
        }

        @Override
        public boolean shouldDecorate(CalendarDay day) {
            return dates.contains(day);
        }

        @Override
        public void decorate(DayViewFacade view) {
            view.setBackgroundDrawable(androidx.core.content.ContextCompat.getDrawable(CalendarActivity.this, R.drawable.bg_special_day_indicator));
        }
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

    private void setupTimelineDragAndDrop() {
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            
            private Schedule draggedSchedule;

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                Schedule schedule = timelineAdapter.getCurrentList().get(position);

                dbHelper.deleteSchedule(schedule.getId());
                loadSchedulesForDate(selectedDate);
                highlightDatesWithSchedules();

                Snackbar.make(binding.timelineRecyclerView, R.string.schedule_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> {
                            dbHelper.addSchedule(schedule);
                            loadSchedulesForDate(selectedDate);
                            highlightDatesWithSchedules();
                        }).show();
            }

            @Override
            public boolean isLongPressDragEnabled() {
                return true;
            }

            @Override
            public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
                super.onSelectedChanged(viewHolder, actionState);
                
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                    int draggedPosition = viewHolder.getBindingAdapterPosition();
                    draggedSchedule = timelineAdapter.getCurrentList().get(draggedPosition);
                    viewHolder.itemView.setAlpha(0.5f);
                    viewHolder.itemView.setScaleX(1.05f);
                    viewHolder.itemView.setScaleY(1.05f);
                }
            }

            @Override
            public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                viewHolder.itemView.setAlpha(1.0f);
                viewHolder.itemView.setScaleX(1.0f);
                viewHolder.itemView.setScaleY(1.0f);
                
                if (draggedSchedule != null) {
                    showDatePickerForDrag(draggedSchedule);
                    draggedSchedule = null;
                }
            }
        });
        itemTouchHelper.attachToRecyclerView(binding.timelineRecyclerView);
    }

    private void showDatePickerForDrag(Schedule schedule) {
        binding.calendarView.setOnDateChangedListener((widget, date, selected) -> {
            String newDate = String.format(Locale.US, "%04d-%02d-%02d",
                    date.getYear(), date.getMonth(), date.getDay());
            
            if (!newDate.equals(selectedDate)) {
                schedule.setDate(newDate);
                dbHelper.updateSchedule(schedule);
                
                loadSchedulesForDate(selectedDate);
                highlightDatesWithSchedules();
                
                String formattedDate = formatDateForDisplay(newDate);
                Snackbar.make(binding.timelineRecyclerView, 
                        getString(R.string.date_changed, formattedDate), 
                        Snackbar.LENGTH_SHORT).show();
            }
            
            binding.calendarView.setOnDateChangedListener((w, d, s) -> {
                selectedDate = String.format(Locale.US, "%04d-%02d-%02d",
                        d.getYear(), d.getMonth(), d.getDay());
                loadSchedulesForDate(selectedDate);
            });
        });
        
        Snackbar.make(binding.timelineRecyclerView, R.string.drag_to_change_date, Snackbar.LENGTH_LONG).show();
    }

    private String formatDateForDisplay(String date) {
        try {
            java.text.SimpleDateFormat inputFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            java.text.SimpleDateFormat outputFormat = new java.text.SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            java.util.Date d = inputFormat.parse(date);
            return outputFormat.format(d);
        } catch (Exception e) {
            return date;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSchedulesForDate(selectedDate);
        highlightDatesWithSchedules();
    }

    private void loadSchedulesForDate(String date) {
        List<Schedule> schedules = dbHelper.getSchedulesByDate(date);
        
        if (isTimelineMode) {
            timelineAdapter.submitList(schedules);
        } else {
            adapter.submitList(schedules);
        }
        
        binding.layoutEmpty.setVisibility(schedules.isEmpty() ? View.VISIBLE : View.GONE);
        
        if (isTimelineMode && schedules.isEmpty()) {
            binding.tvEmpty.setText(R.string.no_schedules_timeline);
        } else {
            binding.tvEmpty.setText(R.string.no_schedules_date);
        }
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
        com.clnl.schedulemanager.utils.AppExecutors.getInstance().diskIO().execute(() -> dbHelper.updateSchedule(schedule));
    }

    @Override
    public void onItemClick(Schedule schedule, View view) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);

        ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                this, view, view.getTransitionName());
        startActivity(intent, options.toBundle());
    }

    @Override
    public void onItemLongClick(Schedule schedule) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.edit_schedule)
                .setMessage(getString(R.string.drag_to_change_date))
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
