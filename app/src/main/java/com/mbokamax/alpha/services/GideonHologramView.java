package com.mbokamax.alpha.services;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;

public class GideonHologramView extends View {

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float phase = 0f;

    public GideonHologramView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        corePaint.setColor(Color.parseColor("#00F0FF"));
        corePaint.setStyle(Paint.Style.STROKE);
        corePaint.setStrokeWidth(4f);

        ringPaint.setColor(Color.parseColor("#5500F0FF"));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float maxR = Math.min(cx, cy) - 10f;

        if (maxR > 10f) {
            float pulse = (float) Math.sin(phase) * 8f;
            canvas.drawCircle(cx, cy, maxR * 0.45f + pulse, corePaint);
            canvas.drawCircle(cx, cy, maxR * 0.75f - pulse * 0.5f, ringPaint);
            canvas.drawLine(cx - maxR, cy, cx + maxR, cy, ringPaint);
            canvas.drawLine(cx, cy - maxR, cx, cy + maxR, ringPaint);
        }

        phase += 0.08f;
        postInvalidateDelayed(30);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(null);
        super.onDetachedFromWindow();
    }
}
