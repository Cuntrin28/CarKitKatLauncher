package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Bitmap;

import org.mapsforge.core.graphics.TileBitmap;
import org.mapsforge.core.model.Tag;
import org.mapsforge.core.model.Tile;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.rendertheme.AssetsRenderTheme;
import org.mapsforge.map.datastore.MapReadResult;
import org.mapsforge.map.datastore.PointOfInterest;
import org.mapsforge.map.datastore.Way;
import org.mapsforge.map.layer.cache.InMemoryTileCache;
import org.mapsforge.map.layer.renderer.DatabaseRenderer;
import org.mapsforge.map.layer.renderer.RendererJob;
import org.mapsforge.map.model.DisplayModel;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.rendertheme.InternalRenderTheme;
import org.mapsforge.map.rendertheme.rule.RenderThemeFuture;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Renders crisp 256x256 slippy Bitmap tiles and queries offline street/POI labels directly from
 * downloaded Mapsforge .map vector files (e.g. vietnam.map) with zero internet (API 16+).
 */
public final class OfflineVectorTileProvider {

    public static final class OfflineLabelItem {
        public final double lat;
        public final double lon;
        public final String text;
        public final int priority;

        public OfflineLabelItem(double lat, double lon, String text, int priority) {
            this.lat = lat;
            this.lon = lon;
            this.text = text;
            this.priority = priority;
        }
    }

    private static final class ScoredLabel {
        final double lat;
        final double lon;
        final String text;
        final int priority;
        final double score;

        ScoredLabel(double lat, double lon, String text, int priority, double score) {
            this.lat = lat;
            this.lon = lon;
            this.text = text;
            this.priority = priority;
            this.score = score;
        }
    }

    private static volatile boolean graphicFactoryReady = false;
    private final Object lock = new Object();
    private Context appContext;
    private MapFile mapFile;
    private File currentSourceFile;
    private DisplayModel displayModel;
    private RenderThemeFuture renderThemeDayFuture;
    private RenderThemeFuture renderThemeNightFuture;
    private DatabaseRenderer rendererLabeled;
    private DatabaseRenderer rendererLabelFree;
    private InMemoryTileCache dummyLabelTileCache;

    public OfflineVectorTileProvider(Context context) {
        this.appContext = context.getApplicationContext();
        ensureGraphicFactoryInitialized(this.appContext);
    }

    private static synchronized void ensureGraphicFactoryInitialized(Context ctx) {
        if (!graphicFactoryReady) {
            AndroidGraphicFactory.createInstance(ctx);
            graphicFactoryReady = true;
        }
    }

    public boolean reloadFromStore(OfflineMapStore store) {
        if (store == null) return false;
        File target = store.findVectorMapFile();
        synchronized (lock) {
            if (target == null || !target.isFile()) {
                closeLocked();
                return false;
            }
            if (mapFile != null && currentSourceFile != null
                    && currentSourceFile.getAbsolutePath().equals(target.getAbsolutePath())
                    && currentSourceFile.length() == target.length()) {
                return true;
            }
            closeLocked();
            try {
                mapFile = new MapFile(target);
                currentSourceFile = target;
                displayModel = new DisplayModel();
                displayModel.setFixedTileSize(256);
                displayModel.setUserScaleFactor(1.0f);
                renderThemeDayFuture = buildRenderThemeFuture("navitel_day.xml", displayModel);
                renderThemeNightFuture = buildRenderThemeFuture("navitel_night.xml", displayModel);
                dummyLabelTileCache = new InMemoryTileCache(8);
                rendererLabeled = new DatabaseRenderer(
                        mapFile, AndroidGraphicFactory.INSTANCE,
                        dummyLabelTileCache, null, true, false, null);
                rendererLabelFree = new DatabaseRenderer(
                        mapFile, AndroidGraphicFactory.INSTANCE,
                        null, null, false, false, null);
                return true;
            } catch (Throwable ignored) {
                closeLocked();
                return false;
            }
        }
    }

    private RenderThemeFuture buildRenderThemeFuture(String assetFileName, DisplayModel dm) {
        if (appContext != null) {
            try {
                AssetsRenderTheme xmlTheme = new AssetsRenderTheme(
                        appContext.getAssets(), "", assetFileName);
                RenderThemeFuture custom = new RenderThemeFuture(
                        AndroidGraphicFactory.INSTANCE, xmlTheme, dm);
                custom.run();
                if (custom.get() != null) {
                    return custom;
                }
            } catch (Throwable ignored) {
            }
        }
        RenderThemeFuture fallback = new RenderThemeFuture(
                AndroidGraphicFactory.INSTANCE, InternalRenderTheme.DEFAULT, dm);
        fallback.run();
        return fallback;
    }

    public boolean isAvailable() {
        synchronized (lock) {
            return mapFile != null && rendererLabeled != null;
        }
    }

    public Bitmap renderTile(int z, int x, int y, boolean labelFree) {
        return renderTile(z, x, y, labelFree, false);
    }

    public Bitmap renderTile(int z, int x, int y, boolean labelFree, boolean nightTheme) {
        if (z < 3 || z > 19) return null;
        synchronized (lock) {
            RenderThemeFuture themeFuture = nightTheme
                    ? (renderThemeNightFuture != null ? renderThemeNightFuture : renderThemeDayFuture)
                    : renderThemeDayFuture;
            if (mapFile == null || themeFuture == null) return null;
            try {
                Tile tile = new Tile(x, y, (byte) z, 256);
                if (!mapFile.supportsTile(tile)) return null;
                RendererJob job = new RendererJob(
                        tile, mapFile, themeFuture, displayModel,
                        1.0f, false, false);
                DatabaseRenderer renderer = labelFree ? rendererLabelFree : rendererLabeled;
                TileBitmap tb = renderer.executeJob(job);
                if (tb == null) return null;
                try {
                    Bitmap raw = AndroidGraphicFactory.getBitmap(tb);
                    if (raw == null || raw.isRecycled()) return null;
                    return raw.copy(Bitmap.Config.RGB_565, false);
                } finally {
                    tb.decrementRefCount();
                }
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    /**
     * Queries street names and key landmarks in the ~3km area around (lat, lon) offline.
     */
    public List<OfflineLabelItem> queryNearbyLabels(double lat, double lon) {
        List<OfflineLabelItem> out = new ArrayList<>();
        synchronized (lock) {
            if (mapFile == null) return out;
            try {
                int z = 15;
                int tx = lonToTileX(lon, z);
                int ty = latToTileY(lat, z);
                int maxIdx = (1 << z) - 1;
                int minX = Math.max(0, tx - 1);
                int maxX = Math.min(maxIdx, tx + 1);
                int minY = Math.max(0, ty - 1);
                int maxY = Math.min(maxIdx, ty + 1);
                Tile upperLeft = new Tile(minX, minY, (byte) z, 256);
                Tile lowerRight = new Tile(maxX, maxY, (byte) z, 256);
                MapReadResult res = mapFile.readMapData(upperLeft, lowerRight);
                if (res == null) return out;

                List<ScoredLabel> candidates = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                if (res.ways != null) {
                    for (Way w : res.ways) {
                        if (w == null || w.tags == null) continue;
                        String name = findTag(w.tags, "name");
                        if (name.length() < 2) continue;
                        String hw = findTag(w.tags, "highway");
                        if (hw.isEmpty()) continue;
                        if (w.latLongs == null || w.latLongs.length == 0 || w.latLongs[0].length == 0) continue;
                        int mid = w.latLongs[0].length / 2;
                        double pLat = w.latLongs[0][mid].latitude;
                        double pLon = w.latLongs[0][mid].longitude;
                        double distM = RouteResolver.distanceMeters(lat, lon, pLat, pLon);
                        if (distM > 2200.0) continue;
                        int prio = ("motorway".equals(hw) || "trunk".equals(hw) || "primary".equals(hw))
                                ? 86 : (("secondary".equals(hw) || "tertiary".equals(hw)) ? 74 : 58);
                        if (seen.add(name.toLowerCase(Locale.ROOT))) {
                            double score = prio * 22.0 - distM;
                            candidates.add(new ScoredLabel(pLat, pLon, name, prio, score));
                        }
                    }
                }
                if (res.pointOfInterests != null) {
                    for (PointOfInterest poi : res.pointOfInterests) {
                        if (poi == null || poi.position == null || poi.tags == null) continue;
                        String name = findTag(poi.tags, "name");
                        if (name.length() < 2) continue;
                        double pLat = poi.position.latitude;
                        double pLon = poi.position.longitude;
                        double distM = RouteResolver.distanceMeters(lat, lon, pLat, pLon);
                        if (distM > 1600.0) continue;
                        if (seen.add(name.toLowerCase(Locale.ROOT))) {
                            double score = 60.0 * 22.0 - distM;
                            candidates.add(new ScoredLabel(pLat, pLon, name, 60, score));
                        }
                    }
                }
                java.util.Collections.sort(candidates, (a, b) -> Double.compare(b.score, a.score));
                int limit = Math.min(68, candidates.size());
                for (int i = 0; i < limit; i++) {
                    ScoredLabel sl = candidates.get(i);
                    out.add(new OfflineLabelItem(sl.lat, sl.lon, sl.text, sl.priority));
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    /**
     * Queries offline POIs and road maxspeed nodes directly from Mapsforge .map around (lat, lon).
     */
    public List<TrafficAlertStore.TrafficItem> queryNearbyTrafficPois(double lat, double lon) {
        List<TrafficAlertStore.TrafficItem> out = new ArrayList<>();
        if (Double.isNaN(lat) || Double.isNaN(lon)) return out;
        synchronized (lock) {
            if (mapFile == null) return out;
            try {
                int z = 14;
                int tx = lonToTileX(lon, z);
                int ty = latToTileY(lat, z);
                int maxIdx = (1 << z) - 1;
                Tile ul = new Tile(Math.max(0, tx - 1), Math.max(0, ty - 1), (byte) z, 256);
                Tile lr = new Tile(Math.min(maxIdx, tx + 1), Math.min(maxIdx, ty + 1), (byte) z, 256);
                MapReadResult res = mapFile.readMapData(ul, lr);
                if (res == null) return out;

                if (res.pointOfInterests != null) {
                    for (PointOfInterest poi : res.pointOfInterests) {
                        if (poi == null || poi.position == null || poi.tags == null) continue;
                        TrafficAlertStore.TrafficItem item = classifyMapTags(
                                poi.position.latitude, poi.position.longitude, poi.tags);
                        if (item != null) {
                            out.add(item);
                            if (out.size() >= 140) break;
                        }
                    }
                }
                if (res.ways != null && out.size() < 180) {
                    Set<String> seenWayLimits = new HashSet<>();
                    for (Way w : res.ways) {
                        if (w == null || w.tags == null || w.latLongs == null
                                || w.latLongs.length == 0 || w.latLongs[0].length == 0) {
                            continue;
                        }
                        int spd = TrafficAlertStore.parseSpeedLimitValue(findTag(w.tags, "maxspeed"));
                        if (spd >= 20 && spd <= 140) {
                            int mid = w.latLongs[0].length / 2;
                            double wLat = w.latLongs[0][mid].latitude;
                            double wLon = w.latLongs[0][mid].longitude;
                            String name = findTag(w.tags, "name");
                            String key = spd + "|" + Math.round(wLat * 200.0) + "|" + Math.round(wLon * 200.0);
                            if (seenWayLimits.add(key)) {
                                out.add(new TrafficAlertStore.TrafficItem(
                                        TrafficAlertStore.KIND_SPEED_LIMIT, wLat, wLon, spd,
                                        name.isEmpty() ? ("Tối đa " + spd + " km/h") : name, "map"));
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    /**
     * Resolves active speed limit (km/h) on the nearest road segment in offline .map.
     */
    public int queryRoadSpeedLimitAt(double lat, double lon) {
        String[] info = queryRoadInfoAt(lat, lon);
        if (info != null && info.length >= 3) {
            try {
                return Integer.parseInt(info[2]);
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    /**
     * Returns {nearestStreetNameOrRef, highwayTag, inferredSpeedLimitStr} from offline .map.
     */
    public String[] queryRoadInfoAt(double lat, double lon) {
        if (Double.isNaN(lat) || Double.isNaN(lon)) return null;
        synchronized (lock) {
            if (mapFile == null) return null;
            return findClosestWayInfoLocked(lat, lon, 160.0);
        }
    }

    /**
     * Looks up the outgoing road name or route ref along a turn maneuver (turn -> ahead).
     * Sampling 28m-65m ahead of the intersection avoids picking up cross-streets at corners.
     */
    public String queryOutgoingStreetName(double turnLat, double turnLon, double aheadLat, double aheadLon) {
        if (Double.isNaN(turnLat) || Double.isNaN(turnLon)) return "";
        synchronized (lock) {
            if (mapFile == null) return "";
            if (!Double.isNaN(aheadLat) && !Double.isNaN(aheadLon)) {
                double midLat = turnLat + (aheadLat - turnLat) * 0.55;
                double midLon = turnLon + (aheadLon - turnLon) * 0.55;
                String[] midInfo = findClosestWayInfoLocked(midLat, midLon, 55.0);
                if (midInfo != null && midInfo[0] != null && !midInfo[0].isEmpty()) {
                    return midInfo[0];
                }
                String[] aheadInfo = findClosestWayInfoLocked(aheadLat, aheadLon, 85.0);
                if (aheadInfo != null && aheadInfo[0] != null && !aheadInfo[0].isEmpty()) {
                    return aheadInfo[0];
                }
            }
            String[] turnInfo = findClosestWayInfoLocked(turnLat, turnLon, 95.0);
            return (turnInfo != null && turnInfo[0] != null) ? turnInfo[0] : "";
        }
    }

    private String[] findClosestWayInfoLocked(double lat, double lon, double maxNamedDistM) {
        try {
            int z = 15;
            int tx = lonToTileX(lon, z);
            int ty = latToTileY(lat, z);
            Tile centerTile = new Tile(tx, ty, (byte) z, 256);
            if (!mapFile.supportsTile(centerTile)) return null;
            String[] res = searchWayInfoInTileRangeLocked(lat, lon, tx, ty, tx, ty, z, maxNamedDistM);
            if (res != null && res[0] != null && !res[0].isEmpty()) {
                return res;
            }
            int maxIdx = (1 << z) - 1;
            String[] expanded = searchWayInfoInTileRangeLocked(
                    lat, lon,
                    Math.max(0, tx - 1), Math.max(0, ty - 1),
                    Math.min(maxIdx, tx + 1), Math.min(maxIdx, ty + 1),
                    z, maxNamedDistM);
            return expanded != null ? expanded : res;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private String[] searchWayInfoInTileRangeLocked(
            double lat, double lon,
            int minTx, int minTy, int maxTx, int maxTy, int z,
            double maxNamedDistM) {
        Tile ul = new Tile(minTx, minTy, (byte) z, 256);
        Tile lr = new Tile(maxTx, maxTy, (byte) z, 256);
        MapReadResult res = mapFile.readMapData(ul, lr);
        if (res == null || res.ways == null) return null;

        double bestNamedDist = maxNamedDistM;
        double bestAnyDist = Math.max(220.0, maxNamedDistM);
        String bestStreet = "";
        String bestHw = "";
        int bestSpeed = 0;

        for (Way w : res.ways) {
            if (w == null || w.tags == null || w.latLongs == null) continue;
            String hw = findTag(w.tags, "highway");
            if (hw.isEmpty()) continue;
            double minD = minDistanceToWayMeters(lat, lon, w.latLongs);
            if (minD > bestAnyDist) continue;

            String name = findTag(w.tags, "name");
            if (name.isEmpty()) {
                name = findTag(w.tags, "ref");
            }
            int spd = TrafficAlertStore.parseSpeedLimitValue(findTag(w.tags, "maxspeed"));
            if (spd <= 0) {
                spd = TrafficAlertStore.inferDefaultVietnamSpeedLimitByHighway(hw);
            }
            if (!name.isEmpty() && minD < bestNamedDist) {
                bestNamedDist = minD;
                bestStreet = name;
            }
            if (minD < bestAnyDist) {
                bestAnyDist = minD;
                bestHw = hw;
                if (spd > 0) bestSpeed = spd;
            }
        }
        if (bestStreet.isEmpty() && bestSpeed <= 0) return null;
        return new String[]{bestStreet, bestHw, String.valueOf(bestSpeed)};
    }

    private static double minDistanceToWayMeters(
            double lat, double lon, org.mapsforge.core.model.LatLong[][] rings) {
        double minD = Double.MAX_VALUE;
        for (int g = 0; g < rings.length; g++) {
            org.mapsforge.core.model.LatLong[] ring = rings[g];
            if (ring == null || ring.length == 0) continue;
            if (ring.length == 1) {
                double d = RouteResolver.distanceMeters(lat, lon, ring[0].latitude, ring[0].longitude);
                if (d < minD) minD = d;
                continue;
            }
            for (int i = 0; i < ring.length - 1; i++) {
                double d = pointToSegmentMeters(
                        lat, lon,
                        ring[i].latitude, ring[i].longitude,
                        ring[i + 1].latitude, ring[i + 1].longitude);
                if (d < minD) minD = d;
            }
        }
        return minD;
    }

    private static double pointToSegmentMeters(
            double pLat, double pLon,
            double aLat, double aLon,
            double bLat, double bLon) {
        double cosLat = Math.cos(Math.toRadians(pLat));
        double ax = (aLon - pLon) * cosLat;
        double ay = (aLat - pLat);
        double bx = (bLon - pLon) * cosLat;
        double by = (bLat - pLat);
        double dx = bx - ax;
        double dy = by - ay;
        double lenSq = dx * dx + dy * dy;
        double t = lenSq > 1e-18 ? Math.max(0.0, Math.min(1.0, -(ax * dx + ay * dy) / lenSq)) : 0.0;
        double projLat = aLat + (bLat - aLat) * t;
        double projLon = aLon + (bLon - aLon) * t;
        return RouteResolver.distanceMeters(pLat, pLon, projLat, projLon);
    }

    private static TrafficAlertStore.TrafficItem classifyMapTags(double lat, double lon, List<Tag> tags) {
        String hw = findTag(tags, "highway");
        String barrier = findTag(tags, "barrier");
        String amenity = findTag(tags, "amenity");
        String maxSpeed = findTag(tags, "maxspeed");
        String sign = findTag(tags, "traffic_sign");
        String name = findTag(tags, "name");
        int spd = TrafficAlertStore.parseSpeedLimitValue(maxSpeed);
        if (spd <= 0 && !sign.isEmpty()) spd = TrafficAlertStore.parseSpeedLimitValue(sign);

        if ("speed_camera".equals(hw)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_CAMERA, lat, lon, spd,
                    name.isEmpty() ? "Camera tốc độ" : name, "map");
        }
        if ("toll_booth".equals(barrier)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_TOLL, lat, lon, spd,
                    name.isEmpty() ? "Trạm thu phí" : name, "map");
        }
        if ("traffic_signals".equals(hw)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_TRAFFIC_LIGHT, lat, lon, 0,
                    name.isEmpty() ? "Đèn giao thông" : name, "map");
        }
        if ("rest_area".equals(hw) || "services".equals(hw)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_REST_AREA, lat, lon, 0,
                    name.isEmpty() ? "Trạm dừng nghỉ" : name, "map");
        }
        if ("fuel".equals(amenity)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_FUEL, lat, lon, 0,
                    name.isEmpty() ? "Trạm xăng" : name, "map");
        }
        if ("parking".equals(amenity)) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_PARKING, lat, lon, 0,
                    name.isEmpty() ? "Bãi đỗ xe" : name, "map");
        }
        if (spd >= 20 && spd <= 140) {
            return new TrafficAlertStore.TrafficItem(TrafficAlertStore.KIND_SPEED_LIMIT, lat, lon, spd,
                    name.isEmpty() ? ("Tối đa " + spd + " km/h") : name, "map");
        }
        return null;
    }

    /**
     * Scans Vietnam overview tiles (z=10..12) in downloaded .map into OfflinePlaceIndex (~few seconds).
     */
    public int indexOverviewPlacesInto(OfflinePlaceIndex index) {
        if (index == null) return 0;
        synchronized (lock) {
            if (mapFile == null) return 0;
            List<OfflinePlaceIndex.PlaceEntry> batch = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            try {
                // Scan Vietnam bbox at z=10 for cities/towns/highways/major POIs
                int z = 10;
                int minX = lonToTileX(102.1, z);
                int maxX = lonToTileX(109.6, z);
                int minY = latToTileY(23.4, z);
                int maxY = latToTileY(8.4, z);
                for (int x = minX; x <= maxX; x++) {
                    for (int y = minY; y <= maxY; y++) {
                        Tile t = new Tile(x, y, (byte) z, 256);
                        if (!mapFile.supportsTile(t)) continue;
                        MapReadResult res = mapFile.readPoiData(t);
                        if (res == null || res.pointOfInterests == null) continue;
                        for (PointOfInterest poi : res.pointOfInterests) {
                            if (poi == null || poi.position == null || poi.tags == null) continue;
                            String name = findTag(poi.tags, "name");
                            if (name.length() < 2) continue;
                            String kind = inferPoiSubtitle(poi.tags);
                            if (kind.isEmpty()) continue;
                            String key = RouteResolver.foldVietnamese(name) + "|"
                                    + Math.round(poi.position.latitude * 50.0) + "|"
                                    + Math.round(poi.position.longitude * 50.0);
                            if (seen.add(key)) {
                                batch.add(new OfflinePlaceIndex.PlaceEntry(
                                        name, kind, poi.position.latitude, poi.position.longitude, 2));
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            if (!batch.isEmpty()) {
                index.upsertPlacesBatch(batch);
            }
            return batch.size();
        }
    }

    private static String inferPoiSubtitle(List<Tag> tags) {
        String place = findTag(tags, "place");
        if ("city".equals(place)) return "Thành phố (Offline)";
        if ("town".equals(place)) return "Thị xã / Đô thị (Offline)";
        if ("village".equals(place) || "suburb".equals(place) || "quarter".equals(place)) {
            return "Khu vực / Xã / Phường";
        }
        String am = findTag(tags, "amenity");
        if ("hospital".equals(am)) return "Bệnh viện (Offline)";
        if ("bus_station".equals(am)) return "Bến xe (Offline)";
        if ("fuel".equals(am)) return "Trạm xăng (Offline)";
        if ("school".equals(am) || "university".equals(am)) return "Trường học (Offline)";
        if ("aeroway".equals(findTagKeyPresent(tags, "aeroway"))) return "Sân bay (Offline)";
        return "";
    }

    private static String findTagKeyPresent(List<Tag> tags, String key) {
        for (Tag t : tags) {
            if (t != null && key.equals(t.key)) return t.key;
        }
        return "";
    }

    private static String findTag(List<Tag> tags, String key) {
        for (Tag t : tags) {
            if (t != null && key.equals(t.key) && t.value != null) {
                return t.value.trim();
            }
        }
        return "";
    }

    public void close() {
        synchronized (lock) {
            closeLocked();
        }
    }

    private void closeLocked() {
        if (renderThemeDayFuture != null) {
            try {
                renderThemeDayFuture.decrementRefCount();
            } catch (Throwable ignored) {
            }
            renderThemeDayFuture = null;
        }
        if (renderThemeNightFuture != null) {
            try {
                renderThemeNightFuture.decrementRefCount();
            } catch (Throwable ignored) {
            }
            renderThemeNightFuture = null;
        }
        if (dummyLabelTileCache != null) {
            try {
                dummyLabelTileCache.destroy();
            } catch (Throwable ignored) {
            }
            dummyLabelTileCache = null;
        }
        if (mapFile != null) {
            try {
                mapFile.close();
            } catch (Throwable ignored) {
            }
            mapFile = null;
        }
        currentSourceFile = null;
        rendererLabeled = null;
        rendererLabelFree = null;
    }

    private static int lonToTileX(double lon, int z) {
        return (int) Math.floor((lon + 180.0) / 360.0 * (1 << z));
    }

    private static int latToTileY(double lat, int z) {
        double rad = Math.toRadians(lat);
        return (int) Math.floor((1.0 - Math.log(Math.tan(rad) + 1.0 / Math.cos(rad)) / Math.PI) / 2.0 * (1 << z));
    }
}
