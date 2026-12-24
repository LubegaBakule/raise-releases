package com.example.salestracker;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class DebtorToggle extends View {
    private boolean on = false;
    private float progress = 0f;
    private Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RectF trackRect = new RectF();

    public interface OnChange { void onChanged(boolean checked); }
    private OnChange onChange;

    public DebtorToggle(Context ctx) {
        super(ctx);
        thumbPaint.setColor(Color.WHITE);
        thumbPaint.setShadowLayer(2f, 0, 1f, 0x33000000);
        setLayerType(LAYER_TYPE_SOFTWARE, null); // enable shadow
        setOnClickListener(v -> {
            setOn(!on);
            if (onChange != null) onChange.onChanged(on);
        });
    }

    public void setOnChange(OnChange cb) { this.onChange = cb; }

    public void setOn(boolean value) {
        if (on == value) return;
        on = value;
        ValueAnimator a = ValueAnimator.ofFloat(progress, on ? 1f : 0f);
        a.setDuration(180);
        a.addUpdateListener(anim -> {
            progress = (float) anim.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    public boolean isOn() { return on; }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int h = dp(26);
        int w = dp(46);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float r = h / 2f;

        // Track color: grey when off, red when on
        int offColor = Color.parseColor("#E5E5EA");
        int onColor = Color.parseColor("#D32F2F");
        int trackColor = blend(offColor, onColor, progress);
        trackPaint.setColor(trackColor);

        trackRect.set(0, 0, w, h);
        canvas.drawRoundRect(trackRect, r, r, trackPaint);

        // Thumb
        float thumbR = r - dp(3);
        float thumbX = progress * (w - 2 * thumbR) + thumbR;
        float thumbY = r;
        canvas.drawCircle(thumbX, thumbY, thumbR, thumbPaint);
    }

    private int blend(int c1, int c2, float t) {
        int a1 = (c1 >> 24) & 0xff, r1 = (c1 >> 16) & 0xff, g1 = (c1 >> 8) & 0xff, b1 = c1 & 0xff;
        int a2 = (c2 >> 24) & 0xff, r2 = (c2 >> 16) & 0xff, g2 = (c2 >> 8) & 0xff, b2 = c2 & 0xff;
        int a = (int)(a1 + (a2 - a1) * t);
        int r = (int)(r1 + (r2 - r1) * t);
        int g = (int)(g1 + (g2 - g1) * t);
        int b = (int)(b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
