package com.clnl.schedulemanager.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.clnl.schedulemanager.R;

public class TimelineView extends View {

    private Paint linePaint;
    private Paint circlePaint;
    private Paint circleStrokePaint;
    private int circleColor;
    private int circleRadius;
    private boolean isFirst = false;
    private boolean isLast = false;

    public TimelineView(Context context) {
        super(context);
        init(context);
    }

    public TimelineView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public TimelineView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        int lineColor = ContextCompat.getColor(context, R.color.timeline_line);
        circleColor = ContextCompat.getColor(context, R.color.timeline_circle);
        
        circleRadius = (int) (context.getResources().getDisplayMetrics().density * 6);
        int lineWidth = (int) (context.getResources().getDisplayMetrics().density * 2);

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(lineColor);
        linePaint.setStrokeWidth(lineWidth);
        linePaint.setStyle(Paint.Style.STROKE);

        circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circlePaint.setColor(circleColor);
        circlePaint.setStyle(Paint.Style.FILL);

        circleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        circleStrokePaint.setColor(lineColor);
        circleStrokePaint.setStrokeWidth(lineWidth);
        circleStrokePaint.setStyle(Paint.Style.STROKE);
    }

    public void setFirst(boolean first) {
        isFirst = first;
        invalidate();
    }

    public void setLast(boolean last) {
        isLast = last;
        invalidate();
    }

    public void setCircleColor(int color) {
        this.circleColor = color;
        circlePaint.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        int centerX = width / 2;

        if (!isFirst) {
            canvas.drawLine(centerX, 0, centerX, height / 2 - circleRadius, linePaint);
        }

        canvas.drawCircle(centerX, height / 2, circleRadius, circlePaint);
        canvas.drawCircle(centerX, height / 2, circleRadius, circleStrokePaint);

        if (!isLast) {
            canvas.drawLine(centerX, height / 2 + circleRadius, centerX, height, linePaint);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = (int) (getResources().getDisplayMetrics().density * 40);
        
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int width;
        int height;

        if (widthMode == MeasureSpec.EXACTLY) {
            width = widthSize;
        } else if (widthMode == MeasureSpec.AT_MOST) {
            width = Math.min(desiredWidth, widthSize);
        } else {
            width = desiredWidth;
        }

        if (heightMode == MeasureSpec.EXACTLY) {
            height = heightSize;
        } else {
            height = heightSize;
        }

        setMeasuredDimension(width, height);
    }
}
