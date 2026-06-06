package com.clnl.schedulemanager.services;

import android.content.Context;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.clnl.schedulemanager.utils.BackupManager;
import timber.log.Timber;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.stream.Collectors;

public class BackupWorker extends Worker {
    public static final String KEY_URI = "key_uri";
    public static final String KEY_TYPE = "key_type";
    public static final String TYPE_IMPORT = "import";

    public BackupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        String type = getInputData().getString(KEY_TYPE);
        String uriString = getInputData().getString(KEY_URI);

        if (uriString == null) return Result.failure();
        Uri uri = Uri.parse(uriString);

        try {
            if (TYPE_IMPORT.equals(type)) {
                return doImport(uri);
            }
            return Result.failure();
        } catch (Exception e) {
            Timber.e(e, "BackupWorker failed");
            return Result.failure();
        }
    }

    private Result doImport(Uri uri) {
        try (InputStream inputStream = getApplicationContext().getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            
            String json = reader.lines().collect(Collectors.joining("\n"));
            BackupManager backupManager = new BackupManager(getApplicationContext());
            backupManager.importFromJSON(json);
            
            return Result.success();
        } catch (BackupManager.VersionMismatchException | BackupManager.BackupCorruptedException e) {
            Timber.e(e, "Import validation failed");
            androidx.work.Data outputData = new androidx.work.Data.Builder()
                    .putString("error_message", e.getMessage())
                    .build();
            return Result.failure(outputData);
        } catch (Exception e) {
            Timber.e(e, "Import in worker failed");
            return Result.failure();
        }
    }
}
