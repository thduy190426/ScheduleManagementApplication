package com.example.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.Window;
import com.google.android.material.transition.platform.MaterialContainerTransform;
import com.google.android.material.transition.platform.MaterialContainerTransformSharedElementCallback;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.schedulemanager.R;
import com.example.schedulemanager.adapters.AttachmentAdapter;
import com.example.schedulemanager.adapters.DetailSubTaskAdapter;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.databinding.ActivityDetailBinding;
import com.example.schedulemanager.models.Attachment;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.models.SubTask;
import com.example.schedulemanager.utils.DateTimeUtils;
import com.example.schedulemanager.utils.IntentKeys;
import com.example.schedulemanager.utils.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class DetailActivity extends BaseActivity {

    private static final String TAG = "DetailActivity";

    private ActivityDetailBinding binding;
    private Schedule schedule;
    private DatabaseHelper dbHelper;

    private final ActivityResultLauncher<Intent> editScheduleLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    schedule = dbHelper.getScheduleById(schedule.getId());
                    if (schedule != null) {
                        displaySchedule();
                        displaySubTasks();
                    } else {
                        finish();
                    }
                }
            }
    );

    private CountDownTimer countDownTimer;
    private boolean isTimerRunning;
    private boolean isBreakMode = false;
    private static final long WORK_TIME_IN_MILLIS = 1500000;
    private static final long BREAK_TIME_IN_MILLIS = 300000;
    private long timeLeftInMillis = WORK_TIME_IN_MILLIS;
    private long endTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        setByIdTransitionName();
        setEnterSharedElementCallback(new MaterialContainerTransformSharedElementCallback());
        getWindow().setSharedElementEnterTransition(buildContainerTransform(true));
        getWindow().setSharedElementReturnTransition(buildContainerTransform(false));

        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Log.d(TAG, "onCreate");

        dbHelper = DatabaseHelper.getInstance(this);
        schedule = getIntent().getParcelableExtra(IntentKeys.EXTRA_SCHEDULE);

        if (schedule == null) {
            finish();
            return;
        }

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.detail_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        if (savedInstanceState != null) {
            timeLeftInMillis = savedInstanceState.getLong("timeLeftInMillis");
            isTimerRunning = savedInstanceState.getBoolean("isTimerRunning");
            isBreakMode = savedInstanceState.getBoolean("isBreakMode");
            updateCountDownText();
            if (isTimerRunning) {
                endTime = savedInstanceState.getLong("endTime");
                timeLeftInMillis = endTime - System.currentTimeMillis();
                if (timeLeftInMillis < 0) {
                    timeLeftInMillis = 0;
                    isTimerRunning = false;
                    updateCountDownText();
                } else {
                    startTimer();
                }
            }
        }

        binding.rvDetailSubTasks.setLayoutManager(new LinearLayoutManager(this));

        displaySchedule();
        displaySubTasks();

        if (getIntent().getBooleanExtra("START_POMODORO", false)) {
            startTimer();
        }

        binding.btnToggleComplete.setOnClickListener(v -> {
            schedule.setCompleted(!schedule.isCompleted());
            dbHelper.updateSchedule(schedule);
            com.example.schedulemanager.utils.WidgetUtils.updateWidget(this);
            displaySchedule();
        });

        binding.btnStartFocus.setOnClickListener(v -> {
            if (isTimerRunning) {
                pauseTimer();
            } else {
                startTimer();
            }
        });

        binding.btnStartFocus.setOnLongClickListener(v -> {
            resetTimer();
            return true;
        });
    }

    private void startTimer() {
        endTime = System.currentTimeMillis() + timeLeftInMillis;

        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateCountDownText();
            }

            @Override
            public void onFinish() {
                isTimerRunning = false;
                playAlertSound();
                
                if (!isBreakMode) {
                    isBreakMode = true;
                    timeLeftInMillis = BREAK_TIME_IN_MILLIS;
                    Toast.makeText(DetailActivity.this, R.string.focus_finished_msg, Toast.LENGTH_LONG).show();
                    
                    dbHelper.insertFocusSession(schedule.getId(), (int) (WORK_TIME_IN_MILLIS / 60000));
                    
                    if (!schedule.isCompleted()) {
                        schedule.setCompleted(true);
                        dbHelper.updateSchedule(schedule);
                        displaySchedule();
                    }
                } else {
                    isBreakMode = false;
                    timeLeftInMillis = WORK_TIME_IN_MILLIS;
                    Toast.makeText(DetailActivity.this, R.string.break_finished_msg, Toast.LENGTH_LONG).show();
                }
                
                updateCountDownText();
                binding.btnStartFocus.setText(R.string.start_focus);
            }
        }.start();

        isTimerRunning = true;
        binding.btnStartFocus.setText(isBreakMode ? R.string.stop_break : R.string.stop_focus);
    }

    private void pauseTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isTimerRunning = false;
        binding.btnStartFocus.setText(R.string.start_focus);
    }

    private void resetTimer() {
        pauseTimer();
        isBreakMode = false;
        timeLeftInMillis = WORK_TIME_IN_MILLIS;
        updateCountDownText();
        Toast.makeText(this, "Timer reset", Toast.LENGTH_SHORT).show();
    }

    private void updateCountDownText() {
        int minutes = (int) (timeLeftInMillis / 1000) / 60;
        int seconds = (int) (timeLeftInMillis / 1000) % 60;

        String timeLeftFormatted = String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, seconds);
        binding.tvFocusTimer.setText(timeLeftFormatted);
        
        binding.tvFocusTimer.setTextColor(isBreakMode ? 
                ContextCompat.getColor(this, R.color.green) : 
                ContextCompat.getColor(this, R.color.white));
    }

    private void playAlertSound() {
        try {
            android.media.ToneGenerator toneG = new android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100);
            toneG.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2000);
        } catch (Exception e) {
            Log.e(TAG, "Error playing sound", e);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong("timeLeftInMillis", timeLeftInMillis);
        outState.putBoolean("isTimerRunning", isTimerRunning);
        outState.putBoolean("isBreakMode", isBreakMode);
        outState.putLong("endTime", endTime);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }

    private void setByIdTransitionName() {
        schedule = getIntent().getParcelableExtra(IntentKeys.EXTRA_SCHEDULE);
        if (schedule != null) {
            findViewById(android.R.id.content).setTransitionName("schedule_card_" + schedule.getId());
        }
    }

    private MaterialContainerTransform buildContainerTransform(boolean entering) {
        MaterialContainerTransform transform = new MaterialContainerTransform();
        transform.setTransitionDirection(entering ? MaterialContainerTransform.TRANSITION_DIRECTION_ENTER : MaterialContainerTransform.TRANSITION_DIRECTION_RETURN);
        transform.setAllContainerColors(com.google.android.material.color.MaterialColors.getColor(findViewById(android.R.id.content), com.google.android.material.R.attr.colorSurface));
        transform.addTarget(android.R.id.content);
        transform.setDuration(450);
        return transform;
    }

    private void displaySchedule() {
        binding.tvDetailTitle.setText(schedule.getTitle());
        binding.tvDetailPriority.setText(getString(schedule.getPriority().getLabelResId()));
        binding.tvDetailPriority.setBackgroundTintList(ContextCompat.getColorStateList(this, schedule.getPriority().getColorResId()));

        if (schedule.getCategory() != null) {
            String label = getString(schedule.getCategory().getLabelResId());
            if (schedule.getCategory() == com.example.schedulemanager.models.Category.OTHER && 
                    schedule.getCustomCategory() != null && !schedule.getCustomCategory().isEmpty()) {
                label = schedule.getCustomCategory();
            }
            binding.tvDetailCategory.setText(label);
            binding.tvDetailCategory.setVisibility(android.view.View.VISIBLE);
        } else {
            binding.tvDetailCategory.setVisibility(android.view.View.GONE);
        }

        if (schedule.getRecurrence() != null && schedule.getRecurrence() != com.example.schedulemanager.models.Recurrence.NONE) {
            binding.tvDetailRecurrence.setText(getString(R.string.repeats_label, getString(schedule.getRecurrence().getLabelResId())));
            binding.tvDetailRecurrence.setVisibility(android.view.View.VISIBLE);
        } else {
            binding.tvDetailRecurrence.setVisibility(android.view.View.GONE);
        }
        
        String dateTime = DateTimeUtils.formatDisplayDate(schedule.getDate()) + " | " + 
                         schedule.getStartTime() + " - " + schedule.getEndTime();
        binding.tvDetailDateTime.setText(dateTime);
        
        binding.tvDetailReminder.setText(schedule.getReminderMinutes() > 0 ? 
                getString(R.string.reminder_info_label) + ": " + getString(R.string.reminder_minutes_before, schedule.getReminderMinutes()) : getString(R.string.never));
        
        binding.tvDetailDescription.setText(schedule.getDescription().isEmpty() ? 
                getString(R.string.no_description) : schedule.getDescription());

        displayAttachments();
        displaySubTasks();

        binding.btnToggleComplete.setText(schedule.isCompleted() ? getString(R.string.mark_incomplete) : getString(R.string.mark_completed));
    }

    private void displayAttachments() {
        if (schedule.getAttachments() != null && !schedule.getAttachments().isEmpty()) {
            binding.cardAttachment.setVisibility(View.VISIBLE);
            AttachmentAdapter adapter = new AttachmentAdapter(new AttachmentAdapter.OnAttachmentClickListener() {
                @Override
                public void onAttachmentClick(Attachment attachment) {
                    openAttachment(attachment);
                }

                @Override
                public void onRemoveClick(int position) {}
            });
            adapter.setEditMode(false);
            adapter.submitList(schedule.getAttachments());
            binding.rvDetailAttachments.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            binding.rvDetailAttachments.setAdapter(adapter);
        } else {
            binding.cardAttachment.setVisibility(View.GONE);
        }
    }

    private void openAttachment(Attachment attachment) {
        try {
            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this, 
                    getApplicationContext().getPackageName() + ".provider", 
                    new java.io.File(attachment.getFilePath()));
            
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, getContentResolver().getType(uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open file", Toast.LENGTH_SHORT).show();
        }
    }

    private void displaySubTasks() {
        java.util.List<SubTask> subTasks = dbHelper.getSubTasksForSchedule(schedule.getId());
        if (subTasks != null && !subTasks.isEmpty()) {
            binding.cardSubTasks.setVisibility(View.VISIBLE);
            DetailSubTaskAdapter adapter = new DetailSubTaskAdapter(subTasks, (subTask, isCompleted) -> {
                dbHelper.updateSubTask(subTask);
            });
            binding.rvDetailSubTasks.setAdapter(adapter);
        } else {
            binding.cardSubTasks.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_edit) {
            Intent intent = new Intent(this, AddEditScheduleActivity.class);
            intent.putExtra(IntentKeys.EXTRA_SCHEDULE, schedule);
            editScheduleLauncher.launch(intent);
            return true;
        } else if (id == R.id.action_delete) {
            showDeleteConfirmation();
            return true;
        } else if (id == R.id.action_share) {
            shareSchedule();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_msg)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    com.example.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(this, schedule.getCalendarEventId());
                    dbHelper.deleteSchedule(schedule.getId());
                    ReminderScheduler.cancelReminder(this, schedule.getId());
                    com.example.schedulemanager.utils.WidgetUtils.updateWidget(this);
                    finish();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void shareSchedule() {
        String shareText = "Schedule: " + schedule.getTitle() + "\n" +
                "Date: " + schedule.getDate() + "\n" +
                "Time: " + schedule.getStartTime() + " - " + schedule.getEndTime() + "\n" +
                "Description: " + schedule.getDescription();

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, null);
        startActivity(shareIntent);
    }
}
