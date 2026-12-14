package com.car.kitkatlauncher;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import btools.mapaccess.MatchedWaypoint;
import btools.router.FormatJson;
import btools.router.OsmNodeNamed;
import btools.router.OsmTrack;
import btools.router.RoutingContext;
import btools.router.RoutingEngine;

/**
 * Fully offline car route & reroute engine powered by embedded BRouter 1.7.10 and local .rd5 segments.
 * Runs cleanly on Android API 16+ without internet and generates Vietnamese turn instructions aligned
 * with geometry via RouteResolver.
 */
public final class OfflineRouterEngine {

    private final Context appContext;
    private final OfflineMapStore mapStore;
    private volatile OfflineVectorTileProvider vectorProvider;
    private volatile File profileDir;
    private final Object engineLock = new Object();

    public OfflineRouterEngine(Context context, OfflineMapStore store) {
        this.appContext = context.getApplicationContext();
        this.mapStore = store;
    }

    public void setVectorTileProvider(OfflineVectorTileProvider provider) {
        this.vectorProvider = provider;
    }

    public boolean isReady() {
        return mapStore != null && mapStore.hasRoutingSegments();
    }

    private static final String PROFILE_STAMP = "v179_expressway";

    private static boolean isProfileStampValid(File stampFile, String expected) {
        if (!stampFile.isFile() || stampFile.length() > 128L) return false;
        try (FileInputStream fis = new FileInputStream(stampFile)) {
            byte[] data = new byte[(int) stampFile.length()];
            int read = 0;
            while (read < data.length) {
                int r = fis.read(data, read, data.length - read);
                if (r < 0) break;
                read += r;
            }
            return expected.equals(new String(data, 0, read, "UTF-8").trim());
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void writeProfileStamp(File stampFile, String stamp) {
        try (FileOutputStream fos = new FileOutputStream(stampFile, false)) {
            fos.write(stamp.getBytes("UTF-8"));
            fos.flush();
        } catch (Exception ignored) {
        }
    }

    private synchronized File ensureProfilesExtracted() throws Exception {
        File dir = new File(appContext.getFilesDir(), "brouter_profiles");
        if (!dir.exists()) dir.mkdirs();
        File stampFile = new File(dir, ".profile_stamp");
        boolean stampValid = isProfileStampValid(stampFile, PROFILE_STAMP);
        String[] files = new String[]{"lookups.dat", "car-fast.brf", "car-eco.brf"};
        for (String name : files) {
            File target = new File(dir, name);
            if (!stampValid || !target.isFile() || target.length() < 64L) {
                try (InputStream is = appContext.getAssets().open("brouter/" + name);
                     FileOutputStream fos = new FileOutputStream(target, false)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) != -1) fos.write(buf, 0, n);
                    fos.flush();
                }
            }
        }
        if (!stampValid) {
            writeProfileStamp(stampFile, PROFILE_STAMP);
        }
        profileDir = dir;
        return dir;
    }

    public List<RouteResolver.RouteData> computeOfflineRoutesBlocking(
            double oLat,
            double oLon,
            String originName,
            double viaLat,
            double viaLon,
            String viaName,
            boolean hasVia,
            double throughAnchorLat,
            double throughAnchorLon,
            double dLat,
            double dLon,
            String destName) throws Exception {
        if (!isReady()) {
            throw new Exception("Chưa tải dữ liệu định tuyến ngoại tuyến (.rd5). Hãy vào Bản đồ → Ngoại tuyến để tải");
        }
        File segDir = mapStore.findActiveSegmentsDir();
        File profDir = ensureProfilesExtracted();

        List<OsmNodeNamed> wpts = new ArrayList<>();
        wpts.add(makeWaypoint(oLat, oLon, originName != null ? originName : "Xuất phát", MatchedWaypoint.WAYPOINT_TYPE_SHAPING));
        boolean hasThrough = !hasVia && !Double.isNaN(throughAnchorLat) && !Double.isNaN(throughAnchorLon);
        if (hasVia) {
            wpts.add(makeWaypoint(viaLat, viaLon, viaName != null ? viaName : "Điểm đi qua", MatchedWaypoint.WAYPOINT_TYPE_SHAPING));
        } else if (hasThrough) {
            wpts.add(makeWaypoint(throughAnchorLat, throughAnchorLon, "Quay lại tuyến", MatchedWaypoint.WAYPOINT_TYPE_SHAPING));
        }
        wpts.add(makeWaypoint(dLat, dLon, destName != null ? destName : "Điểm đến", MatchedWaypoint.WAYPOINT_TYPE_SHAPING));

        List<RouteResolver.RouteData> results = new ArrayList<>();
        synchronized (engineLock) {
            // Route 1: Fast car highway/arterial profile
            RouteResolver.RouteData fastRoute = runSingleProfile(
                    segDir, new File(profDir, "car-fast.brf"), wpts,
                    oLat, oLon, originName, viaLat, viaLon, viaName, hasVia, dLat, dLon, destName, 0);
            if (fastRoute != null) {
                results.add(fastRoute);
            }
            // Route 2 & 3: Alternate highway & eco corridors if not through-anchored
            if (!hasThrough) {
                try {
                    RouteResolver.RouteData altRoute = runSingleProfile(
                            segDir, new File(profDir, "car-fast.brf"), wpts,
                            oLat, oLon, originName, viaLat, viaLon, viaName, hasVia, dLat, dLon, destName, 1);
                    if (altRoute != null && !hasDuplicateCorridor(results, altRoute)) {
                        results.add(altRoute);
                    }
                } catch (Exception ignored) {
                }
                if (results.size() < 3) {
                    try {
                        RouteResolver.RouteData ecoRoute = runSingleProfile(
                                segDir, new File(profDir, "car-eco.brf"), wpts,
                                oLat, oLon, originName, viaLat, viaLon, viaName, hasVia, dLat, dLon, destName, 0);
                        if (ecoRoute != null && !hasDuplicateCorridor(results, ecoRoute)) {
                            results.add(ecoRoute);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        if (results.isEmpty()) {
            throw new Exception("Không tính được lộ trình ngoại tuyến cho khu vực này (hãy kiểm tra đã tải đúng gói miền)");
        }
        return results;
    }

    private static boolean hasDuplicateCorridor(
            List<RouteResolver.RouteData> existing, RouteResolver.RouteData cand) {
        for (RouteResolver.RouteData ex : existing) {
            if (RouteResolver.isSameCorridorRoute(ex, cand)) return true;
        }
        return false;
    }

    private RouteResolver.RouteData runSingleProfile(
            File segDir,
            File profileFile,
            List<OsmNodeNamed> waypoints,
            double oLat, double oLon, String originName,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double dLat, double dLon, String destName,
            int alternativeIdx) throws Exception {
        RoutingContext rc = new RoutingContext();
        rc.localFunction = profileFile.getAbsolutePath();
        rc.alternativeIdx = alternativeIdx;
        rc.memoryclass = 48;
        rc.keyValues = new HashMap<>();
        rc.keyValues.put("turnInstructionMode", "3"); // OsmAnd-style detailed voice hints

        RoutingEngine engine = new RoutingEngine(
                null, null, segDir, new ArrayList<>(waypoints), rc, RoutingEngine.BROUTER_ENGINEMODE_ROUTING);
        engine.quite = true;
        engine.doRun(25_000L); // 25s safety cap on low-RAM car head units

        String err = engine.getErrorMessage();
        OsmTrack track = engine.getFoundTrack();
        if (track == null || track.nodes == null || track.nodes.size() < 2) {
            if (err != null && !err.trim().isEmpty()) {
                throw new Exception("Định tuyến offline: " + err.trim());
            }
            return null;
        }
        String jsonStr = new FormatJson(rc).format(track);
        return parseBRouterGeoJson(
                jsonStr, oLat, oLon, originName, viaLat, viaLon, viaName, hasVia,
                dLat, dLon, destName, vectorProvider);
    }

    static RouteResolver.RouteData parseBRouterGeoJson(
            String geoJsonStr,
            double oLat, double oLon, String originName,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double dLat, double dLon, String destName) throws Exception {
        return parseBRouterGeoJson(
                geoJsonStr, oLat, oLon, originName, viaLat, viaLon, viaName, hasVia,
                dLat, dLon, destName, null);
    }

    static RouteResolver.RouteData parseBRouterGeoJson(
            String geoJsonStr,
            double oLat, double oLon, String originName,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double dLat, double dLon, String destName,
            OfflineVectorTileProvider vectorProvider) throws Exception {
        JSONObject root = new JSONObject(geoJsonStr);
        JSONArray features = root.optJSONArray("features");
        if (features == null || features.length() == 0) return null;
        JSONObject feat = features.optJSONObject(0);
        if (feat == null) return null;
        JSONObject props = feat.optJSONObject("properties");
        JSONObject geom = feat.optJSONObject("geometry");
        if (props == null || geom == null) return null;

        JSONArray coords = geom.optJSONArray("coordinates");
        if (coords == null || coords.length() < 2) return null;
        int n = coords.length();
        double[] polyLats = new double[n];
        double[] polyLons = new double[n];
        for (int i = 0; i < n; i++) {
            JSONArray pt = coords.optJSONArray(i);
            if (pt == null || pt.length() < 2) continue;
            polyLons[i] = pt.optDouble(0);
            polyLats[i] = pt.optDouble(1);
        }

        double totalDist = parseDoubleSafe(props.optString("track-length", "0"), 0.0);
        double totalDur = parseDoubleSafe(props.optString("total-time", "0"), 0.0);

        List<MsgStreet> msgStreets = extractStreetNamesFromMessages(props.optJSONArray("messages"));
        List<RouteResolver.RouteStep> steps = new ArrayList<>();
        String firstStreet = lookupNearestStreet(msgStreets, polyLats, polyLons, 0, true);
        steps.add(new RouteResolver.RouteStep(
                "Xuất phát" + (!firstStreet.isEmpty() ? " • " + firstStreet : ""),
                firstStreet, 0.0, polyLats[0], polyLons[0], "depart", "", 0));

        JSONArray hints = props.optJSONArray("voicehints");
        if (hints != null) {
            for (int i = 0; i < hints.length(); i++) {
                JSONArray h = hints.optJSONArray(i);
                if (h == null || h.length() < 5) continue;
                int trackIdx = Math.max(0, Math.min(n - 1, h.optInt(0, 0)));
                int cmdIdx = h.optInt(1, 1);
                int exitNum = h.optInt(2, 0);
                double distNext = Math.max(0.0, h.optDouble(3, 0.0));
                String[] typeMod = mapBRouterJsonCmdToTypeModifier(cmdIdx);
                String mType = typeMod[0];
                String mMod = RouteResolver.alignModifierWithGeometry(
                        mType, typeMod[1], polyLats, polyLons, trackIdx);
                String street = lookupNearestStreet(msgStreets, polyLats, polyLons, trackIdx, false);
                String instr = buildVietnameseStepText(mType, mMod, exitNum, street, destName);
                // Attach segment distance to previous step so turn previews display distance TO that turn
                if (!steps.isEmpty()) {
                    RouteResolver.RouteStep prev = steps.get(steps.size() - 1);
                    double span = computePolylineSpan(polyLats, polyLons, prev.polyIdx, trackIdx);
                    steps.set(steps.size() - 1, new RouteResolver.RouteStep(
                            prev.instructionVi, prev.streetName, span > 0 ? span : prev.distanceMeters,
                            prev.lat, prev.lon, prev.maneuverType, prev.modifier, prev.polyIdx));
                }
                steps.add(new RouteResolver.RouteStep(
                        instr, street, distNext, polyLats[trackIdx], polyLons[trackIdx], mType, mMod, trackIdx));
            }
        }
        int lastIdx = n - 1;
        if (!steps.isEmpty()) {
            RouteResolver.RouteStep prev = steps.get(steps.size() - 1);
            double tail = computePolylineSpan(polyLats, polyLons, prev.polyIdx, lastIdx);
            if (tail > 0.0) {
                steps.set(steps.size() - 1, new RouteResolver.RouteStep(
                        prev.instructionVi, prev.streetName, tail,
                        prev.lat, prev.lon, prev.maneuverType, prev.modifier, prev.polyIdx));
            }
        }
        steps.add(new RouteResolver.RouteStep(
                destName != null && !destName.isEmpty() ? ("Đến: " + destName) : "Đã đến điểm đích",
                "", 0.0, polyLats[lastIdx], polyLons[lastIdx], "arrive", "", lastIdx));

        if (totalDist <= 0.0) {
            totalDist = computePolylineSpan(polyLats, polyLons, 0, lastIdx);
        }
        if (totalDur <= 0.0) {
            totalDur = totalDist / 11.5;
        }
        steps = RouteResolver.cleanAndEnrichSteps(steps, polyLats, polyLons, destName, vectorProvider);
        String roadSum = buildOfflineSummary(steps);
        return new RouteResolver.RouteData(
                originName, destName, viaName, roadSum,
                oLat, oLon, viaLat, viaLon, hasVia, dLat, dLon,
                totalDist, totalDur, polyLats, polyLons, steps);
    }

    static String[] mapBRouterJsonCmdToTypeModifier(int cmdIdx) {
        switch (cmdIdx) {
            case 2:
                return new String[]{"turn", "left"};
            case 3:
                return new String[]{"turn", "slight left"};
            case 4:
                return new String[]{"turn", "sharp left"};
            case 5:
                return new String[]{"turn", "right"};
            case 6:
                return new String[]{"turn", "slight right"};
            case 7:
                return new String[]{"turn", "sharp right"};
            case 8:
                return new String[]{"fork", "slight left"};
            case 9:
                return new String[]{"fork", "slight right"};
            case 10:
            case 11:
            case 15:
                return new String[]{"turn", "uturn"};
            case 13:
            case 14:
                return new String[]{"roundabout", ""};
            case 17:
                return new String[]{"off ramp", "left"};
            case 18:
                return new String[]{"off ramp", "right"};
            default:
                return new String[]{"continue", ""};
        }
    }

    private static String buildVietnameseStepText(
            String mType, String mMod, int exitNum, String street, String destName) {
        if ("roundabout".equals(mType)) {
            String base = exitNum > 0
                    ? ("Vào vòng xuyến, ra lối thứ " + exitNum)
                    : "Vào vòng xuyến";
            return !street.isEmpty() ? (base + " • " + street) : base;
        }
        String dir;
        if ("off ramp".equals(mType) || "fork".equals(mType)) {
            if ("left".equals(mMod)) dir = "Rẽ nhánh trái";
            else if ("right".equals(mMod)) dir = "Rẽ nhánh phải";
            else if ("slight left".equals(mMod)) dir = "Đi chếch trái";
            else if ("slight right".equals(mMod)) dir = "Đi chếch phải";
            else dir = "Đi thẳng";
        } else if ("uturn".equals(mMod)) {
            dir = "Quay đầu";
        } else if ("sharp right".equals(mMod)) {
            dir = "Quặt phải";
        } else if ("right".equals(mMod)) {
            dir = "Rẽ phải";
        } else if ("slight right".equals(mMod)) {
            dir = "Chếch phải";
        } else if ("sharp left".equals(mMod)) {
            dir = "Quặt trái";
        } else if ("left".equals(mMod)) {
            dir = "Rẽ trái";
        } else if ("slight left".equals(mMod)) {
            dir = "Chếch trái";
        } else {
            dir = "Đi thẳng";
        }
        return !street.isEmpty() ? (dir + " • " + street) : dir;
    }

    private static final class MsgStreet {
        final double lat;
        final double lon;
        final String street;

        MsgStreet(double lat, double lon, String street) {
            this.lat = lat;
            this.lon = lon;
            this.street = street;
        }
    }

    private static List<MsgStreet> extractStreetNamesFromMessages(JSONArray msgs) {
        List<MsgStreet> out = new ArrayList<>();
        if (msgs == null || msgs.length() < 2) return out;
        int wayTagCol = 9;
        JSONArray header = msgs.optJSONArray(0);
        if (header != null) {
            for (int c = 0; c < header.length(); c++) {
                if ("WayTags".equalsIgnoreCase(header.optString(c, ""))) {
                    wayTagCol = c;
                    break;
                }
            }
        }
        for (int r = 1; r < msgs.length(); r++) {
            JSONArray row = msgs.optJSONArray(r);
            if (row == null || row.length() <= wayTagCol) continue;
            double mLon = parseDoubleSafe(row.optString(0, "NaN"), Double.NaN) / 1_000_000.0;
            double mLat = parseDoubleSafe(row.optString(1, "NaN"), Double.NaN) / 1_000_000.0;
            if (Double.isNaN(mLat) || Double.isNaN(mLon)) continue;
            String nm = extractWayName(row.optString(wayTagCol, ""));
            if (!nm.isEmpty()) {
                out.add(new MsgStreet(mLat, mLon, nm));
            }
        }
        return out;
    }

    private static String extractWayName(String tags) {
        if (tags == null || tags.isEmpty()) return "";
        String[] parts = tags.split("\\s+");
        String refFallback = "";
        for (String p : parts) {
            if (p.startsWith("name=") && p.length() > 5) {
                return p.substring(5).replace('_', ' ').trim();
            }
            if (refFallback.isEmpty() && p.startsWith("ref=") && p.length() > 4) {
                refFallback = p.substring(4).replace('_', ' ').trim();
            }
        }
        return refFallback;
    }

    private static String lookupNearestStreet(
            List<MsgStreet> msgs, double[] lats, double[] lons, int trackIdx, boolean fromStart) {
        if (msgs == null || msgs.isEmpty() || lats == null || lats.length == 0) return "";
        int probeIdx = fromStart ? 0 : Math.min(lats.length - 1, trackIdx + 1);
        double qLat = lats[probeIdx];
        double qLon = lons[probeIdx];
        String best = "";
        double bestDist = 450.0;
        for (MsgStreet ms : msgs) {
            double d = RouteResolver.distanceMeters(qLat, qLon, ms.lat, ms.lon);
            if (d < bestDist) {
                bestDist = d;
                best = ms.street;
            }
        }
        return best;
    }

    private static double computePolylineSpan(double[] lats, double[] lons, int a, int b) {
        int n = Math.min(lats.length, lons.length);
        int lo = Math.max(0, Math.min(n - 1, a));
        int hi = Math.max(0, Math.min(n - 1, b));
        double sum = 0.0;
        for (int i = lo; i < hi; i++) {
            sum += RouteResolver.distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
        }
        return sum;
    }

    private static String buildOfflineSummary(List<RouteResolver.RouteStep> steps) {
        String sum = RouteResolver.summarizeMajorCorridorStreets(steps);
        return (sum != null && !sum.isEmpty() && !"Đường tối ưu".equals(sum))
                ? sum
                : "Tuyến đường ngoại tuyến";
    }

    private static OsmNodeNamed makeWaypoint(double lat, double lon, String name, byte wptType) {
        OsmNodeNamed node = new OsmNodeNamed();
        node.ilat = (int) Math.round(lat * 1_000_000.0) + 90_000_000;
        node.ilon = (int) Math.round(lon * 1_000_000.0) + 180_000_000;
        node.name = name != null ? name : "Point";
        node.wpttype = wptType;
        return node;
    }

    private static double parseDoubleSafe(String s, double def) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Throwable ignored) {
            return def;
        }
    }
}
