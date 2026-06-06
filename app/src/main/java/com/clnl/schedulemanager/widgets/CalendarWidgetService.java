package com.clnl.schedulemanager.widgets;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import com.clnl.schedulemanager.R;
import com.clnl.schedulemanager.database.DatabaseHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CalendarWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new CalendarRemoteViewsFactory(this.getApplicationContext());
    }

    class CalendarRemoteViewsFactory implements RemoteViewsFactory {
        private Context context;
        private List<String> days = new ArrayList<>();
        private List<String> datesWithSchedules = new ArrayList<>();
        private int currentDay;
        private int currentMonth; 
        private int currentYear;

        public CalendarRemoteViewsFactory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            days.clear();
            com.clnl.schedulemanager.utils.PreferenceManager prefManager = new com.clnl.schedulemanager.utils.PreferenceManager(context);
            java.util.TimeZone tz = prefManager.getActualTimeZone();
            Calendar cal = Calendar.getInstance(tz);
            currentDay = cal.get(Calendar.DAY_OF_MONTH);
            currentMonth = cal.get(Calendar.MONTH);
            currentYear = cal.get(Calendar.YEAR);
            
            cal.set(Calendar.DAY_OF_MONTH, 1);
            int monthStartingDay = cal.get(Calendar.DAY_OF_WEEK) - 1; 
            int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

            for (int i = 0; i < monthStartingDay; i++) {
                days.add("");
            }

            for (int i = 1; i <= daysInMonth; i++) {
                days.add(String.valueOf(i));
            }

            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            datesWithSchedules = dbHelper.getDatesWithSchedules();
        }

        @Override
        public void onDestroy() {
            days.clear();
        }

        @Override
        public int getCount() {
            return days.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position >= days.size()) return null;

            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar_item);
            String day = days.get(position);
            views.setTextViewText(R.id.calendar_day_text, day);

            if (day != null && !day.isEmpty()) {
                int dayInt = Integer.parseInt(day);
                
                if (dayInt == currentDay) {
                    views.setTextColor(R.id.calendar_day_text, Color.WHITE);
                    views.setInt(R.id.calendar_day_text, "setBackgroundResource", R.drawable.bg_selected_icon);
                } else {
                    int textColor = context.getResources().getColor(R.color.text_primary, null);
                    views.setTextColor(R.id.calendar_day_text, textColor);
                    views.setInt(R.id.calendar_day_text, "setBackgroundColor", Color.TRANSPARENT);
                }
                
                String dateStr = String.format(java.util.Locale.US, "%04d-%02d-%02d", 
                        currentYear, currentMonth + 1, dayInt);
                
                if (datesWithSchedules != null && datesWithSchedules.contains(dateStr)) {
                    views.setViewVisibility(R.id.calendar_dot_indicator, View.VISIBLE);
                    if (dayInt == currentDay) {
                        views.setImageViewResource(R.id.calendar_dot_indicator, R.drawable.ic_dot_white);
                    } else {
                        views.setImageViewResource(R.id.calendar_dot_indicator, R.drawable.ic_dot);
                    }
                } else {
                    views.setViewVisibility(R.id.calendar_dot_indicator, View.GONE);
                }
            } else {
                views.setTextViewText(R.id.calendar_day_text, "");
                views.setViewVisibility(R.id.calendar_dot_indicator, View.GONE);
                views.setInt(R.id.calendar_day_text, "setBackgroundColor", Color.TRANSPARENT);
            }

            return views;
        }

        @Override
        public RemoteViews getLoadingView() {
            return new RemoteViews(context.getPackageName(), R.layout.widget_calendar_item);
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
