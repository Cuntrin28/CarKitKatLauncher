package com.car.kitkatlauncher;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class YouTubeResolver {

    public static final class SearchItem {
        public final String videoId;
        public final String title;
        public final String author;
        public final String durationText;
        public final String publishedText;
        public final String channelId;

        public SearchItem(String videoId, String title, String author, String durationText, String publishedText) {
            this(videoId, title, author, durationText, publishedText, "");
        }

        public SearchItem(String videoId, String title, String author, String durationText, String publishedText, String channelId) {
            this.videoId = videoId;
            this.title = title;
            this.author = author;
            this.durationText = durationText;
            this.publishedText = publishedText;
            this.channelId = channelId != null ? channelId : "";
        }
    }

    public static final class QualityOption {
        public final int height;
        public final int bitrate;
        public final String label;
        public final String videoUrl;

        public QualityOption(int height, int bitrate, String label, String videoUrl) {
            this.height = height;
            this.bitrate = bitrate;
            this.label = label;
            this.videoUrl = videoUrl;
        }
    }

    public static final class StreamResult {
        public final String title;
        public final String videoUrl;
        public final String audioUrl;
        public final boolean isHls;
        public final List<QualityOption> qualities;
        public final String hlsFallbackUrl;

        public StreamResult(String title, String videoUrl, String audioUrl, boolean isHls) {
            this(title, videoUrl, audioUrl, isHls, Collections.<QualityOption>emptyList(), null);
        }

        public StreamResult(
                String title,
                String videoUrl,
                String audioUrl,
                boolean isHls,
                List<QualityOption> qualities) {
            this(title, videoUrl, audioUrl, isHls, qualities, null);
        }

        public StreamResult(
                String title,
                String videoUrl,
                String audioUrl,
                boolean isHls,
                List<QualityOption> qualities,
                String hlsFallbackUrl) {
            this.title = title;
            this.videoUrl = videoUrl;
            this.audioUrl = audioUrl;
            this.isHls = isHls;
            this.qualities = qualities != null ? qualities : Collections.<QualityOption>emptyList();
            this.hlsFallbackUrl = hlsFallbackUrl;
        }

        public QualityOption findBestForMaxHeight(int maxHeight) {
            if (qualities.isEmpty()) return null;
            int cap = maxHeight > 0 ? maxHeight : 480;
            QualityOption bestUnderCap = null;
            for (QualityOption q : qualities) {
                if (q.height <= cap && (bestUnderCap == null || q.height > bestUnderCap.height)) {
                    bestUnderCap = q;
                }
            }
            if (bestUnderCap != null) return bestUnderCap;
            QualityOption lowest = qualities.get(0);
            for (QualityOption q : qualities) {
                if (q.height < lowest.height) lowest = q;
            }
            return lowest;
        }
    }

    public interface SearchCallback {
        void onSuccess(List<SearchItem> items);
        void onError(String message);
    }

    public interface SuggestCallback {
        void onResult(List<String> suggestions);
    }

    public interface ResolveCallback {
        void onSuccess(StreamResult result);
        void onError(String message);
    }

    private static final class InnerTubeClient {
        final String clientName;
        final String clientId;
        final String clientVersion;
        final String userAgent;
        final String extraClientJson;

        InnerTubeClient(String clientName, String clientId, String clientVersion, String userAgent, String extraClientJson) {
            this.clientName = clientName;
            this.clientId = clientId;
            this.clientVersion = clientVersion;
            this.userAgent = userAgent;
            this.extraClientJson = extraClientJson;
        }
    }

    private static final InnerTubeClient[] INNERTUBE_CLIENTS = new InnerTubeClient[]{
            new InnerTubeClient(
                    "ANDROID",
                    "3",
                    "20.10.38",
                    "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
                    "\"androidSdkVersion\":34,\"osName\":\"Android\",\"osVersion\":\"14\""
            )
    };

    private static final String[] DEFAULT_INVIDIOUS_INSTANCES = new String[]{
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be",
            "https://yt.chocolatemoo53.com"
    };

    private static final String[] PIPED_INSTANCES = new String[]{
            "https://api.piped.private.coffee"
    };

    private static final Pattern VIDEO_ID_PATTERN = Pattern.compile(
            "(?:v=|youtu\\.be/|shorts/|embed/|live/)([a-zA-Z0-9_-]{11})"
    );

    private static final String VISIONOS_USER_AGENT =
            "com.google.visionos.youtube/1.04(RealityDevice17,1; U; CPU visionOS 26_6_0 like Mac OS X; VN)";
    private static final String VISIONOS_PLAYER_URL =
            "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false";
    private static final String VISIONOS_VISITOR_URL =
            "https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false";
    private static final String CPN_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
    private static final long VISITOR_TTL_MS = 20L * 60L * 1000L;
    private static final String STREAM_USER_AGENT = "Mozilla/5.0 (Linux; Android 4.4.4)";

    private final OkHttpClient client;
    private final OkHttpClient fastMirrorClient;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ExecutorService resolveExecutor = Executors.newFixedThreadPool(2);
    private final ExecutorService suggestExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SecureRandom random = new SecureRandom();
    private volatile List<String> cachedInvidiousInstances;
    private String cachedVisitorData;
    private long cachedVisitorAtMs;
    private final Map<String, String> cachedClientVisitors = new LinkedHashMap<>();
    private final Map<String, Long> cachedClientVisitorTimes = new LinkedHashMap<>();

    public YouTubeResolver(Context context, OkHttpClient sharedClient) {
        this.client = sharedClient != null ? sharedClient : TlsHelper.createOkHttpClient(context);
        this.fastMirrorClient = this.client.newBuilder()
                .connectTimeout(2200L, TimeUnit.MILLISECONDS)
                .readTimeout(2500L, TimeUnit.MILLISECONDS)
                .build();
    }

    public static String extractVideoId(String input) {
        if (input == null) return null;
        String trimmed = input.trim();
        if (trimmed.matches("^[a-zA-Z0-9_-]{11}$")) {
            return trimmed;
        }
        Matcher matcher = VIDEO_ID_PATTERN.matcher(trimmed);
        return matcher.find() ? matcher.group(1) : null;
    }

    public static boolean isDirectMediaUrl(String input) {
        if (input == null) return false;
        String lower = input.trim().toLowerCase(Locale.ROOT);
        return (lower.startsWith("http://") || lower.startsWith("https://"))
                && !lower.contains("youtube.com")
                && !lower.contains("youtu.be");
    }

    public void search(final String query, final boolean newestFirst, final SearchCallback callback) {
        executor.execute(() -> {
            try {
                List<SearchItem> list = searchBlocking(query, newestFirst);
                postSearchSuccess(callback, list);
            } catch (Exception e) {
                postSearchError(callback, e.getMessage());
            }
        });
    }

    public void fetchHomeFeed(final String topicQuery, final SearchCallback callback) {
        executor.execute(() -> {
            try {
                List<SearchItem> list = fetchHomeFeedBlocking(topicQuery);
                postSearchSuccess(callback, list);
            } catch (Exception e) {
                postSearchError(callback, shorten(e.getMessage()));
            }
        });
    }

    public void fetchPersonalizedHomeFeed(
            final List<SearchItem> playedHistory,
            final List<String> searchHistory,
            final List<SearchItem> favorites,
            final SearchCallback callback) {
        final List<SearchItem> playedCopy = playedHistory != null ? new ArrayList<>(playedHistory) : Collections.<SearchItem>emptyList();
        final List<String> searchCopy = searchHistory != null ? new ArrayList<>(searchHistory) : Collections.<String>emptyList();
        final List<SearchItem> favCopy = favorites != null ? new ArrayList<>(favorites) : Collections.<SearchItem>emptyList();
        executor.execute(() -> {
            try {
                List<SearchItem> list = fetchPersonalizedHomeFeedBlocking(playedCopy, searchCopy, favCopy);
                postSearchSuccess(callback, list);
            } catch (Exception e) {
                postSearchError(callback, shorten(e.getMessage()));
            }
        });
    }

    public List<SearchItem> fetchPersonalizedHomeFeedBlocking(
            List<SearchItem> playedHistory,
            List<String> searchHistory,
            List<SearchItem> favorites) throws Exception {
        final SearchItem latestPlayed = pickLatestPlayableSeed(playedHistory, favorites);
        final List<String> queries = extractDistinctPersonalizedQueries(playedHistory, searchHistory, favorites);
        if (latestPlayed == null && queries.isEmpty()) {
            return fetchHomeFeedBlocking("");
        }

        final List<List<SearchItem>> buckets = new ArrayList<>();
        final int bucketSlots = (latestPlayed != null ? 1 : 0) + Math.min(2, queries.size());
        for (int i = 0; i < bucketSlots; i++) {
            buckets.add(Collections.<SearchItem>emptyList());
        }

        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(bucketSlots);
        int slotIdx = 0;
        if (latestPlayed != null) {
            final int targetSlot = slotIdx++;
            resolveExecutor.execute(() -> {
                try {
                    List<SearchItem> rel = fetchRelatedTracksBlocking(latestPlayed.videoId, latestPlayed.title);
                    if (rel != null) buckets.set(targetSlot, rel);
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }
        for (int i = 0; i < Math.min(2, queries.size()); i++) {
            final String q = queries.get(i);
            final int targetSlot = slotIdx++;
            resolveExecutor.execute(() -> {
                try {
                    List<SearchItem> found = searchBlocking(q, false);
                    if (found != null) buckets.set(targetSlot, found);
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await(4500L, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        List<SearchItem> merged = interleavePersonalizedBuckets(buckets, 30);
        if (!merged.isEmpty()) {
            return merged;
        }
        return fetchHomeFeedBlocking("");
    }

    static SearchItem pickLatestPlayableSeed(List<SearchItem> playedHistory, List<SearchItem> favorites) {
        if (playedHistory != null) {
            for (int i = playedHistory.size() - 1; i >= 0; i--) {
                SearchItem it = playedHistory.get(i);
                String vid = it != null ? extractVideoId(it.videoId) : null;
                if (vid != null && !vid.isEmpty()) return it;
            }
        }
        if (favorites != null) {
            for (SearchItem it : favorites) {
                String vid = it != null ? extractVideoId(it.videoId) : null;
                if (vid != null && !vid.isEmpty()) return it;
            }
        }
        return null;
    }

    static List<String> extractDistinctPersonalizedQueries(
            List<SearchItem> playedHistory,
            List<String> searchHistory,
            List<SearchItem> favorites) {
        List<String> out = new ArrayList<>();
        List<String> seenLow = new ArrayList<>();
        if (searchHistory != null) {
            for (String kw : searchHistory) {
                addUniqueQuery(kw, out, seenLow, 3);
            }
        }
        if (playedHistory != null && out.size() < 3) {
            for (int i = playedHistory.size() - 1; i >= 0 && out.size() < 3; i--) {
                SearchItem it = playedHistory.get(i);
                if (it == null) continue;
                String ch = YouTubeLibraryStore.sanitizeChannelName(it.author);
                if (!ch.isEmpty()) {
                    addUniqueQuery(ch, out, seenLow, 3);
                }
                if (out.size() < 3 && it.title != null && !it.title.isEmpty()) {
                    addUniqueQuery(cleanRelatedSearchQuery(it.title), out, seenLow, 3);
                }
            }
        }
        if (favorites != null && out.size() < 3) {
            for (SearchItem it : favorites) {
                if (it == null) continue;
                String ch = YouTubeLibraryStore.sanitizeChannelName(it.author);
                if (!ch.isEmpty()) addUniqueQuery(ch, out, seenLow, 3);
            }
        }
        return out;
    }

    private static void addUniqueQuery(String raw, List<String> out, List<String> seenLow, int limit) {
        if (raw == null || out.size() >= limit) return;
        String clean = raw.trim();
        if (clean.length() < 2) return;
        if (extractVideoId(clean) != null || isDirectMediaUrl(clean)) return;
        String low = clean.toLowerCase(Locale.ROOT);
        if (!seenLow.contains(low)) {
            seenLow.add(low);
            out.add(clean);
        }
    }

    static List<SearchItem> interleavePersonalizedBuckets(List<List<SearchItem>> buckets, int maxCount) {
        List<SearchItem> out = new ArrayList<>();
        List<String> seenIds = new ArrayList<>();
        if (buckets == null || buckets.isEmpty()) return out;
        int maxLen = 0;
        for (List<SearchItem> b : buckets) {
            if (b != null && b.size() > maxLen) maxLen = b.size();
        }
        for (int idx = 0; idx < maxLen && out.size() < maxCount; idx++) {
            for (int bIdx = 0; bIdx < buckets.size() && out.size() < maxCount; bIdx++) {
                List<SearchItem> b = buckets.get(bIdx);
                if (b == null || idx >= b.size()) continue;
                SearchItem it = b.get(idx);
                if (it == null) continue;
                String vid = extractVideoId(it.videoId);
                if (vid == null || vid.isEmpty() || seenIds.contains(vid)) continue;
                seenIds.add(vid);
                out.add(it);
            }
        }
        return out;
    }

    public List<SearchItem> fetchHomeFeedBlocking(String topicQuery) throws Exception {
        String cleanTopic = topicQuery == null ? "" : topicQuery.trim();
        if (!cleanTopic.isEmpty()) {
            return searchBlocking(cleanTopic, false);
        }
        String[] homeUrls = new String[]{
                "https://www.youtube.com/feed/trending?bp=4gINGgt5dG1hX2NoYXJ0cw%3D%3D&gl=VN&hl=vi",
                "https://www.youtube.com/?gl=VN&hl=vi"
        };
        for (String url : homeUrls) {
            try {
                List<SearchItem> parsed = fetchYouTubePageVideos(url, 30);
                if (parsed.size() >= 6) {
                    return parsed;
                }
            } catch (Exception ignored) {
            }
        }
        return searchBlocking("liên khúc nhạc trẻ remix bolero hay nhất", false);
    }

    public void fetchChannelVideos(final String channelId, final String channelName, final SearchCallback callback) {
        executor.execute(() -> {
            try {
                List<SearchItem> list = fetchChannelVideosBlocking(channelId, channelName);
                postSearchSuccess(callback, list);
            } catch (Exception e) {
                postSearchError(callback, shorten(e.getMessage()));
            }
        });
    }

    public List<SearchItem> fetchChannelVideosBlocking(String channelId, String channelName) throws Exception {
        String cleanId = channelId == null ? "" : channelId.trim();
        String cleanName = channelName == null ? "" : channelName.trim();
        if (cleanId.startsWith("UC") && cleanId.length() >= 10) {
            try {
                List<SearchItem> direct = fetchYouTubePageVideos(
                        "https://www.youtube.com/channel/" + cleanId + "/videos?gl=VN&hl=vi", 36);
                if (!direct.isEmpty()) {
                    List<SearchItem> normalized = new ArrayList<>(direct.size());
                    for (SearchItem it : direct) {
                        String fallbackAuthor = cleanName.isEmpty() ? "Kênh YouTube" : cleanName;
                        String a = fallbackAuthor;
                        String pub = it.publishedText;
                        if (cleanName.isEmpty() && it.author != null && !it.author.isEmpty()
                                && !"YouTube".equals(it.author) && !looksLikeStatsText(it.author)) {
                            a = it.author;
                        } else if ((pub == null || pub.isEmpty()) && looksLikeStatsText(it.author)) {
                            pub = it.author;
                        }
                        String cid = !it.channelId.isEmpty() ? it.channelId : cleanId;
                        normalized.add(new SearchItem(it.videoId, it.title, a, it.durationText, pub, cid));
                    }
                    return normalized;
                }
            } catch (Exception ignored) {
            }
        }
        if (cleanName.isEmpty()) {
            throw new Exception("Không có tên kênh");
        }
        List<SearchItem> searched = searchBlocking(cleanName, false);
        String needle = cleanName.toLowerCase(Locale.ROOT);
        List<SearchItem> exact = new ArrayList<>();
        List<SearchItem> related = new ArrayList<>();
        for (SearchItem it : searched) {
            String authorLow = it.author != null ? it.author.toLowerCase(Locale.ROOT) : "";
            if (authorLow.contains(needle) || needle.contains(authorLow)) {
                exact.add(it);
            } else {
                related.add(it);
            }
        }
        exact.addAll(related);
        return exact;
    }

    public void suggestKeywords(final String query, final SuggestCallback callback) {
        if (callback == null) return;
        final String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            mainHandler.post(() -> callback.onResult(Collections.<String>emptyList()));
            return;
        }
        suggestExecutor.execute(() -> {
            List<String> out = fetchSuggestKeywordsBlocking(trimmed);
            mainHandler.post(() -> callback.onResult(out));
        });
    }

    private List<String> fetchSuggestKeywordsBlocking(String query) {
        List<String> out = new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&hl=vi&gl=VN&q=" + encoded;
            Request req = new Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                    .build();
            try (Response resp = fastMirrorClient.newCall(req).execute()) {
                if (resp.isSuccessful() && resp.body() != null) {
                    JSONArray root = new JSONArray(resp.body().string());
                    JSONArray arr = root.optJSONArray(1);
                    if (arr != null) {
                        for (int i = 0; i < arr.length() && out.size() < 10; i++) {
                            String item = arr.optString(i, "").trim();
                            if (!item.isEmpty() && !out.contains(item)) {
                                out.add(item);
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (!out.isEmpty()) return out;

        try {
            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://clients1.google.com/complete/search?client=youtube&ds=yt&hl=vi&gl=VN&q=" + encoded;
            Request req = new Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                    .build();
            try (Response resp = fastMirrorClient.newCall(req).execute()) {
                if (resp.isSuccessful() && resp.body() != null) {
                    String raw = resp.body().string();
                    int firstBracket = raw.indexOf('[');
                    int lastBracket = raw.lastIndexOf(']');
                    if (firstBracket >= 0 && lastBracket > firstBracket) {
                        JSONArray root = new JSONArray(raw.substring(firstBracket, lastBracket + 1));
                        JSONArray arr = root.optJSONArray(1);
                        if (arr != null) {
                            for (int i = 0; i < arr.length() && out.size() < 10; i++) {
                                JSONArray entry = arr.optJSONArray(i);
                                String item = entry != null ? entry.optString(0, "").trim() : arr.optString(i, "").trim();
                                if (!item.isEmpty() && !out.contains(item)) {
                                    out.add(item);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void fetchRelatedTracks(final String videoId, final String fallbackTitle, final SearchCallback callback) {
        executor.execute(() -> {
            try {
                List<SearchItem> list = fetchRelatedTracksBlocking(videoId, fallbackTitle);
                postSearchSuccess(callback, list);
            } catch (Exception e) {
                postSearchError(callback, shorten(e.getMessage()));
            }
        });
    }

    public List<SearchItem> fetchRelatedTracksBlocking(String videoId, String fallbackTitle) throws Exception {
        List<SearchItem> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        if (videoId != null && !videoId.isEmpty()) {
            seen.add(videoId);
            try {
                JSONObject clientObj = new JSONObject();
                clientObj.put("clientName", "WEB");
                clientObj.put("clientVersion", "2.20250201.00.00");
                clientObj.put("hl", "vi");
                clientObj.put("gl", "VN");

                JSONObject payload = new JSONObject();
                JSONObject ctx = new JSONObject();
                ctx.put("client", clientObj);
                payload.put("context", ctx);
                payload.put("videoId", videoId);

                RequestBody body = RequestBody.create(
                        MediaType.parse("application/json; charset=utf-8"),
                        payload.toString()
                );
                Request req = new Request.Builder()
                        .url("https://www.youtube.com/youtubei/v1/next")
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                        .post(body)
                        .build();
                try (Response resp = client.newCall(req).execute()) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        JSONObject root = new JSONObject(resp.body().string());
                        collectVideoRenderers(root, out, seen, 20);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (out.isEmpty()) {
            String q = cleanRelatedSearchQuery(fallbackTitle);
            List<SearchItem> searched = searchBlocking(q, false);
            for (SearchItem item : searched) {
                if (item.videoId != null && !seen.contains(item.videoId)) {
                    seen.add(item.videoId);
                    out.add(item);
                }
            }
        }
        return out;
    }

    private static String cleanRelatedSearchQuery(String title) {
        if (title == null) return "nhac tre hay nhat 2026";
        String cleaned = title.replaceAll("\\[Audio\\]", "")
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.isEmpty()) return "nhac tre hay nhat 2026";
        String[] words = cleaned.split("\\s+");
        if (words.length <= 4) return cleaned + " nhac";
        return words[0] + " " + words[1] + " " + words[2] + " " + words[3];
    }

    public List<SearchItem> searchBlocking(String query, boolean newestFirst) throws Exception {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            throw new Exception("Chưa nhập từ khóa tìm kiếm");
        }

        String lastError = "Không tìm thấy kết quả";

        // 1. Ưu tiên tìm trực tiếp trên YouTube.com (kết quả mới nhất, đúng thị trường VN)
        try {
            List<SearchItem> list = searchYouTubeDirect(trimmed, newestFirst);
            if (!list.isEmpty()) {
                return list;
            }
        } catch (Exception e) {
            lastError = e.getMessage();
        }

        // 2. Dự phòng qua Invidious
        for (String baseUrl : getInvidiousInstances()) {
            try {
                List<SearchItem> list = searchInvidious(baseUrl, trimmed, newestFirst);
                if (!list.isEmpty()) {
                    return list;
                }
            } catch (Exception e) {
                lastError = e.getMessage();
            }
        }

        // 3. Dự phòng qua Piped
        for (String baseUrl : PIPED_INSTANCES) {
            try {
                List<SearchItem> list = searchPiped(baseUrl, trimmed);
                if (!list.isEmpty()) {
                    return list;
                }
            } catch (Exception e) {
                lastError = e.getMessage();
            }
        }

        throw new Exception("Lỗi tìm kiếm (" + shorten(lastError) + ")");
    }

    public void resolve(final String inputOrVideoId, final ResolveCallback callback) {
        int defaultMax = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP ? 720 : 480;
        resolve(inputOrVideoId, defaultMax, callback);
    }

    public void resolve(final String inputOrVideoId, final int preferredMaxHeight, final ResolveCallback callback) {
        resolve(inputOrVideoId, preferredMaxHeight, false, callback);
    }

    public void resolve(final String inputOrVideoId, final int preferredMaxHeight, final boolean audioOnlyMode, final ResolveCallback callback) {
        resolveExecutor.execute(() -> {
            String trimmed = inputOrVideoId == null ? "" : inputOrVideoId.trim();
            if (trimmed.isEmpty()) {
                postResolveError(callback, "Chưa nhập từ khóa hoặc link");
                return;
            }

            if (isDirectMediaUrl(trimmed)) {
                boolean hls = trimmed.toLowerCase(Locale.ROOT).contains(".m3u8");
                postResolveSuccess(callback, new StreamResult("Luồng trực tiếp", trimmed, null, hls));
                return;
            }

            String videoId = extractVideoId(trimmed);
            if (videoId == null) {
                videoId = findFirstVideoIdBlocking(trimmed);
            }
            if (videoId == null) {
                postResolveError(callback, "Không tìm thấy video phù hợp");
                return;
            }

            String lastError = "Không lấy được luồng phát";

            // 1. Ưu tiên VISIONOS (cho cả Audio AAC nhẹ 4G lẫn HLS dự phòng, vượt 403 PoToken)
            try {
                StreamResult visionRes = resolveViaVisionOsClient(videoId, preferredMaxHeight, audioOnlyMode, false);
                if (visionRes != null) {
                    postResolveSuccess(callback, visionRes);
                    return;
                }
            } catch (Exception e) {
                if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                    lastError = e.getMessage();
                }
            }

            // 2. Dự phòng InnerTube ANDROID (muxed itag=18)
            for (InnerTubeClient cfg : INNERTUBE_CLIENTS) {
                try {
                    StreamResult res = resolveViaInnerTubeClient(cfg, videoId, preferredMaxHeight, audioOnlyMode, false);
                    if (res != null) {
                        postResolveSuccess(callback, res);
                        return;
                    }
                } catch (Exception e) {
                    if ("Không lấy được luồng phát".equals(lastError) && e.getMessage() != null && !e.getMessage().isEmpty()) {
                        lastError = e.getMessage();
                    }
                }
            }

            // 3. Dự phòng Invidious (chạy nhanh tối đa 2 mirror ở Audio-Only để không làm trễ fallback WebView)
            List<String> invidiousList = getInvidiousInstances();
            int maxInv = audioOnlyMode ? Math.min(2, invidiousList.size()) : invidiousList.size();
            for (int i = 0; i < maxInv; i++) {
                String baseUrl = invidiousList.get(i);
                try {
                    StreamResult res = resolveInvidiousVideo(baseUrl, videoId);
                    if (res != null) {
                        postResolveSuccess(callback, res);
                        return;
                    }
                } catch (Exception e) {
                    if ("Không lấy được luồng phát".equals(lastError) && e.getMessage() != null) {
                        lastError = e.getMessage();
                    }
                }
            }

            // 4. Dự phòng Piped
            for (String baseUrl : PIPED_INSTANCES) {
                try {
                    StreamResult res = resolvePipedVideo(baseUrl, videoId);
                    if (res != null) {
                        postResolveSuccess(callback, res);
                        return;
                    }
                } catch (Exception e) {
                    if ("Không lấy được luồng phát".equals(lastError) && e.getMessage() != null) {
                        lastError = e.getMessage();
                    }
                }
            }

            postResolveError(callback, "Lỗi lấy luồng YouTube: " + shorten(lastError));
        });
    }

    private String findFirstVideoIdBlocking(String keyword) {
        try {
            List<SearchItem> list = searchYouTubeDirect(keyword, false);
            if (!list.isEmpty()) return list.get(0).videoId;
        } catch (Exception ignored) {
        }
        for (String baseUrl : getInvidiousInstances()) {
            try {
                List<SearchItem> list = searchInvidious(baseUrl, keyword, false);
                if (!list.isEmpty()) return list.get(0).videoId;
            } catch (Exception ignored) {
            }
        }
        for (String baseUrl : PIPED_INSTANCES) {
            try {
                List<SearchItem> list = searchPiped(baseUrl, keyword);
                if (!list.isEmpty()) return list.get(0).videoId;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private List<SearchItem> searchYouTubeDirect(String keyword, boolean newestFirst) throws Exception {
        String encoded = URLEncoder.encode(keyword, "UTF-8");
        String url = "https://www.youtube.com/results?search_query=" + encoded + "&gl=VN&hl=vi";
        if (newestFirst) {
            url += "&sp=CAI%3D";
        }
        return fetchYouTubePageVideos(url, 60);
    }

    private List<SearchItem> fetchYouTubePageVideos(String url, int maxCount) throws Exception {
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                .header("Accept-Language", "vi-VN,vi;q=0.9,en;q=0.5")
                .build();
        String html;
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new Exception("HTTP " + response.code());
            }
            html = response.body().string();
        }

        String jsonStr = extractYtInitialDataJson(html);
        html = null; // Free large raw HTML immediately on 1GB RAM devices
        if (jsonStr == null) {
            throw new Exception("Không phân tích được kết quả YouTube");
        }
        JSONObject root = new JSONObject(jsonStr);
        jsonStr = null;
        List<SearchItem> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        collectVideoRenderers(root, out, seen, maxCount);
        return out;
    }

    private static String extractYtInitialDataJson(String html) {
        int idx = html.indexOf("ytInitialData");
        if (idx < 0) return null;
        int start = html.indexOf('{', idx);
        if (start < 0) return null;

        int depth = 0;
        boolean inString = false;
        boolean escape = false;
        int len = html.length();
        for (int i = start; i < len; i++) {
            char c = html.charAt(i);
            if (inString) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        return html.substring(start, i + 1);
                    }
                }
            }
        }
        return null;
    }

    private static void collectVideoRenderers(Object node, List<SearchItem> out, List<String> seen, int maxCount) {
        if (node == null || out.size() >= maxCount) return;
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            JSONObject vr = obj.has("videoRenderer") ? obj.optJSONObject("videoRenderer")
                    : (obj.has("compactVideoRenderer") ? obj.optJSONObject("compactVideoRenderer")
                    : (obj.has("gridVideoRenderer") ? obj.optJSONObject("gridVideoRenderer")
                    : (obj.has("richItemRenderer") ? extractContentRenderer(obj.optJSONObject("richItemRenderer")) : null)));
            if (vr != null) {
                String vid = optStr(vr, "videoId", "");
                if (!vid.isEmpty() && !seen.contains(vid)) {
                    String webUrl = "";
                    JSONObject nav = vr.optJSONObject("navigationEndpoint");
                    if (nav != null) {
                        JSONObject meta = nav.optJSONObject("commandMetadata");
                        if (meta != null) {
                            JSONObject webMeta = meta.optJSONObject("webCommandMetadata");
                            if (webMeta != null) {
                                webUrl = optStr(webMeta, "url", "");
                            }
                        }
                    }
                    if (!webUrl.contains("/shorts/")) {
                        String title = readTextField(vr.optJSONObject("title"), "Video " + vid);
                        JSONObject ownerObj = vr.optJSONObject("ownerText");
                        JSONObject shortByline = vr.optJSONObject("shortBylineText");
                        JSONObject longByline = vr.optJSONObject("longBylineText");
                        String author = readTextField(ownerObj,
                                readTextField(shortByline, readTextField(longByline, "YouTube")));
                        String channelId = extractBrowseIdFromRuns(ownerObj);
                        if (channelId.isEmpty()) channelId = extractBrowseIdFromRuns(shortByline);
                        if (channelId.isEmpty()) channelId = extractBrowseIdFromRuns(longByline);
                        String dur = readTextField(vr.optJSONObject("lengthText"), "YouTube");
                        String pub = readTextField(vr.optJSONObject("publishedTimeText"), "");
                        seen.add(vid);
                        out.add(new SearchItem(vid, title, author, dur, pub, channelId));
                    }
                }
                return;
            }
            if (obj.has("lockupViewModel")) {
                JSONObject lvm = obj.optJSONObject("lockupViewModel");
                if (lvm != null) {
                    String vid = optStr(lvm, "contentId", "");
                    if (vid.matches("^[a-zA-Z0-9_-]{11}$") && !seen.contains(vid)) {
                        JSONObject metaWrap = lvm.optJSONObject("metadata");
                        JSONObject lmd = metaWrap != null ? metaWrap.optJSONObject("lockupMetadataViewModel") : null;
                        JSONObject titleObj = lmd != null ? lmd.optJSONObject("title") : null;
                        String title = titleObj != null ? optStr(titleObj, "content", "") : "";
                        if (!title.isEmpty()) {
                            String[] lockupMeta = readLockupMeta(lmd);
                            String author = lockupMeta[0];
                            String pub = lockupMeta[1];
                            String dur = readLockupDuration(lvm);
                            String channelId = readLockupChannelId(lmd);
                            seen.add(vid);
                            out.add(new SearchItem(vid, title, author, dur, pub, channelId));
                        }
                    }
                }
            }
            JSONArray names = obj.names();
            if (names != null) {
                for (int i = 0; i < names.length() && out.size() < maxCount; i++) {
                    String key = names.optString(i);
                    collectVideoRenderers(obj.opt(key), out, seen, maxCount);
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length() && out.size() < maxCount; i++) {
                collectVideoRenderers(arr.opt(i), out, seen, maxCount);
            }
        }
    }

    private static JSONObject extractContentRenderer(JSONObject richItem) {
        if (richItem == null) return null;
        JSONObject content = richItem.optJSONObject("content");
        if (content == null) return null;
        if (content.has("videoRenderer")) return content.optJSONObject("videoRenderer");
        if (content.has("gridVideoRenderer")) return content.optJSONObject("gridVideoRenderer");
        return null;
    }

    private static String extractBrowseIdFromRuns(JSONObject textObj) {
        if (textObj == null) return "";
        JSONArray runs = textObj.optJSONArray("runs");
        if (runs == null || runs.length() == 0) return "";
        for (int i = 0; i < runs.length(); i++) {
            JSONObject r = runs.optJSONObject(i);
            if (r == null) continue;
            JSONObject nav = r.optJSONObject("navigationEndpoint");
            JSONObject be = nav != null ? nav.optJSONObject("browseEndpoint") : null;
            String bid = be != null ? optStr(be, "browseId", "") : "";
            if (!bid.isEmpty()) return bid;
        }
        return "";
    }

    private static String readLockupChannelId(JSONObject lmd) {
        if (lmd == null) return "";
        try {
            JSONObject image = lmd.optJSONObject("image");
            JSONObject dec = image != null ? image.optJSONObject("decoratedAvatarViewModel") : null;
            JSONObject rendererCtx = dec != null ? dec.optJSONObject("rendererContext") : null;
            JSONObject cmdCtx = rendererCtx != null ? rendererCtx.optJSONObject("commandContext") : null;
            JSONObject onTap = cmdCtx != null ? cmdCtx.optJSONObject("onTap") : null;
            JSONObject innertube = onTap != null ? onTap.optJSONObject("innertubeCommand") : null;
            JSONObject be = innertube != null ? innertube.optJSONObject("browseEndpoint") : null;
            if (be != null) {
                return optStr(be, "browseId", "");
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static boolean looksLikeStatsText(String text) {
        if (text == null) return false;
        String t = text.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty()) return false;
        return Character.isDigit(t.charAt(0))
                || t.contains("lượt xem")
                || t.contains("views")
                || t.contains("trước")
                || t.contains("ago");
    }

    static String readLockupDuration(JSONObject lvm) {
        if (lvm == null) return "YouTube";
        try {
            JSONObject ci = lvm.optJSONObject("contentImage");
            JSONObject tvm = ci != null ? ci.optJSONObject("thumbnailViewModel") : null;
            if (tvm == null && ci != null) {
                JSONObject ctm = ci.optJSONObject("collectionThumbnailViewModel");
                JSONObject pt = ctm != null ? ctm.optJSONObject("primaryThumbnail") : null;
                tvm = pt != null ? pt.optJSONObject("thumbnailViewModel") : null;
            }
            JSONArray overlays = tvm != null ? tvm.optJSONArray("overlays") : null;
            if (overlays != null) {
                for (int i = 0; i < overlays.length(); i++) {
                    JSONObject ov = overlays.optJSONObject(i);
                    if (ov == null) continue;
                    JSONObject bot = ov.optJSONObject("thumbnailBottomOverlayViewModel");
                    JSONArray botBadges = bot != null ? bot.optJSONArray("badges") : null;
                    String found = readBadgeText(botBadges);
                    if (!found.isEmpty()) return found;
                    JSONObject bvm = ov.optJSONObject("thumbnailOverlayBadgeViewModel");
                    JSONArray ovBadges = bvm != null ? bvm.optJSONArray("thumbnailBadges") : null;
                    found = readBadgeText(ovBadges);
                    if (!found.isEmpty()) return found;
                }
            }
        } catch (Exception ignored) {
        }
        return "YouTube";
    }

    private static String readBadgeText(JSONArray badges) {
        if (badges == null) return "";
        for (int i = 0; i < badges.length(); i++) {
            JSONObject b = badges.optJSONObject(i);
            JSONObject tb = b != null ? b.optJSONObject("thumbnailBadgeViewModel") : null;
            String t = tb != null ? optStr(tb, "text", "").trim() : "";
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    static String[] readLockupMeta(JSONObject lmd) {
        String author = "YouTube";
        String pub = "";
        if (lmd == null) return new String[]{author, pub};
        try {
            JSONObject md = lmd.optJSONObject("metadata");
            JSONObject cmd = md != null ? md.optJSONObject("contentMetadataViewModel") : null;
            JSONArray rows = cmd != null ? cmd.optJSONArray("metadataRows") : null;
            if (rows != null && rows.length() > 0) {
                List<String> r0Parts = collectMetadataParts(rows.optJSONObject(0));
                String r1Text = rows.length() > 1 ? joinMetadataParts(rows.optJSONObject(1)) : "";
                StringBuilder pubSb = new StringBuilder();
                if (!r0Parts.isEmpty()) {
                    String first = r0Parts.get(0);
                    int startRest = 0;
                    if (!looksLikeStatsText(first)) {
                        author = first;
                        startRest = 1;
                    }
                    for (int i = startRest; i < r0Parts.size(); i++) {
                        if (pubSb.length() > 0) pubSb.append(" • ");
                        pubSb.append(r0Parts.get(i));
                    }
                }
                if (!r1Text.isEmpty()) {
                    if (pubSb.length() > 0) pubSb.append(" • ");
                    pubSb.append(r1Text);
                }
                pub = pubSb.toString();
            }
        } catch (Exception ignored) {
        }
        return new String[]{author, pub};
    }

    private static List<String> collectMetadataParts(JSONObject row) {
        List<String> out = new ArrayList<>();
        if (row == null) return out;
        JSONArray parts = row.optJSONArray("metadataParts");
        if (parts == null) return out;
        for (int i = 0; i < parts.length(); i++) {
            JSONObject p = parts.optJSONObject(i);
            JSONObject txt = p != null ? p.optJSONObject("text") : null;
            String content = txt != null ? optStr(txt, "content", "").trim() : "";
            if (!content.isEmpty()) out.add(content);
        }
        return out;
    }

    private static String joinMetadataParts(JSONObject row) {
        List<String> parts = collectMetadataParts(row);
        StringBuilder sb = new StringBuilder();
        for (String content : parts) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(content);
        }
        return sb.toString();
    }

    private static String readTextField(JSONObject obj, String fallback) {
        if (obj == null) return fallback;
        String simple = optStr(obj, "simpleText", "");
        if (!simple.isEmpty()) return simple;
        JSONArray runs = obj.optJSONArray("runs");
        if (runs != null && runs.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < runs.length(); i++) {
                JSONObject r = runs.optJSONObject(i);
                if (r != null) {
                    sb.append(optStr(r, "text", ""));
                }
            }
            if (sb.length() > 0) return sb.toString();
        }
        return fallback;
    }

    private List<String> getInvidiousInstances() {
        if (cachedInvidiousInstances != null) {
            return cachedInvidiousInstances;
        }
        List<String> list = new ArrayList<>();
        for (String s : DEFAULT_INVIDIOUS_INSTANCES) {
            list.add(s);
        }
        try {
            String jsonStr = httpGet("https://api.invidious.io/instances.json");
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length() && list.size() < 6; i++) {
                JSONArray entry = arr.optJSONArray(i);
                if (entry == null || entry.length() < 2) continue;
                JSONObject info = entry.optJSONObject(1);
                if (info == null) continue;
                if ("https".equals(optStr(info, "type", "")) && info.optBoolean("api", false)) {
                    String uri = optStr(info, "uri", "");
                    if (uri.startsWith("https://") && !list.contains(uri)) {
                        list.add(0, uri);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        cachedInvidiousInstances = list;
        return list;
    }

    private List<SearchItem> searchInvidious(String baseUrl, String keyword, boolean newestFirst) throws Exception {
        String encoded = URLEncoder.encode(keyword, "UTF-8");
        String url = baseUrl + "/api/v1/search?q=" + encoded + "&type=video&region=VN";
        if (newestFirst) {
            url += "&sort_by=upload_date";
        }
        String jsonStr = httpGet(url);
        JSONArray items = new JSONArray(jsonStr);
        List<SearchItem> out = new ArrayList<>();
        for (int i = 0; i < items.length() && out.size() < 40; i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String vid = optStr(item, "videoId", "");
            if (vid.isEmpty()) continue;
            String title = optStr(item, "title", "Video " + vid);
            String author = optStr(item, "author", "YouTube");
            String dur = formatDuration(item.optInt("lengthSeconds", 0));
            String pub = optStr(item, "publishedText", "");
            out.add(new SearchItem(vid, title, author, dur, pub));
        }
        return out;
    }

    private List<SearchItem> searchPiped(String baseUrl, String keyword) throws Exception {
        String encoded = URLEncoder.encode(keyword, "UTF-8");
        String jsonStr = httpGet(baseUrl + "/search?q=" + encoded + "&filter=videos");
        JSONObject root = new JSONObject(jsonStr);
        JSONArray items = root.optJSONArray("items");
        List<SearchItem> out = new ArrayList<>();
        if (items == null) return out;
        for (int i = 0; i < items.length() && out.size() < 40; i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String vid = extractVideoId(optStr(item, "url", ""));
            if (vid == null) continue;
            String title = optStr(item, "title", "Video " + vid);
            String author = optStr(item, "uploaderName", "YouTube");
            String dur = formatDuration(item.optInt("duration", 0));
            String pub = optStr(item, "uploadedDate", "");
            out.add(new SearchItem(vid, title, author, dur, pub));
        }
        return out;
    }

    private StreamResult resolveInvidiousVideo(String baseUrl, String videoId) throws Exception {
        String jsonStr = httpGet(baseUrl + "/api/v1/videos/" + videoId + "?region=VN");
        JSONObject root = new JSONObject(jsonStr);
        String title = optStr(root, "title", "YouTube Video");

        String muxedRaw = pickInvidiousMuxedMp4(root.optJSONArray("formatStreams"));
        if (muxedRaw != null) {
            String playable = ensurePlayableUrl(muxedRaw, baseUrl);
            if (playable != null) {
                return new StreamResult(title, playable, null, false);
            }
        }

        JSONArray adaptive = root.optJSONArray("adaptiveFormats");
        if (adaptive != null) {
            String videoRaw = pickInvidiousAdaptiveH264(adaptive);
            String audioRaw = pickInvidiousAdaptiveAac(adaptive);
            if (videoRaw != null && audioRaw != null) {
                String playableVideo = ensurePlayableUrl(videoRaw, baseUrl);
                String playableAudio = playableVideo != null ? ensurePlayableUrl(audioRaw, baseUrl) : null;
                if (playableVideo != null && playableAudio != null) {
                    return new StreamResult(title, playableVideo, playableAudio, false);
                }
            }
        }

        String hls = optStr(root, "hlsUrl", "");
        if (hls.startsWith("http") && probePlaylistUrl(hls)) {
            return new StreamResult(title, hls, null, true);
        }
        return null;
    }

    private StreamResult resolvePipedVideo(String baseUrl, String videoId) throws Exception {
        String jsonStr = httpGet(baseUrl + "/streams/" + videoId);
        JSONObject root = new JSONObject(jsonStr);
        String title = optStr(root, "title", "YouTube Video");

        JSONArray videoStreams = root.optJSONArray("videoStreams");
        String muxedUrl = pickPipedStream(videoStreams, false);
        if (muxedUrl != null && probeStreamUrl(muxedUrl)) {
            return new StreamResult(title, muxedUrl, null, false);
        }

        String adaptiveVideo = pickPipedStream(videoStreams, true);
        String adaptiveAudio = pickPipedAacAudio(root.optJSONArray("audioStreams"));
        if (adaptiveVideo != null && adaptiveAudio != null
                && probeStreamUrl(adaptiveVideo) && probeStreamUrl(adaptiveAudio)) {
            return new StreamResult(title, adaptiveVideo, adaptiveAudio, false);
        }

        String hls = optStr(root, "hls", "");
        if (hls.startsWith("http") && probePlaylistUrl(hls)) {
            return new StreamResult(title, hls, null, true);
        }
        return null;
    }

    private String ensurePlayableUrl(String rawUrl, String invidiousBaseUrl) {
        if (rawUrl == null || !rawUrl.startsWith("http")) return null;
        if (probeStreamUrl(rawUrl)) {
            return rawUrl;
        }
        if (invidiousBaseUrl != null && !invidiousBaseUrl.isEmpty()) {
            try {
                Uri uri = Uri.parse(rawUrl);
                String host = uri.getHost();
                String path = uri.getEncodedPath();
                String query = uri.getEncodedQuery();
                if (host != null && path != null && query != null && !host.equals(Uri.parse(invidiousBaseUrl).getHost())) {
                    String proxied = invidiousBaseUrl + path + "?" + query + "&host=" + URLEncoder.encode(host, "UTF-8");
                    if (probeStreamUrl(proxied)) {
                        return proxied;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private boolean probeStreamUrl(String url) {
        return probeStreamUrl(fastMirrorClient, url);
    }

    static boolean probeStreamUrl(OkHttpClient http, String url) {
        if (http == null || url == null || !url.startsWith("http")) return false;
        long totalBytes = -1L;
        // Kiểm tra mở Range bytes=0- giống ExoPlayer để loại ngay luồng 403 PoToken/SABR
        Request openReq = new Request.Builder()
                .url(url)
                .header("User-Agent", STREAM_USER_AGENT)
                .header("Accept-Encoding", "identity")
                .header("Range", "bytes=0-")
                .build();
        try (Response resp = http.newCall(openReq).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                return false;
            }
            String contentRange = resp.header("Content-Range", "");
            if (contentRange != null) {
                int slash = contentRange.lastIndexOf('/');
                if (slash > 0 && slash + 1 < contentRange.length()) {
                    try {
                        totalBytes = Long.parseLong(contentRange.substring(slash + 1).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            if (totalBytes <= 0L) {
                totalBytes = resp.body().contentLength();
            }
            if (resp.body().byteStream().read() == -1) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }
        String midRange = null;
        if (totalBytes < 0L || totalBytes > 1_100_000L) {
            midRange = "bytes=1048576-1048577";
        } else if (totalBytes > 300_000L) {
            midRange = "bytes=262144-262145";
        }
        if (midRange != null) {
            Request midReq = new Request.Builder()
                    .url(url)
                    .header("User-Agent", STREAM_USER_AGENT)
                    .header("Accept-Encoding", "identity")
                    .header("Range", midRange)
                    .build();
            try (Response midResp = http.newCall(midReq).execute()) {
                return midResp.isSuccessful();
            } catch (Exception e) {
                return false;
            }
        }
        return true;
    }

    private boolean probePlaylistUrl(String url) {
        return probePlaylistUrl(fastMirrorClient, url);
    }

    static boolean probePlaylistUrl(OkHttpClient http, String url) {
        if (http == null || url == null || !url.startsWith("http")) return false;
        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", STREAM_USER_AGENT)
                .build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) return false;
            byte[] head = new byte[16];
            return resp.body().byteStream().read(head, 0, head.length) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String pickInvidiousMuxedMp4(JSONArray streams) {
        return pickMuxedMp4FromArray(streams, "type", true);
    }

    private String pickMuxedMp4FromArray(JSONArray streams, String typeKey, boolean qualityIsLabel) {
        if (streams == null) return null;
        String bestSd = null;
        int bestSdH = 0;
        String bestHd = null;
        int bestHdH = 0;
        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            String mime = optStr(s, typeKey, "").toLowerCase(Locale.ROOT);
            String url = optStr(s, "url", "");
            int height = qualityIsLabel
                    ? parseHeight(optStr(s, "qualityLabel", "360p"))
                    : s.optInt("height", 360);
            if (height <= 0) height = 360;
            if (!url.startsWith("http") || !mime.contains("mp4") || height > 720) continue;
            if (height <= 480 && height >= bestSdH) {
                bestSdH = height;
                bestSd = url;
            } else if (height > 480 && height >= bestHdH) {
                bestHdH = height;
                bestHd = url;
            }
        }
        return bestSd != null ? bestSd : bestHd;
    }

    private String pickInvidiousAdaptiveH264(JSONArray streams) {
        String bestSd = null;
        int bestSdHeight = 0;
        String bestHd = null;
        int bestHdHeight = 0;
        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            String type = optStr(s, "type", "").toLowerCase(Locale.ROOT);
            String url = optStr(s, "url", "");
            if (!url.startsWith("http") || !type.contains("video/mp4") || !type.contains("avc1")) {
                continue;
            }
            int height = parseHeight(optStr(s, "qualityLabel", ""));
            if (height <= 0 || height > 720) continue;
            if (height <= 480 && height >= bestSdHeight) {
                bestSdHeight = height;
                bestSd = url;
            } else if (height > 480 && height >= bestHdHeight) {
                bestHdHeight = height;
                bestHd = url;
            }
        }
        return bestSd != null ? bestSd : bestHd;
    }

    private String pickInvidiousAdaptiveAac(JSONArray streams) {
        String best = null;
        String fallback = null;
        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            String type = optStr(s, "type", "").toLowerCase(Locale.ROOT);
            String url = optStr(s, "url", "");
            if (!url.startsWith("http") || !type.contains("audio/mp4")) continue;
            if (type.contains("mp4a.40.2")) {
                best = url;
            } else if (fallback == null) {
                fallback = url;
            }
        }
        return best != null ? best : fallback;
    }

    private String pickPipedStream(JSONArray streams, boolean wantVideoOnly) {
        if (streams == null) return null;
        String chosenSd = null;
        int bestSd = 0;
        String chosenHd = null;
        int bestHd = 0;
        String fallback = null;

        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            boolean videoOnly = s.optBoolean("videoOnly", true);
            if (videoOnly != wantVideoOnly) continue;

            String mimeType = optStr(s, "mimeType", "").toLowerCase(Locale.ROOT);
            String codec = optStr(s, "codec", "").toLowerCase(Locale.ROOT);
            String format = optStr(s, "format", "").toLowerCase(Locale.ROOT);
            String quality = optStr(s, "quality", "");
            int height = s.optInt("height", 0);
            if (height <= 0) height = parseHeight(quality);
            String url = optStr(s, "url", "");

            if (!url.startsWith("http") || height > 720) continue;
            boolean isH264Mp4 = mimeType.contains("mp4") || codec.contains("avc") || format.contains("mpeg_4") || "mp4".equals(format);
            if (!isH264Mp4) continue;
            if (wantVideoOnly && !codec.isEmpty() && !codec.contains("avc")) continue;

            if (height > 0 && height <= 480 && height >= bestSd) {
                bestSd = height;
                chosenSd = url;
            } else if (height > 480 && height >= bestHd) {
                bestHd = height;
                chosenHd = url;
            } else if (fallback == null) {
                fallback = url;
            }
        }
        if (chosenSd != null) return chosenSd;
        if (chosenHd != null) return chosenHd;
        return fallback;
    }

    private String pickPipedAacAudio(JSONArray streams) {
        if (streams == null) return null;
        String fallback = null;
        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            String mimeType = optStr(s, "mimeType", "").toLowerCase(Locale.ROOT);
            String codec = optStr(s, "codec", "").toLowerCase(Locale.ROOT);
            String url = optStr(s, "url", "");
            if (!url.startsWith("http")) continue;
            if (mimeType.contains("mp4") || mimeType.contains("m4a") || codec.contains("mp4a")) {
                if (codec.contains("mp4a.40.2")) return url;
                if (fallback == null) fallback = url;
            }
        }
        return fallback;
    }

    private static final class ScoredUrl implements Comparable<ScoredUrl> {
        final int score;
        final String url;

        ScoredUrl(int score, String url) {
            this.score = score;
            this.url = url;
        }

        @Override
        public int compareTo(ScoredUrl o) {
            return o.score - this.score;
        }
    }

    private String pickFirstProbedUrl(List<ScoredUrl> candidates) {
        return pickFirstProbedUrl(candidates, 5);
    }

    private String pickFirstProbedUrl(List<ScoredUrl> candidates, int maxChecks) {
        if (candidates.isEmpty()) return null;
        Collections.sort(candidates);
        int limit = Math.min(candidates.size(), Math.max(1, maxChecks));
        for (int i = 0; i < limit; i++) {
            String url = candidates.get(i).url;
            if (probeStreamUrl(url)) {
                return url;
            }
        }
        return null;
    }

    private String generateNonce(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(CPN_ALPHABET.charAt(random.nextInt(CPN_ALPHABET.length())));
        }
        return sb.toString();
    }

    private static String appendQueryParam(String url, String key, String value) {
        if (url == null || url.isEmpty() || key == null || value == null) return url;
        if (url.contains("&" + key + "=") || url.contains("?" + key + "=")) return url;
        return url + (url.contains("?") ? "&" : "?") + key + "=" + value;
    }

    private JSONObject buildVisionOsContext(String visitorData) throws Exception {
        JSONObject clientObj = new JSONObject();
        clientObj.put("clientName", "VISIONOS");
        clientObj.put("clientVersion", "1.04");
        clientObj.put("deviceMake", "Apple");
        clientObj.put("deviceModel", "RealityDevice17,1");
        clientObj.put("osName", "visionOS");
        clientObj.put("osVersion", "26.6.0.23O770");
        clientObj.put("hl", "vi");
        clientObj.put("gl", "VN");
        clientObj.put("utcOffsetMinutes", 0);
        if (visitorData != null && !visitorData.isEmpty()) {
            clientObj.put("visitorData", visitorData);
        }

        JSONObject reqObj = new JSONObject();
        reqObj.put("internalExperimentFlags", new JSONArray());
        reqObj.put("useSsl", true);

        JSONObject userObj = new JSONObject();
        userObj.put("lockedSafetyMode", false);

        JSONObject ctx = new JSONObject();
        ctx.put("client", clientObj);
        ctx.put("request", reqObj);
        ctx.put("user", userObj);
        return ctx;
    }

    private synchronized String getOrFetchVisionOsVisitorData(boolean forceRefresh) throws Exception {
        long now = System.currentTimeMillis();
        if (!forceRefresh && cachedVisitorData != null && !cachedVisitorData.isEmpty()
                && (now - cachedVisitorAtMs) < VISITOR_TTL_MS) {
            return cachedVisitorData;
        }
        JSONObject payload = new JSONObject();
        payload.put("context", buildVisionOsContext(null));

        RequestBody body = RequestBody.create(
                MediaType.parse("application/json; charset=utf-8"),
                payload.toString()
        );
        Request request = new Request.Builder()
                .url(VISIONOS_VISITOR_URL)
                .header("User-Agent", VISIONOS_USER_AGENT)
                .header("X-Goog-Api-Format-Version", "2")
                .post(body)
                .build();

        try (Response response = fastMirrorClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new Exception("visitor HTTP " + response.code());
            }
            JSONObject root = new JSONObject(response.body().string());
            JSONObject rc = root.optJSONObject("responseContext");
            String vd = rc != null ? optStr(rc, "visitorData", "") : "";
            if (vd.isEmpty()) {
                throw new Exception("Thiếu visitorData");
            }
            cachedVisitorData = vd;
            cachedVisitorAtMs = now;
            return vd;
        }
    }

    private StreamResult resolveViaVisionOsClient(String videoId, int preferredMaxHeight, boolean audioOnlyMode, boolean retried) throws Exception {
        String visitorData = getOrFetchVisionOsVisitorData(retried);
        String cpn = generateNonce(16);
        String tParam = generateNonce(12);

        JSONObject payload = new JSONObject();
        payload.put("context", buildVisionOsContext(visitorData));
        payload.put("videoId", videoId);
        payload.put("cpn", cpn);
        payload.put("contentCheckOk", true);
        payload.put("racyCheckOk", true);

        RequestBody body = RequestBody.create(
                MediaType.parse("application/json; charset=utf-8"),
                payload.toString()
        );
        String url = VISIONOS_PLAYER_URL + "&t=" + tParam + "&id=" + videoId;
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", VISIONOS_USER_AGENT)
                .header("X-Goog-Api-Format-Version", "2")
                .post(body)
                .build();

        try (Response response = fastMirrorClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                if (!retried && (response.code() == 400 || response.code() == 403)) {
                    return resolveViaVisionOsClient(videoId, preferredMaxHeight, audioOnlyMode, true);
                }
                throw new Exception("HTTP " + response.code());
            }
            JSONObject root = new JSONObject(response.body().string());
            JSONObject playability = root.optJSONObject("playabilityStatus");
            String status = playability != null ? optStr(playability, "status", "") : "";
            if (!retried && !status.isEmpty() && !"OK".equalsIgnoreCase(status)
                    && root.optJSONObject("streamingData") == null) {
                return resolveViaVisionOsClient(videoId, preferredMaxHeight, audioOnlyMode, true);
            }
            return parseInnerTubePlayerResponse(root, cpn, preferredMaxHeight, audioOnlyMode);
        }
    }

    private String getOrFetchClientVisitorData(InnerTubeClient cfg, boolean forceRefresh) {
        long now = System.currentTimeMillis();
        synchronized (cachedClientVisitors) {
            if (!forceRefresh) {
                String cached = cachedClientVisitors.get(cfg.clientName);
                Long ts = cachedClientVisitorTimes.get(cfg.clientName);
                if (cached != null && !cached.isEmpty() && ts != null && (now - ts) < VISITOR_TTL_MS) {
                    return cached;
                }
            }
        }
        try {
            StringBuilder c = new StringBuilder();
            c.append("\"clientName\":\"").append(cfg.clientName).append("\",")
                    .append("\"clientVersion\":\"").append(cfg.clientVersion).append("\",")
                    .append("\"hl\":\"vi\",\"gl\":\"VN\"");
            if (cfg.extraClientJson != null && !cfg.extraClientJson.isEmpty()) {
                c.append(",").append(cfg.extraClientJson);
            }
            String payload = "{\"context\":{\"client\":{" + c + "}}}";
            RequestBody body = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), payload);
            Request req = new Request.Builder()
                    .url(VISIONOS_VISITOR_URL)
                    .header("User-Agent", cfg.userAgent)
                    .header("X-Goog-Api-Format-Version", "2")
                    .post(body)
                    .build();
            try (Response resp = fastMirrorClient.newCall(req).execute()) {
                if (resp.isSuccessful() && resp.body() != null) {
                    JSONObject root = new JSONObject(resp.body().string());
                    JSONObject rc = root.optJSONObject("responseContext");
                    String vd = rc != null ? optStr(rc, "visitorData", "") : "";
                    if (!vd.isEmpty()) {
                        synchronized (cachedClientVisitors) {
                            cachedClientVisitors.put(cfg.clientName, vd);
                            cachedClientVisitorTimes.put(cfg.clientName, now);
                        }
                        return vd;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private StreamResult resolveViaInnerTubeClient(InnerTubeClient cfg, String videoId, int preferredMaxHeight, boolean audioOnlyMode, boolean retried) throws Exception {
        String cpn = generateNonce(16);
        String visitorData = getOrFetchClientVisitorData(cfg, retried);

        StringBuilder clientObj = new StringBuilder();
        clientObj.append("\"clientName\":\"").append(cfg.clientName).append("\",")
                .append("\"clientVersion\":\"").append(cfg.clientVersion).append("\",")
                .append("\"hl\":\"vi\",\"gl\":\"VN\"");
        if (visitorData != null && !visitorData.isEmpty()) {
            clientObj.append(",\"visitorData\":\"").append(visitorData).append("\"");
        }
        if (cfg.extraClientJson != null && !cfg.extraClientJson.isEmpty()) {
            clientObj.append(",").append(cfg.extraClientJson);
        }

        String payload = "{"
                + "\"context\":{\"client\":{" + clientObj + "}},"
                + "\"videoId\":\"" + videoId + "\","
                + "\"cpn\":\"" + cpn + "\","
                + "\"contentCheckOk\":true,"
                + "\"racyCheckOk\":true"
                + "}";

        RequestBody body = RequestBody.create(
                MediaType.parse("application/json; charset=utf-8"),
                payload
        );

        String[] endpoints = new String[]{
                VISIONOS_PLAYER_URL,
                "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
        };
        int lastCode = 0;
        String lastReason = null;
        boolean sawPlayableNoWorkingStream = false;
        for (String ep : endpoints) {
            Request.Builder rb = new Request.Builder()
                    .url(ep)
                    .header("User-Agent", cfg.userAgent)
                    .header("X-YouTube-Client-Name", cfg.clientId)
                    .header("X-YouTube-Client-Version", cfg.clientVersion)
                    .header("X-Goog-Api-Format-Version", "2")
                    .post(body);
            if (visitorData != null && !visitorData.isEmpty()) {
                rb.header("X-Goog-Visitor-Id", visitorData);
            }
            try (Response response = fastMirrorClient.newCall(rb.build()).execute()) {
                lastCode = response.code();
                if (!response.isSuccessful() || response.body() == null) {
                    continue;
                }
                JSONObject root = new JSONObject(response.body().string());
                if (root.optJSONObject("streamingData") == null) {
                    JSONObject playability = root.optJSONObject("playabilityStatus");
                    String rsn = playability != null ? optStr(playability, "reason", "") : "";
                    if (!rsn.isEmpty()) lastReason = rsn;
                    continue;
                }
                try {
                    StreamResult parsed = parseInnerTubePlayerResponse(root, cpn, preferredMaxHeight, audioOnlyMode);
                    if (parsed != null) {
                        return parsed;
                    }
                    sawPlayableNoWorkingStream = true;
                    break;
                } catch (Exception e) {
                    if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                        lastReason = e.getMessage();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (!retried && !sawPlayableNoWorkingStream) {
            return resolveViaInnerTubeClient(cfg, videoId, preferredMaxHeight, audioOnlyMode, true);
        }
        if (lastReason != null && !lastReason.isEmpty()) {
            throw new Exception(lastReason);
        }
        if (sawPlayableNoWorkingStream) {
            return null;
        }
        throw new Exception("HTTP " + lastCode);
    }

    private StreamResult parseInnerTubePlayerResponse(JSONObject root, String cpn, int preferredMaxHeight, boolean audioOnlyMode) throws Exception {
        JSONObject videoDetails = root.optJSONObject("videoDetails");
        String title = videoDetails != null ? optStr(videoDetails, "title", "YouTube Video") : "YouTube Video";

        JSONObject streamingData = root.optJSONObject("streamingData");
        if (streamingData == null) {
            JSONObject playability = root.optJSONObject("playabilityStatus");
            String reason = playability != null ? optStr(playability, "reason", "") : "";
            if (!reason.isEmpty()) {
                throw new Exception(reason);
            }
            return null;
        }

        int maxSelectableHeight = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP ? 1080 : 720;
        String rawHls = appendQueryParam(optStr(streamingData, "hlsManifestUrl", ""), "cpn", cpn);
        String hlsFallback = rawHls.startsWith("http") ? rawHls : null;

        List<ScoredUrl> audioCandidates = new ArrayList<>();
        Map<Integer, QualityOption> byHeight = audioOnlyMode ? null : new LinkedHashMap<>();
        Map<Integer, Integer> bestCompatByHeight = audioOnlyMode ? null : new LinkedHashMap<>();

        JSONArray adaptive = streamingData.optJSONArray("adaptiveFormats");
        if (adaptive != null) {
            for (int i = 0; i < adaptive.length(); i++) {
                JSONObject f = adaptive.optJSONObject(i);
                if (f == null) continue;
                String mime = optStr(f, "mimeType", "").toLowerCase(Locale.ROOT);
                String rawUrl = optStr(f, "url", "");
                if (!rawUrl.startsWith("http")) continue;
                String url = appendQueryParam(rawUrl, "cpn", cpn);

                if (!audioOnlyMode && mime.contains("video/mp4") && mime.contains("avc1")) {
                    int h = f.optInt("height", 0);
                    int br = f.optInt("bitrate", 0);
                    if (h >= 144 && h <= maxSelectableHeight) {
                        int fps = f.optInt("fps", 30);
                        int compat = (fps <= 32 ? 200 : 0)
                                + (mime.contains("avc1.42") ? 100 : (mime.contains("avc1.4d") ? 50 : 0));
                        QualityOption existing = byHeight.get(h);
                        Integer prevCompat = bestCompatByHeight.get(h);
                        int oldCompat = prevCompat != null ? prevCompat : -1;
                        if (existing == null || compat > oldCompat || (compat == oldCompat && br > existing.bitrate)) {
                            byHeight.put(h, new QualityOption(h, br, h + "p", url));
                            bestCompatByHeight.put(h, compat);
                        }
                    }
                } else if (mime.contains("audio/mp4")) {
                    int channels = f.optInt("audioChannels", 2);
                    if (channels > 2) continue;
                    int score = 0;
                    JSONObject track = f.optJSONObject("audioTrack");
                    if (track != null) {
                        if (track.optBoolean("audioIsDefault", false)) score += 1000;
                        if (!track.optBoolean("isAutoDubbed", false)) score += 500;
                    } else {
                        score += 400;
                    }
                    if (!f.optBoolean("isDrc", false)) score += 100;
                    if (mime.contains("mp4a.40.2")) score += 200;
                    else if (mime.contains("mp4a.40.5")) score -= 100;
                    audioCandidates.add(new ScoredUrl(score, url));
                }
            }
        }

        String bestMuxed = appendQueryParam(pickMuxedMp4FromArray(streamingData.optJSONArray("formats"), "mimeType", false), "cpn", cpn);
        if (audioOnlyMode) {
            // Ưu tiên adaptive AAC audio trước (VISIONOS nhẹ ~2-7MB 206); fallback muxed itag=18 (ANDROID) rồi HLS
            if (!audioCandidates.isEmpty()) {
                String aUrl = pickFirstProbedUrl(audioCandidates, 2);
                if (aUrl != null) {
                    return new StreamResult(title, aUrl, aUrl, false, Collections.<QualityOption>emptyList(), hlsFallback);
                }
            }
            if (bestMuxed != null && probeStreamUrl(bestMuxed)) {
                return new StreamResult(title, bestMuxed, null, false, Collections.<QualityOption>emptyList(), hlsFallback);
            }
            if (hlsFallback != null && probePlaylistUrl(hlsFallback)) {
                return new StreamResult(title, hlsFallback, null, true, Collections.<QualityOption>emptyList(), hlsFallback);
            }
            return null;
        }

        if (!audioCandidates.isEmpty()) {
            String aUrl = pickFirstProbedUrl(audioCandidates, 5);
            if (aUrl != null) {
                List<QualityOption> sortedQualities = new ArrayList<>(byHeight.values());
                Collections.sort(sortedQualities, new Comparator<QualityOption>() {
                    @Override
                    public int compare(QualityOption a, QualityOption b) {
                        return a.height < b.height ? -1 : (a.height == b.height ? 0 : 1);
                    }
                });
                if (sortedQualities.isEmpty()) {
                    return new StreamResult(title, aUrl, aUrl, false, sortedQualities, hlsFallback);
                }

                int cap = preferredMaxHeight > 0 ? preferredMaxHeight : 480;
                QualityOption initial = null;
                for (QualityOption q : sortedQualities) {
                    if (q.height <= cap) initial = q;
                }
                if (initial == null) initial = sortedQualities.get(0);

                if (probeStreamUrl(initial.videoUrl)) {
                    return new StreamResult(title, initial.videoUrl, aUrl, false, sortedQualities, hlsFallback);
                }
                for (int i = sortedQualities.size() - 1; i >= 0; i--) {
                    QualityOption alt = sortedQualities.get(i);
                    if (alt != initial && probeStreamUrl(alt.videoUrl)) {
                        return new StreamResult(title, alt.videoUrl, aUrl, false, sortedQualities, hlsFallback);
                    }
                }
            }
        }

        if (bestMuxed != null && probeStreamUrl(bestMuxed)) {
            return new StreamResult(title, bestMuxed, null, false, Collections.<QualityOption>emptyList(), hlsFallback);
        }

        if (hlsFallback != null && probePlaylistUrl(hlsFallback)) {
            return new StreamResult(title, hlsFallback, null, true, Collections.<QualityOption>emptyList(), hlsFallback);
        }
        return null;
    }

    private String httpGet(String url) throws Exception {
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build();
        try (Response response = fastMirrorClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new Exception("HTTP " + response.code());
            }
            return response.body().string();
        }
    }

    private static int parseHeight(String label) {
        if (label == null) return 0;
        Matcher m = Pattern.compile("(\\d{3,4})p").matcher(label.toLowerCase(Locale.ROOT));
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (Exception ignored) {
            }
        }
        String digits = label.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private static String formatDuration(int seconds) {
        if (seconds <= 0) return "";
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        if (h > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    private static String optStr(JSONObject obj, String key, String fallback) {
        if (obj == null || obj.isNull(key)) {
            return fallback;
        }
        String val = obj.optString(key, fallback);
        return (val == null || "null".equals(val)) ? fallback : val;
    }

    private static String shorten(String msg) {
        if (msg == null || msg.isEmpty()) return "Lỗi mạng";
        return msg.length() > 60 ? msg.substring(0, 60) + "..." : msg;
    }

    private void postSearchSuccess(SearchCallback cb, List<SearchItem> items) {
        mainHandler.post(() -> cb.onSuccess(items));
    }

    private void postSearchError(SearchCallback cb, String msg) {
        mainHandler.post(() -> cb.onError(msg));
    }

    private void postResolveSuccess(ResolveCallback cb, StreamResult res) {
        mainHandler.post(() -> cb.onSuccess(res));
    }

    private void postResolveError(ResolveCallback cb, String msg) {
        mainHandler.post(() -> cb.onError(msg));
    }

    public void shutdown() {
        executor.shutdownNow();
        resolveExecutor.shutdownNow();
        suggestExecutor.shutdownNow();
    }
}
