package com.example.schedulemanager.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ActivityBackupBinding;
import com.example.schedulemanager.utils.AppExecutors;
import com.example.schedulemanager.utils.BackupManager;
import com.example.schedulemanager.utils.DateTimeUtils;
import com.example.schedulemanager.utils.PreferenceManager;
import com.google.android.material.snackbar.Snackbar;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.stream.Collectors;

public class BackupActivity extends BaseActivity {

    private static final String TAG = "BackupActivity";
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
                    prefManager.setLastOpenedDate(now);
                    updateLastBackupText();
                    Snackbar.make(binding.btnExport, R.string.backup_success, Snackbar.LENGTH_LONG).show();
                    com.example.schedulemanager.utils.NotificationHelper.showBackupSuccessNotification(this, getString(R.string.backup_success));
                });
            } catch (IOException e) {
                Log.e(TAG, "Export failed", e);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.btnExport, R.string.backup_failed, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void handleImport(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                String json;
                try (InputStream inputStream = getContentResolver().openInputStream(uri);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                    json = reader.lines().collect(Collectors.joining("\n"));
                }
                
                backupManager.importFromJSON(json);
                
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.btnImport, R.string.restore_success, Snackbar.LENGTH_LONG).show();
                    com.example.schedulemanager.utils.NotificationHelper.showBackupSuccessNotification(this, getString(R.string.restore_success));
                });
            } catch (IOException e) {
                Log.e(TAG, "Import failed", e);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.btnImport, R.string.restore_failed, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }
}
