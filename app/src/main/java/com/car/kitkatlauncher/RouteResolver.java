package com.car.kitkatlauncher;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Lightweight geocoding and OSRM driving route resolver using shared Conscrypt OkHttpClient.
 * Supports Vietnamese address queries, coordinates, and shared Google Maps URLs on API 16+.
 */
public final class RouteResolver {

    public static final class PlaceResult {
        public final String name;
        public final String subtitle;
        public final double lat;
        public final double lon;

        public PlaceResult(String name, String subtitle, double lat, double lon) {
            this.name = name;
            this.subtitle = subtitle;
            this.lat = lat;
            this.lon = lon;
        }
    }

    public static final class RouteStep {
        public final String instructionVi;
        public final String streetName;
        public final double distanceMeters;
        public final double lat;
        public final double lon;
        public final String maneuverType;
        public final String modifier;
        public final int polyIdx;

        public RouteStep(
                String instructionVi,
                String streetName,
                double distanceMeters,
                double lat,
                double lon,
                String maneuverType,
                String modifier) {
            this(instructionVi, streetName, distanceMeters, lat, lon, maneuverType, modifier, -1);
        }

        public RouteStep(
                String instructionVi,
                String streetName,
                double distanceMeters,
                double lat,
                double lon,
                String maneuverType,
                String modifier,
                int polyIdx) {
            this.instructionVi = instructionVi;
            this.streetName = streetName;
            this.distanceMeters = distanceMeters;
            this.lat = lat;
            this.lon = lon;
            this.maneuverType = maneuverType;
            this.modifier = modifier;
            this.polyIdx = polyIdx;
        }
    }

    public static final class RouteData {
        public final String originName;
        public final String destName;
        public final String viaName;
        public final String roadSummary;
        public final double originLat;
        public final double originLon;
        public final double viaLat;
        public final double viaLon;
        public final boolean hasVia;
        public final double destLat;
        public final double destLon;
        public final double totalDistanceMeters;
        public final double totalDurationSec;
        public final double[] polyLats;
        public final double[] polyLons;
        public final List<RouteStep> steps;

        public RouteData(
                String originName,
                String destName,
                String viaName,
                String roadSummary,
                double originLat,
                double originLon,
                double viaLat,
                double viaLon,
                boolean hasVia,
                double destLat,
                double destLon,
                double totalDistanceMeters,
                double totalDurationSec,
                double[] polyLats,
                double[] polyLons,
                List<RouteStep> steps) {
            this.originName = originName;
            this.destName = destName;
            this.viaName = viaName != null ? viaName : "";
            this.roadSummary = roadSummary != null ? roadSummary : "";
            this.originLat = originLat;
            this.originLon = originLon;
            this.viaLat = viaLat;
            this.viaLon = viaLon;
            this.hasVia = hasVia;
            this.destLat = destLat;
            this.destLon = destLon;
            this.totalDistanceMeters = totalDistanceMeters;
            this.totalDurationSec = totalDurationSec;
            this.polyLats = polyLats;
            this.polyLons = polyLons;
            this.steps = steps != null ? steps : Collections.<RouteStep>emptyList();
        }
    }

    private static final String USER_AGENT = "CarKitKatLauncher/1.15 (Android Car Navigation)";
    private static final Pattern LAT_LON_PAIR = Pattern.compile(
            "^\\s*(-?\\d{1,2}(?:\\.\\d+)?)\\s*,\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*$");
    private static final Pattern EMBEDDED_URL = Pattern.compile("(https?://\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_MAPS_URL = Pattern.compile(
            "(https?://(?:www\\.)?(?:google\\.[^\"'<>\\s]+/maps[^\"'<>\\s]*|maps\\.google\\.[^\"'<>\\s]*|maps\\.apple\\.com[^\"'<>\\s]*))",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PIN_3D_4D = Pattern.compile("!3d(-?\\d+\\.\\d+)!4d(-?\\d+\\.\\d+)");
    private static final Pattern AT_LAT_LON = Pattern.compile("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)");
    private static final Pattern Q_LAT_LON = Pattern.compile("[?&](?:coordinate|ll|q|query|center|daddr|destination|sll)=(-?\\d+\\.\\d+)(?:,|%2C)\\s*(-?\\d+\\.\\d+)");
    private static final Pattern PLACE_PATH = Pattern.compile("/maps/place/([^/@?]+)");
    private static final Pattern NAMED_QUERY_PARAM = Pattern.compile("[?&](?:name|q|query|daddr|address)=([^&]+)");

    private final OkHttpClient client;
    private final OkHttpClient fastClient;
    private final Context appContext;
    private volatile OfflinePlaceIndex offlinePlaceIndex;
    private volatile OfflineRouterEngine offlineRouterEngine;
    private volatile OfflineVectorTileProvider offlineVectorTileProvider;

    public RouteResolver(Context context, OkHttpClient sharedClient) {
        this.appContext = context != null ? context.getApplicationContext() : null;
        this.client = sharedClient != null ? sharedClient : TlsHelper.createOkHttpClient(context);
        this.fastClient = NetHealthChecker.deriveFastClient(this.client, 3000L, 4500L);
    }

    public void setOfflineEngines(OfflinePlaceIndex placeIndex, OfflineRouterEngine routerEngine) {
        setOfflineEngines(placeIndex, routerEngine, null);
    }

    public void setOfflineEngines(
            OfflinePlaceIndex placeIndex,
            OfflineRouterEngine routerEngine,
            OfflineVectorTileProvider vectorProvider) {
        this.offlinePlaceIndex = placeIndex;
        this.offlineRouterEngine = routerEngine;
        this.offlineVectorTileProvider = vectorProvider;
        if (routerEngine != null && vectorProvider != null) {
            routerEngine.setVectorTileProvider(vectorProvider);
        }
    }

    private OkHttpClient activeHttpClient() {
        boolean hasOffline = offlineRouterEngine != null && offlineRouterEngine.isReady();
        return (hasOffline && fastClient != null) ? fastClient : client;
    }

    private boolean isNetworkAvailable() {
        return NetHealthChecker.shouldAttemptOnline(appContext);
    }

    private static final PlaceResult[] POPULAR_VIETNAM_PLACES = new PlaceResult[]{
            new PlaceResult("Bến xe Mỹ Đình", "Nam Từ Liêm, Hà Nội", 21.0286, 105.7783),
            new PlaceResult("Bến xe Giáp Bát", "Hoàng Mai, Hà Nội", 20.9806, 105.8414),
            new PlaceResult("Bến xe Nước Ngầm", "Hoàng Mai, Hà Nội", 20.9635, 105.8405),
            new PlaceResult("Bến xe Yên Nghĩa", "Hà Đông, Hà Nội", 20.9507, 105.7441),
            new PlaceResult("Bến xe Gia Lâm", "Long Biên, Hà Nội", 21.0493, 105.8768),
            new PlaceResult("Sân bay Quốc tế Nội Bài", "Sóc Sơn, Hà Nội", 21.2187, 105.8042),
            new PlaceResult("Hồ Hoàn Kiếm (Hồ Gươm)", "Hoàn Kiếm, Hà Nội", 21.0287, 105.8524),
            new PlaceResult("Bệnh viện Bạch Mai", "Đống Đa, Hà Nội", 21.0023, 105.8407),
            new PlaceResult("Bệnh viện Việt Đức", "Hoàn Kiếm, Hà Nội", 21.0294, 105.8473),
            new PlaceResult("Bệnh viện Trung ương Quân đội 108", "Hai Bà Trưng, Hà Nội", 21.0185, 105.8606),
            new PlaceResult("Ngã Tư Sở", "Đống Đa, Hà Nội", 21.0033, 105.8204),
            new PlaceResult("Aeon Mall Long Biên", "Long Biên, Hà Nội", 21.0268, 105.8998),
            new PlaceResult("Aeon Mall Hà Đông", "Hà Đông, Hà Nội", 20.9896, 105.7519),
            new PlaceResult("Royal City", "Thanh Xuân, Hà Nội", 21.0029, 105.8152),
            new PlaceResult("Times City", "Hai Bà Trưng, Hà Nội", 20.9953, 105.8679),
            new PlaceResult("Thành phố Bắc Ninh", "Tỉnh Bắc Ninh", 21.1861, 106.0763),
            new PlaceResult("Thành phố Hải Phòng", "Hải Phòng", 20.8449, 106.6881),
            new PlaceResult("Thành phố Hạ Long", "Quảng Ninh", 20.9599, 107.0425),
            new PlaceResult("Thành phố Ninh Bình", "Ninh Bình", 20.2506, 105.9745),
            new PlaceResult("Thành phố Thanh Hóa", "Thanh Hóa", 19.8067, 105.7852),
            new PlaceResult("Thành phố Vinh", "Nghệ An", 18.6796, 105.6813),
            new PlaceResult("Thành phố Đà Nẵng", "Đà Nẵng", 16.0544, 108.2022),
            new PlaceResult("Thành phố Nha Trang", "Khánh Hòa", 12.2388, 109.1967),
            new PlaceResult("Thành phố Đà Lạt", "Lâm Đồng", 11.9404, 108.4583),
            new PlaceResult("Chợ Bến Thành", "Quận 1, TP.HCM", 10.7725, 106.6980),
            new PlaceResult("Sân bay Tân Sơn Nhất", "Tân Bình, TP.HCM", 10.8185, 106.6588),
            new PlaceResult("Bến xe Miền Đông mới", "Thủ Đức, TP.HCM", 10.8797, 106.8136),
            new PlaceResult("Bến xe Miền Tây", "Bình Tân, TP.HCM", 10.7405, 106.6197),
            new PlaceResult("Thành phố Cần Thơ", "Cần Thơ", 10.0452, 105.7469)
    };

    public static String foldVietnamese(String input) {
        if (input == null) return "";
        String s = input.trim().replace('đ', 'd').replace('Đ', 'D');
        String nfd = Normalizer.normalize(s, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(Locale.ROOT);
    }

    public static String expandUnaccentedPlaceQuery(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return "";
        String[] words = trimmed.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) out.append(' ');
            String w = words[i];
            String lw = w.toLowerCase(Locale.ROOT);
            if ("bx".equals(lw)) out.append("ben xe");
            else if ("bv".equals(lw)) out.append("benh vien");
            else if ("sb".equals(lw)) out.append("san bay");
            else if ("dh".equals(lw)) out.append("dai hoc");
            else if ("ql".equals(lw)) out.append("quoc lo");
            else if ("tp".equals(lw)) out.append("thanh pho");
            else if ("tx".equals(lw)) out.append("thi xa");
            else if ("cx".equals(lw)) out.append("tram xang");
            else if ("tttm".equals(lw)) out.append("trung tam thuong mai");
            else out.append(w);
        }
        return out.toString();
    }

    public static List<PlaceResult> getSuggestedQuickPlaces(double biasLat, double biasLon, boolean hasBias) {
        List<PlaceResult> list = new ArrayList<>();
        Collections.addAll(list, POPULAR_VIETNAM_PLACES);
        if (hasBias) {
            Collections.sort(list, new Comparator<PlaceResult>() {
                @Override
                public int compare(PlaceResult a, PlaceResult b) {
                    double da = distanceMeters(biasLat, biasLon, a.lat, a.lon);
                    double db = distanceMeters(biasLat, biasLon, b.lat, b.lon);
                    return Double.compare(da, db);
                }
            });
        }
        return list.subList(0, Math.min(8, list.size()));
    }

    private static List<PlaceResult> matchLocalPlacesFolded(String query) {
        String foldedQ = foldVietnamese(query);
        if (foldedQ.length() < 2) return Collections.emptyList();
        String[] tokens = foldedQ.split("\\s+");
        List<PlaceResult> out = new ArrayList<>();
        for (PlaceResult p : POPULAR_VIETNAM_PLACES) {
            String hay = foldVietnamese(p.name + " " + p.subtitle);
            boolean allMatch = true;
            for (String tok : tokens) {
                if (!tok.isEmpty() && !hay.contains(tok)) {
                    allMatch = false;
                    break;
                }
            }
            if (allMatch) {
                out.add(p);
            }
        }
        return out;
    }

    public List<PlaceResult> searchPlacesBlocking(
            String queryOrMapsUrl,
            double biasLat,
            double biasLon,
            boolean hasBias) throws Exception {
        String raw = queryOrMapsUrl == null ? "" : queryOrMapsUrl.trim();
        if (raw.isEmpty()) {
            throw new Exception("Chưa nhập điểm đến");
        }

        Matcher pairMatcher = LAT_LON_PAIR.matcher(raw);
        if (pairMatcher.matches()) {
            double lat = Double.parseDouble(pairMatcher.group(1));
            double lon = Double.parseDouble(pairMatcher.group(2));
            List<PlaceResult> out = new ArrayList<>();
            out.add(new PlaceResult(String.format(Locale.US, "%.5f, %.5f", lat, lon), "Tọa độ trực tiếp", lat, lon));
            return out;
        }

        String textQuery = raw;
        Matcher embeddedUrlMatcher = EMBEDDED_URL.matcher(raw);
        if (embeddedUrlMatcher.find()) {
            String urlPart = embeddedUrlMatcher.group(1);
            String shareTitleHint = raw.substring(0, embeddedUrlMatcher.start())
                    .replace('\n', ' ')
                    .replace('\r', ' ')
                    .trim();
            String expanded = resolveRedirectsIfShortUrl(urlPart);
            PlaceResult fromUrl = extractCoordinatesFromMapsUrl(expanded);
            if (fromUrl != null) {
                if (!shareTitleHint.isEmpty() && fromUrl.name.startsWith("Điểm ghim")) {
                    fromUrl = new PlaceResult(shareTitleHint, fromUrl.subtitle, fromUrl.lat, fromUrl.lon);
                }
                List<PlaceResult> out = new ArrayList<>();
                out.add(fromUrl);
                return out;
            }
            Matcher placeMatcher = PLACE_PATH.matcher(expanded);
            if (placeMatcher.find()) {
                textQuery = URLDecoder.decode(placeMatcher.group(1).replace('+', ' '), "UTF-8");
            } else {
                Matcher namedParam = NAMED_QUERY_PARAM.matcher(expanded);
                if (namedParam.find()) {
                    textQuery = URLDecoder.decode(namedParam.group(1).replace('+', ' '), "UTF-8");
                } else if (!shareTitleHint.isEmpty()) {
                    textQuery = shareTitleHint;
                }
            }
        }

        String expandedQuery = expandUnaccentedPlaceQuery(textQuery);
        List<PlaceResult> combined = new ArrayList<>(matchLocalPlacesFolded(expandedQuery));
        if (offlinePlaceIndex != null) {
            combined.addAll(offlinePlaceIndex.searchOffline(expandedQuery, biasLat, biasLon, hasBias, 12));
            if (!expandedQuery.equalsIgnoreCase(textQuery)) {
                combined.addAll(offlinePlaceIndex.searchOffline(textQuery, biasLat, biasLon, hasBias, 8));
            }
        }

        if (isNetworkAvailable()) {
            List<PlaceResult> onlineFetched = new ArrayList<>();
            try {
                List<PlaceResult> photon = searchPhoton(expandedQuery, biasLat, biasLon, hasBias, 15);
                onlineFetched.addAll(photon);
            } catch (Exception e) {
                NetHealthChecker.markOnlineFailure(e);
            }

            if (onlineFetched.size() < 4 && isNetworkAvailable()) {
                try {
                    onlineFetched.addAll(searchNominatim(expandedQuery, biasLat, biasLon, hasBias));
                } catch (Exception e) {
                    NetHealthChecker.markOnlineFailure(e);
                }
            }

            if (onlineFetched.isEmpty() && !expandedQuery.equalsIgnoreCase(textQuery) && isNetworkAvailable()) {
                try {
                    onlineFetched.addAll(searchPhoton(textQuery, biasLat, biasLon, hasBias, 12));
                } catch (Exception e) {
                    NetHealthChecker.markOnlineFailure(e);
                }
            }
            if (!onlineFetched.isEmpty()) {
                combined.addAll(onlineFetched);
                if (offlinePlaceIndex != null) {
                    offlinePlaceIndex.cacheOnlineResults(onlineFetched);
                }
            }
        }

        // Khử trùng lặp theo tên không dấu + khoảng cách < 350m, đồng thời xếp hạng khớp chữ & gần xe
        List<PlaceResult> deduped = new ArrayList<>();
        for (PlaceResult cand : combined) {
            String cFold = foldVietnamese(cand.name);
            boolean dup = false;
            for (PlaceResult ex : deduped) {
                if (cFold.equals(foldVietnamese(ex.name))
                        && distanceMeters(cand.lat, cand.lon, ex.lat, ex.lon) < 350.0) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                deduped.add(cand);
            }
        }

        final String qFold = foldVietnamese(expandedQuery);
        final String[] qTokens = qFold.split("\\s+");
        Collections.sort(deduped, new Comparator<PlaceResult>() {
            @Override
            public int compare(PlaceResult a, PlaceResult b) {
                int sa = scorePlace(a, qFold, qTokens, biasLat, biasLon, hasBias);
                int sb = scorePlace(b, qFold, qTokens, biasLat, biasLon, hasBias);
                return Integer.compare(sb, sa);
            }
        });
        return deduped.size() > 10 ? new ArrayList<>(deduped.subList(0, 10)) : deduped;
    }

    private static int scorePlace(PlaceResult p, String qFold, String[] qTokens, double bLat, double bLon, boolean hasBias) {
        String nameFold = foldVietnamese(p.name);
        String fullFold = foldVietnamese(p.name + " " + p.subtitle);
        int score = 0;
        if (nameFold.equals(qFold)) score += 200;
        else if (nameFold.startsWith(qFold)) score += 120;
        else if (nameFold.contains(qFold)) score += 80;
        for (String tok : qTokens) {
            if (!tok.isEmpty()) {
                if (nameFold.contains(tok)) score += 25;
                else if (fullFold.contains(tok)) score += 10;
            }
        }
        if (hasBias) {
            double km = distanceMeters(bLat, bLon, p.lat, p.lon) / 1000.0;
            if (km < 5.0) score += 45;
            else if (km < 20.0) score += 30;
            else if (km < 60.0) score += 15;
            else if (km > 300.0) score -= 25;
        }
        return score;
    }

    private String resolveRedirectsIfShortUrl(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (!(lower.contains("goo.gl") || lower.contains("maps.app.goo.gl") || lower.contains("g.co"))) {
            return url;
        }
        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36")
                .build();
        try (Response resp = client.newCall(req).execute()) {
            String finalUrl = resp.request().url().toString();
            if (extractCoordinatesFromMapsUrl(finalUrl) != null) {
                return finalUrl;
            }
            if (resp.body() != null) {
                String body = resp.body().string();
                if (body != null && !body.isEmpty()) {
                    String snippet = body.length() > 65536 ? body.substring(0, 65536) : body;
                    String cleaned = snippet.replace("&amp;", "&").replace("\\u0026", "&").replace("\\u003d", "=");
                    Matcher hm = HTML_MAPS_URL.matcher(cleaned);
                    if (hm.find()) {
                        return hm.group(1);
                    }
                    Matcher pin = PIN_3D_4D.matcher(cleaned);
                    if (pin.find()) {
                        return finalUrl + (finalUrl.contains("?") ? "&" : "?") + "ll=" + pin.group(1) + "," + pin.group(2);
                    }
                }
            }
            return finalUrl;
        } catch (Exception e) {
            return url;
        }
    }

    private PlaceResult extractCoordinatesFromMapsUrl(String url) {
        if (url == null) return null;
        boolean isApple = url.toLowerCase(Locale.ROOT).contains("maps.apple.com");
        String label = isApple ? "Điểm ghim Apple Maps" : "Điểm ghim Google Maps";
        try {
            Matcher pm = PLACE_PATH.matcher(url);
            if (pm.find()) {
                String decoded = URLDecoder.decode(pm.group(1).replace('+', ' '), "UTF-8").trim();
                if (!decoded.isEmpty()) label = decoded;
            } else {
                Matcher np = NAMED_QUERY_PARAM.matcher(url);
                if (np.find()) {
                    String decoded = URLDecoder.decode(np.group(1).replace('+', ' '), "UTF-8").trim();
                    if (!decoded.isEmpty() && !LAT_LON_PAIR.matcher(decoded).matches()) {
                        label = decoded;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        Matcher pin = PIN_3D_4D.matcher(url);
        if (pin.find()) {
            return makePlace(label, isApple, pin.group(1), pin.group(2));
        }
        Matcher qm = Q_LAT_LON.matcher(url);
        if (qm.find()) {
            return makePlace(label, isApple, qm.group(1), qm.group(2));
        }
        Matcher atm = AT_LAT_LON.matcher(url);
        if (atm.find()) {
            return makePlace(label, isApple, atm.group(1), atm.group(2));
        }
        return null;
    }

    private static PlaceResult makePlace(String label, boolean isApple, String latStr, String lonStr) {
        try {
            double lat = Double.parseDouble(latStr);
            double lon = Double.parseDouble(lonStr);
            String src = isApple ? "Apple Maps" : "Google Maps";
            return new PlaceResult(label, String.format(Locale.US, "%s (%.4f, %.4f)", src, lat, lon), lat, lon);
        } catch (Exception e) {
            return null;
        }
    }

    private List<PlaceResult> searchPhoton(String query, double biasLat, double biasLon, boolean hasBias, int limit) throws Exception {
        StringBuilder sb = new StringBuilder("https://photon.komoot.io/api/?limit=").append(limit).append("&q=");
        sb.append(URLEncoder.encode(query, "UTF-8"));
        if (hasBias) {
            sb.append("&lat=").append(biasLat).append("&lon=").append(biasLon);
        }
        String json = httpGet(sb.toString());
        JSONObject root = new JSONObject(json);
        JSONArray features = root.optJSONArray("features");
        List<PlaceResult> out = new ArrayList<>();
        if (features == null) return out;
        for (int i = 0; i < features.length(); i++) {
            JSONObject f = features.optJSONObject(i);
            if (f == null) continue;
            JSONObject geom = f.optJSONObject("geometry");
            JSONObject props = f.optJSONObject("properties");
            if (geom == null || props == null) continue;
            JSONArray coords = geom.optJSONArray("coordinates");
            if (coords == null || coords.length() < 2) continue;
            double lon = coords.optDouble(0);
            double lat = coords.optDouble(1);

            String name = optStr(props, "name", "");
            String street = optStr(props, "street", "");
            String district = optStr(props, "district", "");
            String city = optStr(props, "city", optStr(props, "county", optStr(props, "state", "")));
            String country = optStr(props, "country", "");

            if (name.isEmpty()) {
                name = !street.isEmpty() ? street : (!city.isEmpty() ? city : query);
            }
            StringBuilder sub = new StringBuilder();
            appendPart(sub, street);
            appendPart(sub, district);
            appendPart(sub, city);
            appendPart(sub, country);
            out.add(new PlaceResult(name, sub.length() > 0 ? sub.toString() : "Bản đồ", lat, lon));
        }
        return out;
    }

    private List<PlaceResult> searchNominatim(String query, double biasLat, double biasLon, boolean hasBias) throws Exception {
        StringBuilder sb = new StringBuilder("https://nominatim.openstreetmap.org/search?format=json&limit=8&countrycodes=vn&q=");
        sb.append(URLEncoder.encode(query, "UTF-8"));
        if (hasBias) {
            double dLat = 0.65;
            double dLon = 0.65;
            sb.append(String.format(Locale.US, "&viewbox=%.4f,%.4f,%.4f,%.4f",
                    biasLon - dLon, biasLat + dLat, biasLon + dLon, biasLat - dLat));
        }
        String json = httpGet(sb.toString());
        JSONArray arr = new JSONArray(json);
        List<PlaceResult> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;
            double lat = Double.parseDouble(item.getString("lat"));
            double lon = Double.parseDouble(item.getString("lon"));
            String display = optStr(item, "display_name", query);
            int comma = display.indexOf(',');
            String title = comma > 0 ? display.substring(0, comma).trim() : display;
            String sub = comma > 0 ? display.substring(comma + 1).trim() : "";
            out.add(new PlaceResult(title, sub, lat, lon));
        }
        return out;
    }

    public RouteData computeRouteBlocking(
            double oLat,
            double oLon,
            String originName,
            double dLat,
            double dLon,
            String destName) throws Exception {
        List<RouteData> list = computeRoutesBlocking(
                oLat, oLon, originName, Double.NaN, Double.NaN, "", dLat, dLon, destName);
        return list.get(0);
    }

    public static final class PolylineProjection {
        public final int segIndex;
        public final double distanceMeters;
        public final double projLat;
        public final double projLon;
        public final float segBearingDeg;
        public final double remainingAlongRouteMeters;

        public PolylineProjection(
                int segIndex,
                double distanceMeters,
                double projLat,
                double projLon,
                float segBearingDeg,
                double remainingAlongRouteMeters) {
            this.segIndex = segIndex;
            this.distanceMeters = distanceMeters;
            this.projLat = projLat;
            this.projLon = projLon;
            this.segBearingDeg = segBearingDeg;
            this.remainingAlongRouteMeters = remainingAlongRouteMeters;
        }
    }

    public static PolylineProjection projectOntoPolyline(
            double lat,
            double lon,
            double[] polyLats,
            double[] polyLons,
            int minIdx,
            int maxIdx) {
        if (polyLats == null || polyLons == null || polyLats.length == 0) {
            return new PolylineProjection(0, Double.MAX_VALUE, lat, lon, 0f, 0.0);
        }
        int n = Math.min(polyLats.length, polyLons.length);
        if (n == 1) {
            double d = distanceMeters(lat, lon, polyLats[0], polyLons[0]);
            return new PolylineProjection(0, d, polyLats[0], polyLons[0], 0f, 0.0);
        }
        int lo = Math.max(0, minIdx);
        int hi = Math.min(n - 2, maxIdx);
        if (hi < lo) {
            lo = 0;
            hi = n - 2;
        }
        double cosLat = Math.max(0.15, Math.cos(Math.toRadians(lat)));
        double mPerDegLat = 111320.0;
        double mPerDegLon = 111320.0 * cosLat;

        int bestSeg = lo;
        double bestDist = Double.MAX_VALUE;
        double bestT = 0.0;
        double bestProjLat = polyLats[lo];
        double bestProjLon = polyLons[lo];

        for (int i = lo; i <= hi; i++) {
            double aLat = polyLats[i];
            double aLon = polyLons[i];
            double bLat = polyLats[i + 1];
            double bLon = polyLons[i + 1];
            double abX = (bLon - aLon) * mPerDegLon;
            double abY = (bLat - aLat) * mPerDegLat;
            double apX = (lon - aLon) * mPerDegLon;
            double apY = (lat - aLat) * mPerDegLat;
            double len2 = abX * abX + abY * abY;
            double t = len2 > 1e-6 ? ((apX * abX + apY * abY) / len2) : 0.0;
            if (t < 0.0) t = 0.0;
            else if (t > 1.0) t = 1.0;
            double pLat = aLat + (bLat - aLat) * t;
            double pLon = aLon + (bLon - aLon) * t;
            double dx = (lon - pLon) * mPerDegLon;
            double dy = (lat - pLat) * mPerDegLat;
            double d = Math.hypot(dx, dy);
            if (d < bestDist) {
                bestDist = d;
                bestSeg = i;
                bestT = t;
                bestProjLat = pLat;
                bestProjLon = pLon;
            }
        }
        float segBearing = bearingDeg(
                polyLats[bestSeg], polyLons[bestSeg],
                polyLats[bestSeg + 1], polyLons[bestSeg + 1]);
        double remM = distanceMeters(bestProjLat, bestProjLon, polyLats[bestSeg + 1], polyLons[bestSeg + 1]);
        for (int i = bestSeg + 1; i < n - 1; i++) {
            remM += distanceMeters(polyLats[i], polyLons[i], polyLats[i + 1], polyLons[i + 1]);
        }
        return new PolylineProjection(bestSeg, bestDist, bestProjLat, bestProjLon, segBearing, remM);
    }

    public static double[] pickRejoinAnchorOnRoute(
            RouteData oldRoute,
            int fromSegIdx,
            double distOffRouteM) {
        if (oldRoute == null || oldRoute.polyLats == null || oldRoute.polyLons == null) return null;
        int n = Math.min(oldRoute.polyLats.length, oldRoute.polyLons.length);
        if (n < 2) return null;
        int start = Math.max(0, Math.min(n - 2, fromSegIdx));
        double remOldM = 0.0;
        for (int i = start; i < n - 1; i++) {
            remOldM += distanceMeters(
                    oldRoute.polyLats[i], oldRoute.polyLons[i],
                    oldRoute.polyLats[i + 1], oldRoute.polyLons[i + 1]);
        }
        if (remOldM < 1100.0) return null;
        double lookaheadM = Math.max(700.0, Math.min(3600.0, Math.max(distOffRouteM * 2.5, 950.0)));
        lookaheadM = Math.min(lookaheadM, remOldM - 500.0);
        if (lookaheadM < 450.0) return null;

        double acc = 0.0;
        for (int i = start; i < n - 1; i++) {
            double segM = distanceMeters(
                    oldRoute.polyLats[i], oldRoute.polyLons[i],
                    oldRoute.polyLats[i + 1], oldRoute.polyLons[i + 1]);
            if (acc + segM >= lookaheadM && segM > 1.0) {
                double frac = Math.max(0.0, Math.min(1.0, (lookaheadM - acc) / segM));
                double aLat = oldRoute.polyLats[i] + (oldRoute.polyLats[i + 1] - oldRoute.polyLats[i]) * frac;
                double aLon = oldRoute.polyLons[i] + (oldRoute.polyLons[i + 1] - oldRoute.polyLons[i]) * frac;
                return new double[]{aLat, aLon};
            }
            acc += segM;
        }
        return null;
    }

    public List<RouteData> computeRerouteBlocking(
            double carLat,
            double carLon,
            double carBearingDeg,
            RouteData oldRoute,
            boolean keepVia,
            int fromPolyIdx,
            double distOffRouteM) throws Exception {
        if (oldRoute == null) {
            throw new Exception("Không có lộ trình gốc để tính lại");
        }
        double viaLat = keepVia ? oldRoute.viaLat : Double.NaN;
        double viaLon = keepVia ? oldRoute.viaLon : Double.NaN;
        String viaName = keepVia ? oldRoute.viaName : "";
        boolean hasVia = keepVia && !Double.isNaN(viaLat) && !Double.isNaN(viaLon);

        List<RouteData> directCandidates = Collections.emptyList();
        Exception directErr = null;
        try {
            directCandidates = computeRoutesInternal(
                    carLat, carLon, "Vị trí xe", carBearingDeg,
                    viaLat, viaLon, viaName, hasVia,
                    Double.NaN, Double.NaN,
                    oldRoute.destLat, oldRoute.destLon, oldRoute.destName, true);
        } catch (Exception e) {
            directErr = e;
        }
        if (directCandidates.isEmpty() && !Double.isNaN(carBearingDeg)) {
            try {
                directCandidates = computeRoutesInternal(
                        carLat, carLon, "Vị trí xe", Double.NaN,
                        viaLat, viaLon, viaName, hasVia,
                        Double.NaN, Double.NaN,
                        oldRoute.destLat, oldRoute.destLon, oldRoute.destName, true);
            } catch (Exception e) {
                directErr = e;
            }
        }

        // Only probe a fallback rejoin anchor when direct C -> B routing could not resolve a path
        List<RouteData> rejoinCandidates = Collections.emptyList();
        if (directCandidates.isEmpty() && !hasVia) {
            double[] rejoinAnchor = pickRejoinAnchorOnRoute(oldRoute, fromPolyIdx, distOffRouteM);
            if (rejoinAnchor != null
                    && distanceMeters(carLat, carLon, rejoinAnchor[0], rejoinAnchor[1]) >= 220.0) {
                try {
                    rejoinCandidates = computeRoutesInternal(
                            carLat, carLon, "Vị trí xe", carBearingDeg,
                            Double.NaN, Double.NaN, "", false,
                            rejoinAnchor[0], rejoinAnchor[1],
                            oldRoute.destLat, oldRoute.destLon, oldRoute.destName, true);
                } catch (Exception ignored) {
                }
                if (rejoinCandidates.isEmpty() && !Double.isNaN(carBearingDeg)) {
                    try {
                        rejoinCandidates = computeRoutesInternal(
                                carLat, carLon, "Vị trí xe", Double.NaN,
                                Double.NaN, Double.NaN, "", false,
                                rejoinAnchor[0], rejoinAnchor[1],
                                oldRoute.destLat, oldRoute.destLon, oldRoute.destName, true);
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        List<RouteData> merged = mergeRerouteCandidates(directCandidates, rejoinCandidates);
        if (merged.isEmpty()) {
            if (directErr != null) throw directErr;
            throw new Exception("Không tính lại được lộ trình mới");
        }
        return merged;
    }

    static List<RouteData> mergeRerouteCandidates(
            List<RouteData> directCandidates,
            List<RouteData> rejoinCandidates) {
        List<RouteData> merged = new ArrayList<>();
        if (directCandidates != null) {
            for (RouteData r : directCandidates) {
                if (merged.size() >= 3) break;
                if (r != null && !isDuplicateInList(merged, r)) merged.add(r);
            }
        }
        if (rejoinCandidates != null) {
            for (RouteData r : rejoinCandidates) {
                if (merged.size() >= 3) break;
                if (r != null && !isDuplicateInList(merged, r)) merged.add(r);
            }
        }
        return merged;
    }

    private static boolean isDuplicateInList(List<RouteData> existing, RouteData cand) {
        for (RouteData ex : existing) {
            if (ex == cand || isSameCorridorRoute(ex, cand)) return true;
        }
        return false;
    }

    public List<RouteData> computeRoutesBlocking(
            double oLat,
            double oLon,
            String originName,
            double viaLat,
            double viaLon,
            String viaName,
            double dLat,
            double dLon,
            String destName) throws Exception {
        boolean hasVia = !Double.isNaN(viaLat) && !Double.isNaN(viaLon);
        return computeRoutesInternal(
                oLat, oLon, originName, Double.NaN,
                viaLat, viaLon, viaName, hasVia,
                Double.NaN, Double.NaN,
                dLat, dLon, destName, false);
    }

    private List<RouteData> computeRoutesInternal(
            double oLat,
            double oLon,
            String originName,
            double originBearingDeg,
            double viaLat,
            double viaLon,
            String viaName,
            boolean hasVia,
            double throughAnchorLat,
            double throughAnchorLon,
            double dLat,
            double dLon,
            String destName,
            boolean isReroute) throws Exception {
        List<RouteData> allCandidates = new ArrayList<>();
        Exception osrmError = null;
        boolean online = isNetworkAvailable();

        if (!online) {
            if (offlineRouterEngine != null && offlineRouterEngine.isReady()) {
                try {
                    allCandidates.addAll(offlineRouterEngine.computeOfflineRoutesBlocking(
                            oLat, oLon, originName,
                            viaLat, viaLon, viaName, hasVia,
                            throughAnchorLat, throughAnchorLon,
                            dLat, dLon, destName));
                } catch (Exception e) {
                    osrmError = e;
                }
            }
        }

        if (allCandidates.isEmpty() && online) {
            // 1. Lấy tuyến đường cân bằng kiểu Google Maps qua Valhalla (ưu tiên cao tốc liên vùng, tránh hẻm nhỏ & đường đất)
            try {
                allCandidates.addAll(fetchValhallaRoutes(
                        oLat, oLon, originName, originBearingDeg,
                        viaLat, viaLon, viaName, hasVia,
                        throughAnchorLat, throughAnchorLon,
                        dLat, dLon, destName));
            } catch (Exception e) {
                NetHealthChecker.markOnlineFailure(e);
                osrmError = e;
            }

            // 2. Lấy thêm các tuyến OSRM thay thế (chỉ gọi khi mạng vẫn thông suốt sau bước 1)
            if (isNetworkAvailable()) {
                try {
                    allCandidates.addAll(fetchOsrmRoutes(
                            oLat, oLon, originName, originBearingDeg,
                            viaLat, viaLon, viaName, hasVia,
                            throughAnchorLat, throughAnchorLon,
                            dLat, dLon, destName));
                } catch (Exception e) {
                    NetHealthChecker.markOnlineFailure(e);
                    if (osrmError == null) osrmError = e;
                }
            }
        }

        // Automatic fallback to offline BRouter routing when Wi-Fi/mobile has no real internet access
        if (allCandidates.isEmpty() && online
                && offlineRouterEngine != null && offlineRouterEngine.isReady()) {
            try {
                allCandidates.addAll(offlineRouterEngine.computeOfflineRoutesBlocking(
                        oLat, oLon, originName,
                        viaLat, viaLon, viaName, hasVia,
                        throughAnchorLat, throughAnchorLon,
                        dLat, dLon, destName));
            } catch (Exception e) {
                if (osrmError == null) osrmError = e;
            }
        }

        if (allCandidates.isEmpty()) {
            if (offlineRouterEngine == null || !offlineRouterEngine.isReady()) {
                throw new Exception("Không có mạng và chưa có file định tuyến offline (.rd5) trên xe/USB");
            }
            if (osrmError != null) throw osrmError;
            throw new Exception("Không tìm thấy đường đi phù hợp");
        }

        double minDistMeters = Double.MAX_VALUE;
        for (RouteData rt : allCandidates) {
            if (rt.totalDistanceMeters > 0.0 && rt.totalDistanceMeters < minDistMeters) {
                minDistMeters = rt.totalDistanceMeters;
            }
        }
        if (minDistMeters == Double.MAX_VALUE) minDistMeters = 0.0;
        final double refMinDist = minDistMeters;

        // Xếp hạng chuẩn Google Maps: ưu tiên cao tốc/trục chính thực tế và không đi vòng quá xa
        Collections.sort(allCandidates, new Comparator<RouteData>() {
            @Override
            public int compare(RouteData a, RouteData b) {
                double sa = computeGoogleRouteScore(a, refMinDist);
                double sb = computeGoogleRouteScore(b, refMinDist);
                int cmp = Double.compare(sa, sb);
                if (Math.abs(sa - sb) < 15.0) {
                    return Double.compare(a.totalDistanceMeters, b.totalDistanceMeters);
                }
                return cmp;
            }
        });

        List<RouteData> deduped = new ArrayList<>();
        for (RouteData rt : allCandidates) {
            boolean dup = false;
            for (RouteData ex : deduped) {
                if (isSameCorridorRoute(rt, ex)) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                deduped.add(rt);
                if (deduped.size() >= 3) break;
            }
        }
        return selectCarExpresswayRoutes(deduped, isReroute);
    }

    private static boolean isExpresswayText(String upperText) {
        if (upperText == null || upperText.isEmpty()) return false;
        return upperText.contains("CT.")
                || upperText.contains("CT ")
                || upperText.contains("CT0")
                || upperText.contains("CT1")
                || upperText.contains("CT2")
                || upperText.contains("CT3")
                || upperText.contains("CT4")
                || upperText.contains("CT5")
                || upperText.contains("CT6")
                || upperText.contains("CT7")
                || upperText.contains("CT8")
                || upperText.contains("CT9")
                || upperText.contains("DCT")
                || upperText.contains("ĐCT")
                || upperText.contains("CAO TỐC")
                || upperText.contains("CAO TOC")
                || upperText.contains("ĐẠI LỘ")
                || upperText.contains("DAI LO")
                || upperText.contains("VÀNH ĐAI 3")
                || upperText.contains("VANH DAI 3")
                || upperText.contains("PHÁP VÂN")
                || upperText.contains("PHÙ ĐỔNG")
                || upperText.contains("THANH TRÌ")
                || upperText.contains("CỔ LINH")
                || upperText.contains("VÕ NGUYÊN GIÁP")
                || upperText.contains("LÀN KHẨN CẤP")
                || upperText.contains("EXPRESSWAY")
                || upperText.contains("MOTORWAY");
    }

    private static boolean isNationalHighwayText(String upperText) {
        if (upperText == null || upperText.isEmpty()) return false;
        return upperText.contains("QL.")
                || upperText.contains("QL ")
                || upperText.contains("QUỐC LỘ")
                || upperText.contains("QUOC LO")
                || upperText.contains("AH1");
    }

    private static double computeExpresswayMeters(List<RouteStep> steps) {
        if (steps == null) return 0.0;
        double sum = 0.0;
        for (RouteStep st : steps) {
            if (st.distanceMeters <= 0.0) continue;
            String upper = ((st.streetName != null ? st.streetName : "")
                    + " " + (st.instructionVi != null ? st.instructionVi : "")).toUpperCase(Locale.ROOT);
            if (isExpresswayText(upper)) {
                sum += st.distanceMeters;
            }
        }
        return sum;
    }

    static boolean isExpresswayRoute(RouteData rt) {
        if (rt == null) return false;
        if (computeExpresswayMeters(rt.steps) >= 1500.0) {
            return true;
        }
        String sumUpper = rt.roadSummary != null ? rt.roadSummary.toUpperCase(Locale.ROOT) : "";
        if (isExpresswayText(sumUpper)) {
            return true;
        }
        // High-speed continuous corridor (>= 70 km/h average over >= 8 km) reliably indicates expressway offline/online
        if (rt.totalDistanceMeters >= 8000.0 && rt.totalDurationSec > 0.0) {
            double avgMps = rt.totalDistanceMeters / rt.totalDurationSec;
            if (avgMps >= 19.5) {
                return true;
            }
        }
        return false;
    }

    static List<RouteData> selectCarExpresswayRoutes(List<RouteData> ranked, boolean isReroute) {
        if (ranked == null || ranked.isEmpty()) return Collections.emptyList();
        if (isReroute) {
            return ranked;
        }
        List<RouteData> expressways = new ArrayList<>();
        for (RouteData rt : ranked) {
            if (isExpresswayRoute(rt)) {
                expressways.add(rt);
            }
        }
        // Always stick strictly to expressway corridor(s) when available;
        // reveal non-expressway alternatives only when actively rerouting.
        return expressways.isEmpty() ? ranked : expressways;
    }

    private static double estimateGoogleDriveSeconds(List<RouteStep> steps, double fallbackDurSec) {
        if (steps == null || steps.isEmpty()) return fallbackDurSec;
        double estSec = 0.0;
        for (RouteStep st : steps) {
            double d = st.distanceMeters;
            if (d <= 0.0) continue;
            String upper = ((st.streetName != null ? st.streetName : "")
                    + " " + (st.instructionVi != null ? st.instructionVi : "")).toUpperCase(Locale.ROOT);
            if (isExpresswayText(upper)) {
                estSec += d / 25.0; // ~90 km/h cao tốc / cầu vượt vành đai
            } else if (isNationalHighwayText(upper)) {
                estSec += d / 15.5; // ~56 km/h quốc lộ
            } else {
                estSec += d / 10.5; // ~38 km/h nội đô / đường tỉnh
            }
            estSec += 10.0;
        }
        return estSec > 0.0 ? estSec : fallbackDurSec;
    }

    private static double computeGoogleRouteScore(RouteData rt, double minDistMeters) {
        double estSec = estimateGoogleDriveSeconds(rt.steps, rt.totalDurationSec);
        double distOver = Math.max(0.0, rt.totalDistanceMeters - minDistMeters);
        double expBonus = Math.min(900.0, computeExpresswayMeters(rt.steps) / 35.0);
        if (isExpresswayRoute(rt)) {
            expBonus = Math.max(expBonus, 240.0);
        } else if (rt.totalDistanceMeters > 10000.0) {
            expBonus -= 360.0;
        }
        return estSec + (distOver / 24.0) - expBonus;
    }

    public static boolean isSameCorridorRoute(RouteData a, RouteData b) {
        if (Math.abs(a.totalDistanceMeters - b.totalDistanceMeters) >= 350.0) {
            return false;
        }
        if (a.polyLats != null && a.polyLats.length >= 3 && b.polyLats != null && b.polyLats.length >= 3) {
            int ia = a.polyLats.length / 2;
            int ib = b.polyLats.length / 2;
            double midDiffM = distanceMeters(a.polyLats[ia], a.polyLons[ia], b.polyLats[ib], b.polyLons[ib]);
            return midDiffM < 450.0;
        }
        return Math.abs(a.totalDurationSec - b.totalDurationSec) < 45.0;
    }

    private List<RouteData> fetchOsrmRoutes(
            double oLat, double oLon, String originName, double originBearingDeg,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double throughAnchorLat, double throughAnchorLon,
            double dLat, double dLon, String destName) throws Exception {
        boolean hasThrough = !hasVia && !Double.isNaN(throughAnchorLat) && !Double.isNaN(throughAnchorLon);
        String coordsParam;
        if (hasVia) {
            coordsParam = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f;%.6f,%.6f", oLon, oLat, viaLon, viaLat, dLon, dLat);
        } else if (hasThrough) {
            coordsParam = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f;%.6f,%.6f", oLon, oLat, throughAnchorLon, throughAnchorLat, dLon, dLat);
        } else {
            coordsParam = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f", oLon, oLat, dLon, dLat);
        }
        String baseUrl = "https://router.project-osrm.org/route/v1/driving/" + coordsParam
                + "?overview=full&geometries=geojson&steps=true&alternatives=" + (hasThrough ? "false" : "3")
                + "&continue_straight=false";
        String url = baseUrl;
        if (!Double.isNaN(originBearingDeg) && originBearingDeg >= 0.0) {
            int brg = ((int) Math.round(originBearingDeg) % 360 + 360) % 360;
            url += "&bearings=" + brg + ",55" + ((hasVia || hasThrough) ? ";;" : ";");
        }
        String json;
        try {
            json = httpGet(url);
        } catch (Exception bearingErr) {
            if (!url.equals(baseUrl)) {
                json = httpGet(baseUrl);
            } else {
                throw bearingErr;
            }
        }
        JSONObject root = new JSONObject(json);
        if (!"Ok".equalsIgnoreCase(optStr(root, "code", "")) && !url.equals(baseUrl)) {
            root = new JSONObject(httpGet(baseUrl));
        }
        if (!"Ok".equalsIgnoreCase(optStr(root, "code", ""))) {
            throw new Exception("Không tìm thấy đường đi phù hợp");
        }
        JSONArray routes = root.optJSONArray("routes");
        if (routes == null || routes.length() == 0) {
            throw new Exception("Không có dữ liệu tuyến đường");
        }

        List<RouteData> result = new ArrayList<>();
        int count = Math.min(3, routes.length());
        for (int rIdx = 0; rIdx < count; rIdx++) {
            JSONObject rt = routes.getJSONObject(rIdx);
            double totalDist = rt.optDouble("distance", 0.0);
            double totalDur = rt.optDouble("duration", 0.0);

            JSONObject geom = rt.getJSONObject("geometry");
            JSONArray coords = geom.getJSONArray("coordinates");
            int n = coords.length();
            double[] polyLats = new double[n];
            double[] polyLons = new double[n];
            for (int i = 0; i < n; i++) {
                JSONArray pt = coords.getJSONArray(i);
                polyLons[i] = pt.getDouble(0);
                polyLats[i] = pt.getDouble(1);
            }

            List<RouteStep> steps = new ArrayList<>();
            int lastStepPolyIdx = 0;
            StringBuilder summaryBuilder = new StringBuilder();
            JSONArray legs = rt.optJSONArray("legs");
            if (legs != null) {
                for (int lIdx = 0; lIdx < legs.length(); lIdx++) {
                    JSONObject leg = legs.optJSONObject(lIdx);
                    if (leg == null) continue;
                    String legSum = optStr(leg, "summary", "").trim();
                    if (!legSum.isEmpty()) {
                        if (summaryBuilder.length() > 0) summaryBuilder.append(" → ");
                        summaryBuilder.append(legSum);
                    }
                    JSONArray stepArr = leg.optJSONArray("steps");
                    if (stepArr == null) continue;
                    for (int i = 0; i < stepArr.length(); i++) {
                        JSONObject st = stepArr.optJSONObject(i);
                        if (st == null) continue;
                        String street = optStr(st, "name", "");
                        String ref = optStr(st, "ref", "");
                        if (street.isEmpty() && !ref.isEmpty()) street = ref;
                        double dist = st.optDouble("distance", 0.0);
                        JSONObject man = st.optJSONObject("maneuver");
                        String mType = man != null ? optStr(man, "type", "continue") : "continue";
                        String mMod = man != null ? optStr(man, "modifier", "") : "";
                        double sLat = oLat;
                        double sLon = oLon;
                        if (man != null) {
                            JSONArray loc = man.optJSONArray("location");
                            if (loc != null && loc.length() >= 2) {
                                sLon = loc.optDouble(0, oLon);
                                sLat = loc.optDouble(1, oLat);
                            }
                        }
                        if (hasThrough && (("arrive".equals(mType) && lIdx < legs.length() - 1)
                                || ("depart".equals(mType) && lIdx > 0))) {
                            continue;
                        }
                        int ptIdx = findNearestVertexMonotonic(
                                polyLats, polyLons, sLat, sLon, lastStepPolyIdx);
                        if (ptIdx > lastStepPolyIdx) {
                            lastStepPolyIdx = ptIdx;
                        }
                        if ("arrive".equals(mType) && hasVia && lIdx < legs.length() - 1) {
                            String midLabel = viaName != null && !viaName.isEmpty() ? viaName : "Điểm đi qua";
                            steps.add(new RouteStep("Đi qua: " + midLabel, street, dist, sLat, sLon, "continue", "", ptIdx));
                        } else {
                            String correctedMod = alignModifierWithGeometry(mType, mMod, polyLats, polyLons, ptIdx);
                            String instr = translateInstruction(mType, correctedMod, street, destName);
                            steps.add(new RouteStep(instr, street, dist, sLat, sLon, mType, correctedMod, ptIdx));
                        }
                    }
                }
            }
            steps = cleanAndEnrichSteps(steps, polyLats, polyLons, destName, offlineVectorTileProvider);
            result.add(new RouteData(
                    originName,
                    destName,
                    viaName,
                    summaryBuilder.toString(),
                    oLat,
                    oLon,
                    viaLat,
                    viaLon,
                    hasVia,
                    dLat,
                    dLon,
                    totalDist,
                    totalDur,
                    polyLats,
                    polyLons,
                    steps
            ));
        }
        return result;
    }

    private List<RouteData> fetchValhallaRoutes(
            double oLat, double oLon, String originName, double originBearingDeg,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double throughAnchorLat, double throughAnchorLon,
            double dLat, double dLon, String destName) throws Exception {
        List<RouteData> out = new ArrayList<>();
        boolean hasThrough = !hasVia && !Double.isNaN(throughAnchorLat) && !Double.isNaN(throughAnchorLon);
        JSONArray locs = new JSONArray();
        JSONObject origLoc = new JSONObject().put("lat", oLat).put("lon", oLon);
        if (!Double.isNaN(originBearingDeg) && originBearingDeg >= 0.0) {
            int brg = ((int) Math.round(originBearingDeg) % 360 + 360) % 360;
            origLoc.put("heading", brg).put("heading_tolerance", 55);
        }
        locs.put(origLoc);
        if (hasVia) {
            locs.put(new JSONObject().put("lat", viaLat).put("lon", viaLon));
        } else if (hasThrough) {
            locs.put(new JSONObject().put("lat", throughAnchorLat).put("lon", throughAnchorLon).put("type", "through"));
        }
        locs.put(new JSONObject().put("lat", dLat).put("lon", dLon));

        JSONObject autoOpts = new JSONObject()
                .put("use_highways", 1.0)
                .put("use_tolls", 0.95)
                .put("use_tracks", 0.0)
                .put("alley_factor", 10.0)
                .put("maneuver_penalty", 20.0);
        JSONObject payload = new JSONObject()
                .put("locations", locs)
                .put("costing", "auto")
                .put("costing_options", new JSONObject().put("auto", autoOpts))
                .put("directions_options", new JSONObject().put("units", "kilometers").put("language", "vi-VN"));
        if (!hasVia && !hasThrough) {
            payload.put("alternates", 2);
        }

        boolean hasOffline = offlineRouterEngine != null && offlineRouterEngine.isReady();
        OkHttpClient routeClient = activeHttpClient().newBuilder()
                .connectTimeout(hasOffline ? 3200L : 8000L, TimeUnit.MILLISECONDS)
                .readTimeout(hasOffline ? 5500L : 14000L, TimeUnit.MILLISECONDS)
                .build();
        JSONObject root = executeValhallaPost(routeClient, payload);
        if (root == null && payload.has("alternates")) {
            payload.remove("alternates");
            root = executeValhallaPost(routeClient, payload);
        }
        if (root == null && origLoc.has("heading")) {
            origLoc.remove("heading");
            origLoc.remove("heading_tolerance");
            root = executeValhallaPost(routeClient, payload);
        }
        if (root == null) return out;

        RouteData main = parseValhallaTrip(
                root.optJSONObject("trip"),
                oLat, oLon, originName, viaLat, viaLon, viaName, hasVia, dLat, dLon, destName, offlineVectorTileProvider);
        if (main != null) {
            out.add(main);
        }
        JSONArray alts = root.optJSONArray("alternates");
        if (alts != null) {
            for (int i = 0; i < alts.length(); i++) {
                JSONObject altObj = alts.optJSONObject(i);
                if (altObj == null) continue;
                RouteData alt = parseValhallaTrip(
                        altObj.optJSONObject("trip"),
                        oLat, oLon, originName, viaLat, viaLon, viaName, hasVia, dLat, dLon, destName, offlineVectorTileProvider);
                if (alt != null) {
                    out.add(alt);
                }
            }
        }
        return out;
    }

    private static JSONObject executeValhallaPost(OkHttpClient routeClient, JSONObject payload) throws Exception {
        try {
            RequestBody body = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), payload.toString());
            Request req = new Request.Builder()
                    .url("https://valhalla1.openstreetmap.de/route")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .post(body)
                    .build();
            try (Response resp = routeClient.newCall(req).execute()) {
                NetHealthChecker.markOnlineSuccess();
                if (!resp.isSuccessful() || resp.body() == null) return null;
                return new JSONObject(resp.body().string());
            }
        } catch (Exception e) {
            if (NetHealthChecker.isLikelyConnectivityFailure(e)) {
                NetHealthChecker.markOfflineTemporarily(NetHealthChecker.OFFLINE_COOLDOWN_MS);
                throw e;
            }
            return null;
        }
    }

    private static RouteData parseValhallaTrip(
            JSONObject trip,
            double oLat, double oLon, String originName,
            double viaLat, double viaLon, String viaName, boolean hasVia,
            double dLat, double dLon, String destName,
            OfflineVectorTileProvider vectorProvider) {
        if (trip == null) return null;
        JSONObject sumObj = trip.optJSONObject("summary");
        JSONArray legs = trip.optJSONArray("legs");
        if (sumObj == null || legs == null || legs.length() == 0) return null;

        double totalDist = sumObj.optDouble("length", 0.0) * 1000.0;
        double totalDur = sumObj.optDouble("time", 0.0);
        if (totalDist <= 0.0) return null;

        List<double[]> combinedPts = new ArrayList<>();
        List<RouteStep> steps = new ArrayList<>();

        for (int lIdx = 0; lIdx < legs.length(); lIdx++) {
            JSONObject leg = legs.optJSONObject(lIdx);
            if (leg == null) continue;
            int basePtOffset = combinedPts.size();
            List<double[]> legPts = decodePolyline6(optStr(leg, "shape", ""));
            combinedPts.addAll(legPts);

            JSONArray manArr = leg.optJSONArray("maneuvers");
            if (manArr == null) continue;
            for (int i = 0; i < manArr.length(); i++) {
                JSONObject m = manArr.optJSONObject(i);
                if (m == null) continue;
                int vType = m.optInt("type", 8);
                int shapeIdx = m.optInt("begin_shape_index", 0);
                int ptIdx = Math.max(0, Math.min(combinedPts.size() - 1, basePtOffset + shapeIdx));
                double sLat = combinedPts.isEmpty() ? oLat : combinedPts.get(ptIdx)[0];
                double sLon = combinedPts.isEmpty() ? oLon : combinedPts.get(ptIdx)[1];

                double distM = m.optDouble("length", 0.0) * 1000.0;
                String street = "";
                JSONArray sNames = m.optJSONArray("street_names");
                if (sNames != null && sNames.length() > 0) {
                    street = sNames.optString(0, "").trim();
                }
                String mType = mapValhallaManeuverType(vType);
                String mMod = mapValhallaManeuverModifier(vType);
                String instr = optStr(m, "instruction", "").trim();
                if (instr.isEmpty()) {
                    instr = translateInstruction(mType, mMod, street, destName);
                } else if (instr.endsWith(".")) {
                    instr = instr.substring(0, instr.length() - 1);
                }
                if ("arrive".equals(mType) && hasVia && lIdx < legs.length() - 1) {
                    String midLabel = viaName != null && !viaName.isEmpty() ? viaName : "Điểm đi qua";
                    steps.add(new RouteStep("Đi qua: " + midLabel, street, distM, sLat, sLon, "continue", "", ptIdx));
                } else {
                    steps.add(new RouteStep(instr, street, distM, sLat, sLon, mType, mMod, ptIdx));
                }
            }
        }
        if (combinedPts.size() < 2) return null;
        double[] polyLats = new double[combinedPts.size()];
        double[] polyLons = new double[combinedPts.size()];
        for (int i = 0; i < combinedPts.size(); i++) {
            polyLats[i] = combinedPts.get(i)[0];
            polyLons[i] = combinedPts.get(i)[1];
        }
        refineValhallaStepsWithGeometry(steps, polyLats, polyLons, destName);
        steps = cleanAndEnrichSteps(steps, polyLats, polyLons, destName, vectorProvider);
        double expMeters = computeExpresswayMeters(steps);
        if (expMeters > 10000.0) {
            double estDur = estimateGoogleDriveSeconds(steps, totalDur);
            if (estDur > 0.0 && totalDur > estDur * 1.15) {
                totalDur = estDur;
            }
        }
        String roadSum = summarizeMajorCorridorStreets(steps);
        return new RouteData(
                originName, destName, viaName, roadSum,
                oLat, oLon, viaLat, viaLon, hasVia, dLat, dLon,
                totalDist, totalDur, polyLats, polyLons, steps);
    }

    public static boolean isUsefulCorridorRoadName(String name) {
        if (name == null) return false;
        String t = name.trim();
        if (t.length() < 2) return false;
        String low = t.toLowerCase(Locale.ROOT);
        return !low.contains("làn khẩn cấp")
                && !low.contains("lan khan cap")
                && !low.contains("emergency")
                && !low.contains("nút giao")
                && !low.contains("nut giao")
                && !low.contains("lối rẽ")
                && !low.contains("loi re")
                && !low.contains("unnamed");
    }

    public static String summarizeMajorCorridorStreets(List<RouteStep> steps) {
        if (steps == null || steps.isEmpty()) return "Đường tối ưu";
        final List<String> names = new ArrayList<>();
        final List<Double> scores = new ArrayList<>();
        for (RouteStep st : steps) {
            if (st == null || st.streetName == null) continue;
            String nm = st.streetName.trim();
            if (!isUsefulCorridorRoadName(nm)) continue;
            String upper = nm.toUpperCase(Locale.ROOT);
            double weight = Math.max(40.0, st.distanceMeters);
            if (isExpresswayText(upper)) {
                weight += 120000.0;
            } else if (isNationalHighwayText(upper)) {
                weight += 45000.0;
            }
            int idx = names.indexOf(nm);
            if (idx >= 0) {
                scores.set(idx, scores.get(idx) + Math.max(40.0, st.distanceMeters));
            } else {
                names.add(nm);
                scores.add(weight);
            }
        }
        if (names.isEmpty()) return "Đường tối ưu";
        List<Integer> orderByScore = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            orderByScore.add(i);
        }
        Collections.sort(orderByScore, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return Double.compare(scores.get(b), scores.get(a));
            }
        });
        int limit = Math.min(3, orderByScore.size());
        List<Integer> selectedInTravelOrder = new ArrayList<>(orderByScore.subList(0, limit));
        Collections.sort(selectedInTravelOrder);
        List<String> topNames = new ArrayList<>(limit);
        for (int i : selectedInTravelOrder) {
            topNames.add(names.get(i));
        }
        return joinStrings(", ", topNames);
    }

    private static String joinStrings(String sep, List<String> parts) {
        if (parts == null || parts.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private static List<double[]> decodePolyline6(String encoded) {
        List<double[]> track = new ArrayList<>();
        if (encoded == null || encoded.isEmpty()) return track;
        int index = 0;
        int len = encoded.length();
        int lat = 0;
        int lng = 0;
        while (index < len) {
            int b;
            int shift = 0;
            int result = 0;
            do {
                if (index >= len) break;
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                if (index >= len) break;
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            track.add(new double[]{lat / 1e6, lng / 1e6});
        }
        return track;
    }

    public static String mapValhallaManeuverType(int t) {
        if (t >= 1 && t <= 3) return "depart";
        if (t >= 4 && t <= 6) return "arrive";
        if (t == 26 || t == 27) return "roundabout";
        if (t >= 9 && t <= 16) return "turn";
        if (t >= 17 && t <= 21) return "off ramp";
        if (t >= 22 && t <= 24) return "fork";
        if (t == 25 || t == 37 || t == 38) return "merge";
        return "continue";
    }

    public static String mapValhallaManeuverModifier(int t) {
        switch (t) {
            case 9:
            case 18:
            case 23:
            case 37:
                return "slight right";
            case 10:
            case 20:
                return "right";
            case 11:
                return "sharp right";
            case 12:
            case 13:
                return "uturn";
            case 14:
                return "sharp left";
            case 15:
            case 21:
                return "left";
            case 16:
            case 19:
            case 24:
            case 38:
                return "slight left";
            default:
                return "";
        }
    }

    public static String formatDistance(double meters) {
        if (meters >= 1000.0) {
            return String.format(Locale.US, "%.1f km", meters / 1000.0);
        }
        int m = Math.max(10, ((int) Math.round(meters / 10.0)) * 10);
        return m + " m";
    }

    public static String formatEta(double seconds) {
        int min = Math.max(1, (int) Math.round(seconds / 60.0));
        if (min >= 60) {
            return (min / 60) + "g " + (min % 60) + "p";
        }
        return min + " phút";
    }

    public static String maneuverArrow(String type, String modifier) {
        if ("arrive".equals(type)) return "🏁";
        if ("roundabout".equals(type) || "rotary".equals(type)) return "⟲";
        if ("uturn".equals(modifier)) return "↩";
        if ("sharp right".equals(modifier) || "right".equals(modifier)) return "↱";
        if ("slight right".equals(modifier)) return "↗";
        if ("sharp left".equals(modifier) || "left".equals(modifier)) return "↰";
        if ("slight left".equals(modifier)) return "↖";
        return "↑";
    }

    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        return 2.0 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }

    public static float bearingDeg(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLon = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dLon) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
        double br = Math.toDegrees(Math.atan2(y, x));
        return (float) ((br + 360.0) % 360.0);
    }

    public static int findNearestVertexMonotonic(
            double[] lats, double[] lons, double targetLat, double targetLon, int startIdx) {
        if (lats == null || lons == null) return 0;
        int n = Math.min(lats.length, lons.length);
        if (n <= 1) return 0;
        int lo = Math.max(0, Math.min(n - 1, startIdx));
        int bestIdx = lo;
        double bestDist = distanceMeters(targetLat, targetLon, lats[lo], lons[lo]);
        for (int i = lo + 1; i < n; i++) {
            double d = distanceMeters(targetLat, targetLon, lats[i], lons[i]);
            if (d < bestDist) {
                bestDist = d;
                bestIdx = i;
            } else if (bestDist <= 10.0 && d > bestDist + 25.0) {
                break;
            }
        }
        return bestIdx;
    }

    private static double[] interpolateFromVertex(
            double[] lats, double[] lons, int startIdx, double signedDistMeters) {
        int n = Math.min(lats.length, lons.length);
        if (n == 0) return new double[] {0.0, 0.0, 0.0};
        int idx = Math.max(0, Math.min(n - 1, startIdx));
        double target = Math.abs(signedDistMeters);
        double accum = 0.0;
        if (signedDistMeters < 0.0) {
            for (int i = idx; i > 0; i--) {
                double segLen = distanceMeters(lats[i], lons[i], lats[i - 1], lons[i - 1]);
                if (segLen < 0.05) continue;
                if (accum + segLen >= target) {
                    double frac = (target - accum) / segLen;
                    double pLat = lats[i] + (lats[i - 1] - lats[i]) * frac;
                    double pLon = lons[i] + (lons[i - 1] - lons[i]) * frac;
                    return new double[] {pLat, pLon, target};
                }
                accum += segLen;
            }
            return new double[] {lats[0], lons[0], accum};
        } else {
            for (int i = idx; i < n - 1; i++) {
                double segLen = distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
                if (segLen < 0.05) continue;
                if (accum + segLen >= target) {
                    double frac = (target - accum) / segLen;
                    double pLat = lats[i] + (lats[i + 1] - lats[i]) * frac;
                    double pLon = lons[i] + (lons[i + 1] - lons[i]) * frac;
                    return new double[] {pLat, pLon, target};
                }
                accum += segLen;
            }
            return new double[] {lats[n - 1], lons[n - 1], accum};
        }
    }

    private static double computeWindowTurnDeltaDeg(
            double[] lats, double[] lons, int polyIdx, double windowMeters) {
        if (lats == null || lons == null) return Double.NaN;
        int n = Math.min(lats.length, lons.length);
        if (n < 3 || polyIdx <= 0 || polyIdx >= n - 1) return Double.NaN;
        double[] beforePt = interpolateFromVertex(lats, lons, polyIdx, -windowMeters);
        double[] afterPt = interpolateFromVertex(lats, lons, polyIdx, windowMeters);
        if (beforePt[2] < 6.0 || afterPt[2] < 6.0) return Double.NaN;
        double vLat = lats[polyIdx];
        double vLon = lons[polyIdx];
        double bIn = bearingDeg(beforePt[0], beforePt[1], vLat, vLon);
        double bOut = bearingDeg(vLat, vLon, afterPt[0], afterPt[1]);
        return ((bOut - bIn + 540.0) % 360.0) - 180.0;
    }

    /** Returns signed turn angle at polyIdx in degrees (+ right, - left) using 18m/38m road vectors. */
    public static double computeStepTurnDeltaDeg(double[] lats, double[] lons, int polyIdx) {
        double d18 = computeWindowTurnDeltaDeg(lats, lons, polyIdx, 18.0);
        if (!Double.isNaN(d18) && Math.abs(d18) >= 32.0) {
            return d18;
        }
        double d38 = computeWindowTurnDeltaDeg(lats, lons, polyIdx, 38.0);
        if (!Double.isNaN(d38) && Math.abs(d38) >= 36.0
                && (Double.isNaN(d18) || Math.abs(d18) < 10.0 || Math.signum(d18) == Math.signum(d38))) {
            return d38;
        }
        return d18;
    }

    /** Computes forward bearing along route polyline starting at segIndex (~lookAheadMeters ahead). */
    public static float polylineBearingAheadDeg(
            double[] lats, double[] lons, int segIndex, double lookAheadMeters) {
        if (lats == null || lons == null) return 0f;
        int n = Math.min(lats.length, lons.length);
        if (n < 2) return 0f;
        int idx = Math.max(0, Math.min(n - 2, segIndex));
        double[] ahead = interpolateFromVertex(lats, lons, idx, Math.max(8.0, lookAheadMeters));
        if (distanceMeters(lats[idx], lons[idx], ahead[0], ahead[1]) >= 2.0) {
            return bearingDeg(lats[idx], lons[idx], ahead[0], ahead[1]);
        }
        return bearingDeg(lats[idx], lons[idx], lats[idx + 1], lons[idx + 1]);
    }

    /** Verifies or corrects Left/Right turn modifier against decoded polyline geometry. */
    public static String alignModifierWithGeometry(
            String type, String modifier, double[] lats, double[] lons, int polyIdx) {
        String m = modifier != null ? modifier.trim().toLowerCase(Locale.US) : "";
        String t = type != null ? type.trim().toLowerCase(Locale.US) : "";
        if ("depart".equals(t) || "arrive".equals(t) || "roundabout".equals(t)
                || "rotary".equals(t) || "uturn".equals(m)) {
            return m;
        }
        double delta = computeStepTurnDeltaDeg(lats, lons, polyIdx);
        if (Double.isNaN(delta)) {
            return m;
        }
        double absDelta = Math.abs(delta);
        if (absDelta < 32.0 || absDelta > 165.0) {
            return m;
        }
        if (m.contains("right") && delta < 0.0) {
            return m.replace("right", "left");
        }
        if (m.contains("left") && delta > 0.0) {
            return m.replace("left", "right");
        }
        if (m.isEmpty() && ("turn".equals(t) || "off ramp".equals(t) || "fork".equals(t)
                || "merge".equals(t) || "end of road".equals(t))) {
            if (delta >= 40.0) {
                return delta >= 120.0 ? "sharp right" : (delta >= 55.0 ? "right" : "slight right");
            }
            if (delta <= -40.0) {
                return delta <= -120.0 ? "sharp left" : (delta <= -55.0 ? "left" : "slight left");
            }
        }
        return m;
    }

    private static String inferDirectionalHintFromViText(String instr) {
        if (instr == null || instr.isEmpty()) return "";
        String low = instr.toLowerCase(Locale.ROOT);
        boolean hasLeft = low.contains("rẽ trái") || low.contains("chếch trái")
                || low.contains("quặt trái") || low.contains("bên trái") || low.contains("lối trái");
        boolean hasRight = low.contains("rẽ phải") || low.contains("chếch phải")
                || low.contains("quặt phải") || low.contains("bên phải") || low.contains("lối phải");
        if (hasLeft && !hasRight) return "left";
        if (hasRight && !hasLeft) return "right";
        return "";
    }

    private static boolean instructionContradictsModifier(String instr, String type, String modifier) {
        if (instr == null || instr.isEmpty() || modifier == null || modifier.isEmpty()) return false;
        String t = type != null ? type.toLowerCase(Locale.US) : "";
        if ("depart".equals(t) || "arrive".equals(t) || "roundabout".equals(t) || "rotary".equals(t)) {
            return false;
        }
        String hint = inferDirectionalHintFromViText(instr);
        if (hint.isEmpty()) return false;
        if (modifier.contains("right") && "left".equals(hint)) return true;
        return modifier.contains("left") && "right".equals(hint);
    }

    private static void refineValhallaStepsWithGeometry(
            List<RouteStep> steps, double[] polyLats, double[] polyLons, String destName) {
        if (steps == null || polyLats == null || polyLons == null) return;
        for (int i = 0; i < steps.size(); i++) {
            RouteStep st = steps.get(i);
            if (st.instructionVi != null && st.instructionVi.startsWith("Đi qua:")) continue;
            String origMod = st.modifier != null ? st.modifier : "";
            String checkMod = !origMod.isEmpty() ? origMod : inferDirectionalHintFromViText(st.instructionVi);
            String correctedMod = alignModifierWithGeometry(
                    st.maneuverType, checkMod, polyLats, polyLons, st.polyIdx);
            String instr = st.instructionVi != null ? st.instructionVi : "";
            boolean changed = !correctedMod.equals(origMod);
            if (instr.isEmpty() || changed || instructionContradictsModifier(instr, st.maneuverType, correctedMod)) {
                instr = translateInstruction(st.maneuverType, correctedMod, st.streetName, destName);
            }
            if (!correctedMod.equals(origMod) || !instr.equals(st.instructionVi)) {
                steps.set(i, new RouteStep(
                        instr, st.streetName, st.distanceMeters, st.lat, st.lon,
                        st.maneuverType, correctedMod, st.polyIdx));
            }
        }
    }

    /**
     * Backfills missing street names from offline .map data and strips non-turn noise steps
     * ("Đi thẳng" continuations, sub-25-degree curve wiggles) while preserving route span distances.
     */
    public static List<RouteStep> cleanAndEnrichSteps(
            List<RouteStep> rawSteps,
            double[] lats,
            double[] lons,
            String destName,
            OfflineVectorTileProvider vectorProvider) {
        if (rawSteps == null || rawSteps.isEmpty()) return rawSteps;
        boolean hasPoly = lats != null && lons != null && Math.min(lats.length, lons.length) >= 2;
        boolean canQueryMap = vectorProvider != null && vectorProvider.isAvailable();

        List<RouteStep> enriched = new ArrayList<>(rawSteps.size());
        int prevPIdx = 0;
        for (int i = 0; i < rawSteps.size(); i++) {
            RouteStep st = rawSteps.get(i);
            if (st == null) continue;
            int pIdx = hasPoly ? resolveStepPolyIdx(st, lats, lons, prevPIdx) : st.polyIdx;
            if (pIdx > prevPIdx) prevPIdx = pIdx;

            String typeLow = st.maneuverType != null ? st.maneuverType.toLowerCase(Locale.US) : "";
            String modLow = st.modifier != null ? st.modifier.toLowerCase(Locale.US) : "";
            String street = st.streetName != null ? st.streetName.trim() : "";

            if (street.isEmpty() && canQueryMap && hasPoly && !"arrive".equals(typeLow)) {
                double probeM = "depart".equals(typeLow) ? 18.0 : 32.0;
                double[] ahead = interpolateFromVertex(lats, lons, pIdx, probeM);
                street = vectorProvider.queryOutgoingStreetName(
                        lats[pIdx], lons[pIdx], ahead[0], ahead[1]);
                if (street.isEmpty() && !"depart".equals(typeLow)) {
                    double[] further = interpolateFromVertex(lats, lons, pIdx, 72.0);
                    street = vectorProvider.queryOutgoingStreetName(
                            ahead[0], ahead[1], further[0], further[1]);
                }
            }

            String instr = st.instructionVi != null ? st.instructionVi : "";
            if (!street.isEmpty() && (st.streetName == null || st.streetName.trim().isEmpty())
                    && !instr.startsWith("Đi qua:")) {
                if ("roundabout".equals(typeLow) || "rotary".equals(typeLow)) {
                    if (!instr.contains("•")) instr = instr + " • " + street;
                } else {
                    instr = translateInstruction(st.maneuverType, st.modifier, street, destName);
                }
            }
            enriched.add(new RouteStep(instr, street, st.distanceMeters, st.lat, st.lon,
                    st.maneuverType, st.modifier, pIdx));
        }

        List<RouteStep> filtered = new ArrayList<>(enriched.size());
        for (int i = 0; i < enriched.size(); i++) {
            RouteStep st = enriched.get(i);
            boolean keep = true;
            if (i > 0 && i < enriched.size() - 1) {
                keep = !isRedundantNavigationStep(st, enriched.get(enriched.size() - 1),
                        filtered.get(filtered.size() - 1), lats, lons, hasPoly);
            }
            if (keep) {
                filtered.add(st);
            } else if (!filtered.isEmpty()) {
                RouteStep prev = filtered.get(filtered.size() - 1);
                filtered.set(filtered.size() - 1, new RouteStep(
                        prev.instructionVi, prev.streetName,
                        prev.distanceMeters + Math.max(0.0, st.distanceMeters),
                        prev.lat, prev.lon, prev.maneuverType, prev.modifier, prev.polyIdx));
            }
        }
        return filtered;
    }

    private static boolean isRedundantNavigationStep(
            RouteStep st, RouteStep lastStep, RouteStep prevKept,
            double[] lats, double[] lons, boolean hasPoly) {
        if (st.instructionVi != null && st.instructionVi.startsWith("Đi qua:")) return false;
        String t = st.maneuverType != null ? st.maneuverType.toLowerCase(Locale.US) : "";
        String m = st.modifier != null ? st.modifier.toLowerCase(Locale.US) : "";
        if ("depart".equals(t) || "arrive".equals(t) || "roundabout".equals(t)
                || "rotary".equals(t) || "uturn".equals(m)) {
            return false;
        }
        if ("continue".equals(t) && (m.isEmpty() || "straight".equals(m))) {
            return true;
        }
        if (("slight left".equals(m) || "slight right".equals(m))
                && !"fork".equals(t) && !"off ramp".equals(t) && !"merge".equals(t)) {
            double delta = hasPoly ? computeStepTurnDeltaDeg(lats, lons, st.polyIdx) : Double.NaN;
            boolean minorAngle = !Double.isNaN(delta) && Math.abs(delta) < 25.0;
            boolean sameStreet = prevKept != null && !prevKept.streetName.isEmpty()
                    && prevKept.streetName.equalsIgnoreCase(st.streetName);
            if (minorAngle || (sameStreet && (Double.isNaN(delta) || Math.abs(delta) < 34.0))) {
                return true;
            }
        }
        return false;
    }

    private static double polylineDistanceBetweenVertices(
            double[] lats, double[] lons, int idxA, int idxB) {
        int n = Math.min(lats.length, lons.length);
        int lo = Math.max(0, Math.min(n - 1, idxA));
        int hi = Math.max(0, Math.min(n - 1, idxB));
        if (hi <= lo) return 0.0;
        double sum = 0.0;
        for (int i = lo; i < hi; i++) {
            sum += distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
        }
        return sum;
    }

    /** Signed along-route meters relative to vertexIdx (<0 ahead of vertex, >=0 past vertex). */
    private static double signedDistAlongPolylineFromVertex(
            double[] lats, double[] lons, int projSegIdx, double projLat, double projLon, int vertexIdx) {
        int n = Math.min(lats.length, lons.length);
        if (n < 2) return 0.0;
        int seg = Math.max(0, Math.min(n - 2, projSegIdx));
        int v = Math.max(0, Math.min(n - 1, vertexIdx));
        if (seg < v) {
            double d = distanceMeters(projLat, projLon, lats[seg + 1], lons[seg + 1]);
            for (int i = seg + 1; i < v; i++) {
                d += distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
            }
            return -d;
        }
        double d = 0.0;
        for (int i = v; i < seg; i++) {
            d += distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
        }
        d += distanceMeters(lats[seg], lons[seg], projLat, projLon);
        return d;
    }

    private static int resolveStepPolyIdx(
            RouteStep step, double[] lats, double[] lons, int minSearchIdx) {
        int n = Math.min(lats.length, lons.length);
        if (step.polyIdx >= 0 && step.polyIdx < n) {
            return step.polyIdx;
        }
        return findNearestVertexMonotonic(lats, lons, step.lat, step.lon, minSearchIdx);
    }

    /** Advances active step only after passing maneuver vertex along the route polyline. */
    public static int pickActiveStepIndex(
            List<RouteStep> steps,
            double[] lats,
            double[] lons,
            int projSegIdx,
            double projLat,
            double projLon,
            double carLat,
            double carLon,
            int curStepIdx) {
        if (steps == null || steps.isEmpty()) return 0;
        int lastIdx = steps.size() - 1;
        int idx = Math.max(0, Math.min(lastIdx, curStepIdx));
        if (lats == null || lons == null || Math.min(lats.length, lons.length) < 2) {
            return idx;
        }
        int minSearch = Math.max(0, Math.min(lats.length - 1, resolveStepPolyIdx(steps.get(idx), lats, lons, 0)));
        while (idx < lastIdx) {
            RouteStep cur = steps.get(idx);
            int curPolyIdx = resolveStepPolyIdx(cur, lats, lons, minSearch);
            minSearch = Math.max(minSearch, curPolyIdx);
            double signedPast = signedDistAlongPolylineFromVertex(
                    lats, lons, projSegIdx, projLat, projLon, curPolyIdx);
            double threshold;
            if ("depart".equalsIgnoreCase(cur.maneuverType)) {
                threshold = 0.0;
            } else {
                RouteStep next = steps.get(idx + 1);
                int nextPolyIdx = resolveStepPolyIdx(next, lats, lons, curPolyIdx);
                double spanToNext = polylineDistanceBetweenVertices(lats, lons, curPolyIdx, nextPolyIdx);
                threshold = (spanToNext > 0.0 && spanToNext < 22.0)
                        ? Math.max(4.0, spanToNext * 0.45)
                        : 10.0;
            }
            if (signedPast >= threshold) {
                idx++;
            } else {
                break;
            }
        }
        return idx;
    }

    /** Returns along-route distance remaining from car projection to step vertex. */
    public static double distanceAlongRouteToStep(
            RouteStep step,
            double[] lats,
            double[] lons,
            int projSegIdx,
            double projLat,
            double projLon,
            double carLat,
            double carLon,
            boolean onRoute) {
        if (step == null) return 0.0;
        if (!onRoute) return step.distanceMeters;
        if (lats == null || lons == null || Math.min(lats.length, lons.length) < 2) {
            return distanceMeters(carLat, carLon, step.lat, step.lon);
        }
        int vIdx = resolveStepPolyIdx(step, lats, lons, projSegIdx);
        double signedPast = signedDistAlongPolylineFromVertex(lats, lons, projSegIdx, projLat, projLon, vIdx);
        return signedPast < 0.0 ? -signedPast : 0.0;
    }

    private static String translateInstruction(String type, String modifier, String street, String destName) {
        String action;
        if ("depart".equals(type)) {
            action = "Xuất phát";
        } else if ("arrive".equals(type)) {
            return destName != null && !destName.isEmpty() ? ("Đến: " + destName) : "Đã đến điểm đích";
        } else if ("roundabout".equals(type) || "rotary".equals(type)) {
            action = "Vào vòng xuyến";
        } else if ("merge".equals(type)) {
            if (modifier != null && modifier.contains("right")) {
                action = "Nhập làn phải";
            } else if (modifier != null && modifier.contains("left")) {
                action = "Nhập làn trái";
            } else {
                action = "Nhập làn";
            }
        } else if ("off ramp".equals(type) || "fork".equals(type)) {
            action = (modifier != null && !modifier.isEmpty())
                    ? ("Rẽ nhánh " + translateModifier(modifier))
                    : "Đi thẳng";
        } else {
            action = translateModifier(modifier);
        }
        if (street != null && !street.isEmpty()) {
            return action + " • " + street;
        }
        return action;
    }

    private static String translateModifier(String modifier) {
        if (modifier == null) return "Đi thẳng";
        switch (modifier) {
            case "right":
                return "Rẽ phải";
            case "slight right":
                return "Chếch phải";
            case "sharp right":
                return "Quặt phải";
            case "left":
                return "Rẽ trái";
            case "slight left":
                return "Chếch trái";
            case "sharp left":
                return "Quặt trái";
            case "uturn":
                return "Quay đầu";
            default:
                return "Đi thẳng";
        }
    }

    private String httpGet(String url) throws Exception {
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build();
        try (Response resp = activeHttpClient().newCall(request).execute()) {
            NetHealthChecker.markOnlineSuccess();
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new Exception("Lỗi máy chủ bản đồ (HTTP " + resp.code() + ")");
            }
            return resp.body().string();
        } catch (Exception e) {
            NetHealthChecker.markOnlineFailure(e);
            throw e;
        }
    }

    private static void appendPart(StringBuilder sb, String part) {
        if (part == null || part.isEmpty()) return;
        if (sb.indexOf(part) >= 0) return;
        if (sb.length() > 0) sb.append(", ");
        sb.append(part);
    }

    private static String optStr(JSONObject obj, String key, String fallback) {
        if (obj == null || obj.isNull(key)) return fallback;
        String val = obj.optString(key, fallback);
        return (val == null || "null".equals(val)) ? fallback : val;
    }
}
