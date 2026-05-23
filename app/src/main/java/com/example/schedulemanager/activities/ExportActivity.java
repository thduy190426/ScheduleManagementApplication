package com.example.schedulemanager.activities;

import android.app.Activity;
import android.content.Intent;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.schedulemanager.R;
import com.example.schedulemanager.database.DatabaseHelper;
import com.example.schedulemanager.databinding.ActivityExportBinding;
import com.example.schedulemanager.models.Schedule;
import com.example.schedulemanager.utils.AppExecutors;
import com.example.schedulemanager.utils.DateTimeUtils;
import com.example.schedulemanager.utils.ExportUtils;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class ExportActivity extends BaseActivity {

    private static final String TAG = "ExportActivity";
    private ActivityExportBinding binding;
    private DatabaseHelper dbHelper;
    private List<Schedule> schedulesToExport;
    private boolean isPdfExport = false;

    private final ActivityResultLauncher<Intent> saveLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (isPdfExport) {
                        handlePdfExport(uri);
                    } else {
                        handleCsvExport(uri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExportBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        binding.cardExportCSV.setOnClickListener(v -> prepareExport(false));
        binding.cardExportPDF.setOnClickListener(v -> prepareExport(true));
    }

    private void prepareExport(boolean isPdf) {
        this.isPdfExport = isPdf;
        boolean exportTodayOnly = binding.chipToday.isChecked();
        
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Schedule> list;
            if (exportTodayOnly) {
                String today = DateTimeUtils.getCurrentDate(this);
                list = dbHelper.getSchedulesByDate(today);
            } else {
                list = dbHelper.getAllSchedules();
            }

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (list.isEmpty()) {
                    Toast.makeText(this, R.string.no_schedules, Toast.LENGTH_SHORT).show();
                    return;
                }
                schedulesToExport = list;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(isPdf ? "application/pdf" : "text/csv");
                intent.putExtra(Intent.EXTRA_TITLE, isPdf ? "schedule_report.pdf" : "schedule_report.csv");
                saveLauncher.launch(intent);
            });
        });
    }

    private void handleCsvExport(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                String csvData = ExportUtils.generateCSV(this, schedulesToExport);
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os != null) {
                        os.write(csvData.getBytes());
                        AppExecutors.getInstance().mainThread().execute(() -> {
                            Snackbar.make(binding.getRoot(), R.string.export_success, Snackbar.LENGTH_LONG).show();
                            com.example.schedulemanager.utils.NotificationHelper.showExportSuccessNotification(this, uri, "schedule_report.csv");
                        });
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, "CSV Export failed", e);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.getRoot(), R.string.export_failed, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void handlePdfExport(Uri uri) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            PdfDocument document = ExportUtils.generatePDF(this, schedulesToExport);
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    document.writeTo(os);
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        Snackbar.make(binding.getRoot(), R.string.export_success, Snackbar.LENGTH_LONG).show();
                        com.example.schedulemanager.utils.NotificationHelper.showExportSuccessNotification(this, uri, "schedule_report.pdf");
                    });
                }
            } catch (IOException e) {
                Log.e(TAG, "PDF Export failed", e);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    Snackbar.make(binding.getRoot(), R.string.export_failed, Snackbar.LENGTH_LONG).show();
                });
            } finally {
                document.close();
            }
        });
    }
}
