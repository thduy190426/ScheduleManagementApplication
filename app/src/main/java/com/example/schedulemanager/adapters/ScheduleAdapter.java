package com.example.schedulemanager.adapters;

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
import com.example.schedulemanager.R;
import com.example.schedulemanager.databinding.ItemScheduleBinding;
import com.example.schedulemanager.models.Attachment;
import com.example.schedulemanager.models.Schedule;

public class ScheduleAdapter extends ListAdapter<Schedule, ScheduleAdapter.ScheduleViewHolder> {

    private final OnScheduleClickListener clickListener;

    public interface OnScheduleClickListener {
        void onScheduleClick(Schedule schedule, View view);
        void onScheduleCheckChanged(Schedule schedule, boolean isChecked);
        default void onScheduleLongClick(Schedule schedule) {}
    }

    public ScheduleAdapter(OnScheduleClickListener clickListener) {
        super(new DiffCallback());
        this.clickListener = clickListener;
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
        holder.bind(getItem(position), clickListener);
    }

    public static class ScheduleViewHolder extends RecyclerView.ViewHolder {
        private final ItemScheduleBinding binding;
        private static final java.util.Map<String, Integer> iconIdCache = new java.util.concurrent.ConcurrentHashMap<>();
        private static final java.util.Map<Integer, android.graphics.drawable.Drawable> tintedIconCache = new java.util.concurrent.ConcurrentHashMap<>();

        public ScheduleViewHolder(@NonNull ItemScheduleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Schedule schedule, OnScheduleClickListener listener) {
            binding.tvTitle.setText(schedule.getTitle());
            binding.tvTime.setText(schedule.getDate() + " | " + schedule.getStartTime() + " - " + schedule.getEndTime());
            binding.priorityIndicator.setBackgroundColor(ContextCompat.getColor(itemView.getContext(), schedule.getPriority().getColorResId()));
            
            binding.cardSchedule.setTransitionName("schedule_card_" + schedule.getId());
            
            if (schedule.getCategory() != null) {
                String label = itemView.getContext().getString(schedule.getCategory().getLabelResId());
                int categoryColor = ContextCompat.getColor(itemView.getContext(), schedule.getCategory().getColorResId());
                int iconResId = 0;

                if (schedule.getCategory() == com.example.schedulemanager.models.Category.OTHER &&
                        schedule.getCustomCategory() != null && !schedule.getCustomCategory().isEmpty()) {
                    label = schedule.getCustomCategory();
                    
                    if (schedule.getCategoryColor() != 0) {
                        categoryColor = schedule.getCategoryColor();
                    }
                    
                    String iconName = schedule.getCategoryIcon();
                    if (iconName != null && !iconName.isEmpty()) {
                        Integer cachedId = iconIdCache.get(iconName);
                        if (cachedId != null) {
                            iconResId = cachedId;
                        } else {
                            iconResId = itemView.getContext().getResources().getIdentifier(iconName, "drawable", itemView.getContext().getPackageName());
                            if (iconResId != 0) iconIdCache.put(iconName, iconResId);
                        }
                    }
                }

                binding.tvCategory.setText(label);
                binding.tvCategory.setVisibility(View.VISIBLE);
                android.graphics.drawable.GradientDrawable drawable = (android.graphics.drawable.GradientDrawable) binding.tvCategory.getBackground();
                if (drawable != null) {
                    drawable.setColor(categoryColor);
                }

                if (iconResId != 0) {
                    android.graphics.drawable.Drawable icon = tintedIconCache.get(iconResId);
                    if (icon == null) {
                        icon = ContextCompat.getDrawable(itemView.getContext(), iconResId);
                        if (icon != null) {
                            icon = icon.mutate();
                            icon.setTint(android.graphics.Color.WHITE);
                            tintedIconCache.put(iconResId, icon);
                        }
                    }
                    
                    if (icon != null) {
                        binding.tvCategory.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
                        binding.tvCategory.setCompoundDrawablePadding(8);
                    }
                } else {
                    binding.tvCategory.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
                }
            } else {
                binding.tvCategory.setVisibility(View.GONE);
            }

            boolean hasAttachment = (schedule.getAttachmentPath() != null && !schedule.getAttachmentPath().isEmpty()) ||
                                   (schedule.getAttachments() != null && !schedule.getAttachments().isEmpty());
            binding.ivHasAttachment.setVisibility(hasAttachment ? View.VISIBLE : View.GONE);

            // Tối ưu UI: Hiển thị thumbnail preview bằng Glide nếu có ảnh
            String imagePath = null;
            if (schedule.getAttachments() != null) {
                for (Attachment att : schedule.getAttachments()) {
                    if ("image".equals(att.getFileType())) {
                        imagePath = att.getFilePath();
                        break;
                    }
                }
            }
            
            if (imagePath != null) {
                binding.ivThumbnail.setVisibility(View.VISIBLE);
                Glide.with(itemView.getContext())
                        .load(imagePath)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .override(100, 100) // Downsample để tiết kiệm RAM
                        .placeholder(R.drawable.bg_category_chip)
                        .into(binding.ivThumbnail);
            } else {
                binding.ivThumbnail.setVisibility(View.GONE);
                Glide.with(itemView.getContext()).clear(binding.ivThumbnail);
            }

            if (schedule.isOverdue()) {
                binding.tvStatus.setVisibility(View.VISIBLE);
                binding.tvStatus.setText(R.string.overdue);
                binding.tvStatus.setBackgroundResource(R.drawable.bg_overdue_chip);
            } else {
                binding.tvStatus.setVisibility(View.GONE);
            }

            binding.cbCompleted.setOnCheckedChangeListener(null);
            binding.cbCompleted.setChecked(schedule.isCompleted());

            updateTextStyles(schedule.isCompleted());

            binding.cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                schedule.setCompleted(isChecked);
                updateTextStyles(isChecked);
                listener.onScheduleCheckChanged(schedule, isChecked);
            });

            itemView.setOnClickListener(v -> listener.onScheduleClick(schedule, binding.cardSchedule));
            itemView.setOnLongClickListener(v -> {
                listener.onScheduleLongClick(schedule);
                return true;
            });
        }

        private void updateTextStyles(boolean isCompleted) {
            if (isCompleted) {
                binding.tvTitle.setPaintFlags(binding.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                binding.tvTitle.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.completed_gray));
            } else {
                binding.tvTitle.setPaintFlags(binding.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                binding.tvTitle.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_primary));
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
