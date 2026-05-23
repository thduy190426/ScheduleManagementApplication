package com.example.schedulemanager.activities;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityPermissionBinding;
import com.example.schedulemanager.utils.PreferenceManager;

public class PermissionActivity extends BaseActivity {

    private ActivityPermissionBinding binding;

    private final ActivityResultLauncher<String> notificationLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                updateUI();
            });

    private final ActivityResultLauncher<String[]> calendarLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                updateUI();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPermissionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnGrantNotifications.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                Toast.makeText(this, R.string.permission_granted, Toast.LENGTH_SHORT).show();
                updateUI();
            }
        });

        binding.btnGrantCalendar.setOnClickListener(v -> {
            calendarLauncher.launch(new String[]{
                    Manifest.permission.READ_CALENDAR,
                    Manifest.permission.WRITE_CALENDAR
            });
        });

        binding.btnGrantAlarm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, R.string.permission_granted, Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnFinish.setOnClickListener(v -> {
            if (!allPermissionsGranted()) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.warning)
                        .setMessage(R.string.permission_denied_warning)
                        .setPositiveButton(R.string.proceed, (dialog, which) -> finishSetup())
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            } else {
                finishSetup();
            }
        });

        updateUI();
    }

    private boolean allPermissionsGranted() {
        boolean hasNotifications = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotifications = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }

        boolean hasCalendar = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                             ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;

        boolean hasAlarm = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            hasAlarm = alarmManager != null && alarmManager.canScheduleExactAlarms();
        }

        return hasNotifications && hasCalendar && hasAlarm;
    }

    private void finishSetup() {
        new PreferenceManager(this).setFirstLaunch(false);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    private void updateUI() {
        // Notifications
        boolean hasNotifications = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotifications = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        updateButtonState(binding.btnGrantNotifications, hasNotifications);

        // Calendar
        boolean hasCalendar = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                             ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
        updateButtonState(binding.btnGrantCalendar, hasCalendar);

        // Exact Alarm
        boolean hasAlarm = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            hasAlarm = alarmManager != null && alarmManager.canScheduleExactAlarms();
        }
        updateButtonState(binding.btnGrantAlarm, hasAlarm);
    }

    private void updateButtonState(android.widget.Button button, boolean isGranted) {
        if (isGranted) {
            button.setText(R.string.permission_granted);
            button.setEnabled(false);
            button.setAlpha(0.6f);
        } else {
            button.setText(R.string.grant_permission);
            button.setEnabled(true);
            button.setAlpha(1.0f);
        }
    }
}
