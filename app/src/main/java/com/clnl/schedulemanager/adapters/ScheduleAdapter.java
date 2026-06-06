package com.clnl.schedulemanager.adapters;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.databinding.ItemScheduleBinding;
import com.clnl.schedulemanager.models.Attachment;
import com.clnl.schedulemanager.models.Schedule;

public class ScheduleAdapter extends ListAdapter<Schedule, ScheduleAdapter.ScheduleViewHolder> {

    private final OnScheduleClickListener clickListener;
    private boolean isCheckable = true;
    private final java.util.Set<Long> selectedIds = new java.util.HashSet<>();
    private boolean selectionMode = false;

    public interface OnScheduleClickListener {
        void onScheduleClick(Schedule schedule, View view);
        void onScheduleCheckChanged(Schedule schedule, boolean isChecked);
        default void onScheduleLongClick(Schedule schedule) {}
        default void onSelectionChanged(int count) {}
    }

    public ScheduleAdapter(OnScheduleClickListener clickListener) {
        super(new DiffCallback());
        this.clickListener = clickListener;
    }

    public void setSelectionMode(boolean enabled) {
        if (this.selectionMode != enabled) {
            this.selectionMode = enabled;
            if (!enabled) {
                selectedIds.clear();
            }
            notifyDataSetChanged();
        }
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void toggleSelection(long scheduleId) {
        if (selectedIds.contains(scheduleId)) {
            selectedIds.remove(scheduleId);
        } else {
            selectedIds.add(scheduleId);
        }
        notifyItemChanged(getPositionOfId(scheduleId));
        clickListener.onSelectionChanged(selectedIds.size());
    }

    public java.util.Set<Long> getSelectedIds() {
        return selectedIds;
    }

    public void clearSelection() {
        selectedIds.clear();
        selectionMode = false;
        notifyDataSetChanged();
        clickListener.onSelectionChanged(0);
    }

    private int getPositionOfId(long id) {
        for (int i = 0; i < getItemCount(); i++) {
            if (getItem(i).getId() == id) return i;
        }
        return -1;
    }

    public void setCheckable(boolean checkable) {
        this.isCheckable = checkable;
    }

    public void moveItem(int fromPosition, int toPosition) {
        java.util.List<Schedule> list = new java.util.ArrayList<>(getCurrentList());
        java.util.Collections.swap(list, fromPosition, toPosition);
        submitList(list);
    }

    @NonNull
    @Override
    public ScheduleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemScheduleBinding binding = ItemScheduleBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ScheduleViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ScheduleViewHolder holder, int position) {
        holder.bind(getItem(position), clickListener, isCheckable, selectionMode, selectedIds.contains(getItem(position).getId()));
    }

    public static class ScheduleViewHolder extends RecyclerView.ViewHolder {
        private final ItemScheduleBinding binding;

        public ScheduleViewHolder(@NonNull ItemScheduleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Schedule schedule, OnScheduleClickListener listener, boolean isCheckable, boolean selectionMode, boolean isSelected) {
            binding.tvTitle.setText(schedule.getTitle());
            binding.tvTime.setText(schedule.getDate() + " | " + schedule.getStartTime() + " - " + schedule.getEndTime());
            
            int priorityColor = ContextCompat.getColor(itemView.getContext(), schedule.getPriority().getColorResId());
            if (binding.priorityIndicator.getBackground() != null) {
                binding.priorityIndicator.getBackground().setTint(priorityColor);
            } else {
                binding.priorityIndicator.setBackgroundColor(priorityColor);
            }
            
            binding.cardSchedule.setTransitionName("schedule_card_" + schedule.getId());
            binding.cardSchedule.setChecked(isSelected);

            
            if (schedule.getCategory() != null) {
                String label = itemView.getContext().getString(schedule.getCategory().getLabelResId());
                int categoryColor = ContextCompat.getColor(itemView.getContext(), schedule.getCategory().getColorResId());

                if (schedule.getCategory() == com.clnl.schedulemanager.models.Category.OTHER &&
                        schedule.getCustomCategory() != null && !schedule.getCustomCategory().isEmpty()) {
                    label = schedule.getCustomCategory();
                    
                    if (schedule.getCategoryColor() != 0) {
                        categoryColor = schedule.getCategoryColor();
                    }
                }

                binding.tvCategory.setText(label);
                binding.tvCategory.setVisibility(View.VISIBLE);
                android.graphics.drawable.GradientDrawable drawable = (android.graphics.drawable.GradientDrawable) binding.tvCategory.getBackground();
                if (drawable != null) {
                    drawable.setColor(categoryColor);
                }
                
                binding.tvCategory.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
            } else {
                binding.tvCategory.setVisibility(View.GONE);
            }

            binding.tvSpecialDay.setVisibility(schedule.isSpecialDay() ? View.VISIBLE : View.GONE);

            boolean hasAttachment = false;
            String imagePath = null;

            if (schedule.getAttachmentPath() != null && !schedule.getAttachmentPath().isEmpty()) {
                if (new java.io.File(schedule.getAttachmentPath()).exists()) {
                    hasAttachment = true;
                }
            }

            if (schedule.getAttachments() != null) {
                for (Attachment att : schedule.getAttachments()) {
                    if (att.getFilePath() != null && new java.io.File(att.getFilePath()).exists()) {
                        hasAttachment = true;
                        if (imagePath == null && "image".equals(att.getFileType())) {
                            imagePath = att.getFilePath();
                        }
                        if (imagePath != null) break; 
                    }
                }
            }

            binding.ivHasAttachment.setVisibility(hasAttachment ? View.VISIBLE : View.GONE);

            if (imagePath != null) {
                binding.ivThumbnail.setVisibility(View.VISIBLE);
                Glide.with(itemView.getContext())
                        .load(imagePath)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .override(100, 100)
                        .placeholder(R.drawable.bg_category_chip)
                        .into(binding.ivThumbnail);
            } else {
                binding.ivThumbnail.setVisibility(View.GONE);
                Glide.with(itemView.getContext()).clear(binding.ivThumbnail);
            }

            if (schedule.getRecurrence() != null && schedule.getRecurrence() != com.clnl.schedulemanager.models.Recurrence.NONE) {
                binding.ivRecurrence.setVisibility(View.VISIBLE);
            } else {
                binding.ivRecurrence.setVisibility(View.GONE);
            }

            binding.cbCompleted.setOnCheckedChangeListener(null);

            binding.cbCompleted.setChecked(schedule.isCompleted());
            binding.cbCompleted.setEnabled(isCheckable && !selectionMode);
            binding.cbCompleted.setAlpha((isCheckable && !selectionMode) ? 1.0f : 0.5f);
            
            // Chỉ ẩn nếu nó không đang chạy (tránh việc bind lại làm mất hiệu ứng đang nổ)
            if (!binding.lottieConfetti.isAnimating()) {
                binding.lottieConfetti.setVisibility(View.GONE);
            }

            updateTextStyles(schedule.isCompleted(), schedule.isOverdue());
            updateSubTaskProgress(schedule);

            if (isCheckable) {
                binding.cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    schedule.setCompleted(isChecked);
                    updateTextStyles(isChecked, schedule.isOverdue());
                    
                    if (isChecked) {
                        binding.lottieConfetti.setVisibility(View.VISIBLE);
                        binding.lottieConfetti.playAnimation();
                        binding.lottieConfetti.addAnimatorListener(new android.animation.Animator.AnimatorListener() {
                            @Override public void onAnimationStart(android.animation.Animator animation) {}
                            @Override public void onAnimationEnd(android.animation.Animator animation) {
                                binding.lottieConfetti.setVisibility(View.GONE);
                                binding.lottieConfetti.removeAnimatorListener(this);
                            }
                            @Override public void onAnimationCancel(android.animation.Animator animation) {
                                binding.lottieConfetti.setVisibility(View.GONE);
                            }
                            @Override public void onAnimationRepeat(android.animation.Animator animation) {}
                        });
                    } else {
                        binding.lottieConfetti.cancelAnimation();
                        binding.lottieConfetti.setVisibility(View.GONE);
                    }

                    listener.onScheduleCheckChanged(schedule, isChecked);
                });
            }

            itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    listener.onScheduleLongClick(schedule);
                } else {
                    listener.onScheduleClick(schedule, binding.cardSchedule);
                }
            });
            itemView.setOnLongClickListener(v -> {
                listener.onScheduleLongClick(schedule);
                return true;
            });
        }

        private void updateTextStyles(boolean isCompleted, boolean isOverdue) {
            float alpha = isCompleted ? 0.6f : 1.0f;
            binding.tvTitle.setAlpha(alpha);
            binding.tvTime.setAlpha(alpha);
            binding.ivTimeIcon.setAlpha(alpha);
            binding.tvCategory.setAlpha(alpha);
            binding.priorityIndicator.setAlpha(alpha);
            
            if (!isCompleted && isOverdue) {
                binding.tvStatus.setVisibility(View.VISIBLE);
                binding.tvStatus.setText(R.string.overdue);
                binding.tvStatus.setBackgroundResource(R.drawable.bg_overdue_chip);
            } else {
                binding.tvStatus.setVisibility(View.GONE);
            }

            if (isCompleted) {
                binding.tvTitle.setPaintFlags(binding.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                binding.tvTitle.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.completed_gray));
            } else {
                binding.tvTitle.setPaintFlags(binding.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                binding.tvTitle.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_primary));
            }
        }


        private void updateSubTaskProgress(Schedule schedule) {
            if (schedule.getSubTasks() != null && !schedule.getSubTasks().isEmpty()) {
                binding.progressSubtasks.setVisibility(View.VISIBLE);
                binding.tvProgressText.setVisibility(View.VISIBLE);
                int total = schedule.getSubTasks().size();
                int completed = 0;
                for (com.clnl.schedulemanager.models.SubTask st : schedule.getSubTasks()) {
                    if (st.isCompleted()) completed++;
                }
                
                int progress = (completed * 100) / total;
                binding.progressSubtasks.setProgress(progress);
                binding.tvProgressText.setText(String.format(java.util.Locale.getDefault(), "%d/%d", completed, total));
            } else {
                binding.progressSubtasks.setVisibility(View.GONE);
                binding.tvProgressText.setVisibility(View.GONE);
            }
        }

    }

    static class DiffCallback extends DiffUtil.ItemCallback<Schedule> {
        @Override
        public boolean areItemsTheSame(@NonNull Schedule oldItem, @NonNull Schedule newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Schedule oldItem, @NonNull Schedule newItem) {
            return oldItem.equals(newItem);
        }
    }
}
