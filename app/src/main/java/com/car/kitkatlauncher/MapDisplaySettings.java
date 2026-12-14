package com.car.kitkatlauncher;

import android.content.SharedPreferences;

/**
 * Unified preferences state for VietMap-Live-inspired Map styles, POI layers,
 * smart auto-zoom, route line colors, reroute sensitivity, and HUD options.
 */
public final class MapDisplaySettings {

    public static final int MAP_TYPE_STANDARD = 0; // Light / Crisp Standard
    public static final int MAP_TYPE_DARK = 1;     // Night Dark
    public static final int MAP_TYPE_SATELLITE = 2; // Hybrid Satellite
    public static final int MAP_TYPE_TRAFFIC = 3;  // Live Traffic Layer

    public static final int REROUTE_LOW = 0;
    public static final int REROUTE_MEDIUM = 1;
    public static final int REROUTE_HIGH = 2;

    public static final int[] ROUTE_CORE_COLORS = {
            0xFF2800A8, // Deep Royal Purple-Blue (VietMap default)
            0xFF0A84FF, // Apple Blue
            0xFF06B6D4, // Cyan Teal
            0xFFE11D48, // Vibrant Rose Red
            0xFF7C3AED  // Vivid Violet
    };

    public static final int[] ROUTE_OUTLINE_COLORS = {
            0xFF19006E,
            0xFF004FC4,
            0xFF0E7490,
            0xFF9F1239,
            0xFF4C1D95
    };

    public static final String[] ROUTE_COLOR_NAMES = {
            "Tím đậm", "Xanh dương", "Ngọc lam", "Đỏ hồng", "Tím sáng"
    };

    private static final String KEY_MAP_TYPE = "vmap_type";
    private static final String KEY_AUTO_ZOOM_NAV = "vmap_auto_zoom_nav";
    private static final String KEY_AUTO_ZOOM_FREE = "vmap_auto_zoom_free";
    private static final String KEY_POI_PARKING = "vmap_poi_parking";
    private static final String KEY_POI_FUEL = "vmap_poi_fuel";
    private static final String KEY_POI_SIGNAL = "vmap_poi_signal";
    private static final String KEY_POI_CAMERA = "vmap_poi_camera";
    private static final String KEY_POI_TOLL = "vmap_poi_toll";
    private static final String KEY_POI_EXIT = "vmap_poi_exit";
    private static final String KEY_TURN_ALERT_M = "vmap_turn_alert_dist_m";
    private static final String KEY_REROUTE_SENS = "vmap_reroute_sensitivity";
    private static final String KEY_ROUTE_COLOR_IDX = "vmap_route_color_idx";
    private static final String KEY_SHOW_GPS_HALO = "vmap_show_gps_halo";
    private static final String KEY_SHOW_ROUTE_SHIMMER = "vmap_show_route_shimmer";
    private static final String KEY_SHOW_NEXT_TURN_BUBBLE = "vmap_show_next_turn_bubble";
    private static final String KEY_SHOW_ROUTE_BAR = "vmap_show_route_bar";
    private static final String KEY_SHOW_DEST_CARD = "vmap_show_dest_card";
    private static final String KEY_SHOW_UPCOMING_TOLLS = "vmap_show_upcoming_tolls";

    public int mapType = MAP_TYPE_STANDARD;
    public boolean autoZoomNav = true;
    public boolean autoZoomFree = true;

    public boolean showPoiParking = true;
    public boolean showPoiFuel = true;
    public boolean showPoiTrafficLight = true;
    public boolean showPoiCamera = true;
    public boolean showPoiToll = true;
    public boolean showPoiExit = true;

    public int turnAlertDistMeters = 50; // 20 or 50
    public int rerouteSensitivity = REROUTE_MEDIUM;
    public int routeColorIdx = 0;

    public boolean showGpsHalo = true;
    public boolean showRouteShimmer = true;
    public boolean showNextTurnCallout = true;
    public boolean showRouteProgressBar = true;
    public boolean showDestCard = true;
    public boolean showUpcomingTollsAndRests = true;

    public void load(SharedPreferences prefs, boolean legacyDarkStyle) {
        if (prefs == null) return;
        mapType = prefs.getInt(KEY_MAP_TYPE, legacyDarkStyle ? MAP_TYPE_DARK : MAP_TYPE_STANDARD);
        if (mapType < 0 || mapType > MAP_TYPE_TRAFFIC) mapType = MAP_TYPE_STANDARD;
        autoZoomNav = prefs.getBoolean(KEY_AUTO_ZOOM_NAV, true);
        autoZoomFree = prefs.getBoolean(KEY_AUTO_ZOOM_FREE, true);
        showPoiParking = prefs.getBoolean(KEY_POI_PARKING, true);
        showPoiFuel = prefs.getBoolean(KEY_POI_FUEL, true);
        showPoiTrafficLight = prefs.getBoolean(KEY_POI_SIGNAL, true);
        showPoiCamera = prefs.getBoolean(KEY_POI_CAMERA, true);
        showPoiToll = prefs.getBoolean(KEY_POI_TOLL, true);
        showPoiExit = prefs.getBoolean(KEY_POI_EXIT, true);
        turnAlertDistMeters = prefs.getInt(KEY_TURN_ALERT_M, 50) <= 25 ? 20 : 50;
        rerouteSensitivity = Math.max(0, Math.min(2, prefs.getInt(KEY_REROUTE_SENS, REROUTE_MEDIUM)));
        routeColorIdx = Math.max(0, Math.min(ROUTE_CORE_COLORS.length - 1, prefs.getInt(KEY_ROUTE_COLOR_IDX, 0)));
        showGpsHalo = prefs.getBoolean(KEY_SHOW_GPS_HALO, true);
        showRouteShimmer = prefs.getBoolean(KEY_SHOW_ROUTE_SHIMMER, true);
        showNextTurnCallout = prefs.getBoolean(KEY_SHOW_NEXT_TURN_BUBBLE, true);
        showRouteProgressBar = prefs.getBoolean(KEY_SHOW_ROUTE_BAR, true);
        showDestCard = prefs.getBoolean(KEY_SHOW_DEST_CARD, true);
        showUpcomingTollsAndRests = prefs.getBoolean(KEY_SHOW_UPCOMING_TOLLS, true);
    }

    public void save(SharedPreferences prefs) {
        if (prefs == null) return;
        prefs.edit()
                .putInt(KEY_MAP_TYPE, mapType)
                .putBoolean(KEY_AUTO_ZOOM_NAV, autoZoomNav)
                .putBoolean(KEY_AUTO_ZOOM_FREE, autoZoomFree)
                .putBoolean(KEY_POI_PARKING, showPoiParking)
                .putBoolean(KEY_POI_FUEL, showPoiFuel)
                .putBoolean(KEY_POI_SIGNAL, showPoiTrafficLight)
                .putBoolean(KEY_POI_CAMERA, showPoiCamera)
                .putBoolean(KEY_POI_TOLL, showPoiToll)
                .putBoolean(KEY_POI_EXIT, showPoiExit)
                .putInt(KEY_TURN_ALERT_M, turnAlertDistMeters)
                .putInt(KEY_REROUTE_SENS, rerouteSensitivity)
                .putInt(KEY_ROUTE_COLOR_IDX, routeColorIdx)
                .putBoolean(KEY_SHOW_GPS_HALO, showGpsHalo)
                .putBoolean(KEY_SHOW_ROUTE_SHIMMER, showRouteShimmer)
                .putBoolean(KEY_SHOW_NEXT_TURN_BUBBLE, showNextTurnCallout)
                .putBoolean(KEY_SHOW_ROUTE_BAR, showRouteProgressBar)
                .putBoolean(KEY_SHOW_DEST_CARD, showDestCard)
                .putBoolean(KEY_SHOW_UPCOMING_TOLLS, showUpcomingTollsAndRests)
                .apply();
    }

    public int getActiveRouteCoreColor() {
        return ROUTE_CORE_COLORS[Math.max(0, Math.min(ROUTE_CORE_COLORS.length - 1, routeColorIdx))];
    }

    public int getActiveRouteOutlineColor() {
        return ROUTE_OUTLINE_COLORS[Math.max(0, Math.min(ROUTE_OUTLINE_COLORS.length - 1, routeColorIdx))];
    }

    public double getOffRouteThresholdMeters(float gpsAccuracyM) {
        float acc = (gpsAccuracyM > 0f && gpsAccuracyM < 80f) ? gpsAccuracyM : 20f;
        switch (rerouteSensitivity) {
            case REROUTE_HIGH:
                return Math.max(24.0, Math.min(48.0, acc * 1.15 + 8.0));
            case REROUTE_LOW:
                return Math.max(70.0, Math.min(125.0, acc * 1.65 + 32.0));
            default:
                return Math.max(40.0, Math.min(85.0, acc * 1.45 + 15.0));
        }
    }

    public boolean isDarkRendering() {
        return mapType == MAP_TYPE_DARK;
    }
}
