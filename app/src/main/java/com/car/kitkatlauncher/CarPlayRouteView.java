package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.LruCache;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Clean 3D/2D navigation map view for low-RAM car head units (API 16+).
 * Features hardware-safe Camera 3D perspective with strict pre-projection frustum clipping
 * (zero w<=0 line explosions), monotonic U-turn progress tracking, zoom-in during turns +
 * ~50m post-turn hold, and moderate cruise zoom without jittery animations or visual clutter.
 */
public class CarPlayRouteView extends View {

    public static final int CAMERA_OVERVIEW = 0;
    public static final int CAMERA_FOLLOW_NORTH = 1;
    public static final int CAMERA_NAV_HEADING = 2;
    public static final int CAMERA_MANUAL = 3;

    private static final int TILE_SIZE = 256;
    private static final float MIN_ZOOM = 4.5f;
    private static final float MAX_ZOOM = 21.0f;
    private static final int MAX_NATIVE_TILE_ZOOM = 19;

    private static final String TILE_URL_GOOGLE_HTTPS =
            "https://mt1.google.com/vt/lyrs=m&x=%d&y=%d&z=%d&hl=vi";
    private static final String TILE_URL_GOOGLE_HTTP =
            "http://mt1.google.com/vt/lyrs=m&x=%d&y=%d&z=%d&hl=vi";
    private static final String TILE_URL_GOOGLE_NOLABEL_HTTPS =
            "https://mt1.google.com/vt/lyrs=m&x=%d&y=%d&z=%d&hl=vi&apistyle=s.e%%3Al%%7Cp.v%%3Aoff";
    private static final String TILE_URL_GOOGLE_NOLABEL_HTTP =
            "http://mt1.google.com/vt/lyrs=m&x=%d&y=%d&z=%d&hl=vi&apistyle=s.e%%3Al%%7Cp.v%%3Aoff";
    private static final String TILE_URL_ARCGIS_LIGHT_BASE =
            "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Light_Gray_Base/MapServer/tile/%d/%d/%d";
    private static final String TILE_URL_TOPO =
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/%d/%d/%d";
    private static final String TILE_URL_TOPO_HTTP =
            "http://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/%d/%d/%d";
    private static final String TILE_URL_OSM =
            "https://tile.openstreetmap.org/%d/%d/%d.png";
    private static final String TILE_URL_SATELLITE_HYBRID =
            "https://mt1.google.com/vt/lyrs=y&x=%d&y=%d&z=%d&hl=vi";
    private static final String TILE_URL_SATELLITE_NOLABEL =
            "https://mt1.google.com/vt/lyrs=s&x=%d&y=%d&z=%d";
    private static final String TILE_URL_ARCGIS_SAT =
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/%d/%d/%d";
    private static final String TILE_URL_TRAFFIC_HYBRID =
            "https://mt1.google.com/vt/lyrs=m@221097413,traffic&x=%d&y=%d&z=%d&hl=vi";
    private static final String TILE_URL_TRAFFIC_NOLABEL =
            "https://mt1.google.com/vt/lyrs=m@221097413,traffic&x=%d&y=%d&z=%d&hl=vi&apistyle=s.e%%3Al%%7Cp.v%%3Aoff";

    private static final Set<String> NATIVE_VECTOR_KEYS = Collections.synchronizedSet(new HashSet<>());
    private static final LruCache<String, Bitmap> SHARED_TILE_CACHE = new LruCache<String, Bitmap>(80) {
        @Override
        protected void entryRemoved(boolean evicted, String key, Bitmap oldValue, Bitmap newValue) {
            if (key != null && newValue == null) {
                NATIVE_VECTOR_KEYS.remove(key);
            }
        }
    };
    private static final Set<String> IN_FLIGHT_TILES = Collections.synchronizedSet(new HashSet<>());
    private static final List<RoadLabel> SHARED_ROAD_LABELS = Collections.synchronizedList(new ArrayList<>());
    private static volatile double lastLabelFetchLat = Double.NaN;
    private static volatile double lastLabelFetchLon = Double.NaN;
    private static volatile long lastLabelFetchAtMs = 0L;
    private static volatile boolean labelFetchInFlight = false;
    private static final ExecutorService TILE_POOL = Executors.newFixedThreadPool(5);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static volatile OkHttpClient sharedTileClient;
    private static volatile OkHttpClient fastTileClient;
    private static volatile OfflineMapStore sharedOfflineStore;
    private static volatile OfflineVectorTileProvider sharedVectorProvider;
    private static volatile TrafficAlertStore sharedTrafficStore;
    private static volatile Context appCtxForNet;

    private static final class RoadLabel {
        final double lat;
        final double lon;
        final String text;
        final int priority;

        RoadLabel(double lat, double lon, String text, int priority) {
            this.lat = lat;
            this.lon = lon;
            this.text = text;
            this.priority = priority;
        }
    }

    private final Paint tileDayPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint tileNightPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint tileNativeVectorPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint altRoutePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routeShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routeOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routePastPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routeActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routeChevronPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path routeChevronPath = new Path();
    private final Paint markerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carConePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF carConeRect = new RectF();
    private float cachedCarConeRadius = -1f;
    private boolean cachedCarConeGps = true;
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mapLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<RectF> usedLabelRects = new ArrayList<>();
    private final Paint horizonFogPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint frameRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Camera camera3D = new Camera();
    private final Matrix perspectiveMatrix = new Matrix();
    private final Matrix invPerspectiveMatrix = new Matrix();
    private final Matrix worldToScreenMatrix = new Matrix();
    private final Matrix invWorldToScreenMatrix = new Matrix();
    private final float[] cornerPts = new float[8];
    private final float[] tagProjPt = new float[2];
    private final float[] touchUnprojPts = new float[4];

    private int cachedFogHeight = -1;
    private boolean cachedFogDark = false;

    private List<RouteResolver.RouteData> candidateRoutes = Collections.emptyList();
    private int selectedRouteIndex = 0;
    private RouteResolver.RouteData route;

    private double carLat = 0.0;
    private double carLon = 0.0;
    private float carBearingDeg = 0f;
    private float carSpeedKmh = 0f;
    private double distToNextTurnMeters = -1.0;
    private double distSinceLastTurnMeters = -1.0;
    private int activeStepIndex = 0;
    private int progressPolyIdx = 0;
    private boolean hasCarFix = false;
    private MapDisplaySettings displaySettings = new MapDisplaySettings();
    private final Paint whiteTurnOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whiteTurnFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint poiFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint poiStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint poiTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public interface OnCandidateRouteTapListener {
        void onCandidateRouteTapped(int routeIndex);
    }

    private static final class CandidatePillHit {
        final RectF rect;
        final int routeIndex;

        CandidatePillHit(RectF rect, int routeIndex) {
            this.rect = rect;
            this.routeIndex = routeIndex;
        }
    }

    private int cameraMode = CAMERA_NAV_HEADING;
    private boolean routePreviewMode = false;
    private boolean headingUpEnabled = true;
    private boolean mode3DEnabled = true;
    private boolean darkStyle = false;
    private boolean interactive = false;
    private OnCandidateRouteTapListener candidateRouteTapListener;
    private final List<CandidatePillHit> candidatePillHits = new ArrayList<>();

    private double manualCenterLat = 21.0285;
    private double manualCenterLon = 105.8542;
    private float manualZoom = 17.0f;
    private float manualRotDeg = 0f;
    private float settledFollowZoom = -1f;

    private double lastDrawnCenterLat = 21.0285;
    private double lastDrawnCenterLon = 105.8542;
    private float lastDrawnZoom = 17.0f;
    private float lastDrawnRotDeg = 0f;
    private float lastDrawnTiltDeg = 0f;
    private float lastPivotX = 0f;
    private float lastPivotY = 0f;

    private Runnable cameraChangedListener;
    private ScaleGestureDetector scaleDetector;
    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private boolean isDragging = false;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private long lastTapDownMs = 0L;
    private float lastTapDownX = 0f;
    private float lastTapDownY = 0f;
    private boolean didPanOrZoomThisGesture = false;

    public CarPlayRouteView(Context context) {
        super(context);
        init(context);
    }

    public CarPlayRouteView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CarPlayRouteView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    public static void setTileClient(OkHttpClient client) {
        sharedTileClient = client;
        fastTileClient = NetHealthChecker.deriveFastClient(client, 2200L, 3500L);
    }

    public static void configureOfflineTileSources(
            Context context, OfflineMapStore store, OfflineVectorTileProvider vectorProvider) {
        if (context != null) appCtxForNet = context.getApplicationContext();
        sharedOfflineStore = store;
        sharedVectorProvider = vectorProvider;
        clearSharedTileCache();
    }

    public static void setTrafficAlertStore(TrafficAlertStore store) {
        sharedTrafficStore = store;
    }

    public void setDisplaySettings(MapDisplaySettings settings) {
        if (settings != null) {
            this.displaySettings = settings;
            this.darkStyle = settings.isDarkRendering();
            this.cachedFogHeight = -1;
            invalidate();
        }
    }

    public static void clearSharedTileCache() {
        SHARED_TILE_CACHE.evictAll();
        NATIVE_VECTOR_KEYS.clear();
        IN_FLIGHT_TILES.clear();
    }

    private void init(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) {
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
        ColorMatrix dayAppleCm = new ColorMatrix(new float[]{
                0.955f, 0f,     0f,     0f, 11f,
                0f,     0.962f, 0f,     0f, 10f,
                0f,     0f,     0.950f, 0f, 10f,
                0f,     0f,     0f,     1f, 0f
        });
        tileDayPaint.setColorFilter(new ColorMatrixColorFilter(dayAppleCm));

        ColorMatrix nightCm = new ColorMatrix(new float[]{
                -0.445f, -0.475f,  0.088f, 0f, 214f,
                -0.365f, -0.405f, -0.095f, 0f, 224f,
                -0.285f, -0.680f,  0.045f, 0f, 256f,
                 0f,      0f,      0f,     1f,   0f
        });
        tileNightPaint.setColorFilter(new ColorMatrixColorFilter(nightCm));

        altRoutePaint.setStyle(Paint.Style.STROKE);
        altRoutePaint.setStrokeCap(Paint.Cap.ROUND);
        altRoutePaint.setStrokeJoin(Paint.Join.ROUND);

        routeShadowPaint.setStyle(Paint.Style.STROKE);
        routeShadowPaint.setStrokeCap(Paint.Cap.ROUND);
        routeShadowPaint.setStrokeJoin(Paint.Join.ROUND);

        routeOutlinePaint.setStyle(Paint.Style.STROKE);
        routeOutlinePaint.setStrokeCap(Paint.Cap.ROUND);
        routeOutlinePaint.setStrokeJoin(Paint.Join.ROUND);

        routePastPaint.setStyle(Paint.Style.STROKE);
        routePastPaint.setStrokeCap(Paint.Cap.ROUND);
        routePastPaint.setStrokeJoin(Paint.Join.ROUND);

        routeActivePaint.setStyle(Paint.Style.STROKE);
        routeActivePaint.setStrokeCap(Paint.Cap.ROUND);
        routeActivePaint.setStrokeJoin(Paint.Join.ROUND);

        routeChevronPaint.setStyle(Paint.Style.STROKE);
        routeChevronPaint.setStrokeCap(Paint.Cap.ROUND);
        routeChevronPaint.setStrokeJoin(Paint.Join.ROUND);
        routeChevronPaint.setColor(0xE8F4FAFF);

        markerRimPaint.setStyle(Paint.Style.STROKE);
        markerRimPaint.setColor(0xFFFFFFFF);
        markerHaloPaint.setStyle(Paint.Style.FILL);
        frameRimPaint.setStyle(Paint.Style.STROKE);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        mapLabelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        mapLabelPaint.setTextAlign(Paint.Align.CENTER);
        labelHaloPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelHaloPaint.setTextAlign(Paint.Align.CENTER);
        labelHaloPaint.setStyle(Paint.Style.STROKE);
        labelHaloPaint.setStrokeJoin(Paint.Join.ROUND);

        whiteTurnOutlinePaint.setStyle(Paint.Style.STROKE);
        whiteTurnOutlinePaint.setStrokeCap(Paint.Cap.ROUND);
        whiteTurnOutlinePaint.setStrokeJoin(Paint.Join.ROUND);
        whiteTurnOutlinePaint.setColor(0xFF1D4ED8);

        whiteTurnFillPaint.setStyle(Paint.Style.STROKE);
        whiteTurnFillPaint.setStrokeCap(Paint.Cap.ROUND);
        whiteTurnFillPaint.setStrokeJoin(Paint.Join.ROUND);
        whiteTurnFillPaint.setColor(0xFFFFFFFF);

        calloutBgPaint.setStyle(Paint.Style.FILL);
        poiFillPaint.setStyle(Paint.Style.FILL);
        poiStrokePaint.setStyle(Paint.Style.STROKE);
        poiTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        poiTextPaint.setTextAlign(Paint.Align.CENTER);

        scaleDetector = new ScaleGestureDetector(ctx, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector detector) {
                enterManualCameraFromCurrent();
                didPanOrZoomThisGesture = true;
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                if (Float.isNaN(factor) || Float.isInfinite(factor) || factor <= 0f) return false;
                float nextZoom = (float) (manualZoom + Math.log(factor) / Math.log(2.0));
                manualZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, nextZoom));
                didPanOrZoomThisGesture = true;
                notifyCameraChanged();
                invalidate();
                return true;
            }
        });
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
    }

    public void setCameraChangedListener(Runnable listener) {
        this.cameraChangedListener = listener;
    }

    public void setOnCandidateRouteTapListener(OnCandidateRouteTapListener listener) {
        this.candidateRouteTapListener = listener;
    }

    public void setRoutePreviewMode(boolean preview) {
        if (this.routePreviewMode != preview) {
            this.routePreviewMode = preview;
            if (preview) {
                this.cameraMode = CAMERA_OVERVIEW;
            }
            notifyCameraChanged();
            invalidate();
        } else if (preview && this.cameraMode != CAMERA_OVERVIEW) {
            this.cameraMode = CAMERA_OVERVIEW;
            invalidate();
        }
    }

    public boolean isRoutePreviewMode() {
        return routePreviewMode;
    }

    public void setDarkStyle(boolean dark) {
        if (this.darkStyle != dark) {
            this.darkStyle = dark;
            cachedFogHeight = -1;
            invalidate();
        }
    }

    public boolean isDarkStyle() {
        return darkStyle;
    }

    public void setHeadingUpEnabled(boolean enabled) {
        if (this.headingUpEnabled != enabled) {
            this.headingUpEnabled = enabled;
            if (!enabled) {
                manualRotDeg = 0f;
            }
            if (cameraMode == CAMERA_FOLLOW_NORTH || cameraMode == CAMERA_NAV_HEADING) {
                cameraMode = enabled ? CAMERA_NAV_HEADING : CAMERA_FOLLOW_NORTH;
            }
            notifyCameraChanged();
            invalidate();
        }
    }

    public boolean isHeadingUpEnabled() {
        return headingUpEnabled;
    }

    public void setMode3DEnabled(boolean enabled) {
        if (this.mode3DEnabled != enabled) {
            this.mode3DEnabled = enabled;
            notifyCameraChanged();
            invalidate();
        }
    }

    public boolean isMode3DEnabled() {
        return mode3DEnabled;
    }

    public int getCameraMode() {
        return cameraMode;
    }

    public boolean isManualCameraMode() {
        return cameraMode == CAMERA_MANUAL;
    }

    public void setRoutes(List<RouteResolver.RouteData> routes, int selectedIndex) {
        this.candidateRoutes = routes != null ? routes : Collections.emptyList();
        this.selectedRouteIndex = selectedIndex;
        if (!this.candidateRoutes.isEmpty()) {
            int safe = Math.max(0, Math.min(this.candidateRoutes.size() - 1, selectedIndex));
            this.selectedRouteIndex = safe;
            this.route = this.candidateRoutes.get(safe);
        } else {
            this.route = null;
        }
        this.activeStepIndex = 0;
        this.progressPolyIdx = 0;
        this.distSinceLastTurnMeters = -1.0;

        if (this.route != null) {
            boolean nearRoute = hasCarFix && minDistToRouteMeters(this.route, carLat, carLon) <= 3000.0;
            if (routePreviewMode || !nearRoute) {
                this.cameraMode = CAMERA_OVERVIEW;
            } else {
                this.cameraMode = headingUpEnabled ? CAMERA_NAV_HEADING : CAMERA_FOLLOW_NORTH;
            }
        }
        notifyCameraChanged();
        invalidate();
    }

    public void setRoute(RouteResolver.RouteData route) {
        this.route = route;
        this.candidateRoutes = route != null ? Collections.singletonList(route) : Collections.emptyList();
        this.selectedRouteIndex = 0;
        this.activeStepIndex = 0;
        this.progressPolyIdx = 0;
        this.distSinceLastTurnMeters = -1.0;
        if (route == null && hasCarFix) {
            this.cameraMode = headingUpEnabled ? CAMERA_NAV_HEADING : CAMERA_FOLLOW_NORTH;
        }
        notifyCameraChanged();
        invalidate();
    }

    public void resetProgressIndex() {
        this.progressPolyIdx = 0;
        this.distSinceLastTurnMeters = -1.0;
    }

    public void updateCarPosition(double lat, double lon, float bearingDeg, int stepIdx, boolean gpsValid) {
        updateCarPosition(lat, lon, bearingDeg, stepIdx, gpsValid,
                this.carSpeedKmh, this.distToNextTurnMeters, this.distSinceLastTurnMeters);
    }

    public void updateCarPosition(double lat, double lon, float bearingDeg, int stepIdx,
                                  boolean gpsValid, float speedKmh,
                                  double distToNextTurnMeters, double distSinceLastTurnMeters) {
        this.carLat = lat;
        this.carLon = lon;
        this.carBearingDeg = bearingDeg;
        this.activeStepIndex = Math.max(0, stepIdx);
        this.hasCarFix = gpsValid;
        this.carSpeedKmh = Math.max(0f, speedKmh);
        this.distToNextTurnMeters = distToNextTurnMeters;
        this.distSinceLastTurnMeters = distSinceLastTurnMeters;
        invalidate();
    }

    public void setFollowCarMode(boolean follow) {
        if (follow) {
            this.cameraMode = headingUpEnabled ? CAMERA_NAV_HEADING : CAMERA_FOLLOW_NORTH;
        } else {
            this.cameraMode = CAMERA_OVERVIEW;
        }
        notifyCameraChanged();
        invalidate();
    }

    public boolean isFollowCarMode() {
        return cameraMode == CAMERA_FOLLOW_NORTH || cameraMode == CAMERA_NAV_HEADING;
    }

    public void recenterOnCar() {
        this.cameraMode = headingUpEnabled ? CAMERA_NAV_HEADING : CAMERA_FOLLOW_NORTH;
        notifyCameraChanged();
        invalidate();
    }

    public void zoomIn() {
        enterManualCameraFromCurrent();
        manualZoom = Math.min(MAX_ZOOM, manualZoom + 1.0f);
        notifyCameraChanged();
        invalidate();
    }

    public void zoomOut() {
        enterManualCameraFromCurrent();
        manualZoom = Math.max(MIN_ZOOM, manualZoom - 1.0f);
        notifyCameraChanged();
        invalidate();
    }

    private void enterManualCameraFromCurrent() {
        if (cameraMode != CAMERA_MANUAL) {
            double worldSize = TILE_SIZE * Math.pow(2.0, lastDrawnZoom);
            float sx = (getWidth() * 0.5f) - lastPivotX;
            float sy = (getHeight() * 0.5f) - lastPivotY;
            double rad = Math.toRadians(lastDrawnRotDeg);
            double wx = lonToWorldX(lastDrawnCenterLon, worldSize)
                    + sx * Math.cos(rad) - sy * Math.sin(rad);
            double wy = latToWorldY(lastDrawnCenterLat, worldSize)
                    + sx * Math.sin(rad) + sy * Math.cos(rad);
            manualCenterLon = Math.max(-180.0, Math.min(180.0, worldXToLon(wx, worldSize)));
            manualCenterLat = Math.max(-84.0, Math.min(84.0, worldYToLat(wy, worldSize)));
            manualZoom = lastDrawnZoom;
            manualRotDeg = lastDrawnRotDeg;
            cameraMode = CAMERA_MANUAL;
        }
    }

    private void notifyCameraChanged() {
        if (cameraChangedListener != null) {
            cameraChangedListener.run();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactive) {
            return super.onTouchEvent(event);
        }
        if (scaleDetector != null) {
            scaleDetector.onTouchEvent(event);
        }
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                isDragging = false;
                didPanOrZoomThisGesture = false;
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                activePointerId = event.getPointerId(0);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (scaleDetector != null && scaleDetector.isInProgress()) {
                    return true;
                }
                int idx = event.findPointerIndex(activePointerId);
                if (idx < 0) return true;
                float x = event.getX(idx);
                float y = event.getY(idx);
                float dx = x - lastTouchX;
                float dy = y - lastTouchY;
                if (!isDragging && (Math.abs(dx) > 6f || Math.abs(dy) > 6f)) {
                    isDragging = true;
                    didPanOrZoomThisGesture = true;
                    enterManualCameraFromCurrent();
                }
                if (isDragging) {
                    panByScreenPoints(lastTouchX, lastTouchY, x, y);
                    lastTouchX = x;
                    lastTouchY = y;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                didPanOrZoomThisGesture = true;
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int pointerIdx = event.getActionIndex();
                int pointerId = event.getPointerId(pointerIdx);
                if (pointerId == activePointerId) {
                    int newIdx = pointerIdx == 0 ? 1 : 0;
                    if (newIdx < event.getPointerCount()) {
                        lastTouchX = event.getX(newIdx);
                        lastTouchY = event.getY(newIdx);
                        activePointerId = event.getPointerId(newIdx);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (isDragging) {
                    notifyCameraChanged();
                } else if (!didPanOrZoomThisGesture) {
                    if (routePreviewMode && candidateRouteTapListener != null && !candidatePillHits.isEmpty()) {
                        float pad = 12f * getResources().getDisplayMetrics().density;
                        float tx = event.getX();
                        float ty = event.getY();
                        for (int i = candidatePillHits.size() - 1; i >= 0; i--) {
                            CandidatePillHit hit = candidatePillHits.get(i);
                            if (tx >= hit.rect.left - pad && tx <= hit.rect.right + pad
                                    && ty >= hit.rect.top - pad && ty <= hit.rect.bottom + pad) {
                                candidateRouteTapListener.onCandidateRouteTapped(hit.routeIndex);
                                isDragging = false;
                                activePointerId = MotionEvent.INVALID_POINTER_ID;
                                return true;
                            }
                        }
                    }
                    long now = System.currentTimeMillis();
                    float dxTap = event.getX() - lastTapDownX;
                    float dyTap = event.getY() - lastTapDownY;
                    if (now - lastTapDownMs < 320L && Math.hypot(dxTap, dyTap) < 64f) {
                        enterManualCameraFromCurrent();
                        manualZoom = Math.min(MAX_ZOOM, manualZoom + 1.25f);
                        notifyCameraChanged();
                        invalidate();
                        lastTapDownMs = 0L;
                    } else {
                        lastTapDownMs = now;
                        lastTapDownX = event.getX();
                        lastTapDownY = event.getY();
                    }
                }
                isDragging = false;
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void panByScreenPoints(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        if (lastDrawnTiltDeg > 0.5f && perspectiveMatrix.invert(invPerspectiveMatrix)) {
            touchUnprojPts[0] = x0;
            touchUnprojPts[1] = y0;
            touchUnprojPts[2] = x1;
            touchUnprojPts[3] = y1;
            invPerspectiveMatrix.mapPoints(touchUnprojPts);
            float udx = touchUnprojPts[2] - touchUnprojPts[0];
            float udy = touchUnprojPts[3] - touchUnprojPts[1];
            if (Math.hypot(udx, udy) < 400f) {
                dx = udx;
                dy = udy;
            }
        }

        double worldSize = TILE_SIZE * Math.pow(2.0, manualZoom);
        double rad = Math.toRadians(lastDrawnRotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double dCenterWorldX = -dx * cos + dy * sin;
        double dCenterWorldY = -dx * sin - dy * cos;

        double newWorldX = lonToWorldX(manualCenterLon, worldSize) + dCenterWorldX;
        double newWorldY = latToWorldY(manualCenterLat, worldSize) + dCenterWorldY;

        manualCenterLon = Math.max(-180.0, Math.min(180.0, worldXToLon(newWorldX, worldSize)));
        manualCenterLat = Math.max(-84.0, Math.min(84.0, worldYToLat(newWorldY, worldSize)));
    }

    /**
     * Zooms in cleanly when approaching a turn (<= 220m) or finishing a turn (<= 55m past),
     * then returns to a moderate cruise zoom (> 50m after the turn) with zero continuous wobble.
     */
    private float computeTurnAwareZoom() {
        boolean zoomNav = displaySettings == null || displaySettings.autoZoomNav;
        boolean zoomFree = displaySettings == null || displaySettings.autoZoomFree;
        if (route != null && !zoomNav) {
            if (settledFollowZoom < 0f) settledFollowZoom = interactive ? 16.9f : 15.4f;
            return settledFollowZoom;
        }
        if (route == null && !zoomFree) {
            if (settledFollowZoom < 0f) settledFollowZoom = interactive ? 16.6f : 15.4f;
            return settledFollowZoom;
        }
        boolean approachingTurn = (route != null && distToNextTurnMeters >= 0.0 && distToNextTurnMeters <= 220.0);
        boolean justExitedTurn = (route != null && distSinceLastTurnMeters >= 0.0 && distSinceLastTurnMeters <= 50.0);
        float target = (approachingTurn || justExitedTurn)
                ? (interactive ? 18.2f : 16.8f)
                : (interactive ? 16.9f : 15.4f);

        if (settledFollowZoom < 0f) {
            settledFollowZoom = target;
            return target;
        }
        float diff = target - settledFollowZoom;
        if (Math.abs(diff) <= 0.04f) {
            settledFollowZoom = target;
        } else {
            // Crisp finite step toward target without perpetual animation loop
            settledFollowZoom += diff * 0.35f;
        }
        return settledFollowZoom;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawColor(darkStyle ? 0xFF171E2C : 0xFFF2EFE6);

        double centerLat = hasCarFix ? carLat : 21.0285;
        double centerLon = hasCarFix ? carLon : 105.8542;
        float zoom = interactive ? 16.9f : 15.4f;
        float rotDeg = 0f;
        float tiltDeg = 0f;
        float pivotX = w * 0.5f;
        float pivotY = h * 0.5f;

        if (cameraMode == CAMERA_MANUAL) {
            centerLat = manualCenterLat;
            centerLon = manualCenterLon;
            zoom = manualZoom;
            rotDeg = manualRotDeg;
            tiltDeg = mode3DEnabled ? (interactive ? 36f : 28f) : 0f;
        } else if (route != null && cameraMode == CAMERA_OVERVIEW) {
            double minLat = Math.min(route.originLat, route.destLat);
            double maxLat = Math.max(route.originLat, route.destLat);
            double minLon = Math.min(route.originLon, route.destLon);
            double maxLon = Math.max(route.originLon, route.destLon);
            List<RouteResolver.RouteData> fitList = (candidateRoutes != null && !candidateRoutes.isEmpty())
                    ? candidateRoutes : Collections.singletonList(route);
            for (RouteResolver.RouteData cand : fitList) {
                if (cand == null || cand.polyLats == null || cand.polyLons == null) continue;
                int stride = Math.max(1, cand.polyLats.length / 180);
                for (int i = 0; i < cand.polyLats.length; i += stride) {
                    double pLat = cand.polyLats[i];
                    double pLon = cand.polyLons[i];
                    if (pLat < minLat) minLat = pLat;
                    if (pLat > maxLat) maxLat = pLat;
                    if (pLon < minLon) minLon = pLon;
                    if (pLon > maxLon) maxLon = pLon;
                }
            }
            if (hasCarFix && minDistToRouteMeters(route, carLat, carLon) <= 120000.0) {
                minLat = Math.min(minLat, carLat);
                maxLat = Math.max(maxLat, carLat);
                minLon = Math.min(minLon, carLon);
                maxLon = Math.max(maxLon, carLon);
            }
            float density = getResources().getDisplayMetrics().density;
            float leftInset = (routePreviewMode && interactive) ? Math.min(w * 0.36f, 286f * density) : 0f;
            int fitW = Math.max(180, (int) (w - leftInset));
            pivotX = leftInset + (w - leftInset) * 0.5f;
            centerLat = (minLat + maxLat) * 0.5;
            centerLon = (minLon + maxLon) * 0.5;
            zoom = computeFitZoom(minLat, maxLat, minLon, maxLon, fitW, h, interactive ? 0.72f : 0.78f);
            rotDeg = 0f;
            tiltDeg = 0f;
        } else {
            if (hasCarFix) {
                centerLat = carLat;
                centerLon = carLon;
            } else if (route != null) {
                centerLat = route.originLat;
                centerLon = route.originLon;
            }
            zoom = computeTurnAwareZoom();
            if (cameraMode == CAMERA_NAV_HEADING && headingUpEnabled) {
                rotDeg = carBearingDeg;
                pivotY = mode3DEnabled ? (interactive ? h * 0.67f : h * 0.64f)
                        : (interactive ? h * 0.64f : h * 0.60f);
            } else if (mode3DEnabled) {
                pivotY = interactive ? h * 0.64f : h * 0.61f;
            }
            tiltDeg = mode3DEnabled ? (interactive ? 38f : 30f) : 0f;
        }

        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
        lastDrawnCenterLat = centerLat;
        lastDrawnCenterLon = centerLon;
        lastDrawnZoom = zoom;
        lastDrawnRotDeg = rotDeg;
        lastDrawnTiltDeg = tiltDeg;
        lastPivotX = pivotX;
        lastPivotY = pivotY;

        double exactWorldSize = TILE_SIZE * Math.pow(2.0, zoom);
        double centerPxX = lonToWorldX(centerLon, exactWorldSize);
        double centerPxY = latToWorldY(centerLat, exactWorldSize);

        // Keep Camera eye far enough (>= 1.9*h) so w=0 singularity stays > 3*h below pivot
        perspectiveMatrix.reset();
        if (tiltDeg > 0.5f) {
            float eyeInches = Math.max(16f, (h * 1.9f) / 72f);
            camera3D.save();
            camera3D.setLocation(0f, 0f, -eyeInches);
            camera3D.rotateX(tiltDeg);
            camera3D.getMatrix(perspectiveMatrix);
            camera3D.restore();
            perspectiveMatrix.preTranslate(-pivotX, -pivotY);
            perspectiveMatrix.postTranslate(pivotX, pivotY);
        }

        worldToScreenMatrix.set(perspectiveMatrix);
        worldToScreenMatrix.preTranslate(pivotX, pivotY);
        if (rotDeg != 0f) {
            worldToScreenMatrix.preRotate(-rotDeg);
        }

        float minTileSpanX = -w * 0.65f;
        float maxTileSpanX = w * 0.65f;
        float minTileSpanY = -h * 0.75f;
        float maxTileSpanY = h * 0.65f;
        if (worldToScreenMatrix.invert(invWorldToScreenMatrix)) {
            float topSampleY = tiltDeg > 5f ? (h * 0.14f) : 0f;
            cornerPts[0] = 0f;
            cornerPts[1] = topSampleY;
            cornerPts[2] = w;
            cornerPts[3] = topSampleY;
            cornerPts[4] = 0f;
            cornerPts[5] = h;
            cornerPts[6] = w;
            cornerPts[7] = h;
            invWorldToScreenMatrix.mapPoints(cornerPts);
            minTileSpanX = Math.min(Math.min(cornerPts[0], cornerPts[2]), Math.min(cornerPts[4], cornerPts[6])) - 24f;
            maxTileSpanX = Math.max(Math.max(cornerPts[0], cornerPts[2]), Math.max(cornerPts[4], cornerPts[6])) + 24f;
            minTileSpanY = Math.min(Math.min(cornerPts[1], cornerPts[3]), Math.min(cornerPts[5], cornerPts[7])) - 24f;
            maxTileSpanY = Math.max(Math.max(cornerPts[1], cornerPts[3]), Math.max(cornerPts[5], cornerPts[7])) + 24f;
        }

        int tileZoom = Math.max(3, Math.min(MAX_NATIVE_TILE_ZOOM, (int) Math.floor(zoom)));

        // Strict view-aligned pre-tilt clip bounds: maxRy <= 0.65*h keeps ALL vertices far above w<=0 plane!
        float minRx = -w * 1.35f;
        float maxRx = w * 1.35f;
        float minRy = tiltDeg > 5f ? (-h * 1.55f) : (-h * 0.85f);
        float maxRy = h * 0.65f;

        boolean labelFreeTiles = Math.abs(rotDeg) >= 2.0f;
        if (labelFreeTiles || interactive) {
            maybeFetchRoadLabels(centerLat, centerLon);
        }

        canvas.save();
        if (tiltDeg > 0.5f) {
            canvas.concat(perspectiveMatrix);
        }

        // Layer 1: Tiles rotated in 3D canvas (use label-free base tiles whenever map rotates!)
        canvas.save();
        canvas.translate(pivotX, pivotY);
        if (rotDeg != 0f) {
            canvas.rotate(-rotDeg);
        }
        int drawnTiles = drawSlippyTiles(canvas, tileZoom, exactWorldSize, centerPxX, centerPxY,
                minTileSpanX, maxTileSpanX, minTileSpanY, maxTileSpanY, labelFreeTiles);
        if (drawnTiles == 0) {
            float reach = Math.max(Math.abs(maxTileSpanX - minTileSpanX), Math.abs(maxTileSpanY - minTileSpanY)) * 0.6f;
            drawFallbackGridIfNoTiles(canvas, w, h, reach);
        }
        canvas.restore();

        // Layer 2: Pre-rotated, strictly clipped route geometry & markers on 3D plane (never crosses w<=0!)
        canvas.save();
        canvas.translate(pivotX, pivotY);

        double mLat = hasCarFix ? carLat : (route != null ? route.originLat : centerLat);
        double mLon = hasCarFix ? carLon : (route != null ? route.originLon : centerLon);
        double carRotPt[] = toRotatedOffset(mLat, mLon, exactWorldSize, centerPxX, centerPxY, rotDeg);
        float carRx = (float) carRotPt[0];
        float carRy = (float) carRotPt[1];

        boolean hasProjectedDestTag = false;
        float projectedTagX = 0f;
        float projectedTagY = 0f;

        if (route != null && route.polyLats != null && route.polyLats.length >= 2) {
            drawAllRoutesRotatedClipped(canvas, exactWorldSize, centerPxX, centerPxY, rotDeg,
                    carRx, carRy, minRx, maxRx, minRy, maxRy);
            if (route.destName != null && !route.destName.isEmpty()) {
                double dx = lonToWorldX(route.destLon, exactWorldSize) - centerPxX;
                double dy = latToWorldY(route.destLat, exactWorldSize) - centerPxY;
                tagProjPt[0] = (float) dx;
                tagProjPt[1] = (float) dy;
                worldToScreenMatrix.mapPoints(tagProjPt);
                projectedTagX = tagProjPt[0];
                projectedTagY = tagProjPt[1];
                hasProjectedDestTag = true;
            }
        }

        // Car arrow orientation relative to map rotation: carBearingDeg - rotDeg
        drawCarMarker(canvas, carRx, carRy, carBearingDeg - rotDeg, hasCarFix);

        canvas.restore();
        canvas.restore();

        // Crisp 2D screen-space horizon fade, upright road/POI labels (when rotated), and destination tag
        if (tiltDeg > 5f) {
            drawHorizonAtmosphere(canvas, w, h);
        }
        usedLabelRects.clear();
        candidatePillHits.clear();
        if (hasProjectedDestTag) {
            float d = getResources().getDisplayMetrics().density;
            if (projectedTagX >= -30f && projectedTagX <= w + 30f
                    && projectedTagY >= 24f && projectedTagY <= h + 20f) {
                RectF destBox = drawFloatingTag(canvas, projectedTagX, projectedTagY - 15f * d, route.destName, 10.2f * d);
                if (destBox != null) {
                    usedLabelRects.add(destBox);
                }
            }
        }
        if (interactive && route != null) {
            if (routePreviewMode && candidateRoutes != null && !candidateRoutes.isEmpty()) {
                drawCandidateRouteComparisonPills(canvas, w, h, exactWorldSize, centerPxX, centerPxY);
            } else if (displaySettings == null || displaySettings.showNextTurnCallout) {
                drawBlueTurnCallouts(canvas, w, h, exactWorldSize, centerPxX, centerPxY, rotDeg);
            }
        }
        if (labelFreeTiles) {
            drawUprightScreenLabels(canvas, w, h, exactWorldSize, centerPxX, centerPxY,
                    rotDeg, tiltDeg, carRx, carRy, minRx, maxRx, minRy, maxRy);
        }

        float density = getResources().getDisplayMetrics().density;
        frameRimPaint.setStrokeWidth(1.2f * density);
        frameRimPaint.setColor(darkStyle ? 0x2EFFFFFF : 0x28000000);
        canvas.drawRect(0.6f * density, 0.6f * density, w - 0.6f * density, h - 0.6f * density, frameRimPaint);
    }

    private int drawSlippyTiles(Canvas canvas, int desiredTileZoom, double exactWorldSize,
                                double centerPxX, double centerPxY,
                                float minLocalX, float maxLocalX, float minLocalY, float maxLocalY,
                                boolean labelFree) {
        int tileZoom = desiredTileZoom;
        double scaledTileSize = TILE_SIZE * (exactWorldSize / (TILE_SIZE * Math.pow(2.0, tileZoom)));
        int maxIdx = (1 << tileZoom) - 1;
        int minTileX = (int) Math.floor((centerPxX + minLocalX) / scaledTileSize);
        int maxTileX = (int) Math.floor((centerPxX + maxLocalX) / scaledTileSize);
        int minTileY = Math.max(0, (int) Math.floor((centerPxY + minLocalY) / scaledTileSize));
        int maxTileY = Math.min(maxIdx, (int) Math.floor((centerPxY + maxLocalY) / scaledTileSize));

        int spanCount = (maxTileX - minTileX + 1) * (maxTileY - minTileY + 1);
        while (spanCount > 40 && tileZoom > 5) {
            tileZoom--;
            scaledTileSize = TILE_SIZE * (exactWorldSize / (TILE_SIZE * Math.pow(2.0, tileZoom)));
            maxIdx = (1 << tileZoom) - 1;
            minTileX = (int) Math.floor((centerPxX + minLocalX) / scaledTileSize);
            maxTileX = (int) Math.floor((centerPxX + maxLocalX) / scaledTileSize);
            minTileY = Math.max(0, (int) Math.floor((centerPxY + minLocalY) / scaledTileSize));
            maxTileY = Math.min(maxIdx, (int) Math.floor((centerPxY + maxLocalY) / scaledTileSize));
            spanCount = (maxTileX - minTileX + 1) * (maxTileY - minTileY + 1);
        }
        if (spanCount > 80) return 0;

        int drawn = 0;
        int count = 1 << tileZoom;
        int activeMapType = displaySettings != null ? displaySettings.mapType : MapDisplaySettings.MAP_TYPE_STANDARD;
        boolean nightTheme = (activeMapType == MapDisplaySettings.MAP_TYPE_DARK);
        String prefix;
        if (activeMapType == MapDisplaySettings.MAP_TYPE_SATELLITE) {
            prefix = labelFree ? "sat_nl/" : "sat/";
        } else if (activeMapType == MapDisplaySettings.MAP_TYPE_TRAFFIC) {
            prefix = labelFree ? "tr_nl/" : "tr/";
        } else if (nightTheme) {
            prefix = labelFree ? "dk_nl/" : "dk_t/";
        } else {
            prefix = labelFree ? "nl/" : "t/";
        }
        Rect src = new Rect(0, 0, TILE_SIZE, TILE_SIZE);
        RectF dst = new RectF();
        Paint rasterTilePaint = nightTheme ? tileNightPaint : tileDayPaint;
        for (int ty = minTileY; ty <= maxTileY; ty++) {
            for (int rawTx = minTileX; rawTx <= maxTileX; rawTx++) {
                int tx = ((rawTx % count) + count) % count;
                float left = (float) (rawTx * scaledTileSize - centerPxX);
                float top = (float) (ty * scaledTileSize - centerPxY);
                dst.set(left, top, left + (float) scaledTileSize + 0.9f, top + (float) scaledTileSize + 0.9f);

                String key = prefix + tileZoom + "/" + tx + "/" + ty;
                Bitmap tile = SHARED_TILE_CACHE.get(key);
                if (tile != null && !tile.isRecycled()) {
                    Paint p = NATIVE_VECTOR_KEYS.contains(key) ? tileNativeVectorPaint : rasterTilePaint;
                    canvas.drawBitmap(tile, src, dst, p);
                    drawn++;
                } else {
                    if (drawFallbackParentTile(canvas, prefix, tileZoom, tx, ty, dst, rasterTilePaint)) {
                        drawn++;
                    } else {
                        drawTilePlaceholder(canvas, dst);
                    }
                    requestTileAsync(tileZoom, tx, ty, key, labelFree, activeMapType, nightTheme);
                }
            }
        }
        return drawn;
    }

    private boolean drawFallbackParentTile(Canvas canvas, String prefix, int tileZoom, int tx, int ty,
                                           RectF dst, Paint rasterTilePaint) {
        for (int delta = 1; delta <= 7 && tileZoom - delta >= 3; delta++) {
            int pz = tileZoom - delta;
            int shift = 1 << delta;
            int ptx = tx >> delta;
            int pty = ty >> delta;
            String parentKey = prefix + pz + "/" + ptx + "/" + pty;
            Bitmap parent = SHARED_TILE_CACHE.get(parentKey);
            if (parent != null && !parent.isRecycled()) {
                int subW = Math.max(1, TILE_SIZE / shift);
                int subX = (tx & (shift - 1)) * subW;
                int subY = (ty & (shift - 1)) * subW;
                Rect pSrc = new Rect(subX, subY, subX + subW, subY + subW);
                Paint p = NATIVE_VECTOR_KEYS.contains(parentKey) ? tileNativeVectorPaint : rasterTilePaint;
                canvas.drawBitmap(parent, pSrc, dst, p);
                return true;
            }
        }
        return false;
    }

    private void drawTilePlaceholder(Canvas canvas, RectF dst) {
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setColor(darkStyle ? 0x16FFFFFF : 0x12000000);
        canvas.drawRect(dst, gridPaint);
    }

    private void drawFallbackGridIfNoTiles(Canvas canvas, int w, int h, float reach) {
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setColor(darkStyle ? 0x14FFFFFF : 0x10000000);
        int step = Math.max(36, Math.min(w, h) / 6);
        for (int x = (int) -reach; x <= reach; x += step) {
            canvas.drawLine(x, -reach, x, reach, gridPaint);
        }
        for (int y = (int) -reach; y <= reach; y += step) {
            canvas.drawLine(-reach, y, reach, y, gridPaint);
        }
    }

    private void drawAllRoutesRotatedClipped(Canvas canvas, double exactWorldSize,
                                             double centerPxX, double centerPxY, float rotDeg,
                                             float carRx, float carRy,
                                             float minRx, float maxRx, float minRy, float maxRy) {
        float density = getResources().getDisplayMetrics().density;

        if (candidateRoutes != null && candidateRoutes.size() > 1) {
            altRoutePaint.setStrokeWidth((interactive ? 4.5f : 2.8f) * density);
            altRoutePaint.setColor(darkStyle ? 0xAA3F5275 : 0xCC90A4AE);
            for (int rIdx = 0; rIdx < candidateRoutes.size(); rIdx++) {
                if (rIdx == selectedRouteIndex) continue;
                RouteResolver.RouteData alt = candidateRoutes.get(rIdx);
                if (alt == null || alt.polyLats == null || alt.polyLats.length < 2) continue;
                Path altPath = buildClippedRotatedPath(alt.polyLats, alt.polyLons, 0, alt.polyLats.length - 1,
                        exactWorldSize, centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy);
                canvas.drawPath(altPath, altRoutePaint);
            }
        }

        double[] lats = route.polyLats;
        double[] lons = route.polyLons;
        int n = lats.length;

        boolean carOnRoute = false;
        if (hasCarFix && n > 0) {
            int safePrev = Math.max(0, Math.min(n - 1, progressPolyIdx));
            int winEnd = Math.min(n - 1, safePrev + 24);
            RouteResolver.PolylineProjection localProj =
                    RouteResolver.projectOntoPolyline(carLat, carLon, lats, lons, safePrev, winEnd);
            if (localProj.distanceMeters <= 80.0) {
                progressPolyIdx = Math.max(progressPolyIdx, localProj.segIndex);
                carOnRoute = true;
            } else {
                RouteResolver.PolylineProjection fullProj =
                        RouteResolver.projectOntoPolyline(carLat, carLon, lats, lons, 0, n - 1);
                if (fullProj.distanceMeters <= 95.0) {
                    progressPolyIdx = fullProj.segIndex;
                    carOnRoute = true;
                }
            }
        }
        int splitIdx = carOnRoute ? Math.max(0, Math.min(n - 1, progressPolyIdx)) : 0;

        int coreColor = displaySettings != null
                ? displaySettings.getActiveRouteCoreColor()
                : (darkStyle ? 0xFF1A8EFF : 0xFF2800A8);
        int outlineColor = displaySettings != null
                ? displaySettings.getActiveRouteOutlineColor()
                : (darkStyle ? 0xEE0044B8 : 0xFF19006E);
        boolean showVisualEffect = displaySettings == null || displaySettings.showRouteShimmer;

        float mainWidth = (interactive ? 8.8f : 5.4f) * density;
        routeShadowPaint.setStrokeWidth(mainWidth + 6.4f * density);
        routeShadowPaint.setColor(darkStyle ? 0x5500163E : 0x2C001040);

        routeOutlinePaint.setStrokeWidth(mainWidth + 3.4f * density);
        routeOutlinePaint.setColor(outlineColor);

        routePastPaint.setStrokeWidth(mainWidth * 0.82f);
        routePastPaint.setColor(darkStyle ? 0x883A4E70 : 0x887B8AA8);

        routeActivePaint.setStrokeWidth(mainWidth);
        routeActivePaint.setColor(coreColor);

        if (carOnRoute && splitIdx > 0) {
            Path pastPath = buildClippedRotatedPath(lats, lons, 0, splitIdx,
                    exactWorldSize, centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy);
            canvas.drawPath(pastPath, routePastPaint);
        }

        Path activePath = buildClippedRotatedPath(lats, lons, splitIdx, n - 1,
                exactWorldSize, centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy);
        canvas.drawPath(activePath, routeShadowPaint);
        canvas.drawPath(activePath, routeOutlinePaint);
        canvas.drawPath(activePath, routeActivePaint);

        if (lastDrawnZoom >= 13.0f && showVisualEffect) {
            buildRouteDirectionChevrons(lats, lons, splitIdx, n - 1, exactWorldSize,
                    centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy, mainWidth, density);
            routeChevronPaint.setStrokeWidth(Math.max(1.5f * density, mainWidth * 0.22f));
            canvas.drawPath(routeChevronPath, routeChevronPaint);
        }

        // White bent maneuver arrow right at the next turn segment (VietMap Live style)
        if (interactive && showVisualEffect && route.steps != null
                && activeStepIndex >= 0 && activeStepIndex < route.steps.size()) {
            RouteResolver.RouteStep st = route.steps.get(activeStepIndex);
            if (st != null && st.polyIdx > 0 && st.polyIdx < n && !"depart".equalsIgnoreCase(st.maneuverType)) {
                drawUpcomingWhiteTurnArrow(canvas, lats, lons, st.polyIdx,
                        exactWorldSize, centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy,
                        mainWidth, density);
            }
        }

        double[] origPt = toRotatedOffset(route.originLat, route.originLon, exactWorldSize, centerPxX, centerPxY, rotDeg);
        float ox = (float) origPt[0];
        float oy = (float) origPt[1];
        if (Math.hypot(ox - carRx, oy - carRy) > 20f * density
                && ox >= minRx && ox <= maxRx && oy >= minRy && oy <= maxRy) {
            drawPinDot(canvas, ox, oy, 5.2f * density, 0xFF34C759, false);
        }

        if (route.hasVia && !Double.isNaN(route.viaLat) && !Double.isNaN(route.viaLon)) {
            double[] viaPt = toRotatedOffset(route.viaLat, route.viaLon, exactWorldSize, centerPxX, centerPxY, rotDeg);
            float vx = (float) viaPt[0];
            float vy = (float) viaPt[1];
            if (vx >= minRx && vx <= maxRx && vy >= minRy && vy <= maxRy) {
                drawPinDot(canvas, vx, vy, 5.8f * density, 0xFFAF52DE, true);
            }
        }

        if (route.steps != null && activeStepIndex >= 0 && activeStepIndex < route.steps.size()) {
            RouteResolver.RouteStep st = route.steps.get(activeStepIndex);
            double[] turnPt = toRotatedOffset(st.lat, st.lon, exactWorldSize, centerPxX, centerPxY, rotDeg);
            float tx = (float) turnPt[0];
            float ty = (float) turnPt[1];
            if (Math.hypot(tx - carRx, ty - carRy) > 20f * density
                    && tx >= minRx && tx <= maxRx && ty >= minRy && ty <= maxRy) {
                drawPinDot(canvas, tx, ty, 5.6f * density, 0xFFFF9F0A, true);
            }
        }

        double[] destPt = toRotatedOffset(route.destLat, route.destLon, exactWorldSize, centerPxX, centerPxY, rotDeg);
        float dx = (float) destPt[0];
        float dy = (float) destPt[1];
        if (dx >= minRx && dx <= maxRx && dy >= minRy && dy <= maxRy) {
            drawPinDot(canvas, dx, dy, 7.2f * density, 0xFFFF3B30, true);
        }
    }

    private void buildRouteDirectionChevrons(double[] lats, double[] lons, int start, int end,
                                             double exactWorldSize, double centerPxX, double centerPxY,
                                             float rotDeg, float minRx, float maxRx, float minRy, float maxRy,
                                             float mainWidth, float density) {
        routeChevronPath.reset();
        if (end <= start) return;

        double rad = Math.toRadians(rotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);

        float spacing = Math.max(46f, (interactive ? 54f : 44f) * density);
        float arm = Math.max(2.6f * density, mainWidth * 0.36f);
        float nextDist = spacing * 0.65f;
        float accum = 0f;

        double wx0 = lonToWorldX(lons[start], exactWorldSize) - centerPxX;
        double wy0 = latToWorldY(lats[start], exactWorldSize) - centerPxY;
        double prevX = wx0 * cos + wy0 * sin;
        double prevY = -wx0 * sin + wy0 * cos;

        for (int i = start + 1; i <= end; i++) {
            double wx = lonToWorldX(lons[i], exactWorldSize) - centerPxX;
            double wy = latToWorldY(lats[i], exactWorldSize) - centerPxY;
            double curX = wx * cos + wy * sin;
            double curY = -wx * sin + wy * cos;

            double dx = curX - prevX;
            double dy = curY - prevY;
            double segLen = Math.hypot(dx, dy);
            if (segLen >= 2.0) {
                double segEnd = accum + segLen;
                double ux = dx / segLen;
                double uy = dy / segLen;
                while (nextDist <= segEnd) {
                    double frac = (nextDist - accum) / segLen;
                    float cx = (float) (prevX + dx * frac);
                    float cy = (float) (prevY + dy * frac);
                    if (cx >= minRx + arm && cx <= maxRx - arm && cy >= minRy + arm && cy <= maxRy - arm) {
                        float tx = cx + (float) (ux * arm * 0.55);
                        float ty = cy + (float) (uy * arm * 0.55);
                        float bx = cx - (float) (ux * arm * 0.55);
                        float by = cy - (float) (uy * arm * 0.55);
                        float lx = bx - (float) (uy * arm * 0.95);
                        float ly = by + (float) (ux * arm * 0.95);
                        float rx = bx + (float) (uy * arm * 0.95);
                        float ry = by - (float) (ux * arm * 0.95);
                        routeChevronPath.moveTo(lx, ly);
                        routeChevronPath.lineTo(tx, ty);
                        routeChevronPath.lineTo(rx, ry);
                    }
                    nextDist += spacing;
                }
                accum = (float) segEnd;
            }
            prevX = curX;
            prevY = curY;
        }
    }

    private static double[] toRotatedOffset(double lat, double lon,
                                            double exactWorldSize, double centerPxX, double centerPxY,
                                            float rotDeg) {
        double wx = lonToWorldX(lon, exactWorldSize) - centerPxX;
        double wy = latToWorldY(lat, exactWorldSize) - centerPxY;
        if (rotDeg == 0f) return new double[]{wx, wy};
        double rad = Math.toRadians(rotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        return new double[]{wx * cos + wy * sin, -wx * sin + wy * cos};
    }

    /**
     * Rotates coordinates by -rotDeg and clips every segment strictly against
     * [minRx..maxRx, minRy..maxRy] BEFORE applying the 3D Camera matrix so no
     * behind-camera vertex (w<=0) can ever invert across the screen.
     */
    private Path buildClippedRotatedPath(double[] lats, double[] lons, int start, int end,
                                         double exactWorldSize, double centerPxX, double centerPxY,
                                         float rotDeg, float minRx, float maxRx, float minRy, float maxRy) {
        Path p = new Path();
        if (end <= start) return p;

        double rad = Math.toRadians(rotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);

        double wx0 = lonToWorldX(lons[start], exactWorldSize) - centerPxX;
        double wy0 = latToWorldY(lats[start], exactWorldSize) - centerPxY;
        double prevX = wx0 * cos + wy0 * sin;
        double prevY = -wx0 * sin + wy0 * cos;
        boolean hasContour = false;
        double lastEndX = Double.NaN;
        double lastEndY = Double.NaN;

        for (int i = start + 1; i <= end; i++) {
            double wx = lonToWorldX(lons[i], exactWorldSize) - centerPxX;
            double wy = latToWorldY(lats[i], exactWorldSize) - centerPxY;
            double curX = wx * cos + wy * sin;
            double curY = -wx * sin + wy * cos;

            double x0 = prevX;
            double y0 = prevY;
            double x1 = curX;
            double y1 = curY;
            prevX = curX;
            prevY = curY;

            double dx = x1 - x0;
            double dy = y1 - y0;
            double t0 = 0.0;
            double t1 = 1.0;

            double[] pArr = new double[]{-dx, dx, -dy, dy};
            double[] qArr = new double[]{
                    x0 - minRx, maxRx - x0,
                    y0 - minRy, maxRy - y0
            };
            boolean visible = true;
            for (int edge = 0; edge < 4; edge++) {
                double pe = pArr[edge];
                double qe = qArr[edge];
                if (pe == 0.0) {
                    if (qe < 0.0) {
                        visible = false;
                        break;
                    }
                } else {
                    double r = qe / pe;
                    if (pe < 0.0) {
                        if (r > t1) {
                            visible = false;
                            break;
                        }
                        if (r > t0) t0 = r;
                    } else {
                        if (r < t0) {
                            visible = false;
                            break;
                        }
                        if (r < t1) t1 = r;
                    }
                }
            }

            if (!visible) {
                hasContour = false;
                continue;
            }

            float sx = (float) (x0 + t0 * dx);
            float sy = (float) (y0 + t0 * dy);
            float ex = (float) (x0 + t1 * dx);
            float ey = (float) (y0 + t1 * dy);

            if (!hasContour || Math.abs(sx - lastEndX) > 1.5 || Math.abs(sy - lastEndY) > 1.5) {
                p.moveTo(sx, sy);
            }
            p.lineTo(ex, ey);
            lastEndX = ex;
            lastEndY = ey;
            hasContour = true;
        }
        return p;
    }

    private void drawHorizonAtmosphere(Canvas canvas, int w, int h) {
        float fogH = h * 0.16f;
        if (cachedFogHeight != h || cachedFogDark != darkStyle) {
            cachedFogHeight = h;
            cachedFogDark = darkStyle;
            int topCol = darkStyle ? 0xFF0E1424 : 0xFFE3EAF4;
            int midCol = darkStyle ? 0x80131A2C : 0x80EEF3F8;
            int botCol = darkStyle ? 0x00131A2C : 0x00EEF3F8;
            horizonFogPaint.setShader(new LinearGradient(
                    0f, 0f, 0f, fogH,
                    new int[]{topCol, midCol, botCol},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP));
        }
        canvas.drawRect(0f, 0f, w, fogH, horizonFogPaint);
    }

    private void drawPinDot(Canvas canvas, float x, float y, float r, int color, boolean withHalo) {
        if (withHalo) {
            markerHaloPaint.setColor((color & 0x00FFFFFF) | 0x36000000);
            canvas.drawCircle(x, y, r * 1.75f, markerHaloPaint);
        }
        markerRimPaint.setStrokeWidth(Math.max(2f, r * 0.36f));
        markerFillPaint.setColor(color);
        canvas.drawCircle(x, y, r, markerFillPaint);
        canvas.drawCircle(x, y, r, markerRimPaint);
    }

    private RectF drawFloatingTag(Canvas canvas, float x, float y, String text, float textSize) {
        String clipped = text.length() > 26 ? text.substring(0, 23) + "..." : text;
        labelPaint.setTextSize(textSize);
        labelPaint.setColor(0xFFFFFFFF);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        float tw = labelPaint.measureText(clipped);
        float padH = textSize * 0.68f;
        float padV = textSize * 0.32f;
        RectF bgRect = new RectF(x - tw * 0.5f - padH, y - textSize - padV,
                x + tw * 0.5f + padH, y + padV * 1.4f);
        labelBgPaint.setColor(0xDE141A29);
        canvas.drawRoundRect(bgRect, textSize * 0.45f, textSize * 0.45f, labelBgPaint);
        canvas.drawText(clipped, x, y, labelPaint);
        return bgRect;
    }

    private void drawUprightScreenLabels(Canvas canvas, int w, int h,
                                         double exactWorldSize, double centerPxX, double centerPxY,
                                         float rotDeg, float tiltDeg, float carRx, float carRy,
                                         float minRx, float maxRx, float minRy, float maxRy) {
        List<RoadLabel> pool = new ArrayList<>();
        Set<String> seenText = new HashSet<>();

        if (route != null && route.steps != null) {
            for (int i = Math.max(0, activeStepIndex); i < route.steps.size(); i++) {
                RouteResolver.RouteStep st = route.steps.get(i);
                if (st == null || st.streetName == null) continue;
                String s = st.streetName.trim();
                if (s.length() < 2) continue;
                String key = s.toLowerCase(java.util.Locale.ROOT);
                if (seenText.add(key)) {
                    pool.add(new RoadLabel(st.lat, st.lon, s, i == activeStepIndex ? 100 : 88));
                }
            }
        }
        synchronized (SHARED_ROAD_LABELS) {
            for (RoadLabel rl : SHARED_ROAD_LABELS) {
                String key = rl.text.toLowerCase(java.util.Locale.ROOT);
                if (seenText.add(key)) {
                    pool.add(rl);
                }
            }
        }
        if (pool.isEmpty()) return;

        Collections.sort(pool, new Comparator<RoadLabel>() {
            @Override
            public int compare(RoadLabel a, RoadLabel b) {
                return Integer.compare(b.priority, a.priority);
            }
        });

        float density = getResources().getDisplayMetrics().density;
        float textSize = (interactive ? 11.0f : 9.2f) * density;
        boolean lightTextLabel = darkStyle
                || (displaySettings != null && displaySettings.mapType == MapDisplaySettings.MAP_TYPE_SATELLITE);
        mapLabelPaint.setTextSize(textSize);
        mapLabelPaint.setColor(lightTextLabel ? 0xFFF8FAFC : 0xFF1C2433);
        labelHaloPaint.setTextSize(textSize);
        labelHaloPaint.setStrokeWidth(3.4f * density);
        labelHaloPaint.setColor(lightTextLabel ? 0xEE0B1220 : 0xF2FFFFFF);

        float padX = 24f * density;
        float topSafe = (tiltDeg > 5f ? h * 0.14f : 12f * density) + textSize;
        float botSafe = h - 10f * density;
        float collisionPadX = 8f * density;
        float collisionPadY = 4f * density;
        int maxLabels = interactive ? 14 : 5;
        int drawn = 0;

        for (RoadLabel rl : pool) {
            if (drawn >= maxLabels) break;
            double[] rotPt = toRotatedOffset(rl.lat, rl.lon, exactWorldSize, centerPxX, centerPxY, rotDeg);
            float rx = (float) rotPt[0];
            float ry = (float) rotPt[1];
            if (rx < minRx || rx > maxRx || ry < minRy || ry > maxRy) continue;
            if (Math.hypot(rx - carRx, ry - carRy) < 26f * density) continue;

            tagProjPt[0] = (float) (lonToWorldX(rl.lon, exactWorldSize) - centerPxX);
            tagProjPt[1] = (float) (latToWorldY(rl.lat, exactWorldSize) - centerPxY);
            worldToScreenMatrix.mapPoints(tagProjPt);
            float sx = tagProjPt[0];
            float sy = tagProjPt[1];
            if (sx < padX || sx > w - padX || sy < topSafe || sy > botSafe) continue;

            String text = rl.text.length() > 22 ? rl.text.substring(0, 19) + "..." : rl.text;
            float tw = mapLabelPaint.measureText(text);
            RectF box = new RectF(
                    sx - tw * 0.5f - collisionPadX,
                    sy - textSize - collisionPadY,
                    sx + tw * 0.5f + collisionPadX,
                    sy + collisionPadY
            );
            boolean overlaps = false;
            for (RectF existing : usedLabelRects) {
                if (RectF.intersects(existing, box)) {
                    overlaps = true;
                    break;
                }
            }
            if (overlaps) continue;

            usedLabelRects.add(box);
            canvas.drawText(text, sx, sy, labelHaloPaint);
            canvas.drawText(text, sx, sy, mapLabelPaint);
            drawn++;
        }
    }

    private void drawCarMarker(Canvas canvas, float x, float y, float localBearingDeg, boolean liveGps) {
        float density = getResources().getDisplayMetrics().density;
        float radius = (interactive ? 12.0f : 9.0f) * density;
        boolean showHalo = displaySettings == null || displaySettings.showGpsHalo;

        if (showHalo && interactive) {
            float gpsR = 44f * density;
            markerHaloPaint.setColor(liveGps ? 0x2622C55E : 0x26F59E0B);
            canvas.drawCircle(x, y, gpsR, markerHaloPaint);
            markerRimPaint.setStrokeWidth(1.2f * density);
            markerRimPaint.setColor(liveGps ? 0x5516A34A : 0x55D97706);
            canvas.drawCircle(x, y, gpsR, markerRimPaint);
            markerRimPaint.setColor(0xFFFFFFFF);
        } else {
            float coneR = radius * 3.2f;
            if (Math.abs(coneR - cachedCarConeRadius) > 0.5f || cachedCarConeGps != liveGps) {
                cachedCarConeRadius = coneR;
                cachedCarConeGps = liveGps;
                int coneBase = liveGps ? 0x62007AFF : 0x58FF9F0A;
                int coneEnd = liveGps ? 0x00007AFF : 0x00FF9F0A;
                carConePaint.setShader(new RadialGradient(0f, 0f, coneR, coneBase, coneEnd, Shader.TileMode.CLAMP));
            }
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(localBearingDeg);
            carConeRect.set(-coneR, -coneR, coneR, coneR);
            canvas.drawArc(carConeRect, -118f, 56f, true, carConePaint);
            canvas.restore();
        }

        if (interactive) {
            // Sleek top-down 3D car body (matching VietMap Live car marker)
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(localBearingDeg);
            float cw = 9.2f * density;
            float ch = 17.5f * density;

            // Soft drop shadow
            carShadowPaint.setColor(0x45000000);
            RectF shR = new RectF(-cw * 1.05f, -ch * 0.92f, cw * 1.05f, ch * 1.02f);
            canvas.drawRoundRect(shR, 6f * density, 6f * density, carShadowPaint);

            // Outer car body (deep graphite blue-black)
            markerFillPaint.setColor(0xFF1F2937);
            RectF bodyR = new RectF(-cw, -ch, cw, ch);
            canvas.drawRoundRect(bodyR, 6.2f * density, 7.5f * density, markerFillPaint);

            // Gloss rim highlight
            markerRimPaint.setStrokeWidth(1.0f * density);
            markerRimPaint.setColor(0x8894A3B8);
            canvas.drawRoundRect(bodyR, 6.2f * density, 7.5f * density, markerRimPaint);

            // Windshield & rear glass
            markerFillPaint.setColor(0xFF0F172A);
            RectF cabinR = new RectF(-cw * 0.72f, -ch * 0.48f, cw * 0.72f, ch * 0.56f);
            canvas.drawRoundRect(cabinR, 3.6f * density, 4.0f * density, markerFillPaint);

            // Metallic roof
            markerFillPaint.setColor(0xFF334155);
            RectF roofR = new RectF(-cw * 0.62f, -ch * 0.14f, cw * 0.62f, ch * 0.34f);
            canvas.drawRoundRect(roofR, 2.5f * density, 2.5f * density, markerFillPaint);

            // Crisp LED headlights
            markerFillPaint.setColor(0xFFFDE68A);
            canvas.drawCircle(-cw * 0.56f, -ch * 0.84f, 1.5f * density, markerFillPaint);
            canvas.drawCircle(cw * 0.56f, -ch * 0.84f, 1.5f * density, markerFillPaint);

            // Brake tail lights
            markerFillPaint.setColor(0xFFEF4444);
            canvas.drawRect(-cw * 0.68f, ch * 0.84f, -cw * 0.25f, ch * 0.94f, markerFillPaint);
            canvas.drawRect(cw * 0.25f, ch * 0.84f, cw * 0.68f, ch * 0.94f, markerFillPaint);

            markerRimPaint.setColor(0xFFFFFFFF);
            canvas.restore();
            return;
        }

        // Mini card blue CarPlay puck
        carShadowPaint.setColor(0x28000000);
        canvas.drawCircle(x, y + 1.2f * density, radius * 1.15f, carShadowPaint);
        markerFillPaint.setColor(0xFFFFFFFF);
        canvas.drawCircle(x, y, radius, markerFillPaint);
        markerFillPaint.setColor(liveGps ? 0xFF007AFF : 0xFFFF9F0A);
        canvas.drawCircle(x, y, radius * 0.72f, markerFillPaint);
        if (route != null) {
            markerFillPaint.setColor(0xF2FFFFFF);
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(localBearingDeg);
            Path arrow = new Path();
            float ar = radius * 0.48f;
            arrow.moveTo(0f, -ar);
            arrow.lineTo(ar * 0.72f, ar * 0.65f);
            arrow.lineTo(0f, ar * 0.30f);
            arrow.lineTo(-ar * 0.72f, ar * 0.65f);
            arrow.close();
            canvas.drawPath(arrow, markerFillPaint);
            canvas.restore();
        }
    }

    private void drawUpcomingWhiteTurnArrow(
            Canvas canvas, double[] lats, double[] lons, int turnPolyIdx,
            double exactWorldSize, double centerPxX, double centerPxY, float rotDeg,
            float minRx, float maxRx, float minRy, float maxRy, float mainWidth, float density) {
        int n = Math.min(lats.length, lons.length);
        if (turnPolyIdx <= 0 || turnPolyIdx >= n) return;
        int startIdx = turnPolyIdx;
        double backDist = 0.0;
        while (startIdx > 0 && backDist < 42.0) {
            backDist += RouteResolver.distanceMeters(lats[startIdx - 1], lons[startIdx - 1], lats[startIdx], lons[startIdx]);
            startIdx--;
        }
        int endIdx = turnPolyIdx;
        double fwdDist = 0.0;
        while (endIdx < n - 1 && fwdDist < 28.0) {
            fwdDist += RouteResolver.distanceMeters(lats[endIdx], lons[endIdx], lats[endIdx + 1], lons[endIdx + 1]);
            endIdx++;
        }
        if (endIdx <= startIdx) return;

        Path turnPath = buildClippedRotatedPath(lats, lons, startIdx, endIdx,
                exactWorldSize, centerPxX, centerPxY, rotDeg, minRx, maxRx, minRy, maxRy);
        whiteTurnOutlinePaint.setStrokeWidth(mainWidth * 1.05f);
        whiteTurnFillPaint.setStrokeWidth(mainWidth * 0.72f);
        canvas.drawPath(turnPath, whiteTurnOutlinePaint);
        canvas.drawPath(turnPath, whiteTurnFillPaint);

        if (endIdx - 1 >= startIdx) {
            double[] tip = toRotatedOffset(lats[endIdx], lons[endIdx], exactWorldSize, centerPxX, centerPxY, rotDeg);
            double[] prev = toRotatedOffset(lats[endIdx - 1], lons[endIdx - 1], exactWorldSize, centerPxX, centerPxY, rotDeg);
            float dx = (float) (tip[0] - prev[0]);
            float dy = (float) (tip[1] - prev[1]);
            double len = Math.hypot(dx, dy);
            if (len > 1.0) {
                float ux = (float) (dx / len);
                float uy = (float) (dy / len);
                float tx = (float) tip[0];
                float ty = (float) tip[1];
                if (tx >= minRx && tx <= maxRx && ty >= minRy && ty <= maxRy) {
                    float headLen = mainWidth * 1.15f;
                    float wingW = mainWidth * 0.85f;
                    Path head = new Path();
                    head.moveTo(tx + ux * headLen * 0.45f, ty + uy * headLen * 0.45f);
                    head.lineTo(tx - ux * headLen * 0.55f - uy * wingW, ty - uy * headLen * 0.55f + ux * wingW);
                    head.lineTo(tx - ux * headLen * 0.55f + uy * wingW, ty - uy * headLen * 0.55f - ux * wingW);
                    head.close();
                    poiStrokePaint.setStrokeWidth(1.6f * density);
                    poiStrokePaint.setColor(0xFF1D4ED8);
                    poiFillPaint.setColor(0xFFFFFFFF);
                    canvas.drawPath(head, poiFillPaint);
                    canvas.drawPath(head, poiStrokePaint);
                }
            }
        }
    }

    private void drawCandidateRouteComparisonPills(
            Canvas canvas, int w, int h,
            double exactWorldSize, double centerPxX, double centerPxY) {
        if (candidateRoutes == null || candidateRoutes.isEmpty()) return;
        float density = getResources().getDisplayMetrics().density;
        float leftLimit = Math.min(w * 0.36f, 286f * density);
        float[] fracs = new float[]{0.50f, 0.38f, 0.65f};

        for (int rIdx = 0; rIdx < candidateRoutes.size(); rIdx++) {
            RouteResolver.RouteData cand = candidateRoutes.get(rIdx);
            if (cand == null || cand.polyLats == null || cand.polyLats.length < 2) continue;
            int anchorIdx = pickSeparatedAnchorIndex(rIdx, cand, fracs[rIdx % fracs.length]);
            tagProjPt[0] = (float) (lonToWorldX(cand.polyLons[anchorIdx], exactWorldSize) - centerPxX);
            tagProjPt[1] = (float) (latToWorldY(cand.polyLats[anchorIdx], exactWorldSize) - centerPxY);
            worldToScreenMatrix.mapPoints(tagProjPt);
            float sx = tagProjPt[0];
            float sy = tagProjPt[1];

            boolean selected = (rIdx == selectedRouteIndex);
            String etaStr = RouteResolver.formatEta(cand.totalDurationSec);
            String distStr = RouteResolver.formatDistance(cand.totalDistanceMeters);

            labelPaint.setTextSize(11.5f * density);
            labelPaint.setTextAlign(Paint.Align.LEFT);
            float w1 = labelPaint.measureText(etaStr);
            labelPaint.setTextSize(9.5f * density);
            float w2 = labelPaint.measureText(distStr);
            float padH = 10f * density;
            float boxW = Math.max(w1, w2) + padH * 2f;
            float boxH = 34f * density;

            float bx = Math.max(leftLimit + 6f * density, Math.min(w - boxW - 10f * density, sx - boxW * 0.5f));
            float by = Math.max(12f * density, Math.min(h - boxH - 18f * density, sy - boxH - 10f * density));
            RectF box = new RectF(bx, by, bx + boxW, by + boxH);
            for (int shiftAttempt = 0; shiftAttempt < 3; shiftAttempt++) {
                boolean conflict = false;
                for (RectF existing : usedLabelRects) {
                    if (RectF.intersects(existing, box)) {
                        conflict = true;
                        break;
                    }
                }
                if (!conflict) break;
                float dyShift = (shiftAttempt == 0) ? (boxH + 16f * density) : -(boxH + 12f * density);
                float nextTop = Math.max(10f * density, Math.min(h - boxH - 12f * density, box.top + dyShift));
                box.set(bx, nextTop, bx + boxW, nextTop + boxH);
            }
            usedLabelRects.add(new RectF(box));
            candidatePillHits.add(new CandidatePillHit(new RectF(box), rIdx));

            calloutBgPaint.setColor(selected ? 0xFF1D4ED8 : 0xF5F8FAFC);
            poiStrokePaint.setColor(selected ? 0xE693C5FD : 0xCC94A3B8);
            poiStrokePaint.setStrokeWidth((selected ? 1.8f : 1.1f) * density);
            canvas.drawRoundRect(box, 8f * density, 8f * density, calloutBgPaint);
            canvas.drawRoundRect(box, 8f * density, 8f * density, poiStrokePaint);

            Path ptr = new Path();
            ptr.moveTo(Math.max(box.left + 8f * density, Math.min(box.right - 8f * density, sx)),
                    box.bottom + 6f * density);
            ptr.lineTo(Math.max(box.left + 6f * density, Math.min(box.right - 14f * density, sx - 5f * density)),
                    box.bottom - 1f);
            ptr.lineTo(Math.max(box.left + 14f * density, Math.min(box.right - 6f * density, sx + 5f * density)),
                    box.bottom - 1f);
            ptr.close();
            canvas.drawPath(ptr, calloutBgPaint);

            labelPaint.setColor(selected ? 0xFFFFFFFF : 0xFF0F172A);
            labelPaint.setTextSize(11.5f * density);
            canvas.drawText(etaStr, box.left + padH, box.top + 14.5f * density, labelPaint);
            labelPaint.setColor(selected ? 0xFFDBEAFE : 0xFF475569);
            labelPaint.setTextSize(9.5f * density);
            canvas.drawText(distStr, box.left + padH, box.top + 27.5f * density, labelPaint);
        }
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    private int pickSeparatedAnchorIndex(int routeIdx, RouteResolver.RouteData cand, float preferredFrac) {
        int n = cand.polyLats.length;
        int bestIdx = Math.max(0, Math.min(n - 1, Math.round((n - 1) * preferredFrac)));
        if (candidateRoutes == null || candidateRoutes.size() <= 1) return bestIdx;
        double bestSep = -1.0;
        int lo = Math.max(1, (int) (n * 0.22f));
        int hi = Math.min(n - 2, (int) (n * 0.80f));
        int step = Math.max(1, (hi - lo) / 14);
        for (int i = lo; i <= hi; i += step) {
            double pLat = cand.polyLats[i];
            double pLon = cand.polyLons[i];
            double minOtherDist = Double.MAX_VALUE;
            for (int o = 0; o < candidateRoutes.size(); o++) {
                if (o == routeIdx) continue;
                RouteResolver.RouteData other = candidateRoutes.get(o);
                if (other == null || other.polyLats == null) continue;
                double d = minDistToRouteMeters(other, pLat, pLon);
                if (d < minOtherDist) minOtherDist = d;
            }
            if (minOtherDist > bestSep) {
                bestSep = minOtherDist;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private void drawBlueTurnCallouts(
            Canvas canvas, int w, int h,
            double exactWorldSize, double centerPxX, double centerPxY, float rotDeg) {
        if (route == null || route.steps == null) return;
        float density = getResources().getDisplayMetrics().density;
        float textSize = 10.6f * density;
        labelPaint.setTextSize(textSize);
        labelPaint.setTextAlign(Paint.Align.LEFT);
        int drawnCount = 0;

        for (int i = Math.max(0, activeStepIndex); i < route.steps.size() && drawnCount < 4; i++) {
            RouteResolver.RouteStep st = route.steps.get(i);
            if (st == null || "depart".equalsIgnoreCase(st.maneuverType)) continue;
            if ("continue".equalsIgnoreCase(st.maneuverType)
                    && (st.modifier == null || st.modifier.trim().isEmpty() || "straight".equalsIgnoreCase(st.modifier))) {
                continue;
            }
            String title = (st.streetName != null && !st.streetName.trim().isEmpty())
                    ? st.streetName.trim() : st.instructionVi;
            if (title == null || title.isEmpty()) continue;
            if (title.length() > 24) title = title.substring(0, 21) + "...";

            String arrow = "arrive".equalsIgnoreCase(st.maneuverType) ? "" : RouteResolver.maneuverArrow(st.maneuverType, st.modifier);
            String label = arrow.isEmpty() ? title : (arrow + "  " + title);

            tagProjPt[0] = (float) (lonToWorldX(st.lon, exactWorldSize) - centerPxX);
            tagProjPt[1] = (float) (latToWorldY(st.lat, exactWorldSize) - centerPxY);
            worldToScreenMatrix.mapPoints(tagProjPt);
            float sx = tagProjPt[0];
            float sy = tagProjPt[1];
            if (sx < 40f * density || sx > w - 40f * density || sy < 72f * density || sy > h - 64f * density) {
                continue;
            }

            float tw = labelPaint.measureText(label);
            float padH = 9f * density;
            float boxW = tw + padH * 2f;
            float boxH = 22f * density;
            float bx = Math.max(12f * density, Math.min(w - boxW - 12f * density, sx + 10f * density));
            float by = Math.max(66f * density, sy - boxH - 10f * density);
            RectF box = new RectF(bx, by, bx + boxW, by + boxH);
            boolean overlaps = false;
            for (RectF existing : usedLabelRects) {
                if (RectF.intersects(existing, box)) {
                    overlaps = true;
                    break;
                }
            }
            if (overlaps) continue;
            usedLabelRects.add(box);

            // Shadow + crisp Royal Blue pill with small white rim + pointer triangle
            calloutBgPaint.setColor(0xFF1D4ED8);
            poiStrokePaint.setColor(0xD8FFFFFF);
            poiStrokePaint.setStrokeWidth(1.2f * density);
            canvas.drawRoundRect(box, 6f * density, 6f * density, calloutBgPaint);
            canvas.drawRoundRect(box, 6f * density, 6f * density, poiStrokePaint);

            Path ptr = new Path();
            ptr.moveTo(sx, sy);
            ptr.lineTo(Math.max(bx + 6f * density, Math.min(bx + boxW - 6f * density, sx + 4f * density)), by + boxH - 1f);
            ptr.lineTo(Math.max(bx + 12f * density, Math.min(bx + boxW - 2f * density, sx + 12f * density)), by + boxH - 1f);
            ptr.close();
            canvas.drawPath(ptr, calloutBgPaint);

            labelPaint.setColor(0xFFFFFFFF);
            canvas.drawText(label, bx + padH, by + boxH * 0.68f, labelPaint);
            drawnCount++;
        }
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    private float computeFitZoom(double minLat, double maxLat, double minLon, double maxLon,
                                 int viewW, int viewH, float fillRatio) {
        double wx0 = lonToWorldX(minLon, TILE_SIZE);
        double wx1 = lonToWorldX(maxLon, TILE_SIZE);
        double wy0 = latToWorldY(maxLat, TILE_SIZE);
        double wy1 = latToWorldY(minLat, TILE_SIZE);

        double spanX = Math.max(0.0001, Math.abs(wx1 - wx0));
        double spanY = Math.max(0.0001, Math.abs(wy1 - wy0));
        double zx = Math.log((viewW * fillRatio) / spanX) / Math.log(2.0);
        double zy = Math.log((viewH * fillRatio) / spanY) / Math.log(2.0);
        return (float) Math.max(MIN_ZOOM, Math.min(16.0, Math.min(zx, zy)));
    }

    private static double minDistToRouteMeters(RouteResolver.RouteData r, double lat, double lon) {
        if (r == null || r.polyLats == null || r.polyLons == null || r.polyLats.length == 0) {
            return Double.MAX_VALUE;
        }
        return RouteResolver.projectOntoPolyline(
                lat, lon, r.polyLats, r.polyLons, 0, r.polyLats.length - 1).distanceMeters;
    }

    private static double lonToWorldX(double lon, double worldSize) {
        return ((lon + 180.0) / 360.0) * worldSize;
    }

    private static double latToWorldY(double lat, double worldSize) {
        double clamped = Math.max(-85.0511, Math.min(85.0511, lat));
        double sinLat = Math.sin(Math.toRadians(clamped));
        double normY = 0.5 - Math.log((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * Math.PI);
        return normY * worldSize;
    }

    private static double worldXToLon(double worldX, double worldSize) {
        return (worldX / worldSize) * 360.0 - 180.0;
    }

    private static double worldYToLat(double worldY, double worldSize) {
        double n = Math.PI - 2.0 * Math.PI * (worldY / worldSize);
        return Math.toDegrees(Math.atan(0.5 * (Math.exp(n) - Math.exp(-n))));
    }

    private void maybeFetchRoadLabels(final double lat, final double lon) {
        final OkHttpClient client = fastTileClient != null ? fastTileClient : sharedTileClient;
        final OfflineVectorTileProvider vp = sharedVectorProvider;
        final boolean hasVector = vp != null && vp.isAvailable();
        if ((!hasVector && client == null) || labelFetchInFlight) return;
        if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (!Double.isNaN(lastLabelFetchLat) && !Double.isNaN(lastLabelFetchLon)
                && !SHARED_ROAD_LABELS.isEmpty()) {
            double distM = RouteResolver.distanceMeters(lat, lon, lastLabelFetchLat, lastLabelFetchLon);
            if (distM < 350.0 && (now - lastLabelFetchAtMs) < 25000L) {
                return;
            }
        }
        if ((now - lastLabelFetchAtMs) < 2500L) return;

        labelFetchInFlight = true;
        lastLabelFetchAtMs = now;
        lastLabelFetchLat = lat;
        lastLabelFetchLon = lon;

        TILE_POOL.execute(() -> {
            try {
                boolean offlineMode = !NetHealthChecker.shouldAttemptOnline(appCtxForNet) || client == null;
                boolean loadedVectorLabels = false;
                if (hasVector) {
                    List<OfflineVectorTileProvider.OfflineLabelItem> vItems = vp.queryNearbyLabels(lat, lon);
                    if (!vItems.isEmpty()) {
                        List<RoadLabel> conv = new ArrayList<>(vItems.size());
                        Set<String> seenV = new HashSet<>();
                        for (OfflineVectorTileProvider.OfflineLabelItem vi : vItems) {
                            seenV.add(vi.text.toLowerCase(java.util.Locale.ROOT));
                            conv.add(new RoadLabel(vi.lat, vi.lon, vi.text, vi.priority));
                        }
                        mergeSharedRoadLabels(lat, lon, conv, seenV);
                        loadedVectorLabels = true;
                    }
                }
                if (offlineMode || client == null) return;
                String url = String.format(java.util.Locale.US,
                        "https://photon.komoot.io/reverse?lat=%.5f&lon=%.5f&radius=2.0&limit=45",
                        lat, lon);
                Request req = new Request.Builder()
                        .url(url)
                        .header("User-Agent", "CarKitKatLauncher/1.50 (AndroidCarNav)")
                        .build();
                try (Response resp = client.newCall(req).execute()) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        NetHealthChecker.markOnlineSuccess();
                        String body = resp.body().string();
                        JSONObject root = new JSONObject(body);
                        JSONArray feats = root.optJSONArray("features");
                        if (feats != null) {
                            List<RoadLabel> parsed = new ArrayList<>();
                            Set<String> seen = new HashSet<>();
                            for (int i = 0; i < feats.length(); i++) {
                                JSONObject f = feats.optJSONObject(i);
                                if (f == null) continue;
                                JSONObject props = f.optJSONObject("properties");
                                JSONObject geom = f.optJSONObject("geometry");
                                if (props == null || geom == null) continue;
                                JSONArray coords = geom.optJSONArray("coordinates");
                                if (coords == null || coords.length() < 2) continue;
                                double eLon = coords.optDouble(0, Double.NaN);
                                double eLat = coords.optDouble(1, Double.NaN);
                                if (Double.isNaN(eLat) || Double.isNaN(eLon)) continue;

                                String osmKey = props.optString("osm_key", "");
                                String osmVal = props.optString("osm_value", "");
                                String name = props.optString("name", "").trim();
                                String street = props.optString("street", "").trim();

                                if (!name.isEmpty() && name.length() >= 2 && !"service".equals(osmVal)) {
                                    int prio = 26;
                                    if ("highway".equals(osmKey)) {
                                        if ("motorway".equals(osmVal) || "trunk".equals(osmVal) || "primary".equals(osmVal)) prio = 82;
                                        else if ("secondary".equals(osmVal) || "tertiary".equals(osmVal)) prio = 70;
                                        else prio = 55;
                                    } else if ("park".equals(osmVal) || "water".equals(osmVal) || "lake".equals(osmVal)
                                            || "hospital".equals(osmVal) || "neighbourhood".equals(osmVal) || "suburb".equals(osmVal)) {
                                        prio = 60;
                                    } else if (name.length() > 20) {
                                        prio = 18;
                                    }
                                    String nKey = name.toLowerCase(java.util.Locale.ROOT);
                                    if (seen.add(nKey)) {
                                        parsed.add(new RoadLabel(eLat, eLon, name, prio));
                                    }
                                }
                                if (!street.isEmpty() && street.length() >= 2) {
                                    String sKey = street.toLowerCase(java.util.Locale.ROOT);
                                    if (seen.add(sKey)) {
                                        parsed.add(new RoadLabel(eLat, eLon, street, 52));
                                    }
                                }
                            }
                            if (!parsed.isEmpty()) {
                                mergeSharedRoadLabels(lat, lon, parsed, seen);
                                return;
                            }
                        }
                    }
                } catch (Exception e) {
                    NetHealthChecker.markOnlineFailure(e);
                }
                if (loadedVectorLabels) return;
                if (hasVector) {
                    List<OfflineVectorTileProvider.OfflineLabelItem> vItems = vp.queryNearbyLabels(lat, lon);
                    if (!vItems.isEmpty()) {
                        List<RoadLabel> conv = new ArrayList<>(vItems.size());
                        Set<String> seenV = new HashSet<>();
                        for (OfflineVectorTileProvider.OfflineLabelItem vi : vItems) {
                            seenV.add(vi.text.toLowerCase(java.util.Locale.ROOT));
                            conv.add(new RoadLabel(vi.lat, vi.lon, vi.text, vi.priority));
                        }
                        mergeSharedRoadLabels(lat, lon, conv, seenV);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                labelFetchInFlight = false;
            }
        });
    }

    private void mergeSharedRoadLabels(double lat, double lon, List<RoadLabel> parsed, Set<String> seen) {
        synchronized (SHARED_ROAD_LABELS) {
            List<RoadLabel> retained = new ArrayList<>();
            for (RoadLabel old : SHARED_ROAD_LABELS) {
                if (RouteResolver.distanceMeters(lat, lon, old.lat, old.lon) <= 2800.0
                        && !seen.contains(old.text.toLowerCase(java.util.Locale.ROOT))) {
                    retained.add(old);
                }
            }
            SHARED_ROAD_LABELS.clear();
            SHARED_ROAD_LABELS.addAll(parsed);
            for (int i = 0; i < retained.size() && SHARED_ROAD_LABELS.size() < 75; i++) {
                SHARED_ROAD_LABELS.add(retained.get(i));
            }
        }
        MAIN_HANDLER.post(CarPlayRouteView.this::invalidate);
    }

    private void requestTileAsync(
            final int z, final int x, final int y, final String key,
            final boolean labelFree, final int activeMapType, final boolean nightTheme) {
        final OkHttpClient client = fastTileClient != null ? fastTileClient : sharedTileClient;
        final OfflineMapStore disk = sharedOfflineStore;
        final OfflineVectorTileProvider vp = sharedVectorProvider;
        final boolean hasVector = vp != null && vp.isAvailable();
        if ((client == null && disk == null && !hasVector) || !IN_FLIGHT_TILES.add(key)) return;
        TILE_POOL.execute(() -> {
            try {
                boolean onlineAllowed = client != null && NetHealthChecker.shouldAttemptOnline(appCtxForNet);
                if (!onlineAllowed) {
                    renderOfflineTileOrDiskCache(vp, disk, hasVector, z, x, y, key, labelFree, nightTheme);
                    return;
                }

                // Online first with fast-fail circuit breaker & Satellite/Traffic/Standard label-free selection
                String[] urls;
                if (activeMapType == MapDisplaySettings.MAP_TYPE_SATELLITE) {
                    urls = labelFree
                            ? new String[]{
                            String.format(java.util.Locale.US, TILE_URL_SATELLITE_NOLABEL, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_ARCGIS_SAT, z, y, x)
                    }
                            : new String[]{
                            String.format(java.util.Locale.US, TILE_URL_SATELLITE_HYBRID, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_SATELLITE_NOLABEL, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_ARCGIS_SAT, z, y, x)
                    };
                } else if (activeMapType == MapDisplaySettings.MAP_TYPE_TRAFFIC) {
                    if (labelFree) {
                        urls = hasVector
                                ? new String[]{
                                String.format(java.util.Locale.US, TILE_URL_TRAFFIC_NOLABEL, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_GOOGLE_NOLABEL_HTTPS, x, y, z)
                        }
                                : new String[]{
                                String.format(java.util.Locale.US, TILE_URL_TRAFFIC_NOLABEL, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_GOOGLE_NOLABEL_HTTPS, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_ARCGIS_LIGHT_BASE, z, y, x)
                        };
                    } else {
                        urls = hasVector
                                ? new String[]{
                                String.format(java.util.Locale.US, TILE_URL_TRAFFIC_HYBRID, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_GOOGLE_HTTPS, x, y, z)
                        }
                                : new String[]{
                                String.format(java.util.Locale.US, TILE_URL_TRAFFIC_HYBRID, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_GOOGLE_HTTPS, x, y, z),
                                String.format(java.util.Locale.US, TILE_URL_OSM, z, x, y)
                        };
                    }
                } else if (labelFree) {
                    urls = hasVector
                            ? new String[]{
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_NOLABEL_HTTPS, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_ARCGIS_LIGHT_BASE, z, y, x)
                    }
                            : new String[]{
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_NOLABEL_HTTPS, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_NOLABEL_HTTP, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_ARCGIS_LIGHT_BASE, z, y, x)
                    };
                } else {
                    urls = hasVector
                            ? new String[]{
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_HTTPS, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_TOPO, z, y, x)
                    }
                            : new String[]{
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_HTTPS, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_TOPO, z, y, x),
                            String.format(java.util.Locale.US, TILE_URL_GOOGLE_HTTP, x, y, z),
                            String.format(java.util.Locale.US, TILE_URL_TOPO_HTTP, z, y, x),
                            String.format(java.util.Locale.US, TILE_URL_OSM, z, x, y)
                    };
                }
                for (String url : urls) {
                    if (!NetHealthChecker.shouldAttemptOnline(appCtxForNet)) {
                        break;
                    }
                    try {
                        Request req = new Request.Builder()
                                .url(url)
                                .header("User-Agent", "CarKitKatLauncher/1.50 (AndroidCarNav)")
                                .build();
                        try (Response resp = client.newCall(req).execute()) {
                            if (!resp.isSuccessful()) continue;
                            ResponseBody body = resp.body();
                            if (body == null) continue;
                            byte[] raw = body.bytes();
                            if (raw.length < 64) continue;
                            BitmapFactory.Options opts = new BitmapFactory.Options();
                            opts.inPreferredConfig = Bitmap.Config.RGB_565;
                            Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
                            if (bmp != null) {
                                NetHealthChecker.markOnlineSuccess();
                                if (disk != null) {
                                    disk.saveDiskTileBytes(key, raw);
                                }
                                SHARED_TILE_CACHE.put(key, bmp);
                                MAIN_HANDLER.post(CarPlayRouteView.this::invalidate);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        if (NetHealthChecker.isLikelyConnectivityFailure(e)) {
                            NetHealthChecker.markOfflineTemporarily(NetHealthChecker.OFFLINE_COOLDOWN_MS);
                            break;
                        }
                    }
                }

                // Immediate fallback to offline .map vector tiles or local cached tiles
                renderOfflineTileOrDiskCache(vp, disk, hasVector, z, x, y, key, labelFree, nightTheme);
            } finally {
                IN_FLIGHT_TILES.remove(key);
            }
        });
    }

    private void renderOfflineTileOrDiskCache(
            OfflineVectorTileProvider vp,
            OfflineMapStore disk,
            boolean hasVector,
            int z,
            int x,
            int y,
            String key,
            boolean labelFree,
            boolean nightTheme) {
        if (hasVector && vp != null) {
            Bitmap vec = vp.renderTile(z, x, y, labelFree, nightTheme);
            if (vec != null) {
                NATIVE_VECTOR_KEYS.add(key);
                SHARED_TILE_CACHE.put(key, vec);
                MAIN_HANDLER.post(CarPlayRouteView.this::invalidate);
                return;
            }
        }
        if (disk != null) {
            Bitmap cached = disk.loadDiskTileBitmap(key);
            if (cached != null) {
                NATIVE_VECTOR_KEYS.remove(key);
                SHARED_TILE_CACHE.put(key, cached);
                MAIN_HANDLER.post(CarPlayRouteView.this::invalidate);
            }
        }
    }
}
