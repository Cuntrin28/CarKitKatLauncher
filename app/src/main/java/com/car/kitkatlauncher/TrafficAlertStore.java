package com.car.kitkatlauncher;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Offline SQLite + Overpass + KML/GeoJSON + .map POI/Speed-Limit/Camera alert store (API 16+).
 * Sources:
 *  1) Offline .map POIs & maxspeed/highway tags (via OfflineVectorTileProvider)
 *  2) OpenStreetMap Overpass open sync (highway=speed_camera, maxspeed, traffic_signals, toll_booth, fuel, parking)
 *  3) Local .kml / .geojson files placed in /CarKitKatMaps or USB + 1-tap driver quick reports.
 */
public final class TrafficAlertStore extends SQLiteOpenHelper {

    public static final int KIND_SPEED_LIMIT = 1;
    public static final int KIND_CAMERA = 2;
    public static final int KIND_TRAFFIC_LIGHT = 3;
    public static final int KIND_TOLL = 4;
    public static final int KIND_FUEL = 5;
    public static final int KIND_PARKING = 6;
    public static final int KIND_REST_AREA = 7;

    public static final class TrafficItem {
        public final int kind;
        public final double lat;
        public final double lon;
        public final int speedLimitKmh;
        public final String label;
        public final String source; // "osm", "map", "kml", "user"

        public TrafficItem(int kind, double lat, double lon, int speedLimitKmh, String label, String source) {
            this.kind = kind;
            this.lat = lat;
            this.lon = lon;
            this.speedLimitKmh = speedLimitKmh;
            this.label = label != null ? label : "";
            this.source = source != null ? source : "";
        }
    }

    private static final String DB_NAME = "traffic_alerts_v1.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "traffic_items";
    private static final String PREFS_SEED = "traffic_seed_prefs";
    private static final String KEY_SEEDED_VN = "seeded_vn_osm_v172";
    private static final String BUNDLED_ASSET_VN = "vn_speed_osm.tsv";
    private static final String[] OVERPASS_ENDPOINTS = new String[]{
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
            "https://overpass-api.de/api/interpreter"
    };
    private static final Pattern SPEED_NUM_PATTERN = Pattern.compile("(\\d{2,3})");

    private final Context appContext;
    private final List<TrafficItem> cachedOverlayItems = new ArrayList<>();
    private final Object cacheLock = new Object();
    private final Object seedLock = new Object();
    private double cachedCenterLat = Double.NaN;
    private double cachedCenterLon = Double.NaN;
    private long cachedAtMs = 0L;
    private volatile double lastAutoSyncLat = Double.NaN;
    private volatile double lastAutoSyncLon = Double.NaN;
    private volatile long lastAutoSyncMs = 0L;
    private volatile boolean autoSyncInFlight = false;

    public TrafficAlertStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "kind INTEGER NOT NULL,"
                + "lat REAL NOT NULL,"
                + "lon REAL NOT NULL,"
                + "speed_kmh INTEGER NOT NULL DEFAULT 0,"
                + "label TEXT,"
                + "source TEXT,"
                + "UNIQUE(kind, lat, lon) ON CONFLICT REPLACE)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_traffic_coords ON " + TABLE + " (lat, lon)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public int getTotalStoredCount() {
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE, null)) {
                if (c.moveToFirst()) return c.getInt(0);
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public void addUserQuickReport(int kind, double lat, double lon, int speedKmh, String label) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) return;
        List<TrafficItem> one = new ArrayList<>(1);
        one.add(new TrafficItem(kind, roundCoord(lat), roundCoord(lon), speedKmh, label, "user"));
        upsertItemsBatch(one);
        invalidateOverlayCache();
    }

    /**
     * Imports the pre-bundled Vietnam OSM speed/camera/toll dataset (~55.9k records) from APK assets
     * once into SQLite so speed signs work completely offline across all 63 provinces on first launch.
     */
    public int seedBundledVietnamDataIfNeeded() {
        synchronized (seedLock) {
            SharedPreferences prefs = appContext.getSharedPreferences(PREFS_SEED, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_SEEDED_VN, false) && getTotalStoredCount() >= 1000) {
                return 0;
            }
            int imported = 0;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(appContext.getAssets().open(BUNDLED_ASSET_VN), "UTF-8"), 16384)) {
                SQLiteDatabase db = getWritableDatabase();
                SQLiteStatement stmt = db.compileStatement(
                        "INSERT OR IGNORE INTO " + TABLE
                                + " (kind, lat, lon, speed_kmh, label, source) VALUES (?, ?, ?, ?, ?, ?)");
                db.beginTransaction();
                try {
                    String line;
                    while ((line = br.readLine()) != null) {
                        TrafficItem item = parseBundledTsvLine(line);
                        if (item == null) continue;
                        stmt.clearBindings();
                        stmt.bindLong(1, item.kind);
                        stmt.bindDouble(2, item.lat);
                        stmt.bindDouble(3, item.lon);
                        stmt.bindLong(4, item.speedLimitKmh);
                        stmt.bindString(5, item.label);
                        stmt.bindString(6, item.source);
                        stmt.executeInsert();
                        imported++;
                    }
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                    stmt.close();
                }
                if (imported > 0) {
                    prefs.edit().putBoolean(KEY_SEEDED_VN, true).apply();
                    invalidateOverlayCache();
                }
            } catch (Throwable ignored) {
            }
            return imported;
        }
    }

    public static TrafficItem parseBundledTsvLine(String line) {
        if (line == null || line.isEmpty()) return null;
        String[] parts = line.split("\t", 5);
        if (parts.length < 4) return null;
        try {
            int kind = Integer.parseInt(parts[0].trim());
            double lat = Double.parseDouble(parts[1].trim());
            double lon = Double.parseDouble(parts[2].trim());
            int speed = Integer.parseInt(parts[3].trim());
            String label = parts.length >= 5 ? parts[4].trim() : "";
            if (Double.isNaN(lat) || Double.isNaN(lon) || Math.abs(lat) > 90.0 || Math.abs(lon) > 180.0) {
                return null;
            }
            return new TrafficItem(kind, roundCoord(lat), roundCoord(lon), speed, label, "osm_pack");
        } catch (Throwable ignored) {
            return null;
        }
    }

    public void upsertItemsBatch(List<TrafficItem> items) {
        if (items == null || items.isEmpty()) return;
        try {
            SQLiteDatabase db = getWritableDatabase();
            SQLiteStatement stmt = db.compileStatement(
                    "INSERT OR REPLACE INTO " + TABLE
                            + " (kind, lat, lon, speed_kmh, label, source) VALUES (?, ?, ?, ?, ?, ?)");
            db.beginTransaction();
            try {
                for (TrafficItem item : items) {
                    if (item == null || Double.isNaN(item.lat) || Double.isNaN(item.lon)) continue;
                    stmt.clearBindings();
                    stmt.bindLong(1, item.kind);
                    stmt.bindDouble(2, roundCoord(item.lat));
                    stmt.bindDouble(3, roundCoord(item.lon));
                    stmt.bindLong(4, item.speedLimitKmh);
                    stmt.bindString(5, item.label);
                    stmt.bindString(6, item.source);
                    stmt.executeInsert();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
                stmt.close();
            }
        } catch (Throwable ignored) {
        }
    }

    public void invalidateOverlayCache() {
        synchronized (cacheLock) {
            cachedAtMs = 0L;
        }
    }

    /**
     * Queries combined nearby POIs / Cameras / Speed signs within ~6km around car (SQLite + .map).
     */
    public List<TrafficItem> queryNearbyForMap(
            double lat, double lon, OfflineVectorTileProvider vectorProvider) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) {
            return Collections.emptyList();
        }
        long now = android.os.SystemClock.uptimeMillis();
        synchronized (cacheLock) {
            if (!cachedOverlayItems.isEmpty()
                    && !Double.isNaN(cachedCenterLat) && !Double.isNaN(cachedCenterLon)
                    && (now - cachedAtMs) < 12_000L
                    && RouteResolver.distanceMeters(lat, lon, cachedCenterLat, cachedCenterLon) < 1_500.0) {
                return new ArrayList<>(cachedOverlayItems);
            }
        }

        List<TrafficItem> combined = new ArrayList<>();
        double dLat = 0.032; // ~3.5 km
        double dLon = 0.032;
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor c = db.rawQuery(
                    "SELECT kind, lat, lon, speed_kmh, label, source FROM " + TABLE
                            + " WHERE lat BETWEEN ? AND ? AND lon BETWEEN ? AND ?"
                            + " ORDER BY ((lat - ?) * (lat - ?) + (lon - ?) * (lon - ?)) ASC LIMIT 160",
                    new String[]{
                            String.valueOf(lat - dLat), String.valueOf(lat + dLat),
                            String.valueOf(lon - dLon), String.valueOf(lon + dLon),
                            String.valueOf(lat), String.valueOf(lat),
                            String.valueOf(lon), String.valueOf(lon)
                    })) {
                while (c.moveToNext()) {
                    TrafficItem item = new TrafficItem(
                            c.getInt(0), c.getDouble(1), c.getDouble(2),
                            c.getInt(3), c.getString(4), c.getString(5));
                    if (item.kind == KIND_SPEED_LIMIT && !"user".equals(item.source)
                            && containsNearSameKind(combined, KIND_SPEED_LIMIT, item.lat, item.lon, 420.0)) {
                        continue;
                    }
                    combined.add(item);
                }
            }
        } catch (Throwable ignored) {
        }

        if (vectorProvider != null && vectorProvider.isAvailable()) {
            List<TrafficItem> fromMap = vectorProvider.queryNearbyTrafficPois(lat, lon);
            for (TrafficItem mf : fromMap) {
                double dedupDist = mf.kind == KIND_SPEED_LIMIT ? 420.0 : 45.0;
                if (!containsNearSameKind(combined, mf.kind, mf.lat, mf.lon, dedupDist)) {
                    combined.add(mf);
                }
            }
        }

        synchronized (cacheLock) {
            cachedOverlayItems.clear();
            cachedOverlayItems.addAll(combined);
            cachedCenterLat = lat;
            cachedCenterLon = lon;
            cachedAtMs = android.os.SystemClock.uptimeMillis();
        }
        return combined;
    }

    /**
     * Resolves active speed limit (km/h) at car position using tight-radius indexed lookup first,
     * then .map tags, then Vietnam highway-type defaults (returns 0 if unavailable).
     */
    public int resolveSpeedLimitKmh(
            double lat, double lon, OfflineVectorTileProvider vectorProvider) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) return 0;
        double d = 0.0045; // ~500m tight spatial lookup via index
        double bestUserDist = Double.MAX_VALUE;
        int bestUserLimit = 0;
        double bestAnyDist = Double.MAX_VALUE;
        int bestAnyLimit = 0;
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor c = db.rawQuery(
                    "SELECT kind, lat, lon, speed_kmh, source FROM " + TABLE
                            + " WHERE lat BETWEEN ? AND ? AND lon BETWEEN ? AND ?"
                            + " AND speed_kmh >= 20 AND kind IN (1,2)"
                            + " ORDER BY ((lat - ?) * (lat - ?) + (lon - ?) * (lon - ?)) ASC LIMIT 16",
                    new String[]{
                            String.valueOf(lat - d), String.valueOf(lat + d),
                            String.valueOf(lon - d), String.valueOf(lon + d),
                            String.valueOf(lat), String.valueOf(lat),
                            String.valueOf(lon), String.valueOf(lon)
                    })) {
                while (c.moveToNext()) {
                    double rLat = c.getDouble(1);
                    double rLon = c.getDouble(2);
                    int spd = c.getInt(3);
                    String src = c.getString(4);
                    double distM = RouteResolver.distanceMeters(lat, lon, rLat, rLon);
                    if ("user".equals(src) && distM <= 260.0 && distM < bestUserDist) {
                        bestUserDist = distM;
                        bestUserLimit = spd;
                    }
                    if (distM <= 420.0 && distM < bestAnyDist) {
                        bestAnyDist = distM;
                        bestAnyLimit = spd;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (bestUserLimit >= 20) return bestUserLimit;
        if (bestAnyLimit >= 20) return bestAnyLimit;
        if (vectorProvider != null && vectorProvider.isAvailable()) {
            return vectorProvider.queryRoadSpeedLimitAt(lat, lon);
        }
        return 0;
    }

    /**
     * Imports user / community KML & GeoJSON alert files placed under /CarKitKatMaps or USB roots.
     */
    public int importLocalKmlAndGeoJsonFiles(OfflineMapStore mapStore) {
        List<File> dirs = new ArrayList<>();
        if (mapStore != null) {
            dirs.add(mapStore.getRootDir());
        }
        try {
            File ext = android.os.Environment.getExternalStorageDirectory();
            if (ext != null) dirs.add(new File(ext, "CarKitKatMaps"));
            for (File usb : UsbStorageHelper.collectExternalMountRoots()) {
                dirs.add(new File(usb, "CarKitKatMaps"));
                dirs.add(usb);
            }
        } catch (Throwable ignored) {
        }

        List<TrafficItem> collected = new ArrayList<>();
        java.util.Set<String> seenFiles = new java.util.HashSet<>();
        for (File dir : dirs) {
            if (dir == null || !dir.isDirectory()) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String low = f.getName().toLowerCase(Locale.ROOT);
                if (!seenFiles.add(f.getAbsolutePath())) continue;
                if (low.endsWith(".kml")) {
                    collected.addAll(parseKmlFile(f));
                } else if (low.endsWith(".geojson") || low.endsWith(".json")) {
                    collected.addAll(parseGeoJsonFile(f));
                }
            }
        }
        if (!collected.isEmpty()) {
            upsertItemsBatch(collected);
            invalidateOverlayCache();
        }
        return collected.size();
    }

    /**
     * Fetches open OpenStreetMap Overpass traffic cameras, maxspeed signs, toll booths,
     * traffic signals, fuel, and parking around the current car region (~55km radius) and caches offline.
     */
    public int syncOpenOsmRegionBlocking(OkHttpClient client, double centerLat, double centerLon) throws Exception {
        if (client == null) throw new Exception("Thiếu HTTP client");
        if (!NetHealthChecker.shouldAttemptOnline(appContext)) {
            throw new Exception("Thiết bị đang không có kết nối Internet để tải OSM");
        }
        double lat = (Double.isNaN(centerLat) || (centerLat == 0.0 && centerLon == 0.0)) ? 21.0285 : centerLat;
        double lon = (Double.isNaN(centerLon) || (centerLat == 0.0 && centerLon == 0.0)) ? 105.8542 : centerLon;
        int radMeters = 55000;
        String ql = String.format(Locale.US,
                "[out:json][timeout:25];("
                        + "node[\"highway\"=\"speed_camera\"](around:%d,%.4f,%.4f);"
                        + "node[\"enforcement\"=\"maxspeed\"](around:%d,%.4f,%.4f);"
                        + "node[\"traffic_sign\"](around:%d,%.4f,%.4f);"
                        + "node[\"barrier\"=\"toll_booth\"](around:%d,%.4f,%.4f);"
                        + "node[\"highway\"=\"traffic_signals\"](around:%d,%.4f,%.4f);"
                        + "node[\"highway\"=\"rest_area\"](around:%d,%.4f,%.4f);"
                        + "node[\"amenity\"=\"fuel\"](around:%d,%.4f,%.4f);"
                        + "node[\"amenity\"=\"parking\"](around:%d,%.4f,%.4f);"
                        + "way[\"maxspeed\"](around:25000,%.4f,%.4f);"
                        + ");out center 1500;",
                radMeters, lat, lon,
                radMeters, lat, lon,
                radMeters, lat, lon,
                radMeters, lat, lon,
                25000, lat, lon,
                radMeters, lat, lon,
                25000, lat, lon,
                20000, lat, lon,
                lat, lon);
        String enc = URLEncoder.encode(ql, "UTF-8");
        OkHttpClient fast = NetHealthChecker.deriveFastClient(client, 4500L, 16000L);
        Exception lastErr = null;
        for (String endpoint : OVERPASS_ENDPOINTS) {
            if (!NetHealthChecker.shouldAttemptOnline(appContext)) break;
            Request req = new Request.Builder()
                    .url(endpoint + "?data=" + enc)
                    .header("Accept", "application/json")
                    .header("User-Agent", "CarKitKatLauncher/1.72 (AndroidCarNav)")
                    .build();
            try (Response resp = fast.newCall(req).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) {
                    lastErr = new Exception("Máy chủ OSM tạm bận (HTTP " + resp.code() + ")");
                    continue;
                }
                NetHealthChecker.markOnlineSuccess();
                String body = resp.body().string();
                List<TrafficItem> parsed = parseOverpassJson(body);
                if (!parsed.isEmpty()) {
                    upsertItemsBatch(parsed);
                    invalidateOverlayCache();
                }
                return parsed.size();
            } catch (Exception e) {
                lastErr = e;
                if (NetHealthChecker.isLikelyConnectivityFailure(e)) {
                    NetHealthChecker.markOfflineTemporarily(NetHealthChecker.OFFLINE_COOLDOWN_MS);
                    break;
                }
            }
        }
        throw (lastErr != null ? lastErr : new Exception("Không thể kết nối Overpass OSM"));
    }

    /**
     * Quietly refreshes regional OSM speed/camera data when online and car moves > 35 km.
     */
    public void syncIfMovedFarWhenOnlineAsync(final OkHttpClient client, final double lat, final double lon) {
        if (client == null || Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) return;
        if (!NetHealthChecker.shouldAttemptOnline(appContext) || autoSyncInFlight) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (!Double.isNaN(lastAutoSyncLat) && !Double.isNaN(lastAutoSyncLon)) {
            if (RouteResolver.distanceMeters(lat, lon, lastAutoSyncLat, lastAutoSyncLon) < 35000.0
                    && (now - lastAutoSyncMs) < 600_000L) {
                return;
            }
        }
        autoSyncInFlight = true;
        lastAutoSyncLat = lat;
        lastAutoSyncLon = lon;
        lastAutoSyncMs = now;
        new Thread(() -> {
            try {
                syncOpenOsmRegionBlocking(client, lat, lon);
            } catch (Throwable ignored) {
            } finally {
                autoSyncInFlight = false;
            }
        }).start();
    }

    public static List<TrafficItem> parseOverpassJson(String jsonStr) {
        List<TrafficItem> out = new ArrayList<>();
        if (jsonStr == null || jsonStr.isEmpty()) return out;
        try {
            JSONObject root = new JSONObject(jsonStr);
            JSONArray els = root.optJSONArray("elements");
            if (els == null) return out;
            for (int i = 0; i < els.length(); i++) {
                JSONObject el = els.optJSONObject(i);
                if (el == null) continue;
                double lat = el.optDouble("lat", Double.NaN);
                double lon = el.optDouble("lon", Double.NaN);
                if (Double.isNaN(lat) || Double.isNaN(lon)) {
                    JSONObject center = el.optJSONObject("center");
                    if (center != null) {
                        lat = center.optDouble("lat", Double.NaN);
                        lon = center.optDouble("lon", Double.NaN);
                    }
                }
                if (Double.isNaN(lat) || Double.isNaN(lon)) continue;
                JSONObject tags = el.optJSONObject("tags");
                if (tags == null) continue;

                TrafficItem item = classifyOsmTags(lat, lon, tags, "osm");
                if (item != null) {
                    out.add(item);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static TrafficItem classifyOsmTags(double lat, double lon, JSONObject tags, String source) {
        String hw = tags.optString("highway", "");
        String enforcement = tags.optString("enforcement", "");
        String barrier = tags.optString("barrier", "");
        String amenity = tags.optString("amenity", "");
        String sign = tags.optString("traffic_sign", "");
        String maxSpeedRaw = tags.optString("maxspeed", "");
        String name = tags.optString("name", "");
        int parsedSpeed = parseSpeedLimitValue(maxSpeedRaw);
        if (parsedSpeed <= 0 && !sign.isEmpty()) {
            parsedSpeed = parseSpeedLimitValue(sign);
        }

        if ("speed_camera".equals(hw) || "maxspeed".equals(enforcement)) {
            return new TrafficItem(KIND_CAMERA, lat, lon, parsedSpeed,
                    name.isEmpty() ? "Camera tốc độ" : name, source);
        }
        if ("toll_booth".equals(barrier)) {
            return new TrafficItem(KIND_TOLL, lat, lon, parsedSpeed,
                    name.isEmpty() ? "Trạm thu phí" : name, source);
        }
        if ("traffic_signals".equals(hw)) {
            return new TrafficItem(KIND_TRAFFIC_LIGHT, lat, lon, 0,
                    name.isEmpty() ? "Đèn giao thông" : name, source);
        }
        if ("rest_area".equals(hw) || "services".equals(hw)) {
            return new TrafficItem(KIND_REST_AREA, lat, lon, 0,
                    name.isEmpty() ? "Trạm dừng nghỉ" : name, source);
        }
        if ("fuel".equals(amenity)) {
            return new TrafficItem(KIND_FUEL, lat, lon, 0,
                    name.isEmpty() ? "Trạm xăng" : name, source);
        }
        if ("parking".equals(amenity)) {
            return new TrafficItem(KIND_PARKING, lat, lon, 0,
                    name.isEmpty() ? "Bãi đỗ xe" : name, source);
        }
        if (parsedSpeed >= 20 && parsedSpeed <= 140) {
            return new TrafficItem(KIND_SPEED_LIMIT, lat, lon, parsedSpeed,
                    name.isEmpty() ? ("Tối đa " + parsedSpeed + " km/h") : name, source);
        }
        return null;
    }

    public static List<TrafficItem> parseKmlFile(File file) {
        List<TrafficItem> out = new ArrayList<>();
        if (file == null || !file.isFile()) return out;
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), "UTF-8")) {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(false);
            XmlPullParser xp = factory.newPullParser();
            xp.setInput(reader);

            boolean inPlacemark = false;
            String curName = "";
            String curDesc = "";
            String curCoords = "";
            String activeTag = "";

            int ev = xp.getEventType();
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    activeTag = xp.getName() != null ? xp.getName().toLowerCase(Locale.ROOT) : "";
                    if ("placemark".equals(activeTag)) {
                        inPlacemark = true;
                        curName = "";
                        curDesc = "";
                        curCoords = "";
                    }
                } else if (ev == XmlPullParser.TEXT && inPlacemark) {
                    String txt = xp.getText();
                    if (txt != null) {
                        if ("name".equals(activeTag)) curName += txt;
                        else if ("description".equals(activeTag)) curDesc += txt;
                        else if ("coordinates".equals(activeTag)) curCoords += txt;
                    }
                } else if (ev == XmlPullParser.END_TAG) {
                    String endTag = xp.getName() != null ? xp.getName().toLowerCase(Locale.ROOT) : "";
                    if ("placemark".equals(endTag) && inPlacemark) {
                        inPlacemark = false;
                        double[] latLon = parseFirstKmlCoord(curCoords);
                        if (latLon != null) {
                            out.add(classifyLabelToTrafficItem(
                                    latLon[0], latLon[1], curName.trim(), curDesc.trim(), "kml"));
                        }
                    }
                    activeTag = "";
                }
                ev = xp.next();
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static List<TrafficItem> parseGeoJsonFile(File file) {
        List<TrafficItem> out = new ArrayList<>();
        if (file == null || !file.isFile()) return out;
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[(int) Math.min(file.length(), 4L * 1024L * 1024L)];
            int read = fis.read(buf);
            if (read <= 0) return out;
            JSONObject root = new JSONObject(new String(buf, 0, read, "UTF-8"));
            JSONArray features = root.optJSONArray("features");
            if (features == null) return out;
            for (int i = 0; i < features.length(); i++) {
                JSONObject f = features.optJSONObject(i);
                if (f == null) continue;
                JSONObject geom = f.optJSONObject("geometry");
                JSONObject props = f.optJSONObject("properties");
                if (geom == null || !"Point".equalsIgnoreCase(geom.optString("type"))) continue;
                JSONArray coords = geom.optJSONArray("coordinates");
                if (coords == null || coords.length() < 2) continue;
                double lon = coords.optDouble(0, Double.NaN);
                double lat = coords.optDouble(1, Double.NaN);
                if (Double.isNaN(lat) || Double.isNaN(lon)) continue;
                String name = props != null ? props.optString("name", "") : "";
                String desc = props != null ? props.optString("description", "") : "";
                if (props != null && props.has("maxspeed")) {
                    desc += " " + props.optString("maxspeed");
                }
                out.add(classifyLabelToTrafficItem(lat, lon, name, desc, "kml"));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static TrafficItem classifyLabelToTrafficItem(
            double lat, double lon, String name, String desc, String source) {
        String merged = ((name != null ? name : "") + " " + (desc != null ? desc : "")).trim();
        String lower = RouteResolver.foldVietnamese(merged);
        int speed = parseSpeedLimitValue(merged);
        if (lower.contains("camera") || lower.contains("phat nguoi") || lower.contains("ban toc do")) {
            return new TrafficItem(KIND_CAMERA, lat, lon, speed,
                    name != null && !name.isEmpty() ? name : "Camera phạt nguội", source);
        }
        if (lower.contains("thu phi") || lower.contains("bot") || lower.contains("toll")) {
            return new TrafficItem(KIND_TOLL, lat, lon, speed,
                    name != null && !name.isEmpty() ? name : "Trạm thu phí", source);
        }
        if (lower.contains("den do") || lower.contains("den giao thong") || lower.contains("signal")) {
            return new TrafficItem(KIND_TRAFFIC_LIGHT, lat, lon, 0,
                    name != null && !name.isEmpty() ? name : "Đèn giao thông", source);
        }
        if (lower.contains("xang") || lower.contains("petrol") || lower.contains("fuel")) {
            return new TrafficItem(KIND_FUEL, lat, lon, 0,
                    name != null && !name.isEmpty() ? name : "Trạm xăng", source);
        }
        if (lower.contains("do xe") || lower.contains("bai xe") || lower.contains("parking")) {
            return new TrafficItem(KIND_PARKING, lat, lon, 0,
                    name != null && !name.isEmpty() ? name : "Bãi đỗ xe", source);
        }
        if (speed >= 20 && speed <= 140) {
            return new TrafficItem(KIND_SPEED_LIMIT, lat, lon, speed,
                    name != null && !name.isEmpty() ? name : ("Biển " + speed + " km/h"), source);
        }
        return new TrafficItem(KIND_CAMERA, lat, lon, 0,
                name != null && !name.isEmpty() ? name : "Cảnh báo giao thông", source);
    }

    public static int parseSpeedLimitValue(String raw) {
        if (raw == null || raw.isEmpty()) return 0;
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if ("vn:urban".equals(t)) return 50;
        if ("vn:rural".equals(t)) return 80;
        if ("vn:motorway".equals(t)) return 100;
        Matcher m = SPEED_NUM_PATTERN.matcher(t);
        if (m.find()) {
            try {
                int v = Integer.parseInt(m.group(1));
                if (v >= 20 && v <= 140) return v;
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    public static int inferDefaultVietnamSpeedLimitByHighway(String highwayTag) {
        if (highwayTag == null || highwayTag.isEmpty()) return 0;
        switch (highwayTag.toLowerCase(Locale.ROOT)) {
            case "motorway":
                return 100;
            case "trunk":
                return 80;
            case "primary":
                return 60;
            case "secondary":
            case "tertiary":
            case "unclassified":
            case "residential":
                return 50;
            case "living_street":
                return 30;
            default:
                return 0;
        }
    }

    private static double[] parseFirstKmlCoord(String coords) {
        if (coords == null) return null;
        String[] tuples = coords.trim().split("\\s+");
        for (String tup : tuples) {
            String[] parts = tup.split(",");
            if (parts.length >= 2) {
                try {
                    double lon = Double.parseDouble(parts[0].trim());
                    double lat = Double.parseDouble(parts[1].trim());
                    if (Math.abs(lat) <= 90.0 && Math.abs(lon) <= 180.0 && !(lat == 0.0 && lon == 0.0)) {
                        return new double[]{lat, lon};
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    private static boolean containsNearSameKind(
            List<TrafficItem> list, int kind, double lat, double lon, double maxDistM) {
        for (TrafficItem it : list) {
            if (it.kind == kind && RouteResolver.distanceMeters(lat, lon, it.lat, it.lon) <= maxDistM) {
                return true;
            }
        }
        return false;
    }

    private static double roundCoord(double v) {
        return Math.round(v * 100000.0) / 100000.0;
    }
}
