package com.example.schedulemanager.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;

import com.example.schedulemanager.R;
import com.example.schedulemanager.models.Schedule;

import java.util.List;

public class ExportUtils {

    public static String generateCSV(Context context, List<Schedule> schedules) {
        StringBuilder csv = new StringBuilder();
        csv.append(context.getString(R.string.csv_header_title)).append(",")
           .append(context.getString(R.string.csv_header_date)).append(",")
           .append(context.getString(R.string.csv_header_time)).append(",")
           .append(context.getString(R.string.csv_header_priority)).append(",")
           .append(context.getString(R.string.csv_header_category)).append(",")
           .append(context.getString(R.string.csv_header_status)).append("\n");

        for (Schedule s : schedules) {
            csv.append(escapeCsv(s.getTitle())).append(",")
               .append(s.getDate()).append(",")
               .append(s.getStartTime()).append(" - ").append(s.getEndTime()).append(",")
               .append(context.getString(s.getPriority().getLabelResId())).append(",")
               .append(s.getCategory() != null ? context.getString(s.getCategory().getLabelResId()) : "")
               .append(s.getCustomCategory() != null ? " (" + s.getCustomCategory() + ")" : "").append(",")
               .append(s.isCompleted() ? context.getString(R.string.status_completed) : context.getString(R.string.status_pending))
               .append("\n");
        }
        return csv.toString();
    }

    private static String escapeCsv(String text) {
        if (text == null) return "";
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    public static PdfDocument generatePDF(Context context, List<Schedule> schedules) {
        PdfDocument document = new PdfDocument();
        int pageNumber = 1;
        int itemsPerPage = 25;
        
        for (int i = 0; i < schedules.size(); i += itemsPerPage) {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            Canvas canvas = page.getCanvas();
            Paint paint = new Paint();
            
            paint.setTextSize(18f);
            paint.setFakeBoldText(true);
            canvas.drawText(context.getString(R.string.export_title), 40, 50, paint);
            
            paint.setTextSize(12f);
            paint.setFakeBoldText(false);
            paint.setColor(Color.GRAY);
            canvas.drawText("Generated on: " + DateTimeUtils.getCurrentDateTime(context), 40, 70, paint);
            
            paint.setColor(Color.BLACK);
            paint.setStrokeWidth(1f);
            canvas.drawLine(40, 80, 555, 80, paint);
            
            int y = 110;
            int limit = Math.min(i + itemsPerPage, schedules.size());
            for (int j = i; j < limit; j++) {
                Schedule s = schedules.get(j);
                
                paint.setFakeBoldText(true);
                canvas.drawText(s.getTitle(), 40, y, paint);
                
                paint.setFakeBoldText(false);
                paint.setTextSize(10f);
                String details = s.getDate() + " | " + s.getStartTime() + " - " + s.getEndTime() + " | " + 
                                context.getString(s.getPriority().getLabelResId());
                canvas.drawText(details, 40, y + 15, paint);
                
                String status = s.isCompleted() ? context.getString(R.string.status_completed) : context.getString(R.string.status_pending);
                paint.setColor(s.isCompleted() ? Color.GREEN : Color.RED);
                canvas.drawText(status, 500, y, paint);
                
                paint.setColor(Color.BLACK);
                y += 40;
            }
            
            document.finishPage(page);
        }
        
        if (schedules.isEmpty()) {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            page.getCanvas().drawText("No schedules to export", 40, 50, new Paint());
            document.finishPage(page);
        }
        
        return document;
    }
}
