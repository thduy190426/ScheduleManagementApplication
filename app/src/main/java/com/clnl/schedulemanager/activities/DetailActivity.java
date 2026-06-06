package com.clnl.schedulemanager.activities;

import android.content.Intent;
import android.os.Bundle;
import timber.log.Timber;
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

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.AttachmentAdapter;
import com.clnl.schedulemanager.adapters.DetailSubTaskAdapter;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.databinding.ActivityDetailBinding;
import com.clnl.schedulemanager.models.Attachment;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.models.SubTask;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import com.clnl.schedulemanager.utils.IntentKeys;
import com.clnl.schedulemanager.utils.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class DetailActivity extends BaseActivity {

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
        Timber.d("onCreate");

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

        binding.rvDetailSubTasks.setLayoutManager(new LinearLayoutManager(this));

        displaySchedule();
        displaySubTasks();

        binding.btnToggleComplete.setOnClickListener(v -> {
            if (!schedule.isCompleted()) {
                java.util.List<SubTask> subTasks = dbHelper.getSubTasksForSchedule(schedule.getId());
                boolean hasIncompleteSubTask = false;
                for (SubTask st : subTasks) {
                    if (!st.isCompleted()) {
                        hasIncompleteSubTask = true;
                        break;
                    }
                }

                if (hasIncompleteSubTask) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.warning)
                            .setMessage(R.string.incomplete_subtasks_warning)
                            .setPositiveButton(R.string.proceed, (dialog, which) -> toggleScheduleCompletion())
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                    return;
                }
            }
            toggleScheduleCompletion();
        });
    }

    private void toggleScheduleCompletion() {
        schedule.setCompleted(!schedule.isCompleted());
        dbHelper.updateSchedule(schedule);
        com.clnl.schedulemanager.utils.WidgetUtils.updateWidget(this);
        displaySchedule();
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
            if (schedule.getCategory() == com.clnl.schedulemanager.models.Category.OTHER && 
                    schedule.getCustomCategory() != null && !schedule.getCustomCategory().isEmpty()) {
                label = schedule.getCustomCategory();
            }
            binding.tvDetailCategory.setText(label);
            binding.tvDetailCategory.setVisibility(android.view.View.VISIBLE);
        } else {
            binding.tvDetailCategory.setVisibility(android.view.View.GONE);
        }

        if (schedule.getRecurrence() != null && schedule.getRecurrence() != com.clnl.schedulemanager.models.Recurrence.NONE) {
            binding.tvDetailRecurrence.setText(getString(R.string.repeats_label, getString(schedule.getRecurrence().getLabelResId())));
            binding.tvDetailRecurrence.setVisibility(android.view.View.VISIBLE);
        } else {
            binding.tvDetailRecurrence.setVisibility(android.view.View.GONE);
        }
        
        String dateTime = DateTimeUtils.formatDisplayDate(schedule.getDate()) + " | " + 
                         schedule.getStartTime() + " - " + schedule.getEndTime();
        binding.tvDetailDateTime.setText(dateTime);
        
        String reminderText = getString(R.string.reminder_info_label) + ": " + 
                DateTimeUtils.formatReminderTime(this, schedule.getReminderMinutes());
        binding.tvDetailReminder.setText(reminderText);
        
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
                checkAllSubTasksCompleted(subTasks);
            });
            binding.rvDetailSubTasks.setAdapter(adapter);
        } else {
            binding.cardSubTasks.setVisibility(View.GONE);
        }
    }

    private void checkAllSubTasksCompleted(java.util.List<SubTask> subTasks) {
        if (schedule.isCompleted()) return;

        boolean allDone = true;
        for (SubTask st : subTasks) {
            if (!st.isCompleted()) {
                allDone = false;
                break;
            }
        }

        if (allDone) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.completed)
                    .setMessage(R.string.all_subtasks_completed_msg)
                    .setPositiveButton(R.string.yes, (dialog, which) -> {
                        schedule.setCompleted(true);
                        dbHelper.updateSchedule(schedule);
                        com.clnl.schedulemanager.utils.WidgetUtils.updateWidget(this);
                        displaySchedule();
                    })
                    .setNegativeButton(R.string.no, null)
                    .show();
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
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_msg)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    com.clnl.schedulemanager.utils.CalendarSyncHelper.deleteFromSystemCalendar(this, schedule.getCalendarEventId());
                    dbHelper.deleteSchedule(schedule.getId());
                    ReminderScheduler.cancelReminder(this, schedule.getId());
                    com.clnl.schedulemanager.utils.WidgetUtils.updateWidget(this);
                    finish();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

}
