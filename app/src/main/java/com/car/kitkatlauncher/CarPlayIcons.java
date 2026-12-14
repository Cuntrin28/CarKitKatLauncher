package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

/**
 * Generates crisp Apple CarPlay Squircle app icons and monochrome SF-style glyphs
 * using pure Canvas primitives (100% compatible down to Android 4.1 / API 16).
 */
public final class CarPlayIcons {

    public static final int ICON_YOUTUBE = 1;
    public static final int ICON_NOW_PLAYING = 2;
    public static final int ICON_PHONE_CARPLAY = 3;
    public static final int ICON_WIFI = 4;
    public static final int ICON_BLUETOOTH = 5;
    public static final int ICON_SETTINGS = 6;
    public static final int ICON_WALLPAPER = 7;
    public static final int ICON_VPOP = 8;
    public static final int ICON_REMIX = 9;
    public static final int ICON_CHILL = 10;
    public static final int ICON_BOLERO = 11;
    public static final int ICON_AUTOKIT = 12;
    public static final int ICON_HOME = 13;
    public static final int ICON_MAP = 14;
    public static final int ICON_SPEED_BUBBLE = 15;
    public static final int ICON_LOCAL_MEDIA = 16;
    public static final int ICON_CALENDAR = 17;
    public static final int ICON_DOCK_CUSTOM = 18;

    public static final int GLYPH_GRID = 1;
    public static final int GLYPH_DASHBOARD = 2;
    public static final int GLYPH_PREV = 3;
    public static final int GLYPH_NEXT = 4;
    public static final int GLYPH_PLAY = 5;
    public static final int GLYPH_PAUSE = 6;
    public static final int GLYPH_FULLSCREEN_ON = 7;
    public static final int GLYPH_FULLSCREEN_OFF = 8;
    public static final int GLYPH_SEARCH = 9;
    public static final int GLYPH_CHEVRON = 10;
    public static final int GLYPH_SIDEBAR = 11;
    public static final int GLYPH_YT_HOME = 12;
    public static final int GLYPH_YT_HISTORY = 13;
    public static final int GLYPH_YT_PLAYLIST = 14;
    public static final int GLYPH_YT_HEART_OUTLINE = 15;
    public static final int GLYPH_YT_HEART_FILLED = 16;
    public static final int GLYPH_YT_CHANNEL = 17;
    public static final int GLYPH_YT_LOCAL = 18;
    public static final int GLYPH_KEYBOARD = 19;
    public static final int GLYPH_BACK_ARROW = 20;
    public static final int GLYPH_SQUARE_HOME = 21;

    private CarPlayIcons() {
    }

    public static int dp(Context ctx, float dp) {
        return Math.max(1, Math.round(dp * ctx.getResources().getDisplayMetrics().density));
    }

    private static Path buildIosSquirclePath(float left, float top, float right, float bottom) {
        float w = right - left;
        float h = bottom - top;
        float r = Math.min(w, h) * 0.2237f;
        float k = r * 0.34f; // Apple iOS continuous superellipse curvature
        Path p = new Path();
        p.moveTo(left + r, top);
        p.lineTo(right - r, top);
        p.cubicTo(right - k, top, right, top + k, right, top + r);
        p.lineTo(right, bottom - r);
        p.cubicTo(right, bottom - k, right - k, bottom, right - r, bottom);
        p.lineTo(left + r, bottom);
        p.cubicTo(left + k, bottom, left, bottom - k, left, bottom - r);
        p.lineTo(left, top + r);
        p.cubicTo(left, top + k, left + k, top, left + r, top);
        p.close();
        return p;
    }

    private static Drawable finishSquircleBitmap(Context ctx, Bitmap content, int px) {
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        maskPaint.setColor(0xFFFFFFFF);
        float inset = px * 0.02f;
        Path squircle = buildIosSquirclePath(inset, inset, px - inset, px - inset);
        c.drawPath(squircle, maskPaint);

        Paint srcIn = new Paint(Paint.ANTI_ALIAS_FLAG);
        srcIn.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        c.drawBitmap(content, 0, 0, srcIn);
        content.recycle();

        // Crisp iOS glass top-edge specular rim
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1f, px * 0.022f));
        rim.setShader(new LinearGradient(0, inset, 0, px - inset, 0x66FFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(squircle, rim);

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    public static Drawable createSquircleIcon(Context ctx, int iconType, int sizeDp) {
        int px = dp(ctx, sizeDp);
        Bitmap content = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cc = new Canvas(content);
        int[] grad = getGradientColors(iconType);
        drawSquircleBackground(cc, px, grad[0], grad[1]);
        drawSquircleEmblem(cc, px, iconType);
        return finishSquircleBitmap(ctx, content, px);
    }

    /**
     * Generates iOS 26 Dark-Mode Liquid Glass squircle icons matching the floating left CarPlay bar
     * (dark obsidian glass tile with vibrant luminous emblems).
     */
    public static Drawable createDockGlassIcon(Context ctx, int iconType, int sizeDp) {
        int px = dp(ctx, sizeDp);
        Bitmap content = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cc = new Canvas(content);
        drawSquircleBackground(cc, px, 0xFF282B33, 0xFF101217);
        drawDarkDockEmblem(cc, px, iconType);
        return finishSquircleBitmap(ctx, content, px);
    }

    public static Drawable frameAndroidAppIcon(Context ctx, Drawable appIcon, int sizeDp) {
        int px = dp(ctx, sizeDp);
        Bitmap content = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cc = new Canvas(content);
        drawSquircleBackground(cc, px, 0xFF2D3342, 0xFF171B24);
        if (appIcon != null) {
            int pad = Math.round(px * 0.13f);
            appIcon.setBounds(pad, pad, px - pad, px - pad);
            appIcon.draw(cc);
        }
        return finishSquircleBitmap(ctx, content, px);
    }

    public static Drawable createGlyph(Context ctx, int glyphId, int sizeDp, int color) {
        int px = dp(ctx, sizeDp);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawGlyphOnCanvas(c, px, glyphId, color);
        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    /**
     * Draws an authentic crisp red rounded-rectangle YouTube logo badge with white Play triangle.
     */
    public static Drawable createYouTubeLogoBadge(Context ctx, int widthDp, int heightDp) {
        int w = dp(ctx, widthDp);
        int h = dp(ctx, heightDp);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFFFF1A1A, 0xFFD90000, Shader.TileMode.CLAMP));
        float r = h * 0.28f;
        c.drawRoundRect(new RectF(0, 0, w, h), r, r, bg);

        Paint triPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        triPaint.setColor(0xFFFFFFFF);
        triPaint.setStyle(Paint.Style.FILL);
        Path tri = new Path();
        float cx = w * 0.50f;
        float cy = h * 0.50f;
        float tw = h * 0.36f;
        float th = h * 0.42f;
        tri.moveTo(cx - tw * 0.42f, cy - th * 0.50f);
        tri.lineTo(cx + tw * 0.62f, cy);
        tri.lineTo(cx - tw * 0.42f, cy + th * 0.50f);
        tri.close();
        c.drawPath(tri, triPaint);

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    /**
     * Generates a clean circular YouTube-style channel monogram badge from the channel name.
     */
    public static Drawable createChannelAvatarDrawable(Context ctx, String channelName, int sizeDp) {
        int px = dp(ctx, sizeDp);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        int[] palette = new int[]{
                0xFFE11D48, 0xFFEA580C, 0xFF0284C7, 0xFF7C3AED,
                0xFF0D9488, 0xFF2563EB, 0xFFDB2777, 0xFF16A34A
        };
        String clean = channelName != null ? channelName.trim() : "";
        int hash = Math.abs(clean.toLowerCase(java.util.Locale.ROOT).hashCode());
        int fillCol = palette[hash % palette.length];

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(fillCol);
        float rad = px * 0.5f;
        c.drawCircle(rad, rad, rad - 1f, bg);

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setColor(0x33FFFFFF);
        rim.setStrokeWidth(Math.max(1f, px * 0.04f));
        c.drawCircle(rad, rad, rad - Math.max(1.5f, px * 0.03f), rim);

        String initials = extractInitials(clean);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFFFFFFFF);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(initials.length() > 1 ? px * 0.38f : px * 0.44f);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float baseline = rad - (fm.ascent + fm.descent) * 0.5f;
        c.drawText(initials, rad, baseline, tp);

        return new BitmapDrawable(ctx.getResources(), bmp);
    }

    private static String extractInitials(String name) {
        if (name == null || name.isEmpty()) return "YT";
        String[] parts = name.split("\\s+");
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase(java.util.Locale.ROOT);
        }
        return name.substring(0, Math.min(2, name.length())).toUpperCase(java.util.Locale.ROOT);
    }

    private static int[] getGradientColors(int iconType) {
        switch (iconType) {
            case ICON_YOUTUBE:
                return new int[]{0xFFFF3B30, 0xFFC80A19};
            case ICON_NOW_PLAYING:
                // YouTube Music iconic light ceramic tile backing
                return new int[]{0xFFFFFFFF, 0xFFEAECEF};
            case ICON_PHONE_CARPLAY:
                return new int[]{0xFF5CE66E, 0xFF1DB93C};
            case ICON_WIFI:
                return new int[]{0xFF4CC6FF, 0xFF007AFF};
            case ICON_BLUETOOTH:
                return new int[]{0xFF389BFF, 0xFF0A4FD6};
            case ICON_SETTINGS:
                return new int[]{0xFFE8EAEE, 0xFF9197A3};
            case ICON_WALLPAPER:
                return new int[]{0xFFFFFFFF, 0xFFF3F4F8};
            case ICON_VPOP:
                return new int[]{0xFFFFB340, 0xFFFF5E3A};
            case ICON_REMIX:
                return new int[]{0xFFFF375F, 0xFF9F2FFF};
            case ICON_CHILL:
                return new int[]{0xFF64D2FF, 0xFF1EA3B8};
            case ICON_BOLERO:
                return new int[]{0xFFFF6E8C, 0xFFB8284B};
            case ICON_AUTOKIT:
                return new int[]{0xFF1D4ED8, 0xFF0B1F4E};
            case ICON_HOME:
                return new int[]{0xFFFFFFFF, 0xFFF0F1F5};
            case ICON_MAP:
                // Apple Maps iconic warm street cream base
                return new int[]{0xFFF6F4EE, 0xFFECE8DC};
            case ICON_SPEED_BUBBLE:
                return new int[]{0xFF1C1C1E, 0xFF0A0A0D};
            case ICON_LOCAL_MEDIA:
                return new int[]{0xFFFC5C7D, 0xFFFA233B};
            case ICON_CALENDAR:
                return new int[]{0xFFFFFFFF, 0xFFF4F5F8};
            case ICON_DOCK_CUSTOM:
                return new int[]{0xFF6366F1, 0xFF3730A3};
            default:
                return new int[]{0xFF3A3D4A, 0xFF1F222C};
        }
    }

    private static void drawSquircleBackground(Canvas c, int size, int topColor, int bottomColor) {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setShader(new LinearGradient(0, 0, 0, size, topColor, bottomColor, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, size, size, fill);
    }

    private static void drawSquircleEmblem(Canvas c, int s, int iconType) {
        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(0xFFFFFFFF);
        white.setStyle(Paint.Style.FILL);
        white.setStrokeCap(Paint.Cap.ROUND);
        white.setStrokeJoin(Paint.Join.ROUND);

        float cx = s * 0.5f;
        float cy = s * 0.5f;

        switch (iconType) {
            case ICON_YOUTUBE: {
                // Glossy iOS YouTube pill emblem
                RectF box = new RectF(s * 0.19f, s * 0.28f, s * 0.81f, s * 0.72f);
                c.drawRoundRect(box, s * 0.13f, s * 0.13f, white);

                Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
                cut.setColor(0xFFE01122);
                Path tri = new Path();
                tri.moveTo(s * 0.435f, s * 0.395f);
                tri.lineTo(s * 0.625f, s * 0.50f);
                tri.lineTo(s * 0.435f, s * 0.605f);
                tri.close();
                c.drawPath(tri, cut);
                break;
            }
            case ICON_NOW_PLAYING: {
                // Official YouTube Music icon: red disc + crisp white inner ring + white play triangle
                Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
                disc.setShader(new LinearGradient(0, s * 0.16f, 0, s * 0.84f, 0xFFFF1F28, 0xFFD90012, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, s * 0.35f, disc);

                Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
                ring.setColor(0xFFFFFFFF);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(s * 0.045f);
                c.drawCircle(cx, cy, s * 0.215f, ring);

                Path tri = new Path();
                tri.moveTo(s * 0.435f, s * 0.395f);
                tri.lineTo(s * 0.605f, cy);
                tri.lineTo(s * 0.435f, s * 0.605f);
                tri.close();
                c.drawPath(tri, white);
                break;
            }
            case ICON_PHONE_CARPLAY: {
                // Authentic iOS CarPlay Phone / Wireless connection: sleek iOS handset + signal arcs
                Path phone = new Path();
                phone.moveTo(s * 0.31f, s * 0.27f);
                phone.quadTo(s * 0.22f, s * 0.37f, s * 0.28f, s * 0.55f);
                phone.quadTo(s * 0.38f, s * 0.76f, s * 0.57f, s * 0.77f);
                phone.quadTo(s * 0.67f, s * 0.77f, s * 0.71f, s * 0.68f);
                phone.lineTo(s * 0.61f, s * 0.57f);
                phone.quadTo(s * 0.57f, s * 0.55f, s * 0.53f, s * 0.58f);
                phone.quadTo(s * 0.46f, s * 0.54f, s * 0.42f, s * 0.45f);
                phone.quadTo(s * 0.45f, s * 0.41f, s * 0.43f, s * 0.36f);
                phone.close();
                c.drawPath(phone, white);

                Paint wave = new Paint(Paint.ANTI_ALIAS_FLAG);
                wave.setColor(0xE6FFFFFF);
                wave.setStyle(Paint.Style.STROKE);
                wave.setStrokeWidth(s * 0.055f);
                wave.setStrokeCap(Paint.Cap.ROUND);
                c.drawArc(new RectF(s * 0.50f, s * 0.22f, s * 0.74f, s * 0.46f), -85f, 80f, false, wave);
                c.drawArc(new RectF(s * 0.45f, s * 0.14f, s * 0.84f, s * 0.53f), -85f, 80f, false, wave);
                break;
            }
            case ICON_WIFI: {
                Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                arcPaint.setColor(0xFFFFFFFF);
                arcPaint.setStyle(Paint.Style.STROKE);
                arcPaint.setStrokeWidth(s * 0.082f);
                arcPaint.setStrokeCap(Paint.Cap.ROUND);

                float wy = s * 0.68f;
                c.drawCircle(cx, wy, s * 0.058f, white);
                float[] radii = new float[]{s * 0.165f, s * 0.29f, s * 0.415f};
                for (float r : radii) {
                    RectF ov = new RectF(cx - r, wy - r, cx + r, wy + r);
                    c.drawArc(ov, -135f, 90f, false, arcPaint);
                }
                break;
            }
            case ICON_BLUETOOTH: {
                Paint bt = new Paint(Paint.ANTI_ALIAS_FLAG);
                bt.setColor(0xFFFFFFFF);
                bt.setStyle(Paint.Style.STROKE);
                bt.setStrokeWidth(s * 0.075f);
                bt.setStrokeCap(Paint.Cap.ROUND);
                bt.setStrokeJoin(Paint.Join.ROUND);

                Path path = new Path();
                path.moveTo(s * 0.37f, s * 0.36f);
                path.lineTo(s * 0.63f, s * 0.62f);
                path.lineTo(s * 0.50f, s * 0.76f);
                path.lineTo(s * 0.50f, s * 0.24f);
                path.lineTo(s * 0.63f, s * 0.38f);
                path.lineTo(s * 0.37f, s * 0.64f);
                c.drawPath(path, bt);
                break;
            }
            case ICON_SETTINGS: {
                // Iconic iOS brushed silver Settings gear + 3-spoke metallic rotor
                Paint outerBezel = new Paint(Paint.ANTI_ALIAS_FLAG);
                outerBezel.setShader(new LinearGradient(0, s * 0.12f, 0, s * 0.88f, 0xFFF5F7FA, 0xFF7D838F, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, s * 0.39f, outerBezel);

                Paint housing = new Paint(Paint.ANTI_ALIAS_FLAG);
                housing.setColor(0xFF282C34);
                c.drawCircle(cx, cy, s * 0.345f, housing);

                Paint ringTeeth = new Paint(Paint.ANTI_ALIAS_FLAG);
                ringTeeth.setColor(0xFFBFC4CF);
                ringTeeth.setStyle(Paint.Style.STROKE);
                ringTeeth.setStrokeWidth(s * 0.042f);
                for (int i = 0; i < 24; i++) {
                    double rad = Math.toRadians(i * 15.0);
                    float x1 = (float) (cx + Math.cos(rad) * s * 0.285f);
                    float y1 = (float) (cy + Math.sin(rad) * s * 0.285f);
                    float x2 = (float) (cx + Math.cos(rad) * s * 0.34f);
                    float y2 = (float) (cy + Math.sin(rad) * s * 0.34f);
                    c.drawLine(x1, y1, x2, y2, ringTeeth);
                }

                Paint midRing = new Paint(Paint.ANTI_ALIAS_FLAG);
                midRing.setShader(new LinearGradient(0, s * 0.18f, 0, s * 0.82f, 0xFFFFFFFF, 0xFFA2A8B5, Shader.TileMode.CLAMP));
                midRing.setStyle(Paint.Style.STROKE);
                midRing.setStrokeWidth(s * 0.068f);
                c.drawCircle(cx, cy, s * 0.255f, midRing);

                // 3 metallic Apple spokes
                Paint spoke = new Paint(Paint.ANTI_ALIAS_FLAG);
                spoke.setShader(new LinearGradient(0, s * 0.2f, 0, s * 0.8f, 0xFFFAFBFC, 0xFF9EA4B1, Shader.TileMode.CLAMP));
                spoke.setStyle(Paint.Style.STROKE);
                spoke.setStrokeWidth(s * 0.068f);
                spoke.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 3; i++) {
                    double rad = Math.toRadians(-90.0 + i * 120.0);
                    float sx2 = (float) (cx + Math.cos(rad) * s * 0.245f);
                    float sy2 = (float) (cy + Math.sin(rad) * s * 0.245f);
                    c.drawLine(cx, cy, sx2, sy2, spoke);
                }

                Paint centerHub = new Paint(Paint.ANTI_ALIAS_FLAG);
                centerHub.setShader(new LinearGradient(0, s * 0.4f, 0, s * 0.6f, 0xFFFFFFFF, 0xFF9EA4B1, Shader.TileMode.CLAMP));
                c.drawCircle(cx, cy, s * 0.115f, centerHub);
                Paint centerHole = new Paint(Paint.ANTI_ALIAS_FLAG);
                centerHole.setColor(0xFF424752);
                c.drawCircle(cx, cy, s * 0.055f, centerHole);
                break;
            }
            case ICON_WALLPAPER: {
                // Iconic iOS Photos 8-petal translucent color flower on clean white squircle
                int[] petalColors = new int[]{
                        0xD9FF3B30, 0xD9FF9500, 0xD9FFCC00, 0xD934C759,
                        0xD900C7BE, 0xD9007AFF, 0xD95856D6, 0xD9AF52DE
                };
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int i = 0; i < 8; i++) {
                    c.save();
                    c.rotate(i * 45f, cx, cy);
                    p.setColor(petalColors[i]);
                    float pw = s * 0.195f;
                    float ph = s * 0.315f;
                    c.drawRoundRect(new RectF(cx - pw * 0.5f, s * 0.135f, cx + pw * 0.5f, s * 0.135f + ph),
                            pw * 0.5f, pw * 0.5f, p);
                    c.restore();
                }
                c.drawCircle(cx, cy, s * 0.075f, white);
                break;
            }
            case ICON_VPOP: {
                Path star = new Path();
                star.moveTo(cx, s * 0.20f);
                star.quadTo(cx, cy, s * 0.80f, cy);
                star.quadTo(cx, cy, cx, s * 0.80f);
                star.quadTo(cx, cy, s * 0.20f, cy);
                star.quadTo(cx, cy, cx, s * 0.20f);
                star.close();
                c.drawPath(star, white);
                break;
            }
            case ICON_REMIX: {
                float bw = s * 0.095f;
                float[] xs = new float[]{0.27f, 0.42f, 0.58f, 0.73f};
                float[] hs = new float[]{0.30f, 0.56f, 0.44f, 0.26f};
                for (int i = 0; i < 4; i++) {
                    float left = s * xs[i] - bw * 0.5f;
                    float halfH = s * hs[i] * 0.5f;
                    c.drawRoundRect(new RectF(left, cy - halfH, left + bw, cy + halfH), bw * 0.5f, bw * 0.5f, white);
                }
                break;
            }
            case ICON_CHILL: {
                Bitmap layer = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                Canvas lc = new Canvas(layer);
                lc.drawCircle(s * 0.50f, s * 0.50f, s * 0.26f, white);
                Paint erase = new Paint(Paint.ANTI_ALIAS_FLAG);
                erase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
                lc.drawCircle(s * 0.61f, s * 0.41f, s * 0.21f, erase);
                c.drawBitmap(layer, 0, 0, null);
                layer.recycle();
                break;
            }
            case ICON_BOLERO: {
                Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
                disc.setColor(0xFFFFFFFF);
                disc.setStyle(Paint.Style.STROKE);
                disc.setStrokeWidth(s * 0.14f);
                c.drawCircle(cx, cy, s * 0.21f, disc);
                c.drawCircle(cx, cy, s * 0.06f, white);
                break;
            }
            case ICON_AUTOKIT: {
                Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
                halo.setColor(0xFFFFFFFF);
                halo.setStyle(Paint.Style.STROKE);
                halo.setStrokeWidth(s * 0.075f);
                c.drawRoundRect(new RectF(s * 0.21f, s * 0.24f, s * 0.79f, s * 0.76f), s * 0.18f, s * 0.18f, halo);
                Path tri = new Path();
                tri.moveTo(s * 0.42f, s * 0.38f);
                tri.lineTo(s * 0.64f, s * 0.50f);
                tri.lineTo(s * 0.42f, s * 0.62f);
                tri.close();
                c.drawPath(tri, white);
                break;
            }
            case ICON_HOME: {
                // Apple Home iconic amber-orange nested houses on clean white iOS tile
                Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
                outer.setShader(new LinearGradient(0, s * 0.20f, 0, s * 0.80f, 0xFFFFB340, 0xFFFF6B00, Shader.TileMode.CLAMP));
                Path h1 = new Path();
                h1.moveTo(cx, s * 0.20f);
                h1.lineTo(s * 0.80f, s * 0.47f);
                h1.lineTo(s * 0.72f, s * 0.47f);
                h1.lineTo(s * 0.72f, s * 0.77f);
                h1.lineTo(s * 0.28f, s * 0.77f);
                h1.lineTo(s * 0.28f, s * 0.47f);
                h1.lineTo(s * 0.20f, s * 0.47f);
                h1.close();
                c.drawPath(h1, outer);

                Paint mid = new Paint(Paint.ANTI_ALIAS_FLAG);
                mid.setColor(0xCCFFFFFF);
                Path h2 = new Path();
                h2.moveTo(cx, s * 0.37f);
                h2.lineTo(s * 0.65f, s * 0.55f);
                h2.lineTo(s * 0.65f, s * 0.72f);
                h2.lineTo(s * 0.35f, s * 0.72f);
                h2.lineTo(s * 0.35f, s * 0.55f);
                h2.close();
                c.drawPath(h2, mid);
                break;
            }
            case ICON_MAP: {
                // Iconic iOS Apple Maps matching reference: green park blocks, white streets, curved pink-orange arterial & blue nav disc
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

                // Top-left & center-right fresh Apple Maps green park regions
                p.setColor(0xFF7DE26B);
                c.drawRect(0, 0, s * 0.44f, s * 0.52f, p);
                c.drawRect(s * 0.52f, s * 0.18f, s, s * 0.62f, p);

                // Warm amber arterial top-right & highway shield
                p.setColor(0xFFFFB340);
                c.drawRect(s * 0.56f, 0, s, s * 0.24f, p);

                // Clean white cross-arterials
                Paint roadWhite = new Paint(Paint.ANTI_ALIAS_FLAG);
                roadWhite.setColor(0xFFFFFFFF);
                roadWhite.setStrokeWidth(s * 0.125f);
                c.drawLine(0, s * 0.50f, s, s * 0.50f, roadWhite);
                c.drawLine(s * 0.46f, 0, s * 0.46f, s, roadWhite);

                // Curved rose/coral bottom-right highway loop
                Paint pinkRoad = new Paint(Paint.ANTI_ALIAS_FLAG);
                pinkRoad.setColor(0xFFFF6B81);
                pinkRoad.setStyle(Paint.Style.STROKE);
                pinkRoad.setStrokeWidth(s * 0.11f);
                c.drawArc(new RectF(s * 0.52f, s * 0.48f, s * 1.18f, s * 1.14f), 180f, 95f, false, pinkRoad);

                // Vibrant Apple blue freeway route curving up-right
                Paint blueHwy = new Paint(Paint.ANTI_ALIAS_FLAG);
                blueHwy.setColor(0xFF007AFF);
                blueHwy.setStyle(Paint.Style.STROKE);
                blueHwy.setStrokeWidth(s * 0.145f);
                blueHwy.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(s * 0.28f, s * 0.94f, s * 0.72f, s * 0.08f, blueHwy);

                // Top-left red+blue highway shield accent like iOS 280 badge
                p.setColor(0xFFFF375F);
                c.drawRoundRect(new RectF(s * 0.57f, s * 0.12f, s * 0.83f, s * 0.30f), s * 0.05f, s * 0.05f, p);
                p.setColor(0xFF007AFF);
                c.drawRoundRect(new RectF(s * 0.57f, s * 0.20f, s * 0.83f, s * 0.34f), s * 0.05f, s * 0.05f, p);

                // Apple Maps iconic blue circular disc with white halo & crisp white arrow
                c.drawCircle(s * 0.35f, s * 0.62f, s * 0.245f, white);
                Paint discBlue = new Paint(Paint.ANTI_ALIAS_FLAG);
                discBlue.setColor(0xFF007AFF);
                c.drawCircle(s * 0.35f, s * 0.62f, s * 0.21f, discBlue);

                Path arr = new Path();
                arr.moveTo(s * 0.35f, s * 0.48f);
                arr.lineTo(s * 0.25f, s * 0.72f);
                arr.lineTo(s * 0.35f, s * 0.665f);
                arr.lineTo(s * 0.45f, s * 0.72f);
                arr.close();
                c.drawPath(arr, white);
                break;
            }
            case ICON_CALENDAR: {
                // Iconic iOS Calendar: red Vietnamese weekday at top + crisp bold dark day number
                java.util.Calendar cal = java.util.Calendar.getInstance();
                int dow = cal.get(java.util.Calendar.DAY_OF_WEEK);
                int dayNum = cal.get(java.util.Calendar.DAY_OF_MONTH);
                String wdText;
                switch (dow) {
                    case java.util.Calendar.MONDAY: wdText = "THỨ HAI"; break;
                    case java.util.Calendar.TUESDAY: wdText = "THỨ BA"; break;
                    case java.util.Calendar.WEDNESDAY: wdText = "THỨ TƯ"; break;
                    case java.util.Calendar.THURSDAY: wdText = "THỨ NĂM"; break;
                    case java.util.Calendar.FRIDAY: wdText = "THỨ SÁU"; break;
                    case java.util.Calendar.SATURDAY: wdText = "THỨ BẢY"; break;
                    default: wdText = "CHỦ NHẬT"; break;
                }
                Paint wdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                wdPaint.setColor(0xFFFF3B30);
                wdPaint.setTextAlign(Paint.Align.CENTER);
                wdPaint.setFakeBoldText(true);
                wdPaint.setTextSize(wdText.length() > 7 ? s * 0.13f : s * 0.145f);
                c.drawText(wdText, cx, s * 0.275f, wdPaint);

                Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                numPaint.setColor(0xFF1C1C1E);
                numPaint.setTextAlign(Paint.Align.CENTER);
                numPaint.setFakeBoldText(true);
                numPaint.setTextSize(s * 0.46f);
                c.drawText(String.valueOf(dayNum), cx, s * 0.76f, numPaint);
                break;
            }
            case ICON_SPEED_BUBBLE: {
                Paint gauge = new Paint(Paint.ANTI_ALIAS_FLAG);
                gauge.setShader(new LinearGradient(0, s * 0.22f, s, s * 0.80f, 0xFF32D74B, 0xFF64D2FF, Shader.TileMode.CLAMP));
                gauge.setStyle(Paint.Style.STROKE);
                gauge.setStrokeWidth(s * 0.095f);
                gauge.setStrokeCap(Paint.Cap.ROUND);
                RectF dial = new RectF(s * 0.21f, s * 0.23f, s * 0.79f, s * 0.81f);
                c.drawArc(dial, 145f, 250f, false, gauge);

                Paint needle = new Paint(Paint.ANTI_ALIAS_FLAG);
                needle.setColor(0xFFFFFFFF);
                needle.setStyle(Paint.Style.STROKE);
                needle.setStrokeWidth(s * 0.075f);
                needle.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx, s * 0.55f, s * 0.68f, s * 0.35f, needle);
                c.drawCircle(cx, s * 0.55f, s * 0.075f, white);
                break;
            }
            case ICON_LOCAL_MEDIA: {
                // Iconic Apple Music crisp double beamed eighth-note on glossy pink-red gradient
                drawDoubleMusicNote(c, s, white);
                break;
            }
            case ICON_DOCK_CUSTOM: {
                Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
                st.setColor(0xFFFFFFFF);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.06f);
                c.drawRoundRect(new RectF(s * 0.21f, s * 0.24f, s * 0.79f, s * 0.76f), s * 0.10f, s * 0.10f, st);
                c.drawRoundRect(new RectF(s * 0.26f, s * 0.30f, s * 0.38f, s * 0.70f), s * 0.04f, s * 0.04f, white);
                c.drawRoundRect(new RectF(s * 0.44f, s * 0.30f, s * 0.73f, s * 0.47f), s * 0.04f, s * 0.04f, white);
                c.drawRoundRect(new RectF(s * 0.44f, s * 0.53f, s * 0.73f, s * 0.70f), s * 0.04f, s * 0.04f, white);
                break;
            }
        }
    }

    private static void drawDoubleMusicNote(Canvas c, int s, Paint notePaint) {
        c.save();
        c.rotate(-14f, s * 0.34f, s * 0.71f);
        c.drawOval(new RectF(s * 0.21f, s * 0.61f, s * 0.43f, s * 0.78f), notePaint);
        c.restore();

        c.save();
        c.rotate(-14f, s * 0.65f, s * 0.64f);
        c.drawOval(new RectF(s * 0.52f, s * 0.54f, s * 0.74f, s * 0.71f), notePaint);
        c.restore();

        Paint stem = new Paint(notePaint);
        stem.setStyle(Paint.Style.STROKE);
        stem.setStrokeWidth(s * 0.072f);
        stem.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(s * 0.395f, s * 0.67f, s * 0.395f, s * 0.28f, stem);
        c.drawLine(s * 0.705f, s * 0.60f, s * 0.705f, s * 0.21f, stem);

        Path beam = new Path();
        beam.moveTo(s * 0.365f, s * 0.27f);
        beam.lineTo(s * 0.735f, s * 0.19f);
        beam.lineTo(s * 0.735f, s * 0.32f);
        beam.lineTo(s * 0.365f, s * 0.40f);
        beam.close();
        c.drawPath(beam, notePaint);
    }

    private static void drawDarkDockEmblem(Canvas c, int s, int iconType) {
        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(0xFFFFFFFF);
        white.setStyle(Paint.Style.FILL);
        white.setStrokeCap(Paint.Cap.ROUND);
        white.setStrokeJoin(Paint.Join.ROUND);

        float cx = s * 0.5f;
        float cy = s * 0.5f;

        switch (iconType) {
            case ICON_MAP: {
                // Dark-mode Apple Maps matching iOS 26 reference
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFF181A20);
                c.drawRect(0, 0, s, s, p);

                // Dark matte asphalt side blocks & crossing streets
                Paint darkBlock = new Paint(Paint.ANTI_ALIAS_FLAG);
                darkBlock.setColor(0xFF282B33);
                c.drawRoundRect(new RectF(s * 0.48f, -s * 0.05f, s * 1.05f, s * 0.44f), s * 0.16f, s * 0.16f, darkBlock);
                c.drawRoundRect(new RectF(s * 0.52f, s * 0.56f, s * 1.05f, s * 1.05f), s * 0.22f, s * 0.22f, darkBlock);

                Paint road = new Paint(Paint.ANTI_ALIAS_FLAG);
                road.setColor(0xFF3E424D);
                road.setStyle(Paint.Style.STROKE);
                road.setStrokeWidth(s * 0.105f);
                c.drawLine(0, s * 0.48f, s, s * 0.48f, road);
                c.drawArc(new RectF(s * 0.42f, s * 0.48f, s * 1.18f, s * 1.24f), 180f, 95f, false, road);

                // Vibrant Apple blue freeway running vertically left-of-center
                Paint hwy = new Paint(Paint.ANTI_ALIAS_FLAG);
                hwy.setShader(new LinearGradient(0, 0, 0, s, 0xFF34A8FF, 0xFF0A84FF, Shader.TileMode.CLAMP));
                c.drawRect(s * 0.29f, 0, s * 0.45f, s, hwy);

                // Iconic cyan navigation disc with crisp white halo & arrow
                float nx = s * 0.37f;
                float ny = s * 0.59f;
                c.drawCircle(nx, ny, s * 0.225f, white);
                Paint cyan = new Paint(Paint.ANTI_ALIAS_FLAG);
                cyan.setShader(new LinearGradient(0, ny - s * 0.18f, 0, ny + s * 0.18f, 0xFF39CAFF, 0xFF0A98FF, Shader.TileMode.CLAMP));
                c.drawCircle(nx, ny, s * 0.178f, cyan);

                Path arr = new Path();
                arr.moveTo(nx, ny - s * 0.115f);
                arr.lineTo(nx - s * 0.088f, ny + s * 0.085f);
                arr.lineTo(nx, ny + s * 0.038f);
                arr.lineTo(nx + s * 0.088f, ny + s * 0.085f);
                arr.close();
                c.drawPath(arr, white);
                break;
            }
            case ICON_NOW_PLAYING:
            case ICON_LOCAL_MEDIA: {
                // Dark-mode Apple Music squircle: glowing pink-to-red note on obsidian glass
                Paint notePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                notePaint.setShader(new LinearGradient(
                        0, s * 0.18f, 0, s * 0.80f,
                        0xFFFF1F8F, 0xFFFF2F35, Shader.TileMode.CLAMP));
                notePaint.setStyle(Paint.Style.FILL);
                notePaint.setStrokeCap(Paint.Cap.ROUND);
                notePaint.setStrokeJoin(Paint.Join.ROUND);
                drawDoubleMusicNote(c, s, notePaint);
                break;
            }
            case ICON_PHONE_CARPLAY: {
                // Dark-mode Apple Phone squircle: glowing green iOS handset on obsidian glass
                Paint greenHandset = new Paint(Paint.ANTI_ALIAS_FLAG);
                greenHandset.setShader(new LinearGradient(
                        0, s * 0.20f, 0, s * 0.80f,
                        0xFF47F072, 0xFF19B63E, Shader.TileMode.CLAMP));
                greenHandset.setStyle(Paint.Style.FILL);
                Path phone = new Path();
                phone.moveTo(s * 0.30f, s * 0.22f);
                phone.quadTo(s * 0.21f, s * 0.29f, s * 0.24f, s * 0.45f);
                phone.quadTo(s * 0.31f, s * 0.67f, s * 0.55f, s * 0.76f);
                phone.quadTo(s * 0.71f, s * 0.79f, s * 0.78f, s * 0.70f);
                phone.quadTo(s * 0.81f, s * 0.63f, s * 0.74f, s * 0.56f);
                phone.lineTo(s * 0.66f, s * 0.50f);
                phone.quadTo(s * 0.60f, s * 0.47f, s * 0.55f, s * 0.53f);
                phone.quadTo(s * 0.49f, s * 0.51f, s * 0.44f, s * 0.42f);
                phone.quadTo(s * 0.49f, s * 0.37f, s * 0.46f, s * 0.31f);
                phone.lineTo(s * 0.39f, s * 0.23f);
                phone.quadTo(s * 0.34f, s * 0.19f, s * 0.30f, s * 0.22f);
                phone.close();
                c.drawPath(phone, greenHandset);
                break;
            }
            case ICON_CALENDAR: {
                java.util.Calendar cal = java.util.Calendar.getInstance();
                int dow = cal.get(java.util.Calendar.DAY_OF_WEEK);
                int dayNum = cal.get(java.util.Calendar.DAY_OF_MONTH);
                String wdText;
                switch (dow) {
                    case java.util.Calendar.MONDAY: wdText = "THỨ HAI"; break;
                    case java.util.Calendar.TUESDAY: wdText = "THỨ BA"; break;
                    case java.util.Calendar.WEDNESDAY: wdText = "THỨ TƯ"; break;
                    case java.util.Calendar.THURSDAY: wdText = "THỨ NĂM"; break;
                    case java.util.Calendar.FRIDAY: wdText = "THỨ SÁU"; break;
                    case java.util.Calendar.SATURDAY: wdText = "THỨ BẢY"; break;
                    default: wdText = "CHỦ NHẬT"; break;
                }
                Paint wdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                wdPaint.setColor(0xFFFF453A);
                wdPaint.setTextAlign(Paint.Align.CENTER);
                wdPaint.setFakeBoldText(true);
                wdPaint.setTextSize(wdText.length() > 7 ? s * 0.13f : s * 0.145f);
                c.drawText(wdText, cx, s * 0.275f, wdPaint);

                Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                numPaint.setColor(0xFFFFFFFF);
                numPaint.setTextAlign(Paint.Align.CENTER);
                numPaint.setFakeBoldText(true);
                numPaint.setTextSize(s * 0.46f);
                c.drawText(String.valueOf(dayNum), cx, s * 0.76f, numPaint);
                break;
            }
            case ICON_WIFI: {
                Paint cyanArc = new Paint(Paint.ANTI_ALIAS_FLAG);
                cyanArc.setColor(0xFF2CB5FF);
                cyanArc.setStyle(Paint.Style.STROKE);
                cyanArc.setStrokeWidth(s * 0.082f);
                cyanArc.setStrokeCap(Paint.Cap.ROUND);
                float wy = s * 0.68f;
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                dot.setColor(0xFF2CB5FF);
                c.drawCircle(cx, wy, s * 0.058f, dot);
                float[] radii = new float[]{s * 0.165f, s * 0.29f, s * 0.415f};
                for (float r : radii) {
                    c.drawArc(new RectF(cx - r, wy - r, cx + r, wy + r), -135f, 90f, false, cyanArc);
                }
                break;
            }
            case ICON_BLUETOOTH: {
                Paint bt = new Paint(Paint.ANTI_ALIAS_FLAG);
                bt.setColor(0xFF2E9CFF);
                bt.setStyle(Paint.Style.STROKE);
                bt.setStrokeWidth(s * 0.075f);
                bt.setStrokeCap(Paint.Cap.ROUND);
                bt.setStrokeJoin(Paint.Join.ROUND);
                Path path = new Path();
                path.moveTo(s * 0.37f, s * 0.36f);
                path.lineTo(s * 0.63f, s * 0.62f);
                path.lineTo(s * 0.50f, s * 0.76f);
                path.lineTo(s * 0.50f, s * 0.24f);
                path.lineTo(s * 0.63f, s * 0.38f);
                path.lineTo(s * 0.37f, s * 0.64f);
                c.drawPath(path, bt);
                break;
            }
            case ICON_HOME: {
                Paint amber = new Paint(Paint.ANTI_ALIAS_FLAG);
                amber.setShader(new LinearGradient(0, s * 0.20f, 0, s * 0.80f, 0xFFFFB340, 0xFFFF6B00, Shader.TileMode.CLAMP));
                Path h1 = new Path();
                h1.moveTo(cx, s * 0.22f);
                h1.lineTo(s * 0.78f, s * 0.48f);
                h1.lineTo(s * 0.70f, s * 0.48f);
                h1.lineTo(s * 0.70f, s * 0.76f);
                h1.lineTo(s * 0.30f, s * 0.76f);
                h1.lineTo(s * 0.30f, s * 0.48f);
                h1.lineTo(s * 0.22f, s * 0.48f);
                h1.close();
                c.drawPath(h1, amber);
                break;
            }
            default:
                drawSquircleEmblem(c, s, iconType);
                break;
        }
    }

    private static void drawGlyphOnCanvas(Canvas c, int s, int glyphId, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        switch (glyphId) {
            case GLYPH_GRID: {
                // Signature Apple CarPlay 3x3 rounded grid squares button
                float cell = s * 0.16f;
                float gap = s * 0.09f;
                float total = 3 * cell + 2 * gap;
                float start = (s - total) * 0.5f;
                float r = cell * 0.28f;
                for (int row = 0; row < 3; row++) {
                    for (int col = 0; col < 3; col++) {
                        float left = start + col * (cell + gap);
                        float top = start + row * (cell + gap);
                        c.drawRoundRect(new RectF(left, top, left + cell, top + cell), r, r, p);
                    }
                }
                break;
            }
            case GLYPH_DASHBOARD: {
                // Signature Apple CarPlay Split Dashboard icon (1 tall left + 2 stacked right)
                float pad = s * 0.20f;
                float gap = s * 0.08f;
                float leftW = s * 0.29f;
                float rightLeft = pad + leftW + gap;
                float rightRight = s - pad;
                float top = pad;
                float bottom = s - pad;
                float midTop = top + (bottom - top - gap) * 0.5f;
                float r = s * 0.07f;

                c.drawRoundRect(new RectF(pad, top, pad + leftW, bottom), r, r, p);
                c.drawRoundRect(new RectF(rightLeft, top, rightRight, midTop), r, r, p);
                c.drawRoundRect(new RectF(rightLeft, midTop + gap, rightRight, bottom), r, r, p);
                break;
            }
            case GLYPH_PLAY: {
                Path tri = new Path();
                tri.moveTo(s * 0.34f, s * 0.24f);
                tri.lineTo(s * 0.76f, s * 0.50f);
                tri.lineTo(s * 0.34f, s * 0.76f);
                tri.close();
                c.drawPath(tri, p);
                break;
            }
            case GLYPH_PAUSE: {
                float r = s * 0.05f;
                c.drawRoundRect(new RectF(s * 0.30f, s * 0.25f, s * 0.44f, s * 0.75f), r, r, p);
                c.drawRoundRect(new RectF(s * 0.56f, s * 0.25f, s * 0.70f, s * 0.75f), r, r, p);
                break;
            }
            case GLYPH_PREV: {
                float r = s * 0.04f;
                c.drawRoundRect(new RectF(s * 0.22f, s * 0.29f, s * 0.30f, s * 0.71f), r, r, p);
                Path t1 = new Path();
                t1.moveTo(s * 0.55f, s * 0.29f);
                t1.lineTo(s * 0.31f, s * 0.50f);
                t1.lineTo(s * 0.55f, s * 0.71f);
                t1.close();
                c.drawPath(t1, p);
                Path t2 = new Path();
                t2.moveTo(s * 0.80f, s * 0.29f);
                t2.lineTo(s * 0.56f, s * 0.50f);
                t2.lineTo(s * 0.80f, s * 0.71f);
                t2.close();
                c.drawPath(t2, p);
                break;
            }
            case GLYPH_NEXT: {
                float r = s * 0.04f;
                c.drawRoundRect(new RectF(s * 0.70f, s * 0.29f, s * 0.78f, s * 0.71f), r, r, p);
                Path t1 = new Path();
                t1.moveTo(s * 0.20f, s * 0.29f);
                t1.lineTo(s * 0.44f, s * 0.50f);
                t1.lineTo(s * 0.20f, s * 0.71f);
                t1.close();
                c.drawPath(t1, p);
                Path t2 = new Path();
                t2.moveTo(s * 0.45f, s * 0.29f);
                t2.lineTo(s * 0.69f, s * 0.50f);
                t2.lineTo(s * 0.45f, s * 0.71f);
                t2.close();
                c.drawPath(t2, p);
                break;
            }
            case GLYPH_FULLSCREEN_ON: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.09f);
                float a = s * 0.22f, b = s * 0.40f, d = s * 0.78f, e = s * 0.60f;
                c.drawLine(a, b, a, a, st);
                c.drawLine(a, a, b, a, st);
                c.drawLine(e, a, d, a, st);
                c.drawLine(d, a, d, b, st);
                c.drawLine(a, e, a, d, st);
                c.drawLine(a, d, b, d, st);
                c.drawLine(e, d, d, d, st);
                c.drawLine(d, d, d, e, st);
                break;
            }
            case GLYPH_FULLSCREEN_OFF: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.09f);
                float a = s * 0.20f, b = s * 0.39f, d = s * 0.80f, e = s * 0.61f;
                c.drawLine(a, b, b, b, st);
                c.drawLine(b, b, b, a, st);
                c.drawLine(e, a, e, b, st);
                c.drawLine(e, b, d, b, st);
                c.drawLine(a, e, b, e, st);
                c.drawLine(b, e, b, d, st);
                c.drawLine(e, d, e, e, st);
                c.drawLine(e, e, d, e, st);
                break;
            }
            case GLYPH_SEARCH: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.10f);
                c.drawCircle(s * 0.43f, s * 0.43f, s * 0.21f, st);
                c.drawLine(s * 0.59f, s * 0.59f, s * 0.78f, s * 0.78f, st);
                break;
            }
            case GLYPH_CHEVRON: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.11f);
                Path ch = new Path();
                ch.moveTo(s * 0.38f, s * 0.25f);
                ch.lineTo(s * 0.64f, s * 0.50f);
                ch.lineTo(s * 0.38f, s * 0.75f);
                c.drawPath(ch, st);
                break;
            }
            case GLYPH_SIDEBAR: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.09f);
                RectF box = new RectF(s * 0.16f, s * 0.22f, s * 0.84f, s * 0.78f);
                c.drawRoundRect(box, s * 0.10f, s * 0.10f, st);
                c.drawRect(new RectF(s * 0.58f, s * 0.26f, s * 0.80f, s * 0.74f), p);
                break;
            }
            case GLYPH_YT_HOME: {
                Path house = new Path();
                house.moveTo(s * 0.50f, s * 0.16f);
                house.lineTo(s * 0.84f, s * 0.44f);
                house.lineTo(s * 0.74f, s * 0.44f);
                house.lineTo(s * 0.74f, s * 0.82f);
                house.lineTo(s * 0.57f, s * 0.82f);
                house.lineTo(s * 0.57f, s * 0.58f);
                house.lineTo(s * 0.43f, s * 0.58f);
                house.lineTo(s * 0.43f, s * 0.82f);
                house.lineTo(s * 0.26f, s * 0.82f);
                house.lineTo(s * 0.26f, s * 0.44f);
                house.lineTo(s * 0.16f, s * 0.44f);
                house.close();
                c.drawPath(house, p);
                break;
            }
            case GLYPH_YT_HISTORY: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.085f);
                RectF arc = new RectF(s * 0.22f, s * 0.20f, s * 0.82f, s * 0.80f);
                c.drawArc(arc, -155f, 305f, false, st);
                Path arrow = new Path();
                arrow.moveTo(s * 0.14f, s * 0.26f);
                arrow.lineTo(s * 0.18f, s * 0.46f);
                arrow.lineTo(s * 0.34f, s * 0.34f);
                arrow.close();
                c.drawPath(arrow, p);
                c.drawLine(s * 0.52f, s * 0.34f, s * 0.52f, s * 0.53f, st);
                c.drawLine(s * 0.52f, s * 0.53f, s * 0.65f, s * 0.61f, st);
                break;
            }
            case GLYPH_YT_PLAYLIST: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.085f);
                c.drawLine(s * 0.18f, s * 0.30f, s * 0.78f, s * 0.30f, st);
                c.drawLine(s * 0.18f, s * 0.48f, s * 0.78f, s * 0.48f, st);
                c.drawLine(s * 0.18f, s * 0.66f, s * 0.52f, s * 0.66f, st);
                Path tri = new Path();
                tri.moveTo(s * 0.61f, s * 0.56f);
                tri.lineTo(s * 0.84f, s * 0.68f);
                tri.lineTo(s * 0.61f, s * 0.80f);
                tri.close();
                c.drawPath(tri, p);
                break;
            }
            case GLYPH_YT_HEART_OUTLINE:
            case GLYPH_YT_HEART_FILLED: {
                Path heart = new Path();
                float cx = s * 0.50f;
                heart.moveTo(cx, s * 0.80f);
                heart.cubicTo(s * 0.16f, s * 0.58f, s * 0.14f, s * 0.24f, s * 0.35f, s * 0.22f);
                heart.cubicTo(s * 0.44f, s * 0.21f, cx, s * 0.31f, cx, s * 0.35f);
                heart.cubicTo(cx, s * 0.31f, s * 0.56f, s * 0.21f, s * 0.65f, s * 0.22f);
                heart.cubicTo(s * 0.86f, s * 0.24f, s * 0.84f, s * 0.58f, cx, s * 0.80f);
                heart.close();
                if (glyphId == GLYPH_YT_HEART_OUTLINE) {
                    Paint st = new Paint(p);
                    st.setStyle(Paint.Style.STROKE);
                    st.setStrokeWidth(s * 0.085f);
                    c.drawPath(heart, st);
                } else {
                    c.drawPath(heart, p);
                }
                break;
            }
            case GLYPH_YT_CHANNEL: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.085f);
                c.drawRoundRect(new RectF(s * 0.16f, s * 0.26f, s * 0.84f, s * 0.72f), s * 0.10f, s * 0.10f, st);
                c.drawLine(s * 0.34f, s * 0.82f, s * 0.66f, s * 0.82f, st);
                Path play = new Path();
                play.moveTo(s * 0.43f, s * 0.39f);
                play.lineTo(s * 0.63f, s * 0.49f);
                play.lineTo(s * 0.43f, s * 0.59f);
                play.close();
                c.drawPath(play, p);
                break;
            }
            case GLYPH_YT_LOCAL: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.085f);
                c.drawCircle(s * 0.33f, s * 0.70f, s * 0.11f, p);
                c.drawCircle(s * 0.67f, s * 0.63f, s * 0.11f, p);
                c.drawLine(s * 0.41f, s * 0.68f, s * 0.41f, s * 0.28f, st);
                c.drawLine(s * 0.75f, s * 0.61f, s * 0.75f, s * 0.22f, st);
                c.drawLine(s * 0.41f, s * 0.28f, s * 0.75f, s * 0.22f, st);
                break;
            }
            case GLYPH_KEYBOARD: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.08f);
                c.drawRoundRect(new RectF(s * 0.12f, s * 0.26f, s * 0.88f, s * 0.74f), s * 0.09f, s * 0.09f, st);
                float kw = s * 0.10f;
                float kh = s * 0.09f;
                float[] xs = new float[]{0.22f, 0.37f, 0.52f, 0.67f};
                for (float kx : xs) {
                    c.drawRoundRect(new RectF(s * kx, s * 0.36f, s * kx + kw, s * 0.36f + kh), 2f, 2f, p);
                }
                c.drawRoundRect(new RectF(s * 0.26f, s * 0.54f, s * 0.74f, s * 0.63f), 2f, 2f, p);
                break;
            }
            case GLYPH_BACK_ARROW: {
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.095f);
                st.setStrokeCap(Paint.Cap.ROUND);
                st.setStrokeJoin(Paint.Join.ROUND);
                Path arr = new Path();
                arr.moveTo(s * 0.52f, s * 0.26f);
                arr.lineTo(s * 0.26f, s * 0.50f);
                arr.lineTo(s * 0.52f, s * 0.74f);
                c.drawPath(arr, st);
                c.drawLine(s * 0.28f, s * 0.50f, s * 0.76f, s * 0.50f, st);
                break;
            }
            case GLYPH_SQUARE_HOME: {
                // Iconic iOS 26 CarPlay rounded-square outline button at bottom of left glass bar
                Paint st = new Paint(p);
                st.setStyle(Paint.Style.STROKE);
                st.setStrokeWidth(s * 0.092f);
                RectF sq = new RectF(s * 0.17f, s * 0.17f, s * 0.83f, s * 0.83f);
                c.drawRoundRect(sq, s * 0.23f, s * 0.23f, st);
                break;
            }
        }
    }
}
