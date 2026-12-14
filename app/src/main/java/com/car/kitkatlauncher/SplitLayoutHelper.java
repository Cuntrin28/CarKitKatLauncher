package com.car.kitkatlauncher;

import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/**
 * Shared drag-resize and sizing logic for the customizable CarPlay layout dividers:
 * 1) Left dock width resize handle
 * 2) Horizontal split between main left card and right widgets column
 * 3) Vertical split between top-right card and bottom-right card
 */
public final class SplitLayoutHelper {

    public static final String KEY_SPLIT_LEFT_RATIO = "split_left_panel_ratio_v1";
    public static final String KEY_SPLIT_RIGHT_TOP_RATIO = "split_right_top_ratio_v1";

    public static final float DEFAULT_LEFT_RATIO = 0.68f;
    public static final float MIN_LEFT_RATIO = 0.48f;
    public static final float MAX_LEFT_RATIO = 0.74f;

    public static final float DEFAULT_RIGHT_TOP_RATIO = 0.41f;
    public static final float MIN_RIGHT_TOP_RATIO = 0.34f;
    public static final float MAX_RIGHT_TOP_RATIO = 0.56f;

    private static final int GRIP_IDLE_COLOR = 0x45FFFFFF;
    private static final int GRIP_ACTIVE_COLOR = 0xFF0A84FF;

    public static final class DockMetrics {
        public final int dockWidthPx;
        public final int iconBoxPx;
        public final int homeBoxPx;
        public final int iconGapPx;
        public final int iconPadPx;
        public final int homePadPx;
        public final int iconDrawableDp;
        public final float clockSp;

        DockMetrics(int dockWidthPx, int iconBoxPx, int homeBoxPx,
                    int iconGapPx, int iconPadPx, int homePadPx,
                    int iconDrawableDp, float clockSp) {
            this.dockWidthPx = dockWidthPx;
            this.iconBoxPx = iconBoxPx;
            this.homeBoxPx = homeBoxPx;
            this.iconGapPx = iconGapPx;
            this.iconPadPx = iconPadPx;
            this.homePadPx = homePadPx;
            this.iconDrawableDp = iconDrawableDp;
            this.clockSp = clockSp;
        }
    }

    public interface RatioCallback {
        void onRatioChanged(float ratio, boolean committed);
    }

    public interface WidthCallback {
        void onWidthDpChanged(int widthDp, boolean committed);
    }

    private SplitLayoutHelper() {
    }

    public static float clampRatio(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return fallback;
        return Math.max(min, Math.min(max, value));
    }

    public static DockMetrics computeDockMetrics(
            int dockWidthDp, int availHeightPx, float density, int itemCount) {
        float safeDensity = density > 0f ? density : 1.0f;
        int clampedDp = DockCustomizer.clampDockWidthDp(dockWidthDp);
        int widthPx = Math.round(clampedDp * safeDensity);
        int count = Math.max(1, itemCount);

        float widthFactor = (clampedDp - 54f) / (112f - 54f);
        float clockSp = 13.5f + widthFactor * 6.5f;

        float baseBoxDp = Math.max(36f, Math.min(96f, clampedDp - 8f));
        float baseGapDp = count <= 3 ? 10.5f : (count > 5 ? 3.5f : (3.5f + widthFactor * 3.0f));

        int topHeaderPx = Math.round((36f + clockSp) * safeDensity);
        int paddingVPx = Math.round(16f * safeDensity);
        int iconBoxPx = Math.round(baseBoxDp * safeDensity);
        int homeBoxPx = Math.round(Math.min(baseBoxDp * 0.86f, 56f) * safeDensity);
        int gapPx = Math.max(1, Math.round(baseGapDp * safeDensity));

        if (availHeightPx > 0) {
            int maxForItems = availHeightPx - topHeaderPx - paddingVPx - homeBoxPx - Math.round(12f * safeDensity);
            int totalWithBase = count * iconBoxPx + Math.max(0, count - 1) * gapPx;
            if (maxForItems > 0 && totalWithBase > maxForItems) {
                float shrink = (float) maxForItems / (float) Math.max(1, totalWithBase);
                iconBoxPx = Math.max(Math.round(28f * safeDensity), Math.round(iconBoxPx * shrink));
                homeBoxPx = Math.min(iconBoxPx, Math.max(Math.round(30f * safeDensity), Math.round(homeBoxPx * shrink)));
                gapPx = Math.max(1, Math.round(gapPx * shrink));
            }
        }

        int padPx = 0;
        int homePadPx = Math.max(Math.round(4f * safeDensity), Math.round(homeBoxPx * 0.19f));
        int drawableDp = Math.max(32, Math.round(iconBoxPx / safeDensity));
        return new DockMetrics(widthPx, iconBoxPx, homeBoxPx, gapPx, padPx, homePadPx, drawableDp, clockSp);
    }

    public static void applyLinearWeights(View first, View second, float firstRatio) {
        if (first == null || second == null) return;
        float clamped = Math.max(0.15f, Math.min(0.85f, firstRatio));
        ViewGroup.LayoutParams lp1 = first.getLayoutParams();
        ViewGroup.LayoutParams lp2 = second.getLayoutParams();
        if (lp1 instanceof LinearLayout.LayoutParams && lp2 instanceof LinearLayout.LayoutParams) {
            ((LinearLayout.LayoutParams) lp1).weight = clamped * 10f;
            ((LinearLayout.LayoutParams) lp2).weight = (1f - clamped) * 10f;
            first.setLayoutParams(lp1);
            second.setLayoutParams(lp2);
        }
    }

    public static float loadSavedRatio(SharedPreferences prefs, String key, float fallback, float min, float max) {
        if (prefs == null) return fallback;
        return clampRatio(prefs.getFloat(key, fallback), min, max, fallback);
    }

    public static void saveRatio(SharedPreferences prefs, String key, float ratio) {
        if (prefs == null) return;
        prefs.edit().putFloat(key, ratio).apply();
    }

    public static void attachWeightDragHandle(
            final FrameLayout handleContainer,
            final View container,
            final View firstPane,
            final View secondPane,
            final boolean horizontal,
            final float minRatio,
            final float maxRatio,
            final float defaultRatio,
            final RatioCallback callback) {
        if (handleContainer == null || container == null || firstPane == null || secondPane == null) return;

        final GradientDrawable gripDrawable = installGripPill(handleContainer, horizontal);
        final GestureDetector detector = new GestureDetector(handleContainer.getContext(),
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        applyLinearWeights(firstPane, secondPane, defaultRatio);
                        if (callback != null) callback.onRatioChanged(defaultRatio, true);
                        return true;
                    }
                });

        final float[] dragState = new float[2]; // [0]=startRaw, [1]=startRatio
        handleContainer.setOnTouchListener((v, event) -> {
            detector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    dragState[0] = horizontal ? event.getRawX() : event.getRawY();
                    dragState[1] = readCurrentRatio(firstPane, secondPane, defaultRatio);
                    gripDrawable.setColor(GRIP_ACTIVE_COLOR);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    int span = horizontal
                            ? Math.max(1, container.getWidth() - handleContainer.getWidth())
                            : Math.max(1, container.getHeight() - handleContainer.getHeight());
                    float now = horizontal ? event.getRawX() : event.getRawY();
                    float deltaRatio = (now - dragState[0]) / span;
                    float next = clampRatio(dragState[1] + deltaRatio, minRatio, maxRatio, defaultRatio);
                    applyLinearWeights(firstPane, secondPane, next);
                    if (callback != null) callback.onRatioChanged(next, false);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    gripDrawable.setColor(GRIP_IDLE_COLOR);
                    float current = readCurrentRatio(firstPane, secondPane, defaultRatio);
                    if (callback != null) callback.onRatioChanged(current, true);
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                default:
                    return false;
            }
        });
    }

    public static void attachDockWidthDragHandle(
            final FrameLayout handleContainer,
            final View dockView,
            final WidthCallback callback) {
        if (handleContainer == null || dockView == null) return;
        final float density = handleContainer.getResources().getDisplayMetrics().density;
        final GradientDrawable gripDrawable = installGripPill(handleContainer, true);
        gripDrawable.setColor(0x00FFFFFF);

        final GestureDetector detector = new GestureDetector(handleContainer.getContext(),
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        if (callback != null) {
                            callback.onWidthDpChanged(DockCustomizer.DEFAULT_DOCK_WIDTH_DP, true);
                        }
                        return true;
                    }
                });

        final float[] dragState = new float[2]; // [0]=startRawX, [1]=startWidthDp
        handleContainer.setOnTouchListener((v, event) -> {
            detector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    dragState[0] = event.getRawX();
                    dragState[1] = density > 0f ? (dockView.getWidth() / density) : DockCustomizer.DEFAULT_DOCK_WIDTH_DP;
                    gripDrawable.setColor(GRIP_ACTIVE_COLOR);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dxDp = (event.getRawX() - dragState[0]) / Math.max(1f, density);
                    int nextDp = DockCustomizer.clampDockWidthDp(Math.round(dragState[1] + dxDp));
                    if (callback != null) callback.onWidthDpChanged(nextDp, false);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    gripDrawable.setColor(0x00FFFFFF);
                    float dxDp = (event.getRawX() - dragState[0]) / Math.max(1f, density);
                    int finalDp = DockCustomizer.clampDockWidthDp(Math.round(dragState[1] + dxDp));
                    if (callback != null) callback.onWidthDpChanged(finalDp, true);
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                }
                default:
                    return false;
            }
        });
    }

    private static float readCurrentRatio(View firstPane, View secondPane, float fallback) {
        ViewGroup.LayoutParams lp1 = firstPane.getLayoutParams();
        ViewGroup.LayoutParams lp2 = secondPane.getLayoutParams();
        if (lp1 instanceof LinearLayout.LayoutParams && lp2 instanceof LinearLayout.LayoutParams) {
            float w1 = ((LinearLayout.LayoutParams) lp1).weight;
            float w2 = ((LinearLayout.LayoutParams) lp2).weight;
            if (w1 + w2 > 0.01f) {
                return w1 / (w1 + w2);
            }
        }
        return fallback;
    }

    private static GradientDrawable installGripPill(FrameLayout host, boolean verticalLine) {
        host.removeAllViews();
        float d = host.getResources().getDisplayMetrics().density;
        int w = Math.max(2, Math.round((verticalLine ? 3f : 36f) * d));
        int h = Math.max(2, Math.round((verticalLine ? 36f : 3f) * d));

        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(99f * d);
        gd.setColor(GRIP_IDLE_COLOR);

        View pill = new View(host.getContext());
        pill.setBackgroundDrawable(gd);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.CENTER);
        host.addView(pill, lp);
        return gd;
    }
}
