package com.clnl.schedulemanager.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.clnl.schedulemanager.databinding.ItemTimeAllocationBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TimeAllocationAdapter extends RecyclerView.Adapter<TimeAllocationAdapter.ViewHolder> {

    private List<TimeAllocationItem> items = new ArrayList<>();

    public void setItems(List<TimeAllocationItem> items) {
        this.items = (items != null) ? items : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTimeAllocationBinding binding = ItemTimeAllocationBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTimeAllocationBinding binding;

        public ViewHolder(ItemTimeAllocationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(TimeAllocationItem item) {
            binding.tvCategoryName.setText(item.categoryName);
            
            int hours = item.totalMinutes / 60;
            int mins = item.totalMinutes % 60;
            String timeText;
            if (hours > 0) {
                timeText = String.format(Locale.getDefault(), "%dh %dm", hours, mins);
            } else {
                timeText = String.format(Locale.getDefault(), "%dm", mins);
            }
            binding.tvTimeSpent.setText(timeText);
            
            binding.tvPercentage.setText(String.format(Locale.getDefault(), "%.1f%%", item.percentage));
            
            binding.progressBar.setProgress((int) item.percentage);
            
            int color;
            if (item.colorResId != 0) {
                try {
                    color = ContextCompat.getColor(itemView.getContext(), item.colorResId);
                } catch (android.content.res.Resources.NotFoundException e) {
                    color = android.graphics.Color.GRAY;
                }
            } else {
                color = android.graphics.Color.GRAY;
            }
            binding.colorIndicator.setBackgroundColor(color);
            binding.progressBar.setProgressTintList(
                android.content.res.ColorStateList.valueOf(color));
        }
    }

    public static class TimeAllocationItem {
        public String categoryName;
        public int totalMinutes;
        public double percentage;
        public int colorResId;

        public TimeAllocationItem(String categoryName, int totalMinutes, double percentage, int colorResId) {
            this.categoryName = categoryName;
            this.totalMinutes = totalMinutes;
            this.percentage = percentage;
            this.colorResId = colorResId;
        }
    }
}
