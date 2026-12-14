package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/**
 * VietMap-Live-inspired top-center HUD cluster: dark circular speedometer with perimeter ticks
 * paired cleanly with an overlapping red-ring traffic speed-limit sign (50 / 60 / 80 / --).
 */
public class SpeedSignGaugeView extends View {

    private int speedKmh = 0;
    private int speedLimitKmh = 0; // 0 = unknown ("--")
    private boolean darkTheme = false;

    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dialBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dialRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint speedNumPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint speedUnitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint signBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signRedRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private float lastGradR = -1f;
    private boolean lastDark = false;

    public SpeedSignGaugeView(Context context) {
        super(context);
        init();
    }

    public SpeedSignGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SpeedSignGaugeView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        shadowPaint.setColor(0x45000000);

        dialRimPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        activeArcPaint.setStyle(Paint.Style.STROKE);
        activeArcPaint.setStrokeCap(Paint.Cap.ROUND);

        speedNumPaint.setColor(0xFFFFFFFF);
        speedNumPaint.setTextAlign(Paint.Align.CENTER);
        speedNumPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        speedUnitPaint.setColor(0xCCCBD5E1);
        speedUnitPaint.setTextAlign(Paint.Align.CENTER);
        speedUnitPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        signBgPaint.setStyle(Paint.Style.FILL);
        signBgPaint.setColor(0xFFFFFFFF);

        signRedRimPaint.setStyle(Paint.Style.STROKE);
        signRedRimPaint.setColor(0xFFE11D48);

        signTextPaint.setColor(0xFF111827);
        signTextPaint.setTextAlign(Paint.Align.CENTER);
        signTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
    }

    public void setTelemetry(int speedKmh, int limitKmh, boolean darkTheme) {
        int spd = Math.max(0, Math.min(260, speedKmh));
        int lim = Math.max(0, Math.min(160, limitKmh));
        if (this.speedKmh == spd && this.speedLimitKmh == lim && this.darkTheme == darkTheme) {
            return;
        }
        this.speedKmh = spd;
        this.speedLimitKmh = lim;
        this.darkTheme = darkTheme;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float dialR = Math.min(h * 0.44f, w * 0.44f);
        float dialCx = w * 0.5f;
        float dialCy = h * 0.5f;

        if (Math.abs(lastGradR - dialR) > 0.5f || lastDark != darkTheme) {
            lastGradR = dialR;
            lastDark = darkTheme;
            dialBgPaint.setShader(new RadialGradient(
                    dialCx, dialCy - dialR * 0.2f, dialR * 1.15f,
                    new int[]{0xF22D3748, 0xF51E293B, 0xF80F172A},
                    new float[]{0f, 0.6f, 1f},
                    Shader.TileMode.CLAMP));
        }

        // Speedometer subtle drop shadow & dark metallic circle
        canvas.drawCircle(dialCx, dialCy + 1.8f * d, dialR + 1.5f * d, shadowPaint);
        canvas.drawCircle(dialCx, dialCy, dialR, dialBgPaint);

        dialRimPaint.setStrokeWidth(1.8f * d);
        dialRimPaint.setColor(0x8094A3B8);
        canvas.drawCircle(dialCx, dialCy, dialR - 0.9f * d, dialRimPaint);

        // Perimeter tick marks around 270 deg sweep
        float tickOuter = dialR - 2.6f * d;
        float tickInner = dialR - 5.4f * d;
        tickPaint.setStrokeWidth(1.2f * d);
        for (int i = 0; i <= 18; i++) {
            float deg = 135f + (270f * i / 18f);
            double rad = Math.toRadians(deg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            boolean lit = (speedKmh / 140f) * 18f >= i && speedKmh > 0;
            tickPaint.setColor(lit ? 0xFF38BDF8 : 0x5594A3B8);
            canvas.drawLine(dialCx + tickInner * cos, dialCy + tickInner * sin,
                    dialCx + tickOuter * cos, dialCy + tickOuter * sin, tickPaint);
        }

        if (speedKmh > 0) {
            float arcR = dialR - 4.0f * d;
            arcRect.set(dialCx - arcR, dialCy - arcR, dialCx + arcR, dialCy + arcR);
            float sweep = Math.min(270f, (speedKmh / 140f) * 270f);
            activeArcPaint.setStrokeWidth(2.4f * d);
            activeArcPaint.setColor(0xFF0EA5E9);
            canvas.drawArc(arcRect, 135f, sweep, false, activeArcPaint);
        }

        // Speed text & km/h
        speedNumPaint.setColor(0xFFFFFFFF);
        speedNumPaint.setTextSize(dialR * 0.72f);
        canvas.drawText(String.valueOf(speedKmh), dialCx, dialCy + dialR * 0.14f, speedNumPaint);

        speedUnitPaint.setTextSize(dialR * 0.28f);
        canvas.drawText("km/h", dialCx, dialCy + dialR * 0.48f, speedUnitPaint);
    }
}
