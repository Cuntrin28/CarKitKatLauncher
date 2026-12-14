package com.car.kitkatlauncher;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Self-contained Vietnamese navigation voice engine (API 16+).
 * Fetches & caches Google Vietnamese female MP3 prompts via OkHttp + plays via MediaPlayer
 * with smooth music ducking, falling back to on-device Vietnamese TextToSpeech or soft chime
 * so stripped ROMs (AC8227 Android 4.2.2, BlueStacks) always speak clearly.
 */
public final class VoiceNavigator {

    public interface DuckListener {
        void onVoiceSpeakingChanged(boolean speaking);
    }

    private static final int MAX_CACHED_CLIPS = 200;
    private static final String TTS_URL_PRIMARY =
            "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=vi&q=";
    private static final String TTS_URL_FALLBACK =
            "https://translate.googleapis.com/translate_tts?ie=UTF-8&client=gtx&tl=vi&q=";

    private static final Pattern PAT_QL = Pattern.compile("(?<![\\p{L}\\p{N}])QL\\.?\\s*(\\d+[A-Za-z]?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_DT = Pattern.compile("(?<![\\p{L}\\p{N}])ĐT\\.?\\s*(\\d+[A-Za-z]?)\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern PAT_TL = Pattern.compile("(?<![\\p{L}\\p{N}])TL\\.?\\s*(\\d+[A-Za-z]?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_CT = Pattern.compile("(?<![\\p{L}\\p{N}])CT\\.?\\s*(\\d+)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_ROUNDABOUT_EXIT = Pattern.compile("lối(?: ra)? thứ\\s+(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern PAT_METERS = Pattern.compile("(\\d+)\\s*mét", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_KM_TENTH = Pattern.compile("(\\d+)\\s*phẩy\\s*(\\d+)\\s*ki lô mét", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAT_KM = Pattern.compile("(\\d+)\\s*ki lô mét", Pattern.CASE_INSENSITIVE);
    private static final int[] BUNDLED_METER_STEPS = new int[]{
            10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 120, 150, 200, 250, 300, 350, 400, 500, 600, 700, 800, 900
    };

    private final Context appContext;
    private final OkHttpClient httpClient;
    private final OkHttpClient fastTtsClient;
    private final DuckListener duckListener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService voiceExecutor = Executors.newSingleThreadExecutor();
    private final File cacheDir;
    private final AudioManager audioManager;
    private Object navFocusRequestObj;
    private volatile boolean navDuckFocusHeld = false;
    private final AudioManager.OnAudioFocusChangeListener navFocusListener = focusChange -> {};

    private MediaPlayer activePlayer;
    private TextToSpeech localTts;
    private boolean localTtsReady = false;
    private boolean localTtsSupportsVi = false;
    private volatile boolean isSpeaking = false;
    private volatile String pendingPhrase = null;
    private volatile long speakSeq = 0L;
    private volatile boolean shuttingDown = false;

    public VoiceNavigator(Context context, OkHttpClient client, DuckListener duckListener) {
        this.appContext = context.getApplicationContext();
        this.httpClient = client;
        this.fastTtsClient = client != null ? NetHealthChecker.deriveFastClient(client, 1800L, 2600L) : null;
        this.duckListener = duckListener;
        this.audioManager = (AudioManager) this.appContext.getSystemService(Context.AUDIO_SERVICE);
        this.cacheDir = new File(appContext.getCacheDir(), "voice_vi");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
    }

    public void prewarm() {
        ensureLocalTtsInitialized();
    }

    /**
     * Pre-downloads MP3 turn prompts for the active route while online so crisp female voice
     * still works seamlessly if the vehicle enters dead-zone offline areas mid-trip.
     */
    public void prefetchRoutePrompts(final RouteResolver.RouteData route) {
        if (shuttingDown || route == null || route.steps == null || route.steps.isEmpty()) return;
        if (httpClient == null || !NetHealthChecker.shouldAttemptOnline(appContext)) return;

        final Set<String> uniquePhrases = new LinkedHashSet<>();
        for (int i = 0; i < route.steps.size() && uniquePhrases.size() < 16; i++) {
            RouteResolver.RouteStep st = route.steps.get(i);
            if (!isActionableVoiceStep(st)) continue;
            RouteResolver.RouteStep follow = (i + 1 < route.steps.size()) ? route.steps.get(i + 1) : null;
            String imm = normalizeVietnameseSpeech(buildDecisiveTurnPrompt(st, follow, 0.0, true, route.destName));
            if (!imm.isEmpty()) uniquePhrases.add(imm);
            String warn = normalizeVietnameseSpeech(buildDecisiveTurnPrompt(st, follow, 250.0, false, route.destName));
            if (!warn.isEmpty() && uniquePhrases.size() < 16) uniquePhrases.add(warn);
        }
        if (uniquePhrases.isEmpty()) return;

        voiceExecutor.execute(() -> {
            for (String p : uniquePhrases) {
                if (shuttingDown || !NetHealthChecker.shouldAttemptOnline(appContext)) break;
                resolveCachedOrDownloadMp3(p);
            }
        });
    }

    public void speak(String rawVietnameseText) {
        if (shuttingDown || rawVietnameseText == null || rawVietnameseText.trim().isEmpty()) return;
        final String clean = normalizeVietnameseSpeech(rawVietnameseText);
        if (clean.isEmpty()) return;
        speakNormalized(clean, false);
    }

    public void speakImmediate(String rawVietnameseText) {
        if (shuttingDown || rawVietnameseText == null || rawVietnameseText.trim().isEmpty()) return;
        final String clean = normalizeVietnameseSpeech(rawVietnameseText);
        if (clean.isEmpty()) return;
        pendingPhrase = null;
        speakNormalized(clean, true);
    }

    private void speakNormalized(final String clean, boolean interruptCurrent) {
        if (!interruptCurrent && isSpeaking) {
            pendingPhrase = clean;
            return;
        }
        isSpeaking = true;
        final long seq = ++speakSeq;
        if (interruptCurrent) {
            mainHandler.post(this::stopMediaPlayerOnly);
        }

        voiceExecutor.execute(() -> {
            if (shuttingDown || seq != speakSeq) return;
            File mp3 = resolveCachedOrDownloadMp3(clean);
            if (shuttingDown || seq != speakSeq) return;

            if (mp3 != null && mp3.exists() && mp3.length() > 512L) {
                Log.i("CarVoiceNav", "Play cached/net MP3: " + clean);
                mainHandler.post(() -> playMp3File(mp3, clean, seq));
            } else {
                List<String> offlineClips = buildOfflineAssetClipSequence(clean);
                if (!offlineClips.isEmpty()) {
                    Log.i("CarVoiceNav", "Play offline voice pack " + offlineClips + ": " + clean);
                    mainHandler.post(() -> playAssetClipChain(offlineClips, 0, clean, seq));
                } else {
                    Log.i("CarVoiceNav", "Play local TTS fallback: " + clean);
                    mainHandler.post(() -> speakViaFallback(clean, seq));
                }
            }
        });
    }

    private void onUtteranceFinished(long seq) {
        if (seq != speakSeq) return;
        isSpeaking = false;
        String next = pendingPhrase;
        pendingPhrase = null;
        if (next != null && !shuttingDown) {
            speakNormalized(next, false);
        } else {
            notifyDuck(false);
        }
    }

    public void stop() {
        ++speakSeq;
        pendingPhrase = null;
        isSpeaking = false;
        mainHandler.post(() -> {
            stopMediaPlayerOnly();
            if (localTts != null) {
                try {
                    localTts.stop();
                } catch (Exception ignored) {
                }
            }
            notifyDuck(false);
        });
    }

    public void shutdown() {
        shuttingDown = true;
        ++speakSeq;
        voiceExecutor.shutdownNow();
        mainHandler.post(() -> {
            stopMediaPlayerOnly();
            if (localTts != null) {
                try {
                    localTts.stop();
                    localTts.shutdown();
                } catch (Exception ignored) {
                }
                localTts = null;
            }
            notifyDuck(false);
        });
    }

    private File resolveCachedOrDownloadMp3(String phrase) {
        String key = sha1Hex(phrase);
        File target = new File(cacheDir, key + ".mp3");
        if (target.exists() && target.length() > 512L) {
            target.setLastModified(System.currentTimeMillis());
            return target;
        }
        OkHttpClient netClient = fastTtsClient != null ? fastTtsClient : httpClient;
        if (netClient == null || !NetHealthChecker.shouldAttemptOnline(appContext)) return null;

        String[] bases = new String[]{TTS_URL_PRIMARY, TTS_URL_FALLBACK};
        for (String base : bases) {
            try {
                String encoded = URLEncoder.encode(phrase, "UTF-8");
                Request req = new Request.Builder()
                        .url(base + encoded)
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 9) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                        .header("Referer", "https://translate.google.com/")
                        .build();
                try (Response resp = netClient.newCall(req).execute()) {
                    if (!resp.isSuccessful()) continue;
                    ResponseBody body = resp.body();
                    if (body == null) continue;
                    byte[] bytes = body.bytes();
                    if (bytes.length < 512) continue;

                    File tmp = new File(cacheDir, key + ".tmp");
                    try (FileOutputStream fos = new FileOutputStream(tmp)) {
                        fos.write(bytes);
                    }
                    if (target.exists()) target.delete();
                    if (tmp.renameTo(target)) {
                        NetHealthChecker.markOnlineSuccess();
                        trimCacheIfNeeded();
                        return target;
                    }
                }
            } catch (Exception e) {
                if (NetHealthChecker.isLikelyConnectivityFailure(e)) {
                    NetHealthChecker.markOfflineTemporarily(NetHealthChecker.OFFLINE_COOLDOWN_MS);
                    break;
                }
            }
        }
        return null;
    }

    private void trimCacheIfNeeded() {
        File[] files = cacheDir.listFiles();
        if (files == null || files.length <= MAX_CACHED_CLIPS) return;
        Arrays.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(a.lastModified(), b.lastModified());
            }
        });
        int toDelete = files.length - MAX_CACHED_CLIPS;
        for (int i = 0; i < toDelete; i++) {
            files[i].delete();
        }
    }

    private void playMp3File(File mp3, String phrase, long seq) {
        if (shuttingDown || seq != speakSeq) return;
        stopMediaPlayerOnly();
        try {
            final MediaPlayer mp = new MediaPlayer();
            configureMediaStreamAttributes(mp);
            mp.setDataSource(mp3.getAbsolutePath());
            startPreparedPlayer(mp, phrase, seq, () -> onUtteranceFinished(seq), () -> speakViaFallback(phrase, seq));
        } catch (Exception e) {
            stopMediaPlayerOnly();
            speakViaFallback(phrase, seq);
        }
    }

    private void playAssetClipChain(
            final List<String> clips, final int clipIdx, final String phrase, final long seq) {
        if (shuttingDown || seq != speakSeq) return;
        if (clipIdx >= clips.size()) {
            onUtteranceFinished(seq);
            return;
        }
        stopMediaPlayerOnly();
        String clipName = clips.get(clipIdx);
        try {
            final MediaPlayer mp = new MediaPlayer();
            configureMediaStreamAttributes(mp);
            File extracted = ensureAssetExtractedToCache(clipName);
            if (extracted != null && extracted.isFile()) {
                mp.setDataSource(extracted.getAbsolutePath());
            } else {
                AssetFileDescriptor afd = appContext.getAssets().openFd("voice_vi/" + clipName);
                try {
                    mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                } finally {
                    try {
                        afd.close();
                    } catch (Exception ignored) {
                    }
                }
            }
            startPreparedPlayer(
                    mp,
                    phrase + " [" + clipName + "]",
                    seq,
                    () -> {
                        if (clipIdx + 1 < clips.size() && seq == speakSeq && !shuttingDown) {
                            playAssetClipChain(clips, clipIdx + 1, phrase, seq);
                        } else {
                            onUtteranceFinished(seq);
                        }
                    },
                    () -> speakViaFallback(phrase, seq));
        } catch (Exception e) {
            stopMediaPlayerOnly();
            speakViaFallback(phrase, seq);
        }
    }

    private File ensureAssetExtractedToCache(String clipName) {
        File out = new File(cacheDir, "pack_" + clipName);
        if (out.isFile() && out.length() > 512L) return out;
        try (InputStream is = appContext.getAssets().open("voice_vi/" + clipName);
             FileOutputStream fos = new FileOutputStream(out)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) fos.write(buf, 0, n);
            fos.flush();
            return out.length() > 512L ? out : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static void configureMediaStreamAttributes(MediaPlayer mp) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
        } else {
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
        }
    }

    private void startPreparedPlayer(
            final MediaPlayer mp,
            final String logLabel,
            final long seq,
            final Runnable onCompleted,
            final Runnable onErrorFallback) {
        activePlayer = mp;
        mp.setVolume(1.0f, 1.0f);
        mp.setOnPreparedListener(player -> {
            if (shuttingDown || seq != speakSeq) {
                releasePlayerSafely(player);
                return;
            }
            notifyDuck(true);
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        PlaybackParams params = player.getPlaybackParams();
                        if (params != null) {
                            params.setSpeed(1.06f);
                            params.setPitch(1.0f);
                            player.setPlaybackParams(params);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                Log.i("CarVoiceNav", "Speaking audio: " + logLabel);
                if (!player.isPlaying()) {
                    player.start();
                }
            } catch (Exception e) {
                releasePlayerSafely(player);
                if (activePlayer == player) activePlayer = null;
                onCompleted.run();
            }
        });
        mp.setOnCompletionListener(player -> {
            releasePlayerSafely(player);
            if (activePlayer == player) activePlayer = null;
            onCompleted.run();
        });
        mp.setOnErrorListener((player, what, extra) -> {
            Log.w("CarVoiceNav", "MediaPlayer error " + what + "/" + extra);
            releasePlayerSafely(player);
            if (activePlayer == player) activePlayer = null;
            onErrorFallback.run();
            return true;
        });
        mp.prepareAsync();
    }

    private void speakViaFallback(String phrase, long seq) {
        if (shuttingDown || seq != speakSeq) return;
        ensureLocalTtsInitialized();
        if (localTtsReady && localTts != null && localTtsSupportsVi) {
            notifyDuck(true);
            String uttId = "nav_" + seq;
            try {
                if (Build.VERSION.SDK_INT >= 21) {
                    Bundle params = new Bundle();
                    params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
                    localTts.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, uttId);
                } else {
                    HashMap<String, String> params = new HashMap<>();
                    params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uttId);
                    localTts.speak(phrase, TextToSpeech.QUEUE_FLUSH, params);
                }
            } catch (Exception ignored) {
            }
            mainHandler.postDelayed(() -> {
                if (seq == speakSeq && isSpeaking) {
                    onUtteranceFinished(seq);
                }
            }, 6200L);
            return;
        }
        // Device offline + lacks Vietnamese TTS pack: soft alert chime so turn is still audible
        try {
            ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 180);
            mainHandler.postDelayed(tg::release, 350L);
        } catch (Exception ignored) {
        }
        onUtteranceFinished(seq);
    }

    private void handleLocalTtsEnded(String utteranceId) {
        if (utteranceId == null || !utteranceId.startsWith("nav_")) return;
        try {
            final long seq = Long.parseLong(utteranceId.substring(4));
            mainHandler.post(() -> onUtteranceFinished(seq));
        } catch (NumberFormatException ignored) {
        }
    }

    private void ensureLocalTtsInitialized() {
        if (localTts != null) return;
        try {
            localTts = new TextToSpeech(appContext, status -> {
                localTtsReady = (status == TextToSpeech.SUCCESS);
                if (localTtsReady && localTts != null) {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            localTts.setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build());
                        }
                        int res = localTts.setLanguage(new Locale("vi", "VN"));
                        localTtsSupportsVi = (res != TextToSpeech.LANG_MISSING_DATA
                                && res != TextToSpeech.LANG_NOT_SUPPORTED);
                        if (localTtsSupportsVi) {
                            selectBestLocalVietnameseVoice(localTts);
                            localTts.setSpeechRate(1.06f);
                            localTts.setPitch(1.0f);
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH_MR1) {
                            localTts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                                @Override public void onStart(String utteranceId) {}
                                @Override public void onDone(String utteranceId) {
                                    handleLocalTtsEnded(utteranceId);
                                }
                                @Override public void onError(String utteranceId) {
                                    handleLocalTtsEnded(utteranceId);
                                }
                            });
                        }
                    } catch (Exception ignored) {
                        localTtsSupportsVi = false;
                    }
                }
            });
        } catch (Exception ignored) {
        }
    }

    private static void selectBestLocalVietnameseVoice(TextToSpeech tts) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || tts == null) return;
        try {
            Set<Voice> voices = tts.getVoices();
            if (voices == null || voices.isEmpty()) return;
            Voice bestOffline = null;
            Voice bestAny = null;
            for (Voice v : voices) {
                if (v == null || v.getLocale() == null) continue;
                String lang = v.getLocale().getLanguage();
                if (!"vi".equalsIgnoreCase(lang) && !"vie".equalsIgnoreCase(lang)) continue;
                if (bestAny == null || v.getQuality() > bestAny.getQuality()) {
                    bestAny = v;
                }
                if (!v.isNetworkConnectionRequired()
                        && (bestOffline == null || v.getQuality() > bestOffline.getQuality())) {
                    bestOffline = v;
                }
            }
            Voice chosen = bestOffline != null ? bestOffline : bestAny;
            if (chosen != null) {
                tts.setVoice(chosen);
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopMediaPlayerOnly() {
        if (activePlayer != null) {
            releasePlayerSafely(activePlayer);
            activePlayer = null;
        }
    }

    private void releasePlayerSafely(MediaPlayer mp) {
        if (mp == null) return;
        try {
            if (mp.isPlaying()) mp.stop();
        } catch (Exception ignored) {
        }
        try {
            mp.reset();
        } catch (Exception ignored) {
        }
        try {
            mp.release();
        } catch (Exception ignored) {
        }
    }

    private void notifyDuck(boolean duck) {
        if (duck) {
            acquireNavDuckAudioFocus();
        } else {
            abandonNavDuckAudioFocus();
        }
        if (duckListener != null) {
            duckListener.onVoiceSpeakingChanged(duck);
        }
    }

    @SuppressWarnings("deprecation")
    private void acquireNavDuckAudioFocus() {
        if (audioManager == null || navDuckFocusHeld) return;
        try {
            int res;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioAttributes navAttrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build();
                AudioFocusRequest req = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(navAttrs)
                        .setWillPauseWhenDucked(false)
                        .setAcceptsDelayedFocusGain(false)
                        .setOnAudioFocusChangeListener(navFocusListener, mainHandler)
                        .build();
                navFocusRequestObj = req;
                res = audioManager.requestAudioFocus(req);
            } else {
                res = audioManager.requestAudioFocus(
                        navFocusListener,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
            }
            navDuckFocusHeld = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED);
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private void abandonNavDuckAudioFocus() {
        if (audioManager == null || !navDuckFocusHeld) return;
        navDuckFocusHeld = false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && navFocusRequestObj instanceof AudioFocusRequest) {
                audioManager.abandonAudioFocusRequest((AudioFocusRequest) navFocusRequestObj);
                navFocusRequestObj = null;
            } else {
                audioManager.abandonAudioFocus(navFocusListener);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Filters out non-maneuver prompts ("Xuất phát", "Đi thẳng", generic pass-throughs)
     * so voice guidance only speaks meaningful turns, roundabouts, merges, and arrivals.
     */
    public static boolean isActionableVoiceStep(RouteResolver.RouteStep step) {
        if (step == null) return false;
        if (step.instructionVi != null && step.instructionVi.startsWith("Đi qua:")) return false;
        String t = step.maneuverType != null ? step.maneuverType.toLowerCase(Locale.US) : "";
        String m = step.modifier != null ? step.modifier.toLowerCase(Locale.US) : "";
        if ("depart".equals(t)) return false;
        if ("arrive".equals(t) || "roundabout".equals(t) || "rotary".equals(t) || "uturn".equals(m)) {
            return true;
        }
        if ("continue".equals(t) && (m.isEmpty() || "straight".equals(m))) {
            return false;
        }
        if ("turn".equals(t) || "fork".equals(t) || "off ramp".equals(t) || "merge".equals(t) || "end of road".equals(t)) {
            if (m.isEmpty() || "straight".equals(m)) {
                return false;
            }
            return true;
        }
        String low = step.instructionVi != null ? step.instructionVi.toLowerCase(Locale.ROOT) : "";
        return !low.isEmpty() && !low.startsWith("đi thẳng") && !low.startsWith("xuất phát");
    }

    public static int findNextActionableStepIndex(List<RouteResolver.RouteStep> steps, int fromIdx) {
        if (steps == null || steps.isEmpty()) return -1;
        int start = Math.max(0, fromIdx);
        for (int i = start; i < steps.size(); i++) {
            if (isActionableVoiceStep(steps.get(i))) {
                return i;
            }
        }
        return -1;
    }

    public static String formatVoiceDistance(double meters) {
        if (meters >= 10000.0) {
            return Math.round(meters / 1000.0) + " ki lô mét";
        }
        if (meters >= 1000.0) {
            long tenths = Math.round(meters / 100.0);
            long whole = tenths / 10L;
            long dec = tenths % 10L;
            return dec == 0L ? (whole + " ki lô mét") : (whole + " phẩy " + dec + " ki lô mét");
        }
        if (meters >= 150.0) {
            int rounded = ((int) Math.round(meters / 50.0)) * 50;
            return rounded + " mét";
        }
        int m = Math.max(10, ((int) Math.round(meters / 10.0)) * 10);
        return m + " mét";
    }

    public static String buildDecisiveTurnPrompt(
            RouteResolver.RouteStep step,
            RouteResolver.RouteStep followStep,
            double distToStepM,
            boolean immediatePhase,
            String destName) {
        if (step == null) return "";
        String t = step.maneuverType != null ? step.maneuverType.toLowerCase(Locale.US) : "";
        String m = step.modifier != null ? step.modifier.toLowerCase(Locale.US) : "";
        if ("arrive".equals(t)) {
            String shortDest = (destName != null) ? destName.trim() : "";
            boolean goodDest = !shortDest.isEmpty() && shortDest.length() <= 28
                    && !shortDest.equalsIgnoreCase("Đích")
                    && !shortDest.equalsIgnoreCase("Điểm đến")
                    && !shortDest.equalsIgnoreCase("Điểm ghim Google Maps")
                    && !shortDest.equalsIgnoreCase("Điểm ghim Apple Maps");
            if (immediatePhase || distToStepM <= 45.0) {
                return goodDest ? ("Đã đến " + shortDest + "!") : "Đã đến điểm đích!";
            }
            return "Phía trước " + formatVoiceDistance(distToStepM) + ", sắp đến nơi.";
        }

        String street = step.streetName != null ? expandVietnameseRoadAbbreviations(step.streetName.trim()) : "";
        if ("roundabout".equals(t) || "rotary".equals(t)) {
            String exitClause = extractRoundaboutExitClause(step.instructionVi);
            String streetClause = !street.isEmpty() ? (" vào " + street) : "";
            if (immediatePhase) {
                return "Vào vòng xuyến"
                        + (exitClause.isEmpty() ? "" : ", " + exitClause)
                        + streetClause + ".";
            }
            return "Phía trước " + formatVoiceDistance(distToStepM)
                    + ", vào vòng xuyến"
                    + (exitClause.isEmpty() ? "" : ", " + exitClause)
                    + streetClause + ".";
        }

        String verb = extractCrispTurnVerb(t, m);
        String streetClause = (!street.isEmpty() && !"uturn".equals(m)) ? ("vào " + street) : "";
        if (immediatePhase) {
            StringBuilder sb = new StringBuilder();
            sb.append(capitalizeFirst(verb));
            if (!streetClause.isEmpty()) {
                sb.append(" ").append(streetClause);
            }
            if (followStep != null && step.distanceMeters > 1.0 && step.distanceMeters <= 95.0
                    && isActionableVoiceStep(followStep)
                    && !"arrive".equalsIgnoreCase(followStep.maneuverType)) {
                String nextVerb = extractCrispTurnVerb(
                        followStep.maneuverType != null ? followStep.maneuverType.toLowerCase(Locale.US) : "",
                        followStep.modifier != null ? followStep.modifier.toLowerCase(Locale.US) : "");
                sb.append(", rồi ").append(nextVerb);
            }
            sb.append(".");
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder("Phía trước ")
                .append(formatVoiceDistance(distToStepM))
                .append(", ")
                .append(verb);
        if (!streetClause.isEmpty()) {
            sb.append(" ").append(streetClause);
        }
        sb.append(".");
        return sb.toString();
    }

    private static String extractRoundaboutExitClause(String instr) {
        if (instr == null || instr.isEmpty()) return "";
        java.util.regex.Matcher mat = PAT_ROUNDABOUT_EXIT.matcher(instr);
        if (mat.find()) {
            return "ra lối thứ " + mat.group(1);
        }
        return "";
    }

    private static String extractCrispTurnVerb(String typeLow, String modLow) {
        if ("uturn".equals(modLow)) return "quay đầu";
        if ("roundabout".equals(typeLow) || "rotary".equals(typeLow)) return "vào vòng xuyến";
        if ("off ramp".equals(typeLow) || "fork".equals(typeLow)) {
            if ("left".equals(modLow)) return "rẽ nhánh trái";
            if ("right".equals(modLow)) return "rẽ nhánh phải";
            if ("slight left".equals(modLow)) return "chếch làn trái";
            if ("slight right".equals(modLow)) return "chếch làn phải";
        }
        if ("merge".equals(typeLow)) {
            if (modLow.contains("right")) return "nhập làn phải";
            if (modLow.contains("left")) return "nhập làn trái";
            return "nhập làn";
        }
        if ("sharp right".equals(modLow)) return "quặt phải";
        if ("right".equals(modLow)) return "rẽ phải";
        if ("slight right".equals(modLow)) return "chếch phải";
        if ("sharp left".equals(modLow)) return "quặt trái";
        if ("left".equals(modLow)) return "rẽ trái";
        if ("slight left".equals(modLow)) return "chếch trái";
        return "đi thẳng";
    }

    private static String capitalizeFirst(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /**
     * Decomposes normalized Vietnamese navigation phrases into our bundled offline MP3 voice pack
     * inside assets/voice_vi/ so stripped ROMs (Android 4.2.2, BlueStacks) always speak clearly offline.
     */
    public static List<String> buildOfflineAssetClipSequence(String normalizedPhrase) {
        List<String> clips = new ArrayList<>();
        if (normalizedPhrase == null || normalizedPhrase.trim().isEmpty()) return clips;
        String low = normalizedPhrase.toLowerCase(Locale.ROOT).trim();

        if (low.startsWith("bắt đầu dẫn đường")) {
            clips.add("start.mp3");
        } else if (low.startsWith("đã bật chỉ dẫn")) {
            clips.add("enabled.mp3");
        } else if (low.contains("đang tính lại đường")) {
            clips.add("rerouting.mp3");
            return clips;
        } else if (low.startsWith("đã chuyển lộ trình")) {
            clips.add("rerouted.mp3");
        }

        if (low.contains("đã đến ")) {
            clips.add("arrived.mp3");
            return clips;
        }

        boolean hasPreWarning = low.contains("phía trước ");
        if (hasPreWarning) {
            clips.add("ahead.mp3");
            String distClip = matchDistanceAssetClip(low);
            if (distClip != null) clips.add(distClip);
        }

        if (low.contains("sắp đến nơi")) {
            clips.add("arrive_soon.mp3");
            return clips;
        }

        String actionClip = matchOfflineActionClip(low);
        if (actionClip != null) {
            clips.add(actionClip);
        }

        Matcher exMat = PAT_ROUNDABOUT_EXIT.matcher(low);
        if (exMat.find()) {
            try {
                int exitNum = Integer.parseInt(exMat.group(1));
                if (exitNum >= 1 && exitNum <= 5) {
                    clips.add("exit_" + exitNum + ".mp3");
                }
            } catch (NumberFormatException ignored) {
            }
        }

        if (low.contains("rồi rẽ trái")) clips.add("then_left.mp3");
        else if (low.contains("rồi rẽ phải")) clips.add("then_right.mp3");
        else if (low.contains("rồi quay đầu")) clips.add("then_uturn.mp3");

        return clips;
    }

    private static String matchOfflineActionClip(String low) {
        if (low.contains("vào vòng xuyến")) return "roundabout.mp3";
        if (low.contains("quay đầu")) return "uturn.mp3";
        if (low.contains("rẽ nhánh trái")) return "fork_left.mp3";
        if (low.contains("rẽ nhánh phải")) return "fork_right.mp3";
        if (low.contains("nhập làn trái")) return "merge_left.mp3";
        if (low.contains("nhập làn phải")) return "merge_right.mp3";
        if (low.contains("nhập làn")) return "merge.mp3";
        if (low.contains("quặt trái")) return "sharp_left.mp3";
        if (low.contains("quặt phải")) return "sharp_right.mp3";
        if (low.contains("chếch trái")) return "slight_left.mp3";
        if (low.contains("chếch phải")) return "slight_right.mp3";
        if (low.contains("rẽ trái")) return "turn_left.mp3";
        if (low.contains("rẽ phải")) return "turn_right.mp3";
        return null;
    }

    private static String matchDistanceAssetClip(String low) {
        Matcher kmTenth = PAT_KM_TENTH.matcher(low);
        if (kmTenth.find()) {
            try {
                int whole = Integer.parseInt(kmTenth.group(1));
                if (whole <= 1) return "d_1_5km.mp3";
                if (whole == 2) return "d_2km.mp3";
                return "d_3km.mp3";
            } catch (NumberFormatException ignored) {
                return "d_1_5km.mp3";
            }
        }
        Matcher kmMat = PAT_KM.matcher(low);
        if (kmMat.find()) {
            try {
                int km = Integer.parseInt(kmMat.group(1));
                if (km <= 1) return "d_1km.mp3";
                if (km == 2) return "d_2km.mp3";
                return "d_3km.mp3";
            } catch (NumberFormatException ignored) {
            }
        }
        Matcher mMat = PAT_METERS.matcher(low);
        if (mMat.find()) {
            try {
                int meters = Integer.parseInt(mMat.group(1));
                int best = BUNDLED_METER_STEPS[0];
                int bestDiff = Math.abs(meters - best);
                for (int val : BUNDLED_METER_STEPS) {
                    int diff = Math.abs(meters - val);
                    if (diff < bestDiff) {
                        bestDiff = diff;
                        best = val;
                    }
                }
                return "d_" + best + "m.mp3";
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    public static String expandVietnameseRoadAbbreviations(String text) {
        if (text == null || text.isEmpty()) return "";
        String s = text;
        s = PAT_QL.matcher(s).replaceAll("Quốc lộ $1");
        s = PAT_DT.matcher(s).replaceAll("Đường tỉnh $1");
        s = PAT_TL.matcher(s).replaceAll("Tỉnh lộ $1");
        s = PAT_CT.matcher(s).replaceAll("Cao tốc $1");
        s = s.replaceAll("\\bTP\\.\\s*", "Thành phố ");
        s = s.replaceAll("\\bTX\\.\\s*", "Thị xã ");
        s = s.replaceAll("\\bTT\\.\\s*", "Thị trấn ");
        s = s.replaceAll("(?<![\\p{L}\\p{N}])P\\.\\s+(?=\\p{Lu})", "Phường ");
        s = s.replaceAll("(?<![\\p{L}\\p{N}])Q\\.\\s+(?=[\\p{Lu}\\d])", "Quận ");
        s = s.replaceAll("(?<![\\p{L}\\p{N}])Đ\\.\\s+(?=\\p{Lu})", "Đường ");
        return s.replaceAll("\\s+", " ").trim();
    }

    static String normalizeVietnameseSpeech(String text) {
        String s = text.replace(" • ", ", ")
                .replace("•", ", ")
                .replace("↑", "")
                .replace("↱", "")
                .replace("↰", "")
                .replace("↗", "")
                .replace("↖", "")
                .replace("↩", "")
                .replace("⟲", "")
                .trim();
        s = expandVietnameseRoadAbbreviations(s);
        s = s.replaceAll("(\\d+(?:[.,]\\d+)?)\\s*km/h\\b", "$1 ki lô mét trên giờ");
        s = s.replaceAll("(\\d+(?:[.,]\\d+)?)\\s*km\\b", "$1 ki lô mét");
        s = s.replaceAll("(\\d+)\\s*m\\b", "$1 mét");
        s = s.replaceAll("\\s+", " ").trim();
        if (s.length() > 160) {
            s = s.substring(0, 160);
        }
        return s;
    }

    private static String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format(Locale.US, "%02x", b & 0xFF));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(Math.abs(input.hashCode()));
        }
    }
}
