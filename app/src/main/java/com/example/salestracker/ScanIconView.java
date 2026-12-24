package com.example.salestracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

public class ScanIconView extends View {
    private Paint paint;

    public ScanIconView(Context ctx) {
        super(ctx);
        paint = new Paint();
        paint.setColor(Color.parseColor("#424242"));
        paint.setAntiAlias(true);
        paint.setStrokeWidth(dp(2.5f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float pad = dp(6);
        float cornerLen = dp(6);

        // Top-left corner
        Path tl = new Path();
        tl.moveTo(pad, pad + cornerLen);
        tl.lineTo(pad, pad);
        tl.lineTo(pad + cornerLen, pad);
        canvas.drawPath(tl, paint);

        // Top-right
        Path tr = new Path();
        tr.moveTo(w - pad - cornerLen, pad);
        tr.lineTo(w - pad, pad);
        tr.lineTo(w - pad, pad + cornerLen);
        canvas.drawPath(tr, paint);

        // Bottom-left
        Path bl = new Path();
        bl.moveTo(pad, h - pad - cornerLen);
        bl.lineTo(pad, h - pad);
        bl.lineTo(pad + cornerLen, h - pad);
        canvas.drawPath(bl, paint);

        // Bottom-right
        Path br = new Path();
        br.moveTo(w - pad - cornerLen, h - pad);
        br.lineTo(w - pad, h - pad);
        br.lineTo(w - pad, h - pad - cornerLen);
        canvas.drawPath(br, paint);

        // Scan line across middle
        Paint linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#424242"));
        linePaint.setAntiAlias(true);
        linePaint.setStrokeWidth(dp(2));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(pad + dp(2), h / 2f, w - pad - dp(2), h / 2f, linePaint);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
