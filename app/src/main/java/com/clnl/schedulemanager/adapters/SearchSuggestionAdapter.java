package com.clnl.schedulemanager.adapters;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cursoradapter.widget.CursorAdapter;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.utils.PreferenceManager;

public class SearchSuggestionAdapter extends CursorAdapter {

    private final OnSuggestionDeletedListener deleteListener;

    public interface OnSuggestionDeletedListener {
        void onSuggestionDeleted(String query);
    }

    public SearchSuggestionAdapter(Context context, Cursor c, OnSuggestionDeletedListener deleteListener) {
        super(context, c, 0);
        PreferenceManager preferenceManager = new PreferenceManager(context);
        this.deleteListener = deleteListener;
    }

    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return LayoutInflater.from(context).inflate(R.layout.item_search_suggestion, parent, false);
    }

    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        TextView tvSearchText = view.findViewById(R.id.tvSearchText);
        ImageView ivDelete = view.findViewById(R.id.ivDeleteHistory);
        ImageView ivHistory = view.findViewById(android.R.id.icon1); 
        if (ivHistory == null) {
            ivHistory = view.findViewById(R.id.ivHistoryIcon); 
        }

        int index = cursor.getColumnIndex("history");
        int idIndex = cursor.getColumnIndex("_id");
        
        if (index != -1 && idIndex != -1) {
            String query = cursor.getString(index);
            long id = cursor.getLong(idIndex);
            
            tvSearchText.setText(query);

            if (id == -1) {
                ivDelete.setVisibility(View.GONE);
                if (ivHistory != null) {
                    ivHistory.setImageResource(android.R.drawable.ic_menu_delete);
                }
                tvSearchText.setTextColor(context.getColor(android.R.color.holo_red_dark));
            } else {
                ivDelete.setVisibility(View.VISIBLE);
                if (ivHistory != null) {
                    ivHistory.setImageResource(R.drawable.ic_history);
                }
                tvSearchText.setTextColor(context.getColor(com.google.android.material.R.color.material_on_surface_emphasis_high_type));
                
                ivDelete.setOnClickListener(v -> {
                    if (deleteListener != null) {
                        deleteListener.onSuggestionDeleted(query);
                    }
                });
            }
        }
    }

}
