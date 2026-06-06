package com.clnl.schedulemanager.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import timber.log.Timber;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.databinding.ActivityBackupBinding;
import com.clnl.schedulemanager.utils.AppExecutors;
import com.clnl.schedulemanager.utils.BackupManager;
import com.clnl.schedulemanager.utils.DateTimeUtils;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.io.OutputStream;

public class BackupActivity extends BaseActivity {

    private ActivityBackupBinding binding;
    private BackupManager backupManager;
    private PreferenceManager prefManager;

    private final ActivityResultLauncher<Intent> exportLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    handleExport(uri);
                }
            }
    );

    private final ActivityResultLauncher<Intent> importLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    handleImport(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBackupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        backupManager = new BackupManager(this);
        prefManager = new PreferenceManager(this);

        updateLastBackupText();

        binding.btnExport.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "schedules_backup.json");
            exportLauncher.launch(intent);
        });

        binding.btnImport.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            importLauncher.launch(intent);
        });
    }

    private void updateLastBackupText() {
        String lastBackup = prefManager.getLastOpenedDate();
        if (lastBackup.isEmpty()) {
            binding.tvLastBackup.setText(getString(R.string.last_backup, getString(R.string.backup_never)));
        } else {
            binding.tvLastBackup.setText(getString(R.string.last_backup, lastBackup));
        }
    }

    private void handleExport(Uri uri) {
        AppExecutors.getInstance().mainThread().execute(() -> binding.lottieBackup.setSpeed(2.0f));
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                String json = backupManager.exportToJSON();
                try (OutputStream outputStream = getContentResolver().openOutputStream(uri)) {
                    if (outputStream != null) {
                        outputStream.write(json.getBytes());
                    } else {
                        throw new IOException("Failed to open output stream");
                    }
                }
                
                String now = DateTimeUtils.getCurrentDateTime(this);
                
                AppExecutors.getInstance().mainThread().execute(() -> {
                    binding.lottieBackup.setSpeed(1.0f);
                    prefManager.setLastOpenedDate(now);
                    updateLastBackupText();
                    Snackbar.make(binding.btnExport, R.string.backup_success, Snackbar.LENGTH_LONG).show();
                    com.clnl.schedulemanager.utils.NotificationHelper.showBackupSuccessNotification(this, getString(R.string.backup_success));
                });
            } catch (IOException e) {
                Timber.e(e, "Export failed");
                AppExecutors.getInstance().mainThread().execute(() -> {
                    binding.lottieBackup.setSpeed(1.0f);
                    Snackbar.make(binding.btnExport, R.string.backup_failed, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void handleImport(Uri uri) {
        // Cấp quyền persistable để Worker có thể đọc file sau khi app đóng
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException e) {
            Timber.w("Could not take persistable permission");
        }

        binding.lottieBackup.setSpeed(2.0f);
        
        androidx.work.Data inputData = new androidx.work.Data.Builder()
                .putString(com.clnl.schedulemanager.services.BackupWorker.KEY_URI, uri.toString())
                .putString(com.clnl.schedulemanager.services.BackupWorker.KEY_TYPE, com.clnl.schedulemanager.services.BackupWorker.TYPE_IMPORT)
                .build();

        androidx.work.OneTimeWorkRequest importRequest = new androidx.work.OneTimeWorkRequest.Builder(com.clnl.schedulemanager.services.BackupWorker.class)
                .setInputData(inputData)
                .build();

        androidx.work.WorkManager.getInstance(this).enqueue(importRequest);

        androidx.work.WorkManager.getInstance(this).getWorkInfoByIdLiveData(importRequest.getId())
                .observe(this, workInfo -> {
                    if (workInfo != null && workInfo.getState().isFinished()) {
                        binding.lottieBackup.setSpeed(1.0f);
                        if (workInfo.getState() == androidx.work.WorkInfo.State.SUCCEEDED) {
                            Snackbar.make(binding.btnImport, R.string.restore_success, Snackbar.LENGTH_LONG).show();
                            com.clnl.schedulemanager.utils.NotificationHelper.showBackupSuccessNotification(this, getString(R.string.restore_success));
                        } else {
                            String workerError = workInfo.getOutputData().getString("error_message");
                            String errorMsg = workerError != null ? workerError : getString(R.string.restore_failed);
                            Snackbar.make(binding.btnImport, errorMsg, Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }
}
