package com.clnl.schedulemanager.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.databinding.ItemTimelineBinding;
import com.clnl.schedulemanager.models.Category;
import com.clnl.schedulemanager.models.Priority;
import com.clnl.schedulemanager.models.Schedule;
import com.clnl.schedulemanager.models.Attachment;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TimelineAdapter extends ListAdapter<Schedule, TimelineAdapter.TimelineViewHolder> {

    private final OnTimelineItemClickListener listener;
    private final Context context;

    public interface OnTimelineItemClickListener {
        void onItemClick(Schedule schedule, View view);
        void onItemLongClick(Schedule schedule);
    }

    public TimelineAdapter(Context context, OnTimelineItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.context = context;
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Schedule> DIFF_CALLBACK = new DiffUtil.ItemCallback<Schedule>() {
        @Override
        public boolean areItemsTheSame(@NonNull Schedule oldItem, @NonNull Schedule newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Schedule oldItem, @NonNull Schedule newItem) {
            return oldItem.getTitle().equals(newItem.getTitle()) &&
                   oldItem.getStartTime().equals(newItem.getStartTime()) &&
                   oldItem.isCompleted() == newItem.isCompleted();
        }
    };

    @NonNull
    @Override
    public TimelineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTimelineBinding binding = ItemTimelineBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TimelineViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TimelineViewHolder holder, int position) {
        Schedule schedule = getItem(position);
        holder.bind(schedule, position == 0, position == getItemCount() - 1);
    }

    class TimelineViewHolder extends RecyclerView.ViewHolder {
        private final ItemTimelineBinding binding;

        TimelineViewHolder(ItemTimelineBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Schedule schedule, boolean isFirst, boolean isLast) {
            binding.tvTitle.setText(schedule.getTitle());
            
            if (schedule.getDescription() != null && !schedule.getDescription().isEmpty()) {
                binding.tvDescription.setText(schedule.getDescription());
                binding.tvDescription.setVisibility(View.VISIBLE);
            } else {
                binding.tvDescription.setVisibility(View.GONE);
            }

            String timeText = formatTime(schedule.getStartTime());
            if (schedule.getEndTime() != null && !schedule.getEndTime().isEmpty()) {
                timeText += " - " + formatTime(schedule.getEndTime());
            }
            binding.tvTime.setText(timeText);

            binding.tvCategory.setText(Category.getDisplayName(context, schedule.getCategory()));
            
            int categoryColor = Category.getColor(context, schedule.getCategory());
            binding.categoryIndicator.setBackgroundColor(categoryColor);
            binding.timelineView.setCircleColor(categoryColor);

            int priorityIcon = Priority.getIcon(schedule.getPriority());
            if (priorityIcon != 0) {
                binding.ivPriority.setImageResource(priorityIcon);
                binding.ivPriority.setVisibility(View.VISIBLE);
            } else {
                binding.ivPriority.setVisibility(View.GONE);
            }

            boolean hasAttachment = false;
            String imagePath = null;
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
            binding.tvSpecialDay.setVisibility(schedule.isSpecialDay() ? View.VISIBLE : View.GONE);
            
            if (imagePath != null) {
                binding.ivThumbnail.setVisibility(View.VISIBLE);
                Glide.with(context)
                        .load(imagePath)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .override(100, 100)
                        .placeholder(R.drawable.bg_category_chip)
                        .into(binding.ivThumbnail);
            } else {
                binding.ivThumbnail.setVisibility(View.GONE);
            }

            if (schedule.isCompleted()) {
                binding.tvTitle.setAlpha(0.6f);
                binding.tvDescription.setAlpha(0.6f);
                binding.tvTime.setAlpha(0.6f);
                binding.ivCompleted.setVisibility(View.VISIBLE);
            } else {
                binding.tvTitle.setAlpha(1.0f);
                binding.tvDescription.setAlpha(1.0f);
                binding.tvTime.setAlpha(1.0f);
                binding.ivCompleted.setVisibility(View.GONE);
            }

            binding.timelineView.setFirst(isFirst);
            binding.timelineView.setLast(isLast);

            binding.cardView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(schedule, v);
                }
            });

            binding.cardView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onItemLongClick(schedule);
                }
                return true;
            });

            itemView.setTransitionName("schedule_" + schedule.getId());
        }

        private String formatTime(String time) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
                Date date = inputFormat.parse(time);
                return outputFormat.format(date);
            } catch (Exception e) {
                return time;
            }
        }
    }
}
