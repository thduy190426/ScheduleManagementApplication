package com.clnl.schedulemanager.activities;

import android.content.Intent;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import timber.log.Timber;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.recyclerview.widget.ItemTouchHelper;
import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.AttachmentAdapter;
import com.clnl.schedulemanager.adapters.SubTaskAdapter;
import com.clnl.schedulemanager.database.DatabaseHelper;
import com.clnl.schedulemanager.databinding.ActivityAddEditScheduleBinding;
import com.clnl.schedulemanager.models.Attachment;
import com.clnl.schedulemanager.models.CustomCategory;
import com.clnl.schedulemanager.models.Priority;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.models.SubTask;
import com.clnl.schedulemanager.utils.AppExecutors;
import com.clnl.schedulemanager.utils.CalendarSyncHelper;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import com.clnl.schedulemanager.utils.IntentKeys;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddEditScheduleActivity extends BaseActivity {

    private ActivityAddEditScheduleBinding binding;
    private SubTaskAdapter subTaskAdapter;
    private AttachmentAdapter attachmentAdapter;
    private final List<SubTask> subTasks = new java.util.ArrayList<>();
    private final List<Attachment> attachments = new java.util.ArrayList<>();

    private String selectedDate, selectedStartTime, selectedEndTime;
    private String customCategoryName;
    private int recurrenceInterval = 1;
    private String recurrenceDays;
    private Schedule existingSchedule;
    private boolean isEditMode = false;
    private DatabaseHelper dbHelper;

    private int replaceIndex = -1;

    private final ActivityResultLauncher<String[]> replaceAttachmentLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null && replaceIndex != -1) {
                    String fileType = getFileTypeFromUri(uri);
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        String internalPath = copyFileToInternalStorage(uri, fileType);
                        AppExecutors.getInstance().mainThread().execute(() -> {
                            if (internalPath != null) {
                                attachments.set(replaceIndex, new Attachment(internalPath, fileType));
                                attachmentAdapter.submitList(new java.util.ArrayList<>(attachments));
                                checkSaveButtonState();
                            }
                            replaceIndex = -1;
                        });
                    });
                }
            }
    );

    private final ActivityResultLauncher<String[]> pickAttachmentsLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenMultipleDocuments(),
            uris -> {
                if (uris != null && !uris.isEmpty()) {
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        java.util.List<Attachment> newAttachments = new java.util.ArrayList<>();
                        for (android.net.Uri uri : uris) {
                            String fileType = getFileTypeFromUri(uri);
                            String internalPath = copyFileToInternalStorage(uri, fileType);
                            if (internalPath != null) {
                                newAttachments.add(new Attachment(internalPath, fileType));
                            }
                        }
                        AppExecutors.getInstance().mainThread().execute(() -> {
                            attachments.addAll(newAttachments);
                            attachmentAdapter.submitList(new java.util.ArrayList<>(attachments));
                            checkSaveButtonState();
                        });
                    });
                }
            }
    );

    private final ActivityResultLauncher<String[]> requestCalendarPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                Boolean readGranted = result.getOrDefault(android.Manifest.permission.READ_CALENDAR, false);
                Boolean writeGranted = result.getOrDefault(android.Manifest.permission.WRITE_CALENDAR, false);
                if (readGranted && writeGranted) {
                    saveSchedule(); 
                } else {
                    Toast.makeText(this, "Calendar sync disabled (permission denied)", Toast.LENGTH_SHORT).show();
                    Editable titleEditable = binding.etTitle.getText();
                    performSave(titleEditable != null ? titleEditable.toString().trim() : ""); 
                }
            }
    );

    private String getFileTypeFromUri(android.net.Uri uri) {
        String mimeType = getContentResolver().getType(uri);
        if (mimeType == null) return "other";
        if (mimeType.startsWith("image/")) return "image";
        if (mimeType.equals("application/pdf")) return "pdf";
        if (mimeType.startsWith("audio/")) return "audio";
        return "other";
    }

    private String copyFileToInternalStorage(android.net.Uri uri, String type) {
        try {
            String extension = ".dat";
            if ("image".equals(type)) extension = ".jpg";
            else if ("pdf".equals(type)) extension = ".pdf";
            else if ("audio".equals(type)) extension = ".mp3";

            String fileName = "attachment_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000) + extension;
            java.io.File file = new java.io.File(getFilesDir(), fileName);
            
            try (java.io.InputStream inputStream = getContentResolver().openInputStream(uri);
                 java.io.OutputStream outputStream = new java.io.FileOutputStream(file)) {
                
                if (inputStream != null) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, read);
                    }
                    outputStream.flush();
                }
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            Timber.e(e, "Error copying file");
            return null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddEditScheduleBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            return insets;
        });

        dbHelper = DatabaseHelper.getInstance(this);

        if (getIntent().hasExtra(IntentKeys.EXTRA_SCHEDULE)) {
            existingSchedule = getIntent().getParcelableExtra(IntentKeys.EXTRA_SCHEDULE);
            isEditMode = true;
            if (existingSchedule != null) {
                customCategoryName = existingSchedule.getCustomCategory();
            }
        }

        setupSpinners();
        setupRecurrenceSelection();
        setupPickers();
        setupCategorySelection();
        setupSubTasksList();
        setupAttachmentLogic();
        setupSyncCalendarLogic();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(isEditMode ? R.string.edit_schedule : R.string.add_schedule);
        }

        binding.btnSave.setText(isEditMode ? R.string.save : R.string.add);

        if (isEditMode) {
            populateFields();
        } else if (getIntent().hasExtra(IntentKeys.EXTRA_QUICK_ADD_TITLE)) {
            String quickTitle = getIntent().getStringExtra(IntentKeys.EXTRA_QUICK_ADD_TITLE);
            long quickTime = getIntent().getLongExtra(IntentKeys.EXTRA_QUICK_ADD_TIME, -1);
            long quickEndTime = getIntent().getLongExtra(IntentKeys.EXTRA_QUICK_ADD_END_TIME, -1);
            int quickPriority = getIntent().getIntExtra(IntentKeys.EXTRA_QUICK_ADD_PRIORITY, 0);
            int quickCategory = getIntent().getIntExtra(IntentKeys.EXTRA_QUICK_ADD_CATEGORY, 0);

            binding.etTitle.setText(quickTitle);
            if (quickTime != -1) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(quickTime);

                selectedDate = String.format(Locale.US, "%04d-%02d-%02d",
                        cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                selectedStartTime = String.format(Locale.US, "%02d:%02d",
                        cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));

                if (quickEndTime != -1) {
                    Calendar endCal = Calendar.getInstance();
                    endCal.setTimeInMillis(quickEndTime);
                    selectedEndTime = String.format(Locale.US, "%02d:%02d",
                            endCal.get(Calendar.HOUR_OF_DAY), endCal.get(Calendar.MINUTE));
                } else {
                    cal.add(Calendar.HOUR_OF_DAY, 1);
                    selectedEndTime = String.format(Locale.US, "%02d:%02d",
                            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
                }
            } else {
                selectedDate = DateTimeUtils.getCurrentDate(this);
                selectedStartTime = "08:00";
                selectedEndTime = "09:00";
            }
            binding.acPriority.setText(binding.acPriority.getAdapter().getItem(quickPriority).toString(), false);
            binding.acCategory.setText(binding.acCategory.getAdapter().getItem(quickCategory).toString(), false);
            setReminderText(new PreferenceManager(this).getDefaultReminder());
            updateDisplayValues();
        } else {
            if (getIntent().hasExtra(IntentKeys.EXTRA_INITIAL_DATE)) {
                selectedDate = getIntent().getStringExtra(IntentKeys.EXTRA_INITIAL_DATE);
            } else {
                selectedDate = DateTimeUtils.getCurrentDate(this);
            }

            Calendar now = Calendar.getInstance();
            int hour = now.get(Calendar.HOUR_OF_DAY);
            int minute = now.get(Calendar.MINUTE);

            if (minute >= 0) {
                hour++;
            }
            if (hour >= 24) hour = 0;

            selectedStartTime = String.format(Locale.US, "%02d:00", hour);
            int endHour = hour + 1;
            if (endHour >= 24) {
                selectedEndTime = "23:59";
            } else {
                selectedEndTime = String.format(Locale.US, "%02d:00", endHour);
            }

            setReminderText(new PreferenceManager(this).getDefaultReminder());
            updateDisplayValues();
        }

        setupChangeListeners();
        validateDateAndTime();
        checkSaveButtonState();

        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
        binding.btnSave.setOnClickListener(v -> saveSchedule());
    }

    private void setupChangeListeners() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { 
                validateInput();
                validateDateAndTime();
                checkSaveButtonState(); 
            }
        };

        binding.etTitle.addTextChangedListener(watcher);
        binding.etDescription.addTextChangedListener(watcher);
        binding.etPickDate.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                validateDateAndTime();
                checkSaveButtonState();
            }
        });
        
        TextWatcher timeWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                validateDateAndTime();
                checkSaveButtonState();
            }
        };
        binding.etStartTime.addTextChangedListener(timeWatcher);
        binding.etEndTime.addTextChangedListener(timeWatcher);

        binding.acPriority.setOnItemClickListener((parent, view, position, id) -> checkSaveButtonState());
        binding.acCategory.setOnItemClickListener((parent, view, position, id) -> {
            if (com.clnl.schedulemanager.models.Category.fromInt(position) == com.clnl.schedulemanager.models.Category.OTHER) {
                showCustomCategoryDialog();
            }
            checkSaveButtonState();
        });
        binding.acRecurrence.setOnItemClickListener((parent, view, position, id) -> {
            com.clnl.schedulemanager.models.Recurrence selected = com.clnl.schedulemanager.models.Recurrence.fromInt(position);
            updateRecurrenceUI(selected);
            checkSaveButtonState();
        });
        binding.acReminder.setOnItemClickListener((parent, view, position, id) -> {
            if (position == 6) {
                showCustomReminderDialog();
            }
            checkSaveButtonState();
        });
        binding.switchSpecialDay.setOnCheckedChangeListener((buttonView, isChecked) -> checkSaveButtonState());
        binding.switchSyncCalendar.setOnCheckedChangeListener((buttonView, isChecked) -> checkSaveButtonState());
    }

    private boolean validateInput() {
        Editable titleEditable = binding.etTitle.getText();
        String title = titleEditable != null ? titleEditable.toString().trim() : "";
        if (title.isEmpty()) {
            binding.tilTitle.setError(getString(R.string.name_required));
            return false;
        } else {
            binding.tilTitle.setError(null);
            return true;
        }
    }

    private boolean validateDateAndTime() {
        boolean isValid = true;
        
        if (selectedDate == null || selectedDate.isEmpty()) {
            binding.tilPickDate.setError(getString(R.string.pick_date));
            isValid = false;
        } else {
            binding.tilPickDate.setError(null);
        }

        if (selectedStartTime != null && selectedEndTime != null) {
            if (!DateTimeUtils.isTimeBefore(selectedStartTime, selectedEndTime)) {
                binding.tilEndTime.setError(getString(R.string.error_invalid_time));
                isValid = false;
            } else {
                binding.tilEndTime.setError(null);
            }
        }
        
        if (selectedDate != null && selectedStartTime != null) {
            if (DateTimeUtils.isDateInPast(selectedDate, selectedStartTime, this)) {
                String currentDate = DateTimeUtils.getCurrentDate(this);
                int messageRes = selectedDate.equals(currentDate) ? R.string.warning_past_time : R.string.warning_past_date;
                
                binding.tilPickDate.setHelperText(getString(messageRes));
                binding.tilPickDate.setHelperTextColor(ColorStateList.valueOf(getColorFromAttr(com.google.android.material.R.attr.colorError)));
            } else {
                binding.tilPickDate.setHelperText(null);
            }
        }

        return isValid;
    }

    private void checkSaveButtonState() {
        boolean isInputValid = !binding.etTitle.getText().toString().trim().isEmpty() 
                && DateTimeUtils.isTimeBefore(selectedStartTime, selectedEndTime);
        
        if (isEditMode) {
            boolean hasChanged = hasUnsavedChanges();
            binding.btnSave.setEnabled(hasChanged && isInputValid);
            binding.btnSave.setAlpha((hasChanged && isInputValid) ? 1.0f : 0.5f);
        } else {
            binding.btnSave.setEnabled(isInputValid);
            binding.btnSave.setAlpha(isInputValid ? 1.0f : 0.5f);
        }
    }

    private void setupSyncCalendarLogic() {
        boolean isGranted = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        
        if (isEditMode) {
            binding.switchSyncCalendar.setChecked(existingSchedule.getCalendarEventId() != -1);
        } else {
            binding.switchSyncCalendar.setChecked(isGranted);
        }

        binding.switchSyncCalendar.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestCalendarPermissionLauncher.launch(new String[]{
                        android.Manifest.permission.READ_CALENDAR,
                        android.Manifest.permission.WRITE_CALENDAR
                });
            }
            checkSaveButtonState();
        });
    }

    private void setupSubTasksList() {
        subTaskAdapter = new SubTaskAdapter(position -> {
            subTasks.remove(position);
            subTaskAdapter.submitList(new java.util.ArrayList<>(subTasks));
            checkSaveButtonState();
        });
        subTaskAdapter.setOnSubTaskChangedListener(this::checkSaveButtonState);
        binding.rvSubTasks.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSubTasks.setAdapter(subTaskAdapter);

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                int fromPos = viewHolder.getBindingAdapterPosition();
                int toPos = target.getBindingAdapterPosition();
                
                java.util.Collections.swap(subTasks, fromPos, toPos);
                subTaskAdapter.moveItem(fromPos, toPos);
                checkSaveButtonState();
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }
        });
        itemTouchHelper.attachToRecyclerView(binding.rvSubTasks);

        binding.btnAddSubTask.setOnClickListener(v -> {
            subTasks.add(new SubTask());
            subTaskAdapter.submitList(new java.util.ArrayList<>(subTasks));
            checkSaveButtonState();
        });
    }

    private void setupAttachmentLogic() {
        attachmentAdapter = new AttachmentAdapter(new AttachmentAdapter.OnAttachmentClickListener() {
            @Override
            public void onAttachmentClick(Attachment attachment) {
                showAttachmentOptions(attachment);
            }

            @Override
            public void onRemoveClick(int position) {
                attachments.remove(position);
                attachmentAdapter.submitList(new java.util.ArrayList<>(attachments));
                checkSaveButtonState();
            }
        });
        binding.rvAttachments.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvAttachments.setAdapter(attachmentAdapter);

        binding.btnAddAttachment.setOnClickListener(v -> pickAttachmentsLauncher.launch(new String[]{"image/*", "application/pdf", "audio/*"}));
    }

    private void showAttachmentOptions(Attachment attachment) {
        int index = attachments.indexOf(attachment);
        String[] options = {getString(R.string.attachment_preview), getString(R.string.replace), getString(R.string.delete)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(new java.io.File(attachment.getFilePath()).getName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openAttachment(attachment);
                    } else if (which == 1) {
                        replaceIndex = index;
                        replaceAttachmentLauncher.launch(new String[]{"image/*", "application/pdf", "audio/*"});
                    } else {
                        attachments.remove(attachment);
                        attachmentAdapter.submitList(new java.util.ArrayList<>(attachments));
                        checkSaveButtonState();
                    }
                })
                .show();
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

    private void setupRecurrenceSelection() {
        binding.acRecurrence.setOnItemClickListener((parent, view, position, id) -> {
            com.clnl.schedulemanager.models.Recurrence selected = com.clnl.schedulemanager.models.Recurrence.fromInt(position);
            updateRecurrenceUI(selected);
            checkSaveButtonState();
        });

        for (int i = 0; i < binding.cgWeeklyDays.getChildCount(); i++) {
            com.google.android.material.chip.Chip chip = (com.google.android.material.chip.Chip) binding.cgWeeklyDays.getChildAt(i);
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> checkSaveButtonState());
        }

        binding.etMonthlyDay.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { checkSaveButtonState(); }
        });
    }

    private void updateRecurrenceUI(com.clnl.schedulemanager.models.Recurrence recurrence) {
        binding.llWeeklyDays.setVisibility(recurrence == com.clnl.schedulemanager.models.Recurrence.WEEKLY ? View.VISIBLE : View.GONE);
        binding.tilMonthlyDay.setVisibility(recurrence == com.clnl.schedulemanager.models.Recurrence.MONTHLY ? View.VISIBLE : View.GONE);

        if (recurrence == com.clnl.schedulemanager.models.Recurrence.WEEKLY) {
            if (recurrenceDays == null || recurrenceDays.isEmpty()) {
                Calendar cal = DateTimeUtils.getCalendar(selectedDate, "00:00", this);
                int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                for (int i = 0; i < binding.cgWeeklyDays.getChildCount(); i++) {
                    com.google.android.material.chip.Chip chip = (com.google.android.material.chip.Chip) binding.cgWeeklyDays.getChildAt(i);
                    if (chip.getTag().toString().equals(String.valueOf(dayOfWeek))) {
                        chip.setChecked(true);
                        break;
                    }
                }
            }
        } else if (recurrence == com.clnl.schedulemanager.models.Recurrence.MONTHLY) {
            if (binding.etMonthlyDay.getText().toString().isEmpty()) {
                Calendar cal = DateTimeUtils.getCalendar(selectedDate, "00:00", this);
                binding.etMonthlyDay.setText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)));
            }
        }
    }

    private void updateRecurrenceDefaultsOnDateChange() {
        com.clnl.schedulemanager.models.Recurrence current = com.clnl.schedulemanager.models.Recurrence.fromInt(getSelectedIndex(binding.acRecurrence));
        Calendar cal = DateTimeUtils.getCalendar(selectedDate, "00:00", this);
        
        if (current == com.clnl.schedulemanager.models.Recurrence.WEEKLY) {
            int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
            binding.cgWeeklyDays.clearCheck();
            for (int i = 0; i < binding.cgWeeklyDays.getChildCount(); i++) {
                com.google.android.material.chip.Chip chip = (com.google.android.material.chip.Chip) binding.cgWeeklyDays.getChildAt(i);
                if (chip.getTag().toString().equals(String.valueOf(dayOfWeek))) {
                    chip.setChecked(true);
                    break;
                }
            }
        } else if (current == com.clnl.schedulemanager.models.Recurrence.MONTHLY) {
            binding.etMonthlyDay.setText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)));
        }
    }



    private void setupCategorySelection() {
        binding.acCategory.setOnItemClickListener((parent, view, position, id) -> {
            if (com.clnl.schedulemanager.models.Category.fromInt(position) == com.clnl.schedulemanager.models.Category.OTHER) {
                showCustomCategoryDialog();
            }
            checkSaveButtonState();
        });
    }

    private void showCustomReminderDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_custom_reminder, null);
        TextInputEditText etValue = dialogView.findViewById(R.id.etValue);
        AutoCompleteTextView acUnit = dialogView.findViewById(R.id.acUnit);

        String[] units = {getString(R.string.minutes), getString(R.string.hours), getString(R.string.days)};
        ArrayAdapter<String> unitAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, units);
        acUnit.setAdapter(unitAdapter);
        acUnit.setText(units[0], false);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.custom_reminder_title)
                .setView(dialogView)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    String input = etValue.getText().toString().trim();
                    if (!input.isEmpty()) {
                        int val = Integer.parseInt(input);
                        String unit = acUnit.getText().toString();
                        int totalMinutes;
                        if (unit.equals(getString(R.string.days))) {
                            totalMinutes = val * 24 * 60;
                        } else if (unit.equals(getString(R.string.hours))) {
                            totalMinutes = val * 60;
                        } else {
                            totalMinutes = val;
                        }
                        setReminderText(totalMinutes);
                    } else {
                        binding.acReminder.setText(binding.acReminder.getAdapter().getItem(0).toString(), false);
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    binding.acReminder.setText(binding.acReminder.getAdapter().getItem(0).toString(), false);
                })
                .show();
    }

    private void showCustomCategoryDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_custom_category, null);
        TextInputEditText etName = dialogView.findViewById(R.id.etCategoryName);
        RadioGroup rgColors = dialogView.findViewById(R.id.rgColors);

        if (customCategoryName != null) {
            etName.setText(customCategoryName);
        }

        final int[] selectedColor = {0xFF2196F3};
        final String selectedIcon = "ic_category";

        final int[] availableColors = {
                0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7, 0xFF3F51B5,
                0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50,
                0xFF8BC34A, 0xFFCDDC39, 0xFFFFEB3B, 0xFFFFC107, 0xFFFF9800,
                0xFFFF5722, 0xFF795548, 0xFF9E9E9E, 0xFF607D8B
        };

        for (int color : availableColors) {
            RadioButton rb = new RadioButton(this);
            rb.setButtonDrawable(null);
            rb.setBackgroundResource(R.drawable.bg_color_picker_item);
            rb.setBackgroundTintList(ColorStateList.valueOf(color));
            RadioGroup.LayoutParams params = new RadioGroup.LayoutParams(80, 80);
            params.setMargins(8, 8, 8, 8);
            rb.setLayoutParams(params);
            if (color == selectedColor[0]) rb.setChecked(true);
            rb.setOnClickListener(v -> {
                selectedColor[0] = color;
            });
            rgColors.addView(rb);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_custom_category)
                .setView(dialogView)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (!name.isEmpty()) {
                        CustomCategory newCat = new CustomCategory(name, selectedIcon, selectedColor[0]);
                        com.clnl.schedulemanager.utils.AppExecutors.getInstance().diskIO().execute(() -> {
                            dbHelper.insertCustomCategory(newCat);
                        });
                        customCategoryName = name;
                        checkSaveButtonState();
                    } else {
                        binding.acCategory.setText(binding.acCategory.getAdapter().getItem(0).toString(), false);
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    if (customCategoryName == null) {
                        binding.acCategory.setText(binding.acCategory.getAdapter().getItem(0).toString(), false);
                    }
                })
                .show();
    }

    private void setupSpinners() {
        Priority[] priorities = Priority.values();
        String[] priorityLabels = new String[priorities.length];
        for (int i = 0; i < priorities.length; i++) {
            priorityLabels[i] = getString(priorities[i].getLabelResId());
        }
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, priorityLabels);
        binding.acPriority.setAdapter(priorityAdapter);

        ArrayAdapter<String> reminderAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                new String[]{
                        getString(R.string.reminder_none),
                        getString(R.string.reminder_5min),
                        getString(R.string.reminder_10min),
                        getString(R.string.reminder_15min),
                        getString(R.string.reminder_30min),
                        getString(R.string.reminder_60min),
                        getString(R.string.reminder_custom)
                });
        binding.acReminder.setAdapter(reminderAdapter);

        com.clnl.schedulemanager.models.Category[] categories = com.clnl.schedulemanager.models.Category.values();
        String[] categoryLabels = new String[categories.length];
        for (int i = 0; i < categories.length; i++) {
            categoryLabels[i] = getString(categories[i].getLabelResId());
        }
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, categoryLabels);
        binding.acCategory.setAdapter(categoryAdapter);

        com.clnl.schedulemanager.models.Recurrence[] recurrences = {
                com.clnl.schedulemanager.models.Recurrence.NONE,
                com.clnl.schedulemanager.models.Recurrence.DAILY,
                com.clnl.schedulemanager.models.Recurrence.WEEKLY,
                com.clnl.schedulemanager.models.Recurrence.MONTHLY
        };
        String[] recurrenceLabels = new String[recurrences.length];
        for (int i = 0; i < recurrences.length; i++) {
            recurrenceLabels[i] = getString(recurrences[i].getLabelResId());
        }
        ArrayAdapter<String> recurrenceAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, recurrenceLabels);
        binding.acRecurrence.setAdapter(recurrenceAdapter);
    }

    private void setupPickers() {
        binding.etPickDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            if (isEditMode || selectedDate != null) {
                c = DateTimeUtils.getCalendar(selectedDate, "00:00", this);
            }
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                binding.etPickDate.setText(DateTimeUtils.formatDisplayDate(selectedDate));
                updateRecurrenceDefaultsOnDateChange();
                validateDateAndTime();
                checkSaveButtonState();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.etStartTime.setOnClickListener(v -> {
            String[] parts = selectedStartTime.split(":");
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                selectedStartTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                binding.etStartTime.setText(selectedStartTime);
            }, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), true).show();
        });

        binding.etEndTime.setOnClickListener(v -> {
            String[] parts = selectedEndTime.split(":");
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                selectedEndTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                binding.etEndTime.setText(selectedEndTime);
            }, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), true).show();
        });
    }

    private void populateFields() {
        binding.etTitle.setText(existingSchedule.getTitle());
        binding.etDescription.setText(existingSchedule.getDescription());
        selectedDate = existingSchedule.getDate();
        selectedStartTime = existingSchedule.getStartTime();
        selectedEndTime = existingSchedule.getEndTime();
        
        binding.acPriority.setText(binding.acPriority.getAdapter().getItem(existingSchedule.getPriority().toInt()).toString(), false);
        binding.acCategory.setText(binding.acCategory.getAdapter().getItem(existingSchedule.getCategory() != null ? existingSchedule.getCategory().toInt() : 0).toString(), false);
        binding.acRecurrence.setText(binding.acRecurrence.getAdapter().getItem(existingSchedule.getRecurrence() != null ? existingSchedule.getRecurrence().toInt() : 0).toString(), false);
        
        recurrenceInterval = existingSchedule.getRecurrenceInterval();
        recurrenceDays = existingSchedule.getRecurrenceDays();
        
        if (existingSchedule.getRecurrence() == com.clnl.schedulemanager.models.Recurrence.WEEKLY) {
            binding.llWeeklyDays.setVisibility(View.VISIBLE);
            if (recurrenceDays != null && !recurrenceDays.isEmpty()) {
                List<String> days = Arrays.asList(recurrenceDays.split(","));
                for (int i = 0; i < binding.cgWeeklyDays.getChildCount(); i++) {
                    com.google.android.material.chip.Chip chip = (com.google.android.material.chip.Chip) binding.cgWeeklyDays.getChildAt(i);
                    if (days.contains(chip.getTag().toString())) {
                        chip.setChecked(true);
                    }
                }
            }
        } else if (existingSchedule.getRecurrence() == com.clnl.schedulemanager.models.Recurrence.MONTHLY) {
            binding.tilMonthlyDay.setVisibility(View.VISIBLE);
            if (recurrenceDays != null && !recurrenceDays.isEmpty()) {
                binding.etMonthlyDay.setText(recurrenceDays);
            } else {
                Calendar cal = DateTimeUtils.getCalendar(selectedDate, "00:00", this);
                binding.etMonthlyDay.setText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)));
            }
        }

        setReminderText(existingSchedule.getReminderMinutes());

        binding.switchSpecialDay.setChecked(existingSchedule.isSpecialDay());

        loadAttachments();
        loadSubTasks();
        updateDisplayValues();
    }

    private void loadAttachments() {
        attachments.clear();
        attachments.addAll(dbHelper.getAttachmentsForSchedule(existingSchedule.getId()));
        attachmentAdapter.submitList(new java.util.ArrayList<>(attachments));
    }

    private void loadSubTasks() {
        subTasks.clear();
        subTasks.addAll(dbHelper.getSubTasksForSchedule(existingSchedule.getId()));
        subTaskAdapter.submitList(new java.util.ArrayList<>(subTasks));
    }

    private void updateDisplayValues() {
        binding.etPickDate.setText(DateTimeUtils.formatDisplayDate(selectedDate));
        binding.etStartTime.setText(selectedStartTime);
        binding.etEndTime.setText(selectedEndTime);
    }

    private void setReminderText(int minutes) {
        int index = getReminderIndex(minutes);
        if (index != -1) {
            binding.acReminder.setText(binding.acReminder.getAdapter().getItem(index).toString(), false);
        } else {
            String display;
            if (minutes >= 1440 && minutes % 1440 == 0) {
                display = (minutes / 1440) + " " + getString(R.string.days) + " " + getString(R.string.before);
            } else if (minutes >= 60 && minutes % 60 == 0) {
                display = (minutes / 60) + " " + getString(R.string.hours) + " " + getString(R.string.before);
            } else {
                display = minutes + " " + getString(R.string.minutes) + " " + getString(R.string.before);
            }
            binding.acReminder.setText(display, false);
        }
    }

    private int getReminderIndex(int minutes) {
        switch (minutes) {
            case 5: return 1;
            case 10: return 2;
            case 15: return 3;
            case 30: return 4;
            case 60: return 5;
            case 0: return 0;
            default: return -1;
        }
    }

    private int getReminderMinutes() {
        String text = binding.acReminder.getText().toString();
        if (text.equals(getString(R.string.reminder_none))) return 0;
        if (text.equals(getString(R.string.reminder_5min))) return 5;
        if (text.equals(getString(R.string.reminder_10min))) return 10;
        if (text.equals(getString(R.string.reminder_15min))) return 15;
        if (text.equals(getString(R.string.reminder_30min))) return 30;
        if (text.equals(getString(R.string.reminder_60min))) return 60;
        
        try {
            String[] parts = text.split(" ");
            int value = Integer.parseInt(parts[0]);
            String unit = parts[1];
            
            if (unit.equals(getString(R.string.days))) return value * 1440;
            if (unit.equals(getString(R.string.hours))) return value * 60;
            return value;
        } catch (Exception e) {
            return 0;
        }
    }

    private void saveSchedule() {
        if (!validateInput() || !validateDateAndTime()) {
            Snackbar.make(binding.btnSave, R.string.error_saving_schedule, Snackbar.LENGTH_SHORT).show();
            return;
        }

        String title = binding.etTitle.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();

        long excludeId = isEditMode ? existingSchedule.getId() : -1;
        if (dbHelper.isScheduleDuplicate(title, description, excludeId)) {
            binding.tilTitle.setError(getString(R.string.error_duplicate_schedule));
            Snackbar.make(binding.btnSave, R.string.error_duplicate_schedule, Snackbar.LENGTH_LONG).show();
            return;
        }

        com.clnl.schedulemanager.utils.AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> conflicts = dbHelper.getConflictingSchedules(selectedDate, selectedStartTime, selectedEndTime, excludeId);
            
            com.clnl.schedulemanager.utils.AppExecutors.getInstance().mainThread().execute(() -> {
                if (!conflicts.isEmpty()) {
                    showConflictWarning(title, conflicts);
                } else if (DateTimeUtils.isDateInPast(selectedDate, selectedStartTime, this)) {
                    showPastDateWarning(title);
                } else {
                    performSave(title);
                }
            });
        });
    }

    private void showConflictWarning(String title, List<Schedule> conflicts) {
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.conflict_warning_msg)).append("\n\n");
        for (Schedule s : conflicts) {
            sb.append("• ").append(s.getTitle())
              .append(" (").append(s.getStartTime()).append(" - ").append(s.getEndTime()).append(")\n");
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.conflict_warning_title)
                .setMessage(sb.toString())
                .setPositiveButton(R.string.proceed, (dialog, which) -> {
                    if (DateTimeUtils.isDateInPast(selectedDate, selectedStartTime, this)) {
                        showPastDateWarning(title);
                    } else {
                        performSave(title);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPastDateWarning(String title) {
        String currentDate = DateTimeUtils.getCurrentDate(this);
        int messageRes = selectedDate.equals(currentDate) ? R.string.past_time_warning : R.string.past_date_warning;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.warning)
                .setMessage(messageRes)
                .setPositiveButton(R.string.proceed, (dialog, which) -> performSave(title))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void performSave(String title) {
        Schedule schedule = isEditMode ? existingSchedule : new Schedule();
        schedule.setTitle(title);
        schedule.setDescription(binding.etDescription.getText().toString().trim());
        schedule.setDate(selectedDate);
        schedule.setStartTime(selectedStartTime);
        schedule.setEndTime(selectedEndTime);
        
        schedule.setPriority(com.clnl.schedulemanager.models.Priority.fromInt(getSelectedIndex(binding.acPriority)));
        schedule.setCategory(com.clnl.schedulemanager.models.Category.fromInt(getSelectedIndex(binding.acCategory)));
        schedule.setCustomCategory(customCategoryName);
        if (!attachments.isEmpty()) {
            schedule.setAttachmentPath(attachments.get(0).getFilePath());
        }
        schedule.setRecurrence(com.clnl.schedulemanager.models.Recurrence.fromInt(getSelectedIndex(binding.acRecurrence)));
        if (schedule.getRecurrence() == com.clnl.schedulemanager.models.Recurrence.WEEKLY) {
            StringBuilder daysBuilder = new StringBuilder();
            for (Integer id : binding.cgWeeklyDays.getCheckedChipIds()) {
                com.google.android.material.chip.Chip chip = binding.cgWeeklyDays.findViewById(id);
                if (daysBuilder.length() > 0) daysBuilder.append(",");
                daysBuilder.append(chip.getTag().toString());
            }
            recurrenceDays = daysBuilder.toString();
            recurrenceInterval = 1;
        } else if (schedule.getRecurrence() == com.clnl.schedulemanager.models.Recurrence.MONTHLY) {
            recurrenceDays = binding.etMonthlyDay.getText().toString();
            recurrenceInterval = 1;
        } else {
            recurrenceDays = null;
            recurrenceInterval = 1;
        }
        schedule.setRecurrenceInterval(recurrenceInterval);
        schedule.setRecurrenceDays(recurrenceDays);
        schedule.setReminderMinutes(getReminderMinutes());
        schedule.setSpecialDay(binding.switchSpecialDay.isChecked());
        if (!isEditMode) {
            schedule.setCreatedAt(DateTimeUtils.getCurrentDateTime(this));
            schedule.setCompleted(false);
        }

        com.clnl.schedulemanager.utils.AppExecutors.getInstance().diskIO().execute(() -> {
            if (binding.switchSyncCalendar.isChecked() && androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                long eventId = CalendarSyncHelper.syncToSystemCalendar(this, schedule);
                schedule.setCalendarEventId(eventId);
            } else if (!binding.switchSyncCalendar.isChecked() && schedule.getCalendarEventId() != -1) {
                CalendarSyncHelper.deleteFromSystemCalendar(this, schedule.getCalendarEventId());
                schedule.setCalendarEventId(-1);
            }

            long result;
            if (isEditMode) {
                result = dbHelper.updateSchedule(schedule);
            } else {
                result = dbHelper.insertSchedule(schedule);
                schedule.setId(result);
            }

            if (result != -1) {
                dbHelper.saveSubTasks(schedule.getId(), subTasks);
                dbHelper.saveAttachments(schedule.getId(), attachments);
                com.clnl.schedulemanager.utils.ReminderScheduler.scheduleReminder(getApplicationContext(), schedule);

                com.clnl.schedulemanager.utils.AppExecutors.getInstance().mainThread().execute(() -> {
                    com.clnl.schedulemanager.utils.WidgetUtils.updateWidget(this);
                    showSuccessDialog(isEditMode ? R.string.schedule_update_success : R.string.schedule_add_success);
                });
            } else {
                com.clnl.schedulemanager.utils.AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.btnSave, R.string.error_saving_schedule, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showSuccessDialog(int messageRes) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_success, null);
        android.widget.TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        tvMessage.setText(messageRes);

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialog.show();

        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing()) {
                dialog.dismiss();
                setResult(RESULT_OK);
                finish();
            }
        }, 1500);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("title", binding.etTitle.getText().toString());
        outState.putString("date", selectedDate);
        outState.putString("start", selectedStartTime);
        outState.putString("end", selectedEndTime);
    }

    @Override
    public void onBackPressed() {
        if (hasUnsavedChanges()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.discard_changes_title)
                    .setMessage(R.string.discard_changes_msg)
                    .setPositiveButton(R.string.yes, (dialog, which) -> super.onBackPressed())
                    .setNegativeButton(R.string.no, null)
                    .show();
        } else {
            super.onBackPressed();
        }
    }

    private boolean hasUnsavedChanges() {
        String title = binding.etTitle.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();
        
        if (isEditMode) {
            return !title.equals(existingSchedule.getTitle()) ||
                    !description.equals(existingSchedule.getDescription()) ||
                    !selectedDate.equals(existingSchedule.getDate()) ||
                    !selectedStartTime.equals(existingSchedule.getStartTime()) ||
                    !selectedEndTime.equals(existingSchedule.getEndTime()) ||
                    getSelectedIndex(binding.acPriority) != existingSchedule.getPriority().toInt() ||
                    getSelectedIndex(binding.acCategory) != (existingSchedule.getCategory() != null ? existingSchedule.getCategory().toInt() : 0) ||
                    getSelectedIndex(binding.acRecurrence) != (existingSchedule.getRecurrence() != null ? existingSchedule.getRecurrence().toInt() : 0) ||
                    getReminderMinutes() != existingSchedule.getReminderMinutes() ||
                    binding.switchSyncCalendar.isChecked() != (existingSchedule.getCalendarEventId() != -1) ||
                    binding.switchSpecialDay.isChecked() != existingSchedule.isSpecialDay() ||
                    !attachments.equals(existingSchedule.getAttachments()) ||
                    !subTasks.equals(existingSchedule.getSubTasks());
        } else {
            return !title.isEmpty() || !description.isEmpty() || !attachments.isEmpty() || !subTasks.isEmpty();
        }
    }

    private int getSelectedIndex(AutoCompleteTextView ac) {
        String text = ac.getText().toString();
        ArrayAdapter<?> adapter = (ArrayAdapter<?>) ac.getAdapter();
        if (adapter != null) {
            for (int i = 0; i < adapter.getCount(); i++) {
                if (adapter.getItem(i).toString().equals(text)) {
                    return i;
                }
            }
        }
        return 0;
    }
}
