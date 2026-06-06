package com.clnl.schedulemanager.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.adapters.ScheduleAdapter;
import com.clnl.schedulemanager.databinding.ActivityTrashBinding;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.WidgetUtils;
import com.clnl.schedulemanager.viewmodels.ScheduleViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class TrashActivity extends BaseActivity {

    private ActivityTrashBinding binding;
    private ScheduleAdapter adapter;
    private ScheduleViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTrashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.nav_trash);
            if (binding.toolbar.getNavigationIcon() != null) {
                binding.toolbar.getNavigationIcon().setTint(getResources().getColor(R.color.white));
            }
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(ScheduleViewModel.class);

        binding.btnClearAllTrash.setOnClickListener(v -> showClearAllConfirm());

        binding.recyclerViewTrash.setLayoutManager(new LinearLayoutManager(this));
        
        adapter = new ScheduleAdapter(new ScheduleAdapter.OnScheduleClickListener() {
            @Override
            public void onScheduleClick(Schedule schedule, View view) {
            }

            @Override
            public void onScheduleCheckChanged(Schedule schedule, boolean isChecked) {
            }

            @Override
            public void onScheduleLongClick(Schedule schedule) {
                showTrashOptions(schedule);
            }
        });
        adapter.setCheckable(false);
        
        binding.recyclerViewTrash.setAdapter(adapter);

        setupObservers();
        viewModel.loadTrashSchedules();
    }

    private void setupObservers() {
        viewModel.getTrashSchedules().observe(this, trashList -> {
            if (trashList == null || trashList.isEmpty()) {
                binding.layoutEmptyTrash.setVisibility(View.VISIBLE);
                binding.recyclerViewTrash.setVisibility(View.GONE);
                binding.cardTrashInfo.setVisibility(View.GONE);
                binding.btnClearAllTrash.setVisibility(View.GONE);
                adapter.submitList(null);
            } else {
                binding.layoutEmptyTrash.setVisibility(View.GONE);
                binding.recyclerViewTrash.setVisibility(View.VISIBLE);
                binding.cardTrashInfo.setVisibility(View.VISIBLE);
                binding.btnClearAllTrash.setVisibility(View.VISIBLE);
                adapter.submitList(trashList);
            }
        });
    }

    private void showClearAllConfirm() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_all_trash)
                .setMessage(R.string.clear_all_trash_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    viewModel.clearAllTrash();
                    WidgetUtils.updateWidget(this);
                    Toast.makeText(this, R.string.trash_cleared_success, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showTrashOptions(Schedule schedule) {
        if (schedule == null || isFinishing()) return;
        
        String[] options = {getString(R.string.restore), getString(R.string.delete_permanently)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(schedule.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        viewModel.restoreSchedule(schedule);
                        WidgetUtils.updateWidget(this);
                        Toast.makeText(this, R.string.restore_success, Toast.LENGTH_SHORT).show();
                    } else {
                        showDeleteForeverConfirm(schedule);
                    }
                })
                .show();
    }

    private void showDeleteForeverConfirm(Schedule schedule) {
        if (schedule == null || isFinishing()) return;
        
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_permanently)
                .setMessage(R.string.delete_forever_confirm)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    viewModel.deleteForever(schedule);
                    WidgetUtils.updateWidget(this);
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
