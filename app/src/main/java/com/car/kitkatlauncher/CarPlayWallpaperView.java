package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;

/**
 * Renders 11 smooth iOS CarPlay wallpapers (9 silk gradients + 2 bundled iOS 26 silk images),
 * each supporting a Vibrant (left preview half) and Deep Dark (right preview half) tone.
 */
public class CarPlayWallpaperView extends View {

    public static final int THEME_IOS_SUNSET_CORAL = 0;
    public static final int THEME_IOS_AURORA_RAINBOW = 1;
    public static final int THEME_IOS_AMBER_NEBULA = 2;
    public static final int THEME_IOS_CRIMSON_SILK = 3;
    public static final int THEME_IOS_OCEAN_AZURE = 4;
    public static final int THEME_IOS_SILVER_GRAPHITE = 5;
    public static final int THEME_IOS_CORAL_TEAL = 6;
    public static final int THEME_IOS_VIOLET_LIME = 7;
    public static final int THEME_IOS_CHAMPAGNE_DUSK = 8;
    public static final int THEME_IOS26_SUNSET_RIBBON = 9;
    public static final int THEME_IOS26_OCEAN_SWIRL = 10;
    public static final int THEME_IOS18_AURORA = THEME_IOS_AURORA_RAINBOW;
    public static final int THEME_COUNT = 11;

    private static final class Palette {
        final String name;
        // [0..2]: foundation gradient, [3..5]: layered curved swells, [6]: sheen highlight
        final int[] vibrant;
        final int[] dark;

        Palette(String name, int[] vibrant, int[] dark) {
            this.name = name;
            this.vibrant = vibrant;
            this.dark = dark;
        }
    }

    private static final Palette[] PALETTES = new Palette[]{
            new Palette("Hoàng hôn San hô",
                    new int[]{0xFFD9381E, 0xFFE84A5F, 0xFF5B1B68, 0xFFFB923C, 0xFFE11D48, 0xFF7C3AED, 0x55FDE047},
                    new int[]{0xFF280B10, 0xFF44132B, 0xFF13061A, 0xFFA2281D, 0xFF7E1538, 0xFF3E1866, 0x35FB7185}),
            new Palette("Aurora Cầu vồng",
                    new int[]{0xFF0E7490, 0xFF0284C7, 0xFF1E3A8A, 0xFFEAB308, 0xFF22D3EE, 0xFF2563EB, 0x5067E8F9},
                    new int[]{0xFF061523, 0xFF0A243C, 0xFF050A18, 0xFF854D0E, 0xFF0891B2, 0xFF1D4ED8, 0x3838BDF8}),
            new Palette("Tinh vân Khói cam",
                    new int[]{0xFF23323C, 0xFF3B2E37, 0xFF120B12, 0xFFF59E0B, 0xFF0D9488, 0xFFDC2626, 0x45FDBA74},
                    new int[]{0xFF0B1116, 0xFF171319, 0xFF060508, 0xFFB45309, 0xFF115E59, 0xFF7F1D1D, 0x30F59E0B}),
            new Palette("Đỏ Nhung CarPlay",
                    new int[]{0xFFC2410C, 0xFF9F1239, 0xFF450A0A, 0xFFFB7185, 0xFFEA580C, 0xFFBE123C, 0x48FDA4AF},
                    new int[]{0xFF250B07, 0xFF340B14, 0xFF140406, 0xFF881337, 0xFF9A3412, 0xFF4C0519, 0x30FB7185}),
            new Palette("Biển Xanh iOS",
                    new int[]{0xFF0284C7, 0xFF0369A1, 0xFF0F172A, 0xFF38BDF8, 0xFF2563EB, 0xFF0EA5E9, 0x50BAE6FD},
                    new int[]{0xFF041426, 0xFF08203D, 0xFF020814, 0xFF0284C7, 0xFF1D4ED8, 0xFF0369A1, 0x3538BDF8}),
            new Palette("Bạc Titan Tối giản",
                    new int[]{0xFF6B7280, 0xFF4B5563, 0xFF1F2937, 0xFF9CA3AF, 0xFFD1D5DB, 0xFF374151, 0x44FFFFFF},
                    new int[]{0xFF181B20, 0xFF22262E, 0xFF0D0F14, 0xFF4B5563, 0xFF6B7280, 0xFF1F2937, 0x28E5E7EB}),
            new Palette("San hô & Ngọc lam",
                    new int[]{0xFFEA580C, 0xFF0E7490, 0xFF164E63, 0xFFFB923C, 0xFF06B6D4, 0xFFF43F5E, 0x485EEAD4},
                    new int[]{0xFF23110A, 0xFF0D252C, 0xFF040E14, 0xFF9A3412, 0xFF0E7490, 0xFF881337, 0x302DD4BF}),
            new Palette("Tím Biển & Xanh Lá",
                    new int[]{0xFF4338CA, 0xFF2563EB, 0xFF15803D, 0xFF84CC16, 0xFF6366F1, 0xFF10B981, 0x48A3E635},
                    new int[]{0xFF110E32, 0xFF0D1D3B, 0xFF072115, 0xFF4D7C0F, 0xFF3730A3, 0xFF047857, 0x304ADE80}),
            new Palette("Lụa Cát Vàng Đêm",
                    new int[]{0xFF9A8B7A, 0xFF6E6254, 0xFF2E2720, 0xFFD6C7B2, 0xFFA89681, 0xFF4A4035, 0x40F5EBDC},
                    new int[]{0xFF1B1713, 0xFF241E18, 0xFF0B0907, 0xFF5C4E3E, 0xFF43392E, 0xFF18130E, 0x2AD6C7B2}),
            new Palette("Sóng Đỏ Xanh iOS 26",
                    new int[]{0xFFDC2626, 0xFFFB923C, 0xFF38BDF8, 0xFFEF4444, 0xFFF472B6, 0xFF22D3EE, 0x55FFFFFF},
                    new int[]{0xFF450A0A, 0xFF7C2D12, 0xFF0C4A6E, 0xFF991B1B, 0xFF831843, 0xFF0369A1, 0x3538BDF8}),
            new Palette("Biển Xanh Lá iOS 26",
                    new int[]{0xFF0284C7, 0xFF0E7490, 0xFF047857, 0xFF38BDF8, 0xFFFB923C, 0xFF84CC16, 0x55BAE6FD},
                    new int[]{0xFF082F49, 0xFF0F172A, 0xFF022C22, 0xFF0369A1, 0xFF9A3412, 0xFF3F6212, 0x3522D3EE})
    };

    private int themeIndex = THEME_IOS_AURORA_RAINBOW;
    private boolean darkVariant = true;
    private Bitmap cachedBitmap;
    private final Paint bitmapPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Rect srcRect = new Rect();
    private final Rect dstRect = new Rect();

    public CarPlayWallpaperView(Context context) {
        super(context);
    }

    public CarPlayWallpaperView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CarPlayWallpaperView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public static int normalizeThemeIndex(int index) {
        return ((index % THEME_COUNT) + THEME_COUNT) % THEME_COUNT;
    }

    public static String getThemeName(int index) {
        return PALETTES[normalizeThemeIndex(index)].name;
    }

    public int getThemeIndex() {
        return themeIndex;
    }

    public boolean isDarkVariant() {
        return darkVariant;
    }

    public String getThemeName() {
        return getThemeName(themeIndex);
    }

    public void cycleTheme() {
        themeIndex = (themeIndex + 1) % THEME_COUNT;
        recycleBitmap();
        invalidate();
    }

    public void setTheme(int index, boolean dark) {
        int normalized = normalizeThemeIndex(index);
        if (normalized != themeIndex || dark != darkVariant) {
            themeIndex = normalized;
            darkVariant = dark;
            recycleBitmap();
            invalidate();
        }
    }

    public void setThemeIndex(int index) {
        setTheme(index, darkVariant);
    }

    public void setDarkVariant(boolean dark) {
        setTheme(themeIndex, dark);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            recycleBitmap();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        releaseCache();
    }

    public void releaseCache() {
        if (cachedBitmap != null) {
            cachedBitmap.recycle();
            cachedBitmap = null;
        }
    }

    private void recycleBitmap() {
        releaseCache();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (cachedBitmap == null || cachedBitmap.isRecycled()) {
            int capW = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? 1280 : 800;
            int bw = Math.max(320, Math.min(w, capW));
            int bh = Math.max(180, Math.round(bw * (h / (float) w)));
            cachedBitmap = renderWallpaperBitmap(getContext(), themeIndex, darkVariant, bw, bh);
        }
        if (cachedBitmap != null) {
            srcRect.set(0, 0, cachedBitmap.getWidth(), cachedBitmap.getHeight());
            dstRect.set(0, 0, w, h);
            canvas.drawBitmap(cachedBitmap, srcRect, dstRect, bitmapPaint);
        }
    }

    public static Bitmap renderWallpaperBitmap(int index, boolean dark, int bw, int bh) {
        return renderWallpaperBitmap(null, index, dark, bw, bh);
    }

    public static Bitmap renderWallpaperBitmap(Context ctx, int index, boolean dark, int bw, int bh) {
        int norm = normalizeThemeIndex(index);
        Bitmap bmp = Bitmap.createBitmap(Math.max(16, bw), Math.max(16, bh), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawThemeOnCanvas(ctx, c, bmp.getWidth(), bmp.getHeight(), norm, dark);
        return bmp;
    }

    public static void drawThemeOnCanvas(
            Canvas c, int bw, int bh, int themeIndex, boolean dark) {
        drawThemeOnCanvas(null, c, bw, bh, themeIndex, dark);
    }

    public static void drawThemeOnCanvas(
            Context ctx, Canvas c, int bw, int bh, int themeIndex, boolean dark) {
        int norm = normalizeThemeIndex(themeIndex);
        int resId = getBundledDrawableRes(norm);
        if (ctx != null && resId != 0 && drawBundledImageCentered(ctx, c, resId, bw, bh, dark)) {
            return;
        }
        Palette pal = PALETTES[norm];
        drawThemeOnCanvas(c, bw, bh, norm, dark ? pal.dark : pal.vibrant, dark);
    }

    private static int getBundledDrawableRes(int normIdx) {
        if (normIdx == THEME_IOS26_SUNSET_RIBBON) return R.drawable.wp_ios26_sunset;
        if (normIdx == THEME_IOS26_OCEAN_SWIRL) return R.drawable.wp_ios26_ocean;
        return 0;
    }

    private static boolean drawBundledImageCentered(
            Context ctx, Canvas c, int resId, int bw, int bh, boolean dark) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(ctx.getResources(), resId, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false;

            int target = Math.max(Math.max(16, bw), Math.max(16, bh));
            int sample = 1;
            while ((bounds.outWidth / (sample * 2)) >= target && (bounds.outHeight / (sample * 2)) >= target) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap decoded = BitmapFactory.decodeResource(ctx.getResources(), resId, opts);
            if (decoded == null) return false;

            int sw = decoded.getWidth();
            int sh = decoded.getHeight();
            float targetAspect = bw / (float) Math.max(1, bh);
            float srcAspect = sw / (float) Math.max(1, sh);
            Rect src;
            if (srcAspect > targetAspect) {
                int cropW = Math.max(1, Math.round(sh * targetAspect));
                int xOff = Math.max(0, (sw - cropW) / 2);
                src = new Rect(xOff, 0, Math.min(sw, xOff + cropW), sh);
            } else {
                int cropH = Math.max(1, Math.round(sw / targetAspect));
                int yOff = Math.max(0, (sh - cropH) / 2);
                src = new Rect(0, yOff, sw, Math.min(sh, yOff + cropH));
            }
            Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
            c.drawBitmap(decoded, src, new Rect(0, 0, bw, bh), imgPaint);
            decoded.recycle();

            if (dark) {
                Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
                dim.setColor(0x4E000000);
                c.drawRect(0, 0, bw, bh, dim);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void drawThemeOnCanvas(
            Canvas c, int bw, int bh, int normIdx, int[] cols, boolean dark) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

        p.setShader(new LinearGradient(
                0, 0, bw * 0.85f, bh,
                new int[]{cols[0], cols[1], cols[2]},
                new float[]{0.0f, 0.48f, 1.0f},
                Shader.TileMode.CLAMP
        ));
        c.drawRect(0, 0, bw, bh, p);

        // Shift curve centers slightly per wallpaper so each card has a distinct iOS CarPlay silk wave
        float phase = (normIdx % 3) * 0.11f;
        drawEllipticalAurora(c, p, bw * (0.14f + phase), bh * 0.22f, bw * 0.60f, 1.45f, 0.78f, cols[3]);
        drawEllipticalAurora(c, p, bw * (0.86f - phase * 0.7f), bh * 0.28f, bw * 0.58f, 1.25f, 0.90f, cols[4]);
        drawEllipticalAurora(c, p, bw * 0.48f, bh * (0.86f - phase * 0.5f), bw * 0.66f, 1.55f, 0.68f, cols[5]);
        drawEllipticalAurora(c, p, bw * 0.45f, bh * 0.46f, bw * 0.72f, 1.85f, 0.42f, cols[6]);

        // Smooth curved rim highlight
        p.setShader(new LinearGradient(
                0, bh * 0.42f, bw, bh * 0.56f,
                new int[]{0x00000000, dark ? 0x1AFFFFFF : 0x2CFFFFFF, 0x00000000},
                new float[]{0.05f, 0.52f, 0.95f},
                Shader.TileMode.CLAMP
        ));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f, bw * 0.002f));
        c.drawLine(0, bh * (0.64f - phase * 0.4f), bw, bh * (0.32f + phase * 0.3f), p);
        p.setStyle(Paint.Style.FILL);

        // Subtle peripheral vignette keeping text & squircles readable
        int edgeAlpha = dark ? 0x72000000 : 0x36000000;
        int midAlpha = dark ? 0x22000000 : 0x10000000;
        p.setShader(new RadialGradient(
                bw * 0.5f, bh * 0.48f, Math.max(bw, bh) * 0.78f,
                new int[]{0x00000000, midAlpha, edgeAlpha},
                new float[]{0.44f, 0.78f, 1.0f},
                Shader.TileMode.CLAMP
        ));
        c.drawRect(0, 0, bw, bh, p);
        p.setShader(null);
    }

    private static void drawEllipticalAurora(
            Canvas c, Paint p, float cx, float cy, float radius,
            float scaleX, float scaleY, int centerColor) {
        int r = Color.red(centerColor);
        int g = Color.green(centerColor);
        int b = Color.blue(centerColor);
        int a = Color.alpha(centerColor);
        int midColor = Color.argb(Math.round(a * 0.44f), r, g, b);
        int outerColor = Color.argb(0, r, g, b);

        p.setShader(new RadialGradient(
                cx, cy, radius,
                new int[]{centerColor, midColor, outerColor},
                new float[]{0.0f, 0.45f, 1.0f},
                Shader.TileMode.CLAMP
        ));
        c.save();
        c.scale(scaleX, scaleY, cx, cy);
        c.drawCircle(cx, cy, radius, p);
        c.restore();
    }
}
