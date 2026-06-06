package com.clnl.schedulemanager.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityOptionsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.activities.DetailActivity;
import com.clnl.schedulemanager.adapters.ScheduleAdapter;
import com.clnl.schedulemanager.databinding.FragmentScheduleListBinding;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.utils.PreferenceManager;
import com.clnl.schedulemanager.utils.ReminderScheduler;
import com.clnl.schedulemanager.utils.SwipeCallbacks;
import com.clnl.schedulemanager.utils.WidgetUtils;
import com.clnl.schedulemanager.viewmodels.ScheduleViewModel;
import com.google.android.material.snackbar.Snackbar;

import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;

import java.util.Arrays;

public class AllSchedulesFragment extends Fragment implements ScheduleAdapter.OnScheduleClickListener, SearchableFragment {

    private FragmentScheduleListBinding binding;
    private ScheduleAdapter adapter;
    private ScheduleViewModel viewModel;
    private ActionMode actionMode;

    private String currentQuery = "";
    private int currentStatus = -1;
    private int currentPriority = -1;
    private int currentCategory = -1;
    private String currentSortBy = "time";
    private java.util.List<Schedule> listForDrag = new java.util.ArrayList<>();

    @Nullable

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentScheduleListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        viewModel = new ViewModelProvider(this).get(ScheduleViewModel.class);
        currentSortBy = new PreferenceManager(requireContext()).getDefaultSortOrder();
        
        adapter = new ScheduleAdapter(this);
        binding.recyclerView.setAdapter(adapter);

        setupObservers();
        setupSwipeActions();
        setupFilters();
    }

    private void setupObservers() {
        viewModel.getSchedules().observe(getViewLifecycleOwner(), schedules -> {
            listForDrag = new java.util.ArrayList<>(schedules);
            adapter.submitList(schedules);
            binding.layoutEmpty.setVisibility(schedules.isEmpty() ? View.VISIBLE : View.GONE);

            if (schedules.isEmpty() && !currentQuery.isEmpty()) {
                binding.tvEmpty.setText(R.string.no_search_results);
            } else {
                binding.tvEmpty.setText(R.string.no_schedules);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSchedules();
    }

    private void setupFilters() {
        binding.chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentStatus = -1;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipAll) currentStatus = -1;
                else if (id == R.id.chipPending) currentStatus = 0;
                else if (id == R.id.chipCompleted) currentStatus = 1;
            }
            loadSchedules();
        });
    }

    private void setupSwipeActions() {
        new ItemTouchHelper(new SwipeCallbacks(requireContext()) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                int fromPos = viewHolder.getBindingAdapterPosition();
                int toPos = target.getBindingAdapterPosition();
                if (fromPos != toPos && fromPos >= 0 && toPos >= 0 && fromPos < listForDrag.size() && toPos < listForDrag.size()) {
                    java.util.Collections.swap(listForDrag, fromPos, toPos);
                    adapter.notifyItemMoved(fromPos, toPos);
                    return true;
                }
                return false;
            }

            @Override
            public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                viewModel.updatePositions(listForDrag);
            }


            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                if (adapter.isSelectionMode()) {
                    adapter.notifyItemChanged(viewHolder.getBindingAdapterPosition());
                    return;
                }
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= adapter.getCurrentList().size()) {
                    return;
                }

                Schedule schedule = adapter.getCurrentList().get(position);

                if (direction == ItemTouchHelper.LEFT) {
                    viewModel.deleteSchedule(schedule);
                    ReminderScheduler.cancelReminder(requireContext(), schedule.getId());
                    WidgetUtils.updateWidget(requireContext());
                    loadSchedules();
                    Snackbar.make(binding.recyclerView, R.string.schedule_deleted, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> {
                                viewModel.addSchedule(schedule);
                                WidgetUtils.updateWidget(requireContext());
                                loadSchedules();
                            }).show();
                } else if (direction == ItemTouchHelper.RIGHT) {
                    schedule.setCompleted(!schedule.isCompleted());
                    viewModel.updateSchedule(schedule);
                    adapter.notifyItemChanged(position);
                    WidgetUtils.updateWidget(requireContext());
                    loadSchedules();
                    String message = schedule.isCompleted() ?
                            getString(R.string.mark_completed) : getString(R.string.mark_incomplete);
                    Snackbar.make(binding.recyclerView, message, Snackbar.LENGTH_SHORT).show();
                }
            }
        }).attachToRecyclerView(binding.recyclerView);
    }

    private void loadSchedules() {
        viewModel.loadAllSchedules(currentQuery, currentCategory, currentStatus, currentPriority, currentSortBy);
    }

    @Override
    public void onSearch(String query) {
        this.currentQuery = query;
        loadSchedules();
    }

    @Override
    public void onSortRequested() {
        showFilterDialog();
    }

    private void showFilterDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_advanced_filter, null);

        com.google.android.material.textfield.MaterialAutoCompleteTextView spinnerPriority = dialogView.findViewById(R.id.spinnerFilterPriority);
        com.google.android.material.textfield.MaterialAutoCompleteTextView spinnerCategory = dialogView.findViewById(R.id.spinnerFilterCategory);
        com.google.android.material.textfield.MaterialAutoCompleteTextView spinnerSort = dialogView.findViewById(R.id.spinnerFilterSort);

        String[] priorities = {getString(R.string.all), getString(R.string.priority_low), getString(R.string.priority_medium), getString(R.string.priority_high)};
        android.widget.ArrayAdapter<String> pAdapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, priorities);
        spinnerPriority.setAdapter(pAdapter);
        int pIdx = currentPriority + 1;
        if (pIdx >= 0 && pIdx < priorities.length) {
            spinnerPriority.setText(priorities[pIdx], false);
        }

        String[] categories = {getString(R.string.all), getString(R.string.category_work), getString(R.string.category_personal), getString(R.string.category_study), getString(R.string.category_health), getString(R.string.category_other)};
        android.widget.ArrayAdapter<String> cAdapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, categories);
        spinnerCategory.setAdapter(cAdapter);
        int cIdx = currentCategory + 1;
        if (cIdx >= 0 && cIdx < categories.length) {
            spinnerCategory.setText(categories[cIdx], false);
        }

        String[] sorts = {getString(R.string.sort_time), getString(R.string.sort_priority), getString(R.string.sort_title)};
        android.widget.ArrayAdapter<String> sAdapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, sorts);
        spinnerSort.setAdapter(sAdapter);
        String currentSortLabel;
        if ("priority".equals(currentSortBy)) currentSortLabel = getString(R.string.sort_priority);
        else if ("title".equals(currentSortBy)) currentSortLabel = getString(R.string.sort_title);
        else currentSortLabel = getString(R.string.sort_time);
        spinnerSort.setText(currentSortLabel, false);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.advanced_filters)
                .setView(dialogView)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    String pSel = spinnerPriority.getText().toString();
                    int pFoundIdx = Arrays.asList(priorities).indexOf(pSel);
                    currentPriority = (pFoundIdx <= 0) ? -1 : pFoundIdx - 1;

                    String cSel = spinnerCategory.getText().toString();
                    int cFoundIdx = Arrays.asList(categories).indexOf(cSel);
                    currentCategory = (cFoundIdx <= 0) ? -1 : cFoundIdx - 1;

                    String sSel = spinnerSort.getText().toString();
                    if (sSel.equals(getString(R.string.sort_priority))) currentSortBy = "priority";
                    else if (sSel.equals(getString(R.string.sort_title))) currentSortBy = "title";
                    else currentSortBy = "time";

                    loadSchedules();
                })
                .setNeutralButton(R.string.reset, (dialog, which) -> {
                    currentPriority = -1;
                    currentCategory = -1;
                    currentSortBy = "time";
                    currentStatus = -1;
                    binding.chipGroupFilters.check(R.id.chipAll);
                    loadSchedules();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onScheduleClick(Schedule schedule, View view) {
        if (adapter.isSelectionMode()) {
            adapter.toggleSelection(schedule.getId());
        } else {
            Intent intent = new Intent(requireContext(), DetailActivity.class);
            intent.putExtra(com.clnl.schedulemanager.utils.IntentKeys.EXTRA_SCHEDULE, schedule);
            ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                    requireActivity(), view, view.getTransitionName());
            startActivity(intent, options.toBundle());
        }
    }

    @Override
    public void onScheduleLongClick(Schedule schedule) {
        if (!adapter.isSelectionMode()) {
            adapter.setSelectionMode(true);
            actionMode = requireActivity().startActionMode(actionModeCallback);
        }
        adapter.toggleSelection(schedule.getId());
    }

    @Override
    public void onSelectionChanged(int count) {
        if (actionMode != null) {
            if (count == 0) {
                actionMode.finish();
            } else {
                actionMode.setTitle(getString(R.string.items_selected, count));
            }
        }
    }

    private final ActionMode.Callback actionModeCallback = new ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            mode.getMenuInflater().inflate(R.menu.bulk_menu, menu);
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            return false;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            java.util.Set<Long> selectedIds = new java.util.HashSet<>(adapter.getSelectedIds());
            int id = item.getItemId();
            if (id == R.id.action_delete) {
                showBulkDeleteConfirmation(selectedIds, mode);
                return true;
            } else if (id == R.id.action_complete) {
                viewModel.updateSchedulesCompletion(selectedIds, true);
                mode.finish();
                loadSchedules();
                return true;
            } else if (id == R.id.action_category) {
                showBulkCategoryPicker(selectedIds, mode);
                return true;
            }
            return false;
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {
            adapter.setSelectionMode(false);
            adapter.clearSelection();
            actionMode = null;
        }
    };

    private void showBulkDeleteConfirmation(java.util.Set<Long> selectedIds, ActionMode mode) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_confirm_title)
                .setMessage(getString(R.string.delete_confirm_msg))
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    viewModel.deleteSchedules(selectedIds);
                    mode.finish();
                    loadSchedules();
                    Snackbar.make(binding.recyclerView, R.string.schedule_deleted, Snackbar.LENGTH_LONG).show();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void showBulkCategoryPicker(java.util.Set<Long> selectedIds, ActionMode mode) {
        com.clnl.schedulemanager.models.Category[] categories = com.clnl.schedulemanager.models.Category.values();
        String[] labels = new String[categories.length];
        for (int i = 0; i < categories.length; i++) {
            labels[i] = getString(categories[i].getLabelResId());
        }

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.change_category)
                .setItems(labels, (dialog, which) -> {
                    viewModel.updateSchedulesCategory(selectedIds, categories[which]);
                    mode.finish();
                    loadSchedules();
                })
                .show();
    }

    @Override
    public void onScheduleCheckChanged(Schedule schedule, boolean isChecked) {
        if (isChecked && schedule.getSubTasks() != null && !schedule.getSubTasks().isEmpty()) {
            boolean hasIncompleteSubTask = false;
            for (com.clnl.schedulemanager.models.SubTask st : schedule.getSubTasks()) {
                if (!st.isCompleted()) {
                    hasIncompleteSubTask = true;
                    break;
                }
            }

            if (hasIncompleteSubTask) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.warning)
                        .setMessage(R.string.incomplete_subtasks_warning)
                        .setPositiveButton(R.string.proceed, (dialog, which) -> updateScheduleCompletion(schedule, true))
                        .setNegativeButton(R.string.cancel, (dialog, which) -> loadSchedules())
                        .setCancelable(false)
                        .show();
                return;
            }
        }
        updateScheduleCompletion(schedule, isChecked);
    }

    private void updateScheduleCompletion(Schedule schedule, boolean isChecked) {
        schedule.setCompleted(isChecked);
        viewModel.updateSchedule(schedule);
        WidgetUtils.updateWidget(requireContext());
        loadSchedules();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
