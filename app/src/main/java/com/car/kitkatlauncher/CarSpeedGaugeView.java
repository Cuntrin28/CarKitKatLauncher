package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/**
 * Circular 270-degree digital speedometer dial with outer glowing cyan-lavender ring,
 * radial tick marks, thick dark inner arc, and crisp white KM/H readout.
 * Compatible down to Android 4.1 (API 16).
 */
public class CarSpeedGaugeView extends View {

    private static final float START_ANGLE_DEG = 135f;
    private static final float SWEEP_ANGLE_DEG = 270f;
    private static final int TICK_COUNT = 28;
    private static final float MAX_SPEED_KMH = 160f;

    private int speedKmh = 0;

    private final Paint outerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeArcGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint speedValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF outerBounds = new RectF();
    private final RectF innerBounds = new RectF();
    private final Matrix sweepMatrix = new Matrix();

    private float cachedW = -1f;
    private float cachedH = -1f;

    public CarSpeedGaugeView(Context context) {
        super(context);
        init();
    }

    public CarSpeedGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CarSpeedGaugeView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        outerGlowPaint.setStyle(Paint.Style.STROKE);
        outerRimPaint.setStyle(Paint.Style.STROKE);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setColor(0x8893AED4);

        innerTrackPaint.setStyle(Paint.Style.STROKE);
        innerTrackPaint.setStrokeCap(Paint.Cap.ROUND);
        innerTrackPaint.setColor(0xFF17294C);

        activeArcGlowPaint.setStyle(Paint.Style.STROKE);
        activeArcGlowPaint.setStrokeCap(Paint.Cap.ROUND);

        activeArcPaint.setStyle(Paint.Style.STROKE);
        activeArcPaint.setStrokeCap(Paint.Cap.ROUND);

        speedValuePaint.setColor(0xFFFFFFFF);
        speedValuePaint.setTextAlign(Paint.Align.CENTER);
        speedValuePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        unitLabelPaint.setColor(0xFFA9C3E3);
        unitLabelPaint.setTextAlign(Paint.Align.CENTER);
        unitLabelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
    }

    public void setSpeed(int speedKmh) {
        int clampedSpeed = Math.max(0, Math.min(260, speedKmh));
        if (this.speedKmh == clampedSpeed) {
            return;
        }
        this.speedKmh = clampedSpeed;
        invalidate();
    }

    private void ensureShaders(float cx, float cy, float outerR, float innerR) {
        if (cachedW == cx && cachedH == cy) {
            return;
        }
        cachedW = cx;
        cachedH = cy;

        LinearGradient rimShader = new LinearGradient(
                cx - outerR, cy - outerR, cx + outerR, cy + outerR,
                new int[]{0xFF28C6FF, 0xFF4789E8, 0xFF7B6DF6},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP);
        outerRimPaint.setShader(rimShader);
        outerGlowPaint.setShader(rimShader);

        SweepGradient arcSweep = new SweepGradient(
                cx, cy,
                new int[]{0xFF00D8FF, 0xFF2B8EFF, 0xFF7B6CFF, 0xFF00D8FF},
                new float[]{0f, 0.38f, 0.78f, 1f});
        sweepMatrix.setRotate(90f, cx, cy);
        arcSweep.setLocalMatrix(sweepMatrix);
        activeArcPaint.setShader(arcSweep);
        activeArcGlowPaint.setShader(arcSweep);
        activeArcGlowPaint.setAlpha(72);
        if (innerR <= 0f) {
            cachedW = -1f;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float availW = getWidth() - getPaddingLeft() - getPaddingRight();
        float availH = getHeight() - getPaddingTop() - getPaddingBottom();
        if (availW <= 12f || availH <= 12f) return;

        float cx = getPaddingLeft() + availW * 0.5f;
        float cy = getPaddingTop() + availH * 0.5f;
        float radius = Math.min(availW, availH) * 0.465f;

        float outerStroke = Math.max(1.4f, radius * 0.026f);
        float outerR = radius - outerStroke * 1.4f;
        float innerR = radius * 0.79f;
        float innerStroke = Math.max(3.2f, radius * 0.056f);

        ensureShaders(cx, cy, outerR, innerR);

        outerBounds.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        outerGlowPaint.setStrokeWidth(outerStroke * 3.0f);
        outerGlowPaint.setAlpha(55);
        canvas.drawOval(outerBounds, outerGlowPaint);

        outerRimPaint.setStrokeWidth(outerStroke);
        outerRimPaint.setAlpha(215);
        canvas.drawOval(outerBounds, outerRimPaint);

        float tickOuterR = outerR - outerStroke * 1.8f;
        float tickLenMinor = radius * 0.068f;
        float tickLenMajor = radius * 0.095f;
        tickPaint.setStrokeWidth(Math.max(1.2f, radius * 0.020f));
        float progressFraction = Math.min(1f, speedKmh / MAX_SPEED_KMH);
        float progressAngle = START_ANGLE_DEG + SWEEP_ANGLE_DEG * progressFraction;

        for (int i = 0; i <= TICK_COUNT; i++) {
            float angleDeg = START_ANGLE_DEG + (SWEEP_ANGLE_DEG * i) / TICK_COUNT;
            double rad = Math.toRadians(angleDeg);
            boolean major = (i % 4) == 0;
            float len = major ? tickLenMajor : tickLenMinor;
            float innerTickR = tickOuterR - len;
            if (speedKmh > 0 && angleDeg <= progressAngle + 0.5f) {
                tickPaint.setColor(0xCC4AD8FF);
            } else {
                tickPaint.setColor(major ? 0xAA9DB8DC : 0x7789A4C9);
            }
            float x1 = cx + (float) Math.cos(rad) * tickOuterR;
            float y1 = cy + (float) Math.sin(rad) * tickOuterR;
            float x2 = cx + (float) Math.cos(rad) * innerTickR;
            float y2 = cy + (float) Math.sin(rad) * innerTickR;
            canvas.drawLine(x1, y1, x2, y2, tickPaint);
        }

        innerBounds.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR);
        innerTrackPaint.setStrokeWidth(innerStroke);
        canvas.drawArc(innerBounds, START_ANGLE_DEG, SWEEP_ANGLE_DEG, false, innerTrackPaint);

        if (speedKmh > 0) {
            float sweep = Math.max(4f, SWEEP_ANGLE_DEG * progressFraction);
            activeArcGlowPaint.setStrokeWidth(innerStroke * 2.1f);
            canvas.drawArc(innerBounds, START_ANGLE_DEG, sweep, false, activeArcGlowPaint);

            activeArcPaint.setStrokeWidth(innerStroke);
            canvas.drawArc(innerBounds, START_ANGLE_DEG, sweep, false, activeArcPaint);
        }

        String speedStr = String.valueOf(speedKmh);
        float digitScale = speedStr.length() >= 3 ? 0.54f : 0.66f;
        speedValuePaint.setTextSize(Math.max(18f, radius * digitScale));
        Paint.FontMetrics fm = speedValuePaint.getFontMetrics();
        float speedBaselineY = cy - radius * 0.04f - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(speedStr, cx, speedBaselineY, speedValuePaint);

        unitLabelPaint.setTextSize(Math.max(8f, radius * 0.165f));
        float unitY = cy + radius * 0.45f;
        canvas.drawText("K M / H", cx, unitY, unitLabelPaint);
    }
}
