package com.merhold.extensiblepageindicator;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.viewpager.widget.ViewPager;

import com.freshfastfood.R;

/**
 * Minimal ViewPager dots indicator compatible with the original merhold API.
 */
public class ExtensiblePageIndicator extends View implements ViewPager.OnPageChangeListener {

    private final Paint inactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float radius;
    private float padding;
    private int pageCount;
    private int currentPage;
    private float pageOffset;

    public ExtensiblePageIndicator(Context context) {
        this(context, null);
    }

    public ExtensiblePageIndicator(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ExtensiblePageIndicator(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        radius = 6 * density;
        padding = 16 * density;
        inactivePaint.setColor(0xFFCECECE);
        activePaint.setColor(0xFFFFCE33);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ExtensiblePageIndicator);
            radius = a.getDimension(R.styleable.ExtensiblePageIndicator_indicatorRadius, radius);
            padding = a.getDimension(R.styleable.ExtensiblePageIndicator_indicatorPadding, padding);
            inactivePaint.setColor(a.getColor(R.styleable.ExtensiblePageIndicator_indicatorInactiveColor, inactivePaint.getColor()));
            activePaint.setColor(a.getColor(R.styleable.ExtensiblePageIndicator_indicatorActiveColor, activePaint.getColor()));
            a.recycle();
        }
        inactivePaint.setStyle(Paint.Style.FILL);
        activePaint.setStyle(Paint.Style.FILL);
    }

    public void initViewPager(ViewPager viewPager) {
        if (viewPager == null || viewPager.getAdapter() == null) {
            return;
        }
        pageCount = viewPager.getAdapter().getCount();
        currentPage = viewPager.getCurrentItem();
        viewPager.addOnPageChangeListener(this);
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = (int) (pageCount * radius * 2 + Math.max(0, pageCount - 1) * padding + getPaddingLeft() + getPaddingRight());
        int desiredHeight = (int) (radius * 2 + getPaddingTop() + getPaddingBottom());
        setMeasuredDimension(resolveSize(desiredWidth, widthMeasureSpec), resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (pageCount <= 0) {
            return;
        }
        float cy = getHeight() / 2f;
        float startX = getPaddingLeft() + radius;
        for (int i = 0; i < pageCount; i++) {
            float cx = startX + i * (radius * 2 + padding);
            canvas.drawCircle(cx, cy, radius, inactivePaint);
        }
        float activeCx = startX + (currentPage + pageOffset) * (radius * 2 + padding);
        canvas.drawCircle(activeCx, cy, radius, activePaint);
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
        currentPage = position;
        pageOffset = positionOffset;
        invalidate();
    }

    @Override
    public void onPageSelected(int position) {
        currentPage = position;
        pageOffset = 0f;
        invalidate();
    }

    @Override
    public void onPageScrollStateChanged(int state) {
    }
}
