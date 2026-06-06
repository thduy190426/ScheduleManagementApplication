package com.clnl.schedulemanager.adapters;

import android.graphics.Paint;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.models.SubTask;

public class SubTaskAdapter extends ListAdapter<SubTask, SubTaskAdapter.SubTaskViewHolder> {

    private final OnSubTaskDeletedListener deleteListener;
    private OnSubTaskChangedListener changedListener;

    public interface OnSubTaskDeletedListener {
        void onSubTaskDeleted(int position);
    }

    public interface OnSubTaskChangedListener {
        void onSubTaskChanged();
    }

    public SubTaskAdapter(OnSubTaskDeletedListener deleteListener) {
        super(new SubTaskDiffCallback());
        this.deleteListener = deleteListener;
    }

    public void moveItem(int fromPosition, int toPosition) {
        java.util.List<SubTask> list = new java.util.ArrayList<>(getCurrentList());
        java.util.Collections.swap(list, fromPosition, toPosition);
        submitList(list);
    }

    public void setOnSubTaskChangedListener(OnSubTaskChangedListener listener) {
        this.changedListener = listener;
    }

    @NonNull
    @Override
    public SubTaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_subtask_edit, parent, false);
        return new SubTaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SubTaskViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public class SubTaskViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbCompleted;
        EditText etTitle;
        ImageButton btnDelete;
        private final TextWatcher textWatcher;

        public SubTaskViewHolder(@NonNull View itemView) {
            super(itemView);
            cbCompleted = itemView.findViewById(R.id.cbCompleted);
            etTitle = itemView.findViewById(R.id.etSubTaskTitle);
            btnDelete = itemView.findViewById(R.id.btnDelete);

            textWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    int pos = getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION && pos < getItemCount()) {
                        getItem(pos).setTitle(s.toString());
                        if (changedListener != null) changedListener.onSubTaskChanged();
                    }
                }
                @Override
                public void afterTextChanged(Editable s) {}
            };

            cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && pos < getItemCount()) {
                    getItem(pos).setCompleted(isChecked);
                    updateTitleStrikeThrough(isChecked);
                    if (changedListener != null) changedListener.onSubTaskChanged();
                }
            });

            btnDelete.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && deleteListener != null) {
                    deleteListener.onSubTaskDeleted(pos);
                }
            });
        }

        void bind(SubTask subTask) {
            etTitle.removeTextChangedListener(textWatcher);
            etTitle.setText(subTask.getTitle());
            etTitle.addTextChangedListener(textWatcher);
            
            cbCompleted.setOnCheckedChangeListener(null);
            cbCompleted.setChecked(subTask.isCompleted());
            updateTitleStrikeThrough(subTask.isCompleted());
            
            cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && pos < getItemCount()) {
                    getItem(pos).setCompleted(isChecked);
                    updateTitleStrikeThrough(isChecked);
                    if (changedListener != null) changedListener.onSubTaskChanged();
                }
            });
        }

        private void updateTitleStrikeThrough(boolean isCompleted) {
            if (isCompleted) {
                etTitle.setPaintFlags(etTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                etTitle.setAlpha(0.6f);
            } else {
                etTitle.setPaintFlags(etTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                etTitle.setAlpha(1.0f);
            }
        }
    }

    private static class SubTaskDiffCallback extends DiffUtil.ItemCallback<SubTask> {
        @Override
        public boolean areItemsTheSame(@NonNull SubTask oldItem, @NonNull SubTask newItem) {
            return oldItem.getId() == newItem.getId() || 
                   (oldItem.getId() == 0 && newItem.getId() == 0 && java.util.Objects.equals(oldItem.getTitle(), newItem.getTitle()));
        }
        @Override
        public boolean areContentsTheSame(@NonNull SubTask oldItem, @NonNull SubTask newItem) {
            return oldItem.equals(newItem);
        }
    }
}
