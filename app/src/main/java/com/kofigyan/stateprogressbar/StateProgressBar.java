package com.kofigyan.stateprogressbar;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

import com.freshfastfood.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Compact replacement for the JCenter StateProgressBar used by order details.
 */
public class StateProgressBar extends View {

    public enum StateNumber {
        ONE(1), TWO(2), THREE(3), FOUR(4), FIVE(5);

        private final int value;

        StateNumber(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint descPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Rect textBounds = new Rect();
    private final Path arrowPath = new Path();

    private int maxState = 3;
    private int currentState = 2;
    private int backgroundColor = 0xFFBDBDBD;
    private int foregroundColor = 0xFF2E9B45;
    private int currentColor = 0xFF2F5FCE;
    private int numberBgColor = 0xFF808080;
    private int numberFgColor = 0xFFFFFFFF;
    private int currentDescColor = 0xFF2F5FCE;
    private int descColor = 0xFF808080;
    private boolean checkCompleted = true;
    private List<String> descriptions = new ArrayList<>();

    public StateProgressBar(Context context) {
        this(context, null);
    }

    public StateProgressBar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public StateProgressBar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        textPaint.setTextSize(11 * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
        descPaint.setTextSize(11 * density);
        descPaint.setTextAlign(Paint.Align.LEFT);
        linePaint.setStrokeWidth(2.5f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStyle(Paint.Style.STROKE);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.StateProgressBar);
            backgroundColor = a.getColor(R.styleable.StateProgressBar_spb_stateBackgroundColor, backgroundColor);
            foregroundColor = a.getColor(R.styleable.StateProgressBar_spb_stateForegroundColor, foregroundColor);
            numberBgColor = a.getColor(R.styleable.StateProgressBar_spb_stateNumberBackgroundColor, numberBgColor);
            numberFgColor = a.getColor(R.styleable.StateProgressBar_spb_stateNumberForegroundColor, numberFgColor);
            currentDescColor = a.getColor(R.styleable.StateProgressBar_spb_currentStateDescriptionColor, currentDescColor);
            descColor = a.getColor(R.styleable.StateProgressBar_spb_stateDescriptionColor, descColor);
            maxState = a.getInt(R.styleable.StateProgressBar_spb_maxStateNumber, maxState);
            currentState = a.getInt(R.styleable.StateProgressBar_spb_currentStateNumber, currentState);
            checkCompleted = a.getBoolean(R.styleable.StateProgressBar_spb_checkStateCompleted, checkCompleted);
            float descSize = a.getDimension(R.styleable.StateProgressBar_spb_stateDescriptionSize, descPaint.getTextSize());
            float numberSize = a.getDimension(R.styleable.StateProgressBar_spb_stateTextSize, textPaint.getTextSize());
            descPaint.setTextSize(descSize);
            textPaint.setTextSize(numberSize);
            a.recycle();
        }
    }

    public void setStateDescriptionData(String[] data) {
        descriptions = data == null ? new ArrayList<>() : Arrays.asList(data);
        requestLayout();
        invalidate();
    }

    public void setStateDescriptionData(ArrayList<String> data) {
        descriptions = data == null ? new ArrayList<>() : new ArrayList<>(data);
        requestLayout();
        invalidate();
    }

    public void checkStateCompleted(boolean check) {
        checkCompleted = check;
        invalidate();
    }

    public void setCurrentStateNumber(StateNumber stateNumber) {
        if (stateNumber != null) {
            currentState = stateNumber.getValue();
            invalidate();
        }
    }

    public void setMaxStateNumber(StateNumber stateNumber) {
        if (stateNumber != null) {
            maxState = stateNumber.getValue();
            requestLayout();
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        float radius = 13 * density;
        float labelSpace = descPaint.getTextSize() * 2.3f + 14 * density;
        int desired = Math.round(getPaddingTop() + getPaddingBottom() + radius * 2 + labelSpace);
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) {
            width = Math.round(240 * density);
        }
        setMeasuredDimension(width, resolveSize(desired, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (maxState <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float radius = 13 * density;
        float currentRadius = 15 * density;
        float top = getPaddingTop() + currentRadius;
        float usableWidth = getWidth() - getPaddingLeft() - getPaddingRight() - currentRadius * 2;
        float gap = maxState == 1 ? 0 : usableWidth / (maxState - 1);
        float startX = getPaddingLeft() + currentRadius;
        float labelWidth = maxState == 1 ? usableWidth : Math.max(gap - 4 * density, 48 * density);

        for (int i = 0; i < maxState - 1; i++) {
            boolean done = (i + 1) < currentState;
            drawArrow(canvas, startX + i * gap, startX + (i + 1) * gap, top, radius, density, done);
        }

        for (int i = 0; i < maxState; i++) {
            float cx = startX + i * gap;
            boolean current = (i + 1) == currentState;
            boolean done = (i + 1) < currentState || (current && i + 1 == maxState);
            float r = current ? currentRadius : radius;
            circlePaint.setColor(done ? foregroundColor : (current ? currentColor : backgroundColor));
            canvas.drawCircle(cx, top, r, circlePaint);
            textPaint.setColor(done || current ? numberFgColor : numberBgColor);
            String label = (checkCompleted && done) ? "✓" : String.valueOf(i + 1);
            textPaint.getTextBounds(label, 0, label.length(), textBounds);
            canvas.drawText(label, cx, top - textBounds.exactCenterY(), textPaint);
            if (i < descriptions.size()) {
                descPaint.setColor(current ? currentDescColor : (done ? foregroundColor : descColor));
                descPaint.setFakeBoldText(current);
                drawLabel(canvas, descriptions.get(i), cx, top + currentRadius + 8 * density, labelWidth);
            }
        }
    }

    private void drawArrow(Canvas canvas, float fromX, float toX, float y, float radius, float density, boolean done) {
        int color = done ? foregroundColor : backgroundColor;
        linePaint.setColor(color);
        float inset = radius + 4 * density;
        float left = fromX + inset;
        float arrow = 7 * density;
        float right = toX - inset;
        if (right - left < arrow + 2 * density) {
            return;
        }
        canvas.drawLine(left, y, right - arrow * 0.35f, y, linePaint);
        arrowPath.reset();
        arrowPath.moveTo(right, y);
        arrowPath.lineTo(right - arrow, y - arrow * 0.55f);
        arrowPath.lineTo(right - arrow, y + arrow * 0.55f);
        arrowPath.close();
        circlePaint.setColor(color);
        canvas.drawPath(arrowPath, circlePaint);
    }

    private void drawLabel(Canvas canvas, String text, float cx, float top, float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return;
        }
        StaticLayout layout = StaticLayout.Builder.obtain(text, 0, text.length(), descPaint, Math.round(maxWidth))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setLineSpacing(0, 1f)
                .setIncludePad(false)
                .build();
        canvas.save();
        canvas.translate(cx - maxWidth / 2f, top);
        layout.draw(canvas);
        canvas.restore();
    }
}
