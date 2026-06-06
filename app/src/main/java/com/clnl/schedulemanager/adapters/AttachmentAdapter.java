package com.clnl.schedulemanager.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.models.Attachment;

import java.io.File;

public class AttachmentAdapter extends ListAdapter<Attachment, AttachmentAdapter.ViewHolder> {

    private final OnAttachmentClickListener listener;
    private boolean isEditMode = true;

    public interface OnAttachmentClickListener {
        void onAttachmentClick(Attachment attachment);
        void onRemoveClick(int position);
    }

    public AttachmentAdapter(OnAttachmentClickListener listener) {
        super(new AttachmentDiffCallback());
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setEditMode(boolean editMode) {
        this.isEditMode = editMode;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attachment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Attachment attachment = getItem(position);
        Context context = holder.itemView.getContext();

        String path = attachment.getFilePath();
        File file = new File(path);
        holder.tvFileName.setText(file.getName());

        holder.btnRemove.setVisibility(isEditMode ? View.VISIBLE : View.GONE);

        if ("image".equals(attachment.getFileType())) {
            holder.ivFileType.setVisibility(View.GONE);
            holder.ivThumbnail.setVisibility(View.VISIBLE);
            Glide.with(context)
                    .load(path)
                    .centerCrop()
                    .override(300, 300)
                    .placeholder(R.drawable.ic_category)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.ivThumbnail);
        } else {
            holder.ivThumbnail.setVisibility(View.GONE);
            holder.ivFileType.setVisibility(View.VISIBLE);
            int iconRes;
            if ("pdf".equals(attachment.getFileType())) {
                iconRes = android.R.drawable.ic_menu_agenda; 
            } else if ("audio".equals(attachment.getFileType())) {
                iconRes = android.R.drawable.ic_lock_silent_mode_off;
            } else {
                iconRes = R.drawable.ic_category;
            }
            holder.ivFileType.setImageResource(iconRes);
        }

        holder.itemView.setOnClickListener(v -> listener.onAttachmentClick(attachment));
        holder.btnRemove.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onRemoveClick(pos);
            }
        });
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail, ivFileType;
        TextView tvFileName;
        ImageButton btnRemove;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            ivFileType = itemView.findViewById(R.id.ivFileType);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }

    private static class AttachmentDiffCallback extends DiffUtil.ItemCallback<Attachment> {
        @Override
        public boolean areItemsTheSame(@NonNull Attachment oldItem, @NonNull Attachment newItem) {
            return oldItem.getId() == newItem.getId() || 
                   (oldItem.getId() == 0 && newItem.getId() == 0 && oldItem.getFilePath().equals(newItem.getFilePath()));
        }

        @Override
        public boolean areContentsTheSame(@NonNull Attachment oldItem, @NonNull Attachment newItem) {
            return oldItem.equals(newItem);
        }
    }
}
