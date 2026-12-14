package com.car.kitkatlauncher;

import android.Manifest;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.TranslateAnimation;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.audio.AudioAttributes;
import com.google.android.exoplayer2.mediacodec.MediaCodecDecoderException;
import com.google.android.exoplayer2.mediacodec.MediaCodecInfo;
import com.google.android.exoplayer2.mediacodec.MediaCodecRenderer;
import com.google.android.exoplayer2.mediacodec.MediaCodecSelector;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.MergingMediaSource;
import com.google.android.exoplayer2.source.ProgressiveMediaSource;
import com.google.android.exoplayer2.source.hls.HlsMediaSource;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.ui.PlayerView;
import com.google.android.exoplayer2.upstream.DataSource;
import com.google.android.exoplayer2.upstream.DefaultAllocator;
import com.google.android.exoplayer2.upstream.DefaultDataSource;
import com.google.android.exoplayer2.upstream.HttpDataSource;
import com.google.android.exoplayer2.util.MimeTypes;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    public static final String PREFS_NAME = "carplay_prefs";
    public static final String KEY_AUTO_START_BOOT = "auto_start_boot";
    private static final String KEY_WALLPAPER_THEME = "wallpaper_theme";
    private static final String KEY_WALLPAPER_DARK = "wallpaper_dark_variant";
    private static final String KEY_RIGHT_PANEL_VISIBLE = "right_panel_visible_v1";
    private static final String KEY_PREFERRED_QUALITY_H = "preferred_quality_h";
    private static final String KEY_COMPAT_DECODER_TIER = "compat_decoder_tier";
    private static final String KEY_AUDIO_ONLY_MODE = "audio_only_mode";
    private static final String KEY_AUDIO_ONLY_MIGRATED_127 = "audio_only_v127_set";
    private static final String KEY_RANDOM_NEXT = "random_next_enabled";
    private static final String KEY_RESIZE_MODE_IDX = "resize_mode_idx";
    private static final String KEY_BG_AUDIO = "background_audio_enabled";
    private static final String KEY_BT_PARALLEL_AUDIO = "bt_parallel_audio_enabled";
    private static final String KEY_MAP_DARK = "map_dark_style";
    private static final String KEY_MAP_3D = "map_3d_mode";
    private static final String KEY_MAP_HEADING_UP = "map_heading_up";
    private static final String KEY_VOICE_NAV = "voice_nav_enabled";
    public static final String KEY_VIRTUAL_NAV_ENABLED = "virtual_nav_left_enabled";
    public static final String EXTRA_OPEN_APP_GRID = "open_app_grid";
    private static final String KEY_REMOTE_MODE = "remote_connect_mode";
    private static final String KEY_IN_APP_BUBBLE = "in_app_speed_bubble";
    public static final String KEY_SYS_SPEED_BUBBLE = "sys_speed_bubble";
    public static final String KEY_GPS_SPEED_OFFSET = "gps_speed_offset_kmh";
    private static final String KEY_SHOW_SPEED_GAUGE = "show_speed_gauge";
    private static final String KEY_SHOW_TRIP_STATS = "show_trip_stats";
    private static final String KEY_BUBBLE_TX = "map_speed_bubble_tx";
    private static final String KEY_BUBBLE_TY = "map_speed_bubble_ty";
    private static final String KEY_RECENT_DESTS = "recent_route_dests";
    private static final String KEY_SAVED_HOME_PLACE = "saved_home_place";
    private static final String KEY_SAVED_WORK_PLACE = "saved_work_place";
    private static final String KEY_YT_SEARCH_HISTORY = "yt_search_history";
    private static final String KEY_YT_PLAY_HISTORY = "yt_play_history";
    private static final int HISTORY_TAB_RESULTS = 0;
    private static final int HISTORY_TAB_PLAYED = 1;
    private static final int HISTORY_TAB_SEARCHES = 2;
    private static final int HISTORY_TAB_LOCAL = 3;

    private static final int YT_NAV_HOME = 0;
    private static final int YT_NAV_HISTORY = 1;
    private static final int YT_NAV_PLAYLISTS = 2;
    private static final int YT_NAV_FAVORITES = 3;
    private static final int YT_NAV_CHANNELS = 4;
    private static final int YT_NAV_LOCAL = 5;
    private static final int DOCK_ICON_SIZE_DP = 48;
    private volatile String cachedYtHistoryJson = "{\"ok\":true,\"results\":[],\"played\":[],\"searches\":[]}";
    private static volatile boolean launcherRunning = false;
    private static volatile boolean launcherVisible = false;
    private static volatile MainActivity activeInstance;

    public static boolean isLauncherRunning() {
        return launcherRunning;
    }

    public static boolean tryDispatchVirtualBack() {
        MainActivity inst = activeInstance;
        if (launcherVisible && inst != null && !inst.isFinishing()) {
            inst.runOnUiThread(() -> {
                if (!SettingsModalHelper.dismissActiveIfShowing()) {
                    inst.onBackPressed();
                }
            });
            return true;
        }
        return false;
    }

    private LocationManager locationManager;
    private AudioManager audioManager;
    private ConnectivityManager connectivityManager;
    private WifiManager wifiManager;

    private CarPlayWallpaperView wallpaperView;
    private CarPlaySignalView signalStatusView;

    private TextView txtClock;
    private CarSpeedGaugeView carSpeedGauge;
    private View colTripLeft;
    private View colTripRight;
    private TextView txtTripDist;
    private TextView txtTodayDist;
    private TextView txtDriveTime;
    private TextView txtAvgSpeed;
    private TextView txtGpsStatus;
    private TextView txtRemoteHint;
    private TextView txtVideoStatus;
    private TextView txtResultsHeader;
    private TextView txtNowPlayingTitle;
    private TextView txtNowPlayingSub;
    private TextView txtTimeCur;
    private TextView txtTimeDur;
    private TextView txtSheetUrls;
    private TextView txtSheetNetworkStatus;
    private TextView txtSheetPortHint;
    private TextView txtSheetQrEmpty;
    private TextView txtSheetQrCaption;
    private TextView txtSheetGuide;
    private View dotSheetRemote;
    private ImageView imgSheetQr;
    private Button btnSheetSwitchIp;
    private Button btnSheetRefreshIp;
    private Button btnSheetModeWifi;
    private Button btnSheetModeHotspot;
    private Button btnSheetModeAction;
    private Button btnSheetEditHotspot;
    private Button btnSheetMirrorApp;

    private EditText edtVideoId;
    private ProgressBar progressVideo;
    private SeekBar progressNowPlaying;
    private boolean isUserSeekingNowPlaying = false;
    private View dotGps;
    private View dotVideo;
    private View dockPanel;
    private FrameLayout dockResizeHandle;
    private LinearLayout dockItemsContainer;
    private View cardMedia;
    private View rightWidgetsColumn;
    private View telemetryCard;
    private View cardNowPlaying;
    private FrameLayout spacerCards;
    private FrameLayout spacerRightCards;
    private View searchBar;
    private View layoutDashboard;
    private View layoutAppGrid;
    private LinearLayout layoutWallpaperPicker;
    private View layoutIdleWelcome;
    private View layoutAudioStage;
    private View layoutSearchResults;
    private View layoutRemoteSheet;
    private TextView txtWelcomeFeedHeader;
    private GridView gridYtHomeFeed;
    private final List<YouTubeResolver.SearchItem> welcomeFeedItems = new ArrayList<>();
    private final List<YouTubeResolver.SearchItem> ytHomeLoadedItems = new ArrayList<>();
    private final List<YouTubeResolver.SearchItem> openChannelVideos = new ArrayList<>();
    private YouTubeCardAdapter welcomeFeedAdapter;
    private YouTubeLibraryStore ytLibrary;
    private int activeYtNavTab = YT_NAV_HOME;
    private String selectedHomeTopicQuery = "";
    private String selectedPlaylistId = "";
    private String openChannelId = "";
    private String openChannelName = "";
    private boolean ytHomeLoading = false;
    private boolean ytHomeFeedDirty = false;
    private boolean ytHomePersonalizedRefreshed = false;
    private boolean cameFromSearchResults = false;
    private final List<Integer> ytTabBackStack = new ArrayList<>();
    private int ytFeedSeq = 0;
    private ImageView btnMediaBack;
    private ImageView imgTopYtLogo;
    private ImageView btnYtTopHome;
    private ImageView imgNavYtLogo;
    private View btnYtNavHome;
    private View btnYtNavHistory;
    private View btnYtNavPlaylists;
    private View btnYtNavFavorites;
    private View btnYtNavChannels;
    private View btnYtNavLocal;
    private TextView txtYtNavYouHeader;
    private ImageView imgYtNavHome;
    private ImageView imgYtNavHistory;
    private ImageView imgYtNavPlaylist;
    private ImageView imgYtNavFavorite;
    private ImageView imgYtNavChannel;
    private ImageView imgYtNavLocal;
    private TextView txtYtNavHome;
    private TextView txtYtNavHistory;
    private TextView txtYtNavPlaylists;
    private TextView txtYtNavFavorites;
    private TextView txtYtNavChannels;
    private TextView txtYtNavLocal;
    private Button btnYtActionPrimary;
    private Button btnYtActionSecondary;
    private TextView txtAudioStageTitle;
    private TextView txtAudioStageSub;
    private VinylRecordView vinylAudioStage;
    private TextView txtStageTimeCur;
    private TextView txtStageTimeDur;
    private SeekBar progressAudioStage;
    private ImageView btnStagePrev;
    private Button btnStageRew;
    private ImageView btnStagePlayPause;
    private Button btnStageFwd;
    private ImageView btnStageNext;
    private Button btnAudioRandomToggle;
    private Button btnAudioOpenList;
    private Button btnAudioHistory;
    private Button btnAudioFavorite;
    private Button btnAudioChannel;
    private Button btnAudioTryVideo;
    private HorizontalScrollView scrollWelcomeSearchHistory;
    private LinearLayout layoutWelcomeSearchChips;
    private Button btnTabResults;
    private Button btnTabPlayed;
    private Button btnTabSearches;
    private Button btnTabLocal;
    private Button btnClearHistory;
    private Button btnBackToAudioStage;

    private final List<String> customDockKeys = new ArrayList<>();
    private final List<ImageView> dockItemViews = new ArrayList<>();
    private int dockWidthDp = DockCustomizer.DEFAULT_DOCK_WIDTH_DP;
    private int lastAppliedDockDrawableDp = -1;
    private float splitLeftRatio = SplitLayoutHelper.DEFAULT_LEFT_RATIO;
    private float splitRightTopRatio = SplitLayoutHelper.DEFAULT_RIGHT_TOP_RATIO;
    private View btnDashOpenMap;
    private ImageView btnCarPlayHome;
    private ImageView btnToggleRightPanel;
    private ImageView btnMapFullscreen;
    private boolean rightPanelVisible = true;
    private boolean wallpaperDarkVariant = true;
    private boolean isShowingWallpaperPicker = false;
    private boolean wallpaperReturnToGrid = false;
    private ImageView btnDashPrev;
    private Button btnDashRew;
    private ImageView btnDashPlayPause;
    private Button btnDashFwd;
    private ImageView btnDashNext;

    private GridView gridSearchResults;
    private FrameLayout carPlayGridStage;
    private FrameLayout webFullscreenContainer;
    private LinearLayout layoutPageDots;
    private WebView youtubeWebView;
    private TextView txtSeekBadge;
    private Button btnQuality;
    private Button btnAspect;
    private Button btnPlayerMode;
    private Button btnSortMode;
    private Button btnShowResults;
    private Button btnPagePrev;
    private Button btnPageNext;
    private Button btnYtOverlaySettings;
    private TextView txtYtOverlayMeta;
    private View btnYtPrev;
    private View btnYtNext;

    private View webCustomView;
    private WebChromeClient.CustomViewCallback webCustomCallback;

    private Drawable iconPlay;
    private Drawable iconPause;
    private Drawable iconVinylPlayDark;
    private Drawable iconVinylPauseDark;
    private OkHttpClient sharedHttpClient;
    private String lastArtworkLoadedVideoId = "";
    private final LruCache<String, Bitmap> ytThumbCache = new LruCache<>(40);
    private final Set<String> ytThumbInFlight = Collections.synchronizedSet(new HashSet<>());
    private final java.util.Map<String, List<java.lang.ref.WeakReference<ImageView>>> ytThumbWaiters = new java.util.HashMap<>();
    private final ExecutorService thumbExecutor = Executors.newFixedThreadPool(4);
    private Drawable iconFsEnter;
    private Drawable iconFsExit;
    private Drawable iconHomeGrid;
    private Drawable iconHomeDash;

    private ExoPlayer player;
    private PlayerView playerView;
    private PlayerView playerViewTexture;
    private Player.Listener exoPlayerListener;
    private GestureDetector exoDoubleTapDetector;
    private OkHttp3DataSource.Factory httpDataSourceFactory;
    private YouTubeResolver ytResolver;
    private RouteResolver routeResolver;
    private OfflineMapStore offlineMapStore;
    private OfflineVectorTileProvider offlineVectorTileProvider;
    private OfflinePlaceIndex offlinePlaceIndex;
    private OfflineRouterEngine offlineRouterEngine;
    private CarHotspotHelper carHotspotHelper;
    private RemoteServer remoteServer;
    private int activeRemoteMode = 0; // 0=iPhone Hotspot/Wi-Fi, 1=Car Hotspot
    private boolean hotspotShowWebQr = false;
    private volatile RemoteServer.StatusSnapshot latestSnapshot = new RemoteServer.StatusSnapshot();
    private volatile int latestSpeedKmh = 0;
    private volatile List<RouteResolver.RouteData> candidateRoutes = Collections.emptyList();
    private volatile int selectedRouteIndex = 0;
    private volatile RouteResolver.RouteData activeRoute;
    private final GpsStabilizer gpsStabilizer = new GpsStabilizer();
    private final TripTelemetryTracker tripTracker = new TripTelemetryTracker();
    private boolean telemetryDirty = false;
    private volatile boolean gpsStaleUiActive = false;
    private String lastGpsUiText = "";
    private int lastGpsDotState = -1; // 0=red, 1=amber, 2=green
    private volatile boolean hasLastGpsFix = false;
    private volatile double lastCarLat = 0.0;
    private volatile double lastCarLon = 0.0;
    private volatile float lastCarBearing = 0f;

    private View layoutHudNavCenter;
    private View layoutRouteExpanded;
    private View layoutMapTopBanner;
    private View layoutMapThenPill;
    private TextView txtMapThenText;
    private SpeedSignGaugeView mapSpeedSignGauge;
    private View layoutMapRightCapsule;
    private View layoutMapZoomCapsule;
    private View layoutMapBottomCard;
    private View layoutMapTypePopover;
    private View layoutMapStepsSheet;
    private ListView listMapStepsSheet;
    private Button btnMapStepsToggle;
    private Button btnMapLayerPopover;
    private Button btnPopMapStandard;
    private Button btnPopMapDark;
    private Button btnPopMapSatellite;
    private Button btnPopMapTraffic;
    private android.widget.ProgressBar progressMapRouteBar;
    private View layoutMapCurrentRoad;
    private TextView txtMapRoadName;
    private TextView txtMapRoadSub;
    private View layoutMapRoutePickerPanel;
    private Button btnPickerBack;
    private Button btnPickerEditDest;
    private TextView txtPickerOrigin;
    private TextView txtPickerDest;
    private TextView txtPickerRouteCount;
    private LinearLayout containerPickerRouteCards;
    private TextView txtPickerOverviewDist;
    private TextView txtPickerOverviewTime;
    private TextView txtPickerOverviewRoads;
    private Button btnPickerSteps;
    private Button btnPickerStartNav;
    private boolean routePreviewVisible = false;
    private CarPlayRouteView bigRouteView;
    private TextView txtMiniTurn;
    private TextView txtMiniRouteSummary;
    private TextView txtBigTurn;
    private TextView txtBigTurnArrow;
    private TextView txtBigTurnDist;
    private TextView txtBigRouteSummary;
    private TextView txtBigRouteNextDist;
    private Button btnBgAudio;
    private Button btnBtMix;
    private Button btnFollowMode;
    private Button btnSwitchRoute;
    private Button btnMiniSwitchRoute;
    private Button btnCancelRouteInMap;
    private Button btnVoiceNav;
    private Button btnMapZoomIn;
    private Button btnMapZoomOut;
    private Button btnMap3D;
    private Button btnMapCompass;
    private Button btnMapTheme;
    private Button btnRecenterCar;
    private Button btnSimulateRoute;
    private LinearLayout kbLeftSlot;
    private LinearLayout kbRightSlot;
    private ImageView btnKeyboardMode;
    private OneSideKeyboardHelper oneSideKeyboard;
    private int sideKeyboardMode = OneSideKeyboardHelper.MODE_RIGHT;
    private boolean sideKeyboardVisible = false;
    private Button btnPlay;
    private ImageView imgSearchGlyph;
    private View layoutMapSearchResults;
    private TextView txtMapSearchHeader;
    private ListView listMapSearchResults;
    private final List<RouteResolver.PlaceResult> mapBarSearchItems = new ArrayList<>();
    private ArrayAdapter<RouteResolver.PlaceResult> mapBarSearchAdapter;
    private boolean searchBarInMapMode = false;
    private String ytSearchDraft = "";
    private String mapSearchDraft = "";
    private int mapBarSuggestSeq = 0;
    private Runnable pendingMapBarSuggest;
    private View layoutYtSuggestResults;
    private TextView txtYtSuggestHeader;
    private ListView listYtSuggestResults;
    private final List<String> ytSuggestItems = new ArrayList<>();
    private ArrayAdapter<String> ytSuggestAdapter;
    private int ytSuggestSeq = 0;
    private Runnable pendingYtSuggest;
    private boolean suppressYtSuggestOnce = false;
    private static final String[] LOCAL_YT_POPULAR_KEYWORDS = new String[]{
            "nhạc remix tiktok mới nhất",
            "nhạc trẻ remix 2026",
            "sơn tùng m-tp",
            "bolero trữ tình hay nhất",
            "lệ quyên bolero",
            "nhạc chill lofi việt",
            "nhạc miền tây remix",
            "nhạc sàn vinahouse cực mạnh",
            "liên khúc nhạc vàng bất hủ",
            "bích phương",
            "đen vâu",
            "hoàng thùy linh",
            "mỹ tâm",
            "đàm vĩnh hưng",
            "tăng duy tân",
            "hieuthuhai",
            "mono",
            "nhạc không lời thư giãn lái xe",
            "karaoke nhạc trẻ",
            "karaoke bolero"
    };
    private SpeedBubbleView speedBubbleView;

    private final List<YouTubeResolver.SearchItem> currentResults = new ArrayList<>();
    private final List<YouTubeResolver.SearchItem> visibleListItems = new ArrayList<>();
    private final List<String> searchHistory = new ArrayList<>();
    private final List<LocalMediaRepository.LocalMediaItem> localMediaItems = new ArrayList<>();
    private boolean localMediaScanning = false;
    private boolean localMediaScannedOnce = false;
    private boolean playingLocalPlaylist = false;
    private int currentLocalIndex = -1;
    private DataSource.Factory playbackDataSourceFactory;
    private int activeSearchPanelTab = HISTORY_TAB_RESULTS;
    private final List<CarPlayTile> gridTiles = new ArrayList<>();
    private YouTubeCardAdapter searchAdapter;

    private static final int GRID_COLS = 4;
    private static final int GRID_ROWS = 2;
    private static final int GRID_PAGE_SIZE = GRID_COLS * GRID_ROWS;
    private static final int REQ_LOCATION_PERM = 101;
    private static final int REQ_OVERLAY_PERM = 102;
    private static final int REQ_BT_PERM = 103;
    private static final int REQ_STORAGE_PERM = 104;
    private static final int REQ_OVERLAY_PERM_VIRTUAL_NAV = 105;
    private static final float[] SPEED_VALUES = new float[]{0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
    private static final String[] SPEED_LABELS = new String[]{"0.5x", "0.75x", "1.0x (Chuẩn)", "1.25x", "1.5x", "2.0x"};
    private static final String[] ASPECT_LABELS = new String[]{"Vừa", "Phóng to", "Tràn"};
    private static final int[] ASPECT_MODES = new int[]{
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FILL
    };

    private boolean isFullscreen = false;
    private boolean isShowingAppGrid = false;
    private boolean sortNewestFirst = false;
    private boolean askedLocationPermission = false;
    // Dùng ExoPlayer + luồng VISIONOS làm mặc định trên mọi máy (kể cả AC8227 Android 4.2.2)
    private boolean preferWebYouTube = false;
    private boolean webEngineActive = false;
    private boolean webEmbedLoaded = false;
    private boolean webFallbackMobileMode = false;
    private boolean webAudioOnlyMode = false;
    private boolean webAudioFallbackAttempted = false;
    private boolean webIsPlaying = false;
    private boolean webUserPaused = false;
    private boolean webGestureAttempted = false;
    private long trackPlayRequestedMs = 0L;
    private boolean trackConfirmedAdvancing = false;
    private long webPositionMs = 0L;
    private long webDurationMs = 0L;
    private String activeWebVideoId = "";
    private int speedIndex = 2; // 1.0x
    private int preferredQualityHeight = 480;
    private int resizeModeIndex = 0;
    private static final int COMPAT_TIER_DEFAULT = 0;
    private static final int COMPAT_TIER_SW_SURFACE = 1;
    private static final int COMPAT_TIER_SW_TEXTURE = 2;
    private static final int COMPAT_TIER_HLS_TEXTURE = 3;
    private static final int COMPAT_TIER_AUDIO_OR_WEB = 4;

    private YouTubeResolver.StreamResult currentStreamResult;
    private String currentActiveQualityLabel = "480p";
    private String currentActiveVideoUrl = "";
    private int preferredCompatTier = COMPAT_TIER_DEFAULT;
    private int activeCompatTier = COMPAT_TIER_DEFAULT;
    private int playerBuiltTier = -1;
    private boolean compatAudioOnlyActive = false;
    private boolean preferredAudioOnly = false;
    private boolean randomNextEnabled = true;
    private boolean preferRelatedRadioNext = false;
    private final List<String> recentPlayedVideoIds = new ArrayList<>();
    private final List<YouTubeResolver.SearchItem> playedTrackHistory = new ArrayList<>();
    private final Random shuffleRandom = new Random();
    private ComponentName mediaButtonComponent;
    private Object mediaSessionBridge;
    private boolean audioFocusGranted = false;
    private long lastMediaKeyTimeMs = 0L;
    private int lastMediaKeyCode = KeyEvent.KEYCODE_UNKNOWN;
    private boolean hlsFallback403Attempted = false;
    private boolean reResolved403Attempted = false;
    private int selectedRemoteIpIndex = 0;
    private String lastRenderedQrUrl = "";
    private Bitmap lastRenderedQrBitmap;
    private boolean backgroundAudioEnabled = true;
    private boolean btParallelAudioEnabled = true;
    private BluetoothAudioMixHelper bluetoothAudioMixHelper;
    private boolean isRouteExpanded = false;
    private int activeStepIndex = 0;
    private boolean mapDarkStyle = false;
    private boolean map3DEnabled = true;
    private boolean mapHeadingUp = true;
    private boolean voiceNavEnabled = true;
    private final MapDisplaySettings mapDisplaySettings = new MapDisplaySettings();
    private TrafficAlertStore trafficAlertStore;
    private volatile String activeRoadName = "";
    private volatile String activeRoadSub = "";
    private long lastRoadLookupAtMs = 0L;
    private double lastRoadLookupLat = Double.NaN;
    private double lastRoadLookupLon = Double.NaN;
    private volatile boolean roadLookupInFlight = false;
    private boolean hasLastTurn = false;
    private double lastTurnLat = 0.0;
    private double lastTurnLon = 0.0;
    private boolean inAppSpeedBubbleEnabled = true;
    private boolean sysSpeedBubbleEnabled = false;
    private boolean virtualNavEnabled = false;
    private boolean showSpeedGaugeEnabled = true;
    private boolean showTripStatsEnabled = true;
    private int gpsSpeedOffsetKmh = 0;
    private VoiceNavigator voiceNavigator;
    private int lastSpokenStepIndex = -1;
    private boolean lastSpokenCloseTurn = false;
    private long lastSpokenVoiceAtMs = 0L;
    private boolean simulatingRoute = false;
    private int simPolyIdx = 0;
    private double simFrac = 0.0;
    private double simLat = 0.0;
    private double simLon = 0.0;
    private float simBearing = 0f;
    private int simSpeedKmh = 0;
    private int routeSessionGen = 0;
    private volatile boolean rerouteInProgress = false;
    private long lastRerouteAtMs = 0L;
    private long lastRerouteVoiceMs = 0L;
    private long offRouteFirstMs = 0L;
    private int offRouteConsecutiveFixes = 0;
    private double offRouteStartLat = 0.0;
    private double offRouteStartLon = 0.0;
    private boolean hasEnteredActiveRoute = false;
    private boolean viaStopCompleted = false;
    private int currentGridPage = 0;
    private int totalGridPages = 1;
    private int requestSeq = 0;
    private int currentPlayIndex = -1;
    private String currentTrackTitle = "Chưa phát bài hát nào";
    private String currentTrackSub = "Chọn kênh bên dưới hoặc tìm kiếm";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat fmtClock = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat fmtDayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private String lastClockText = "";
    private String lastCalendarDayKey = "";
    private int clockTickCount = 0;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            Date now = new Date();
            String shortTime = fmtClock.format(now);
            if (!shortTime.equals(lastClockText)) {
                lastClockText = shortTime;
                if (txtClock != null) txtClock.setText(shortTime);
            }
            String dayKey = fmtDayKey.format(now);
            if (!dayKey.equals(lastCalendarDayKey)) {
                lastCalendarDayKey = dayKey;
                refreshCalendarIcons();
                updateTelemetryStatsUi();
            }
            if ((clockTickCount % 15) == 0 && telemetryDirty) {
                tripTracker.saveToPrefs(getSharedPreferences(PREFS_NAME, MODE_PRIVATE));
                telemetryDirty = false;
            }
            if ((clockTickCount++ % 5) == 0) {
                updateSignalAndRemoteStatus();
                refreshRemoteSnapshot();
            }
            if (!simulatingRoute && gpsStabilizer.isSignalStale(6500L)) {
                if (!gpsStaleUiActive) {
                    gpsStaleUiActive = true;
                    setGpsStatusUi("GPS yếu / mất tín hiệu", 1);
                    if (latestSpeedKmh != 0) {
                        latestSpeedKmh = 0;
                        updateSpeedUi(0);
                    }
                }
            }
            if (isAnyPlaying()) {
                updateNowPlayingUi();
                refreshRemoteSnapshot();
            }
            checkPlaybackStallWatchdog();
            mainHandler.postDelayed(this, 1000L);
        }
    };

    private void checkPlaybackStallWatchdog() {
        if (trackPlayRequestedMs <= 0L) return;
        long elapsed = System.currentTimeMillis() - trackPlayRequestedMs;
        if (!webEngineActive) {
            if (player == null || !player.getPlayWhenReady()) return;
            if (player.getCurrentPosition() > 250L) {
                trackConfirmedAdvancing = true;
                return;
            }
            if (!trackConfirmedAdvancing && elapsed >= 11000L && currentStreamResult != null) {
                trackPlayRequestedMs = System.currentTimeMillis();
                if (!hlsFallback403Attempted && !currentStreamResult.isHls
                        && currentStreamResult.hlsFallbackUrl != null
                        && !currentStreamResult.hlsFallbackUrl.isEmpty()) {
                    hlsFallback403Attempted = true;
                    setLoadingState("Luồng bị đứng ở 00:00, đang đổi luồng dự phòng...");
                    MediaSource hlsSrc = buildMediaSource(currentStreamResult.hlsFallbackUrl, null, true);
                    applyExoQualityAndSpeed();
                    applyCurrentMixedVolumeToPlayer();
                    player.setMediaSource(hlsSrc);
                    player.prepare();
                    player.play();
                } else if (!webAudioFallbackAttempted && activeWebVideoId != null
                        && YouTubeResolver.extractVideoId(activeWebVideoId) != null) {
                    webAudioFallbackAttempted = true;
                    playYouTubeAudioInWebView(activeWebVideoId, currentTrackTitle, currentTrackSub, requestSeq);
                } else if (currentResults.size() > 1) {
                    trackPlayRequestedMs = 0L;
                    playNextTrackOrRandomRelated(false, requestSeq);
                }
            }
        } else if (webAudioOnlyMode && !webUserPaused) {
            if (webPositionMs > 250L) {
                trackConfirmedAdvancing = true;
                return;
            }
            if (!trackConfirmedAdvancing && elapsed >= 6500L && elapsed < 22000L) {
                evalWebJs("var v=document.querySelector('video');if(v&&v.paused){v.play().catch(function(){});}");
            } else if (!trackConfirmedAdvancing && elapsed >= 22000L) {
                trackPlayRequestedMs = 0L;
                if (currentResults.size() > 1) {
                    playNextTrackOrRandomRelated(false, requestSeq);
                } else {
                    setErrorState("Nhạc không chạy (bị chặn tự phát hoặc mạng yếu)");
                }
            }
        }
    }

    private void setGpsStatusUi(String text, int dotState) {
        if (txtGpsStatus != null && !text.equals(lastGpsUiText)) {
            lastGpsUiText = text;
            txtGpsStatus.setText(text);
        }
        if (dotGps != null && dotState != lastGpsDotState) {
            lastGpsDotState = dotState;
            dotGps.setBackgroundResource(dotState == 2 ? R.drawable.bg_dot_green
                    : (dotState == 1 ? R.drawable.bg_dot_amber : R.drawable.bg_dot_red));
        }
    }

    private final LocationListener gpsListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            double prevLat = lastCarLat;
            double prevLon = lastCarLon;
            float prevBearing = lastCarBearing;
            if (!gpsStabilizer.acceptLiveFix(location)) return;
            gpsStaleUiActive = false;
            lastCarLat = gpsStabilizer.lat;
            lastCarLon = gpsStabilizer.lon;
            lastCarBearing = gpsStabilizer.bearingDeg;
            hasLastGpsFix = true;
            int speedKmh = gpsStabilizer.speedKmh;
            latestSpeedKmh = speedKmh;
            if (!simulatingRoute) {
                updateSpeedUi(speedKmh);
                tripTracker.onGpsSample(lastCarLat, lastCarLon, speedKmh,
                        System.currentTimeMillis(), fmtDayKey.format(new Date()));
                telemetryDirty = true;
                updateTelemetryStatsUi();
            }
            String gpsText = (gpsStabilizer.accuracyMeters > 0f && gpsStabilizer.accuracyMeters < 150f)
                    ? ("GPS ổn định (±" + Math.round(gpsStabilizer.accuracyMeters) + "m)")
                    : "GPS đã khóa vệ tinh";
            setGpsStatusUi(gpsText, 2);
            boolean movedSignificantly = RouteResolver.distanceMeters(prevLat, prevLon, lastCarLat, lastCarLon) >= 1.5
                    || Math.abs(lastCarBearing - prevBearing) >= 2f;
            if (movedSignificantly || activeRoute != null) {
                updateRouteProgressFromCarPosition();
            }
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }

        @Override
        public void onProviderEnabled(String provider) {
            setGpsStatusUi("Đang dò tín hiệu GPS...", 1);
        }

        @Override
        public void onProviderDisabled(String provider) {
            setGpsStatusUi("GPS đang tắt", 0);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        launcherRunning = true;
        activeInstance = this;
        TlsHelper.install(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
        enableImmersiveMode();

        bindViews();
        setupSystemServices();
        setupCarPlayChrome();

        OkHttpClient sharedClient = TlsHelper.createOkHttpClient(this);
        this.sharedHttpClient = sharedClient;
        httpDataSourceFactory = new OkHttp3DataSource.Factory(
                sharedClient,
                "Mozilla/5.0 (Linux; Android 4.4.4)"
        );
        playbackDataSourceFactory = new DefaultDataSource.Factory(this, httpDataSourceFactory);
        ytResolver = new YouTubeResolver(this, sharedClient);
        routeResolver = new RouteResolver(this, sharedClient);
        offlineMapStore = new OfflineMapStore(this, sharedClient);
        offlinePlaceIndex = new OfflinePlaceIndex(this);
        offlineVectorTileProvider = new OfflineVectorTileProvider(this);
        offlineRouterEngine = new OfflineRouterEngine(this, offlineMapStore);
        trafficAlertStore = new TrafficAlertStore(this);
        routeResolver.setOfflineEngines(offlinePlaceIndex, offlineRouterEngine, offlineVectorTileProvider);
        CarPlayRouteView.configureOfflineTileSources(this, offlineMapStore, offlineVectorTileProvider);
        CarPlayRouteView.setTrafficAlertStore(trafficAlertStore);
        new Thread(() -> {
            if (offlineVectorTileProvider.reloadFromStore(offlineMapStore)) {
                CarPlayRouteView.clearSharedTileCache();
                mainHandler.post(() -> {
                    if (bigRouteView != null) bigRouteView.invalidate();
                    updateMapChromeButtons();
                });
            }
            offlinePlaceIndex.ensureSeededBlocking();
        }).start();
        NetHealthChecker.probeAsync(this, () -> mainHandler.post(() -> {
            if (isFinishing()) return;
            if (!NetHealthChecker.shouldAttemptOnline(MainActivity.this)) {
                CarPlayRouteView.clearSharedTileCache();
            }
            if (bigRouteView != null) bigRouteView.invalidate();
        }));
        carHotspotHelper = new CarHotspotHelper(this);
        activeRemoteMode = Math.max(0, Math.min(1,
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getInt(KEY_REMOTE_MODE, 0)));
        voiceNavigator = new VoiceNavigator(this, sharedClient, speaking ->
                mainHandler.post(() -> {
                    if (bluetoothAudioMixHelper != null) {
                        bluetoothAudioMixHelper.setVoiceNavDucking(speaking);
                    } else {
                        setActiveMediaVolume(speaking ? 0.16f : 1.0f);
                    }
                }));
        if (voiceNavEnabled) {
            voiceNavigator.prewarm();
        }
        CarPlayRouteView.setTileClient(sharedClient);

        ytLibrary = new YouTubeLibraryStore(getSharedPreferences(PREFS_NAME, MODE_PRIVATE));
        setupPlayer();
        setupSearchUi();
        setupRouteControls();
        setupSpeedBubble();
        setupDockButtons();
        setupPresetButtons();
        setupTransportControls();
        setupRemoteSheet();
        loadCarPlayGridApps();
        if (hasLocalMediaPermission()) {
            loadLocalMediaAsync(false);
        }
        registerUsbStorageMonitor();
        mainHandler.postDelayed(usbBootRetryTask, 4500L);
        mainHandler.postDelayed(usbBootRetryTask, 10_000L);
        startRemoteServer();
    }

    private void setupSystemServices() {
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        connectivityManager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        bluetoothAudioMixHelper = new BluetoothAudioMixHelper(
                this,
                audioManager,
                (volume, ducking) -> setActiveMediaVolume(volume)
        );
        bluetoothAudioMixHelper.start();
    }

    private void bindViews() {
        wallpaperView = findViewById(R.id.wallpaperView);
        signalStatusView = findViewById(R.id.signalStatusView);

        txtClock = findViewById(R.id.txtClock);
        carSpeedGauge = findViewById(R.id.carSpeedGauge);
        colTripLeft = findViewById(R.id.colTripLeft);
        colTripRight = findViewById(R.id.colTripRight);
        txtTripDist = findViewById(R.id.txtTripDist);
        txtTodayDist = findViewById(R.id.txtTodayDist);
        txtDriveTime = findViewById(R.id.txtDriveTime);
        txtAvgSpeed = findViewById(R.id.txtAvgSpeed);
        applyIosTypography(txtClock, -0.02f, true);
        applyIosTypography(txtTripDist, -0.02f, true);
        applyIosTypography(txtTodayDist, -0.02f, true);
        applyIosTypography(txtDriveTime, -0.02f, true);
        applyIosTypography(txtAvgSpeed, -0.02f, true);
        txtGpsStatus = findViewById(R.id.txtGpsStatus);
        txtRemoteHint = findViewById(R.id.txtRemoteHint);
        txtVideoStatus = findViewById(R.id.txtVideoStatus);
        txtResultsHeader = findViewById(R.id.txtResultsHeader);
        txtNowPlayingTitle = findViewById(R.id.txtNowPlayingTitle);
        txtNowPlayingSub = findViewById(R.id.txtNowPlayingSub);
        txtTimeCur = findViewById(R.id.txtTimeCur);
        txtTimeDur = findViewById(R.id.txtTimeDur);
        txtSheetUrls = findViewById(R.id.txtSheetUrls);
        txtSheetNetworkStatus = findViewById(R.id.txtSheetNetworkStatus);
        txtSheetPortHint = findViewById(R.id.txtSheetPortHint);
        txtSheetQrEmpty = findViewById(R.id.txtSheetQrEmpty);
        txtSheetQrCaption = findViewById(R.id.txtSheetQrCaption);
        txtSheetGuide = findViewById(R.id.txtSheetGuide);
        dotSheetRemote = findViewById(R.id.dotSheetRemote);
        imgSheetQr = findViewById(R.id.imgSheetQr);
        btnSheetSwitchIp = findViewById(R.id.btnSheetSwitchIp);
        btnSheetRefreshIp = findViewById(R.id.btnSheetRefreshIp);
        btnSheetModeWifi = findViewById(R.id.btnSheetModeWifi);
        btnSheetModeHotspot = findViewById(R.id.btnSheetModeHotspot);
        btnSheetModeAction = findViewById(R.id.btnSheetModeAction);
        btnSheetEditHotspot = findViewById(R.id.btnSheetEditHotspot);
        btnSheetMirrorApp = findViewById(R.id.btnSheetMirrorApp);

        edtVideoId = findViewById(R.id.edtVideoId);
        progressVideo = findViewById(R.id.progressVideo);
        progressNowPlaying = findViewById(R.id.progressNowPlaying);
        dotGps = findViewById(R.id.dotGps);
        dotVideo = findViewById(R.id.dotVideo);
        dockPanel = findViewById(R.id.dockPanel);
        dockResizeHandle = findViewById(R.id.dockResizeHandle);
        dockItemsContainer = findViewById(R.id.dockItemsContainer);
        cardMedia = findViewById(R.id.cardMedia);
        rightWidgetsColumn = findViewById(R.id.rightWidgetsColumn);
        telemetryCard = findViewById(R.id.telemetryCard);
        cardNowPlaying = findViewById(R.id.cardNowPlaying);
        spacerCards = findViewById(R.id.spacerCards);
        spacerRightCards = findViewById(R.id.spacerRightCards);
        searchBar = findViewById(R.id.searchBar);
        layoutDashboard = findViewById(R.id.layoutDashboard);
        layoutAppGrid = findViewById(R.id.layoutAppGrid);
        layoutWallpaperPicker = findViewById(R.id.layoutWallpaperPicker);
        layoutIdleWelcome = findViewById(R.id.layoutIdleWelcome);
        layoutAudioStage = findViewById(R.id.layoutAudioStage);
        txtWelcomeFeedHeader = findViewById(R.id.txtWelcomeFeedHeader);
        gridYtHomeFeed = findViewById(R.id.gridYtHomeFeed);
        btnMediaBack = findViewById(R.id.btnMediaBack);
        imgTopYtLogo = findViewById(R.id.imgTopYtLogo);
        btnYtTopHome = findViewById(R.id.btnYtTopHome);
        imgNavYtLogo = findViewById(R.id.imgNavYtLogo);
        btnYtNavHome = findViewById(R.id.btnYtNavHome);
        btnYtNavHistory = findViewById(R.id.btnYtNavHistory);
        btnYtNavPlaylists = findViewById(R.id.btnYtNavPlaylists);
        btnYtNavFavorites = findViewById(R.id.btnYtNavFavorites);
        btnYtNavChannels = findViewById(R.id.btnYtNavChannels);
        btnYtNavLocal = findViewById(R.id.btnYtNavLocal);
        txtYtNavYouHeader = findViewById(R.id.txtYtNavYouHeader);
        imgYtNavHome = findViewById(R.id.imgYtNavHome);
        imgYtNavHistory = findViewById(R.id.imgYtNavHistory);
        imgYtNavPlaylist = findViewById(R.id.imgYtNavPlaylist);
        imgYtNavFavorite = findViewById(R.id.imgYtNavFavorite);
        imgYtNavChannel = findViewById(R.id.imgYtNavChannel);
        imgYtNavLocal = findViewById(R.id.imgYtNavLocal);
        txtYtNavHome = findViewById(R.id.txtYtNavHome);
        txtYtNavHistory = findViewById(R.id.txtYtNavHistory);
        txtYtNavPlaylists = findViewById(R.id.txtYtNavPlaylists);
        txtYtNavFavorites = findViewById(R.id.txtYtNavFavorites);
        txtYtNavChannels = findViewById(R.id.txtYtNavChannels);
        txtYtNavLocal = findViewById(R.id.txtYtNavLocal);
        btnYtActionPrimary = findViewById(R.id.btnYtActionPrimary);
        btnYtActionSecondary = findViewById(R.id.btnYtActionSecondary);
        txtAudioStageTitle = findViewById(R.id.txtAudioStageTitle);
        txtAudioStageSub = findViewById(R.id.txtAudioStageSub);
        vinylAudioStage = findViewById(R.id.vinylAudioStage);
        txtStageTimeCur = findViewById(R.id.txtStageTimeCur);
        txtStageTimeDur = findViewById(R.id.txtStageTimeDur);
        progressAudioStage = findViewById(R.id.progressAudioStage);
        btnStagePrev = findViewById(R.id.btnStagePrev);
        btnStageRew = findViewById(R.id.btnStageRew);
        btnStagePlayPause = findViewById(R.id.btnStagePlayPause);
        btnStageFwd = findViewById(R.id.btnStageFwd);
        btnStageNext = findViewById(R.id.btnStageNext);
        btnAudioRandomToggle = findViewById(R.id.btnAudioRandomToggle);
        btnAudioOpenList = findViewById(R.id.btnAudioOpenList);
        btnAudioHistory = findViewById(R.id.btnAudioHistory);
        btnAudioFavorite = findViewById(R.id.btnAudioFavorite);
        btnAudioChannel = findViewById(R.id.btnAudioChannel);
        btnAudioTryVideo = findViewById(R.id.btnAudioTryVideo);
        scrollWelcomeSearchHistory = findViewById(R.id.scrollWelcomeSearchHistory);
        layoutWelcomeSearchChips = findViewById(R.id.layoutWelcomeSearchChips);
        btnTabResults = findViewById(R.id.btnTabResults);
        btnTabPlayed = findViewById(R.id.btnTabPlayed);
        btnTabSearches = findViewById(R.id.btnTabSearches);
        btnTabLocal = findViewById(R.id.btnTabLocal);
        btnClearHistory = findViewById(R.id.btnClearHistory);
        btnBackToAudioStage = findViewById(R.id.btnBackToAudioStage);
        layoutSearchResults = findViewById(R.id.layoutSearchResults);
        layoutRemoteSheet = findViewById(R.id.layoutRemoteSheet);

        btnDashOpenMap = findViewById(R.id.btnDashOpenMap);
        btnCarPlayHome = findViewById(R.id.btnCarPlayHome);
        btnToggleRightPanel = findViewById(R.id.btnToggleRightPanel);
        btnMapFullscreen = findViewById(R.id.btnMapFullscreen);
        btnDashPrev = findViewById(R.id.btnDashPrev);
        btnDashRew = findViewById(R.id.btnDashRew);
        btnDashPlayPause = findViewById(R.id.btnDashPlayPause);
        btnDashFwd = findViewById(R.id.btnDashFwd);
        btnDashNext = findViewById(R.id.btnDashNext);

        gridSearchResults = findViewById(R.id.gridSearchResults);
        carPlayGridStage = findViewById(R.id.carPlayGridStage);
        webFullscreenContainer = findViewById(R.id.webFullscreenContainer);
        layoutPageDots = findViewById(R.id.layoutPageDots);
        youtubeWebView = findViewById(R.id.youtubeWebView);
        txtSeekBadge = findViewById(R.id.txtSeekBadge);
        btnQuality = findViewById(R.id.btnQuality);
        btnPlayerMode = findViewById(R.id.btnPlayerMode);
        btnShowResults = findViewById(R.id.btnShowResults);
        btnPagePrev = findViewById(R.id.btnPagePrev);
        btnPageNext = findViewById(R.id.btnPageNext);

        layoutHudNavCenter = findViewById(R.id.layoutHudNavCenter);
        layoutRouteExpanded = findViewById(R.id.layoutRouteExpanded);
        layoutMapTopBanner = findViewById(R.id.layoutMapTopBanner);
        layoutMapThenPill = findViewById(R.id.layoutMapThenPill);
        txtMapThenText = findViewById(R.id.txtMapThenText);
        mapSpeedSignGauge = findViewById(R.id.mapSpeedSignGauge);
        layoutMapRightCapsule = findViewById(R.id.layoutMapRightCapsule);
        layoutMapZoomCapsule = findViewById(R.id.layoutMapZoomCapsule);
        layoutMapBottomCard = findViewById(R.id.layoutMapBottomCard);
        layoutMapTypePopover = findViewById(R.id.layoutMapTypePopover);
        layoutMapStepsSheet = findViewById(R.id.layoutMapStepsSheet);
        listMapStepsSheet = findViewById(R.id.listMapStepsSheet);
        btnMapStepsToggle = findViewById(R.id.btnMapStepsToggle);
        btnMapLayerPopover = findViewById(R.id.btnMapLayerPopover);
        btnPopMapStandard = findViewById(R.id.btnPopMapStandard);
        btnPopMapDark = findViewById(R.id.btnPopMapDark);
        btnPopMapSatellite = findViewById(R.id.btnPopMapSatellite);
        btnPopMapTraffic = findViewById(R.id.btnPopMapTraffic);
        progressMapRouteBar = findViewById(R.id.progressMapRouteBar);
        layoutMapCurrentRoad = findViewById(R.id.layoutMapCurrentRoad);
        txtMapRoadName = findViewById(R.id.txtMapRoadName);
        txtMapRoadSub = findViewById(R.id.txtMapRoadSub);
        layoutMapRoutePickerPanel = findViewById(R.id.layoutMapRoutePickerPanel);
        btnPickerBack = findViewById(R.id.btnPickerBack);
        btnPickerEditDest = findViewById(R.id.btnPickerEditDest);
        txtPickerOrigin = findViewById(R.id.txtPickerOrigin);
        txtPickerDest = findViewById(R.id.txtPickerDest);
        txtPickerRouteCount = findViewById(R.id.txtPickerRouteCount);
        containerPickerRouteCards = findViewById(R.id.containerPickerRouteCards);
        txtPickerOverviewDist = findViewById(R.id.txtPickerOverviewDist);
        txtPickerOverviewTime = findViewById(R.id.txtPickerOverviewTime);
        txtPickerOverviewRoads = findViewById(R.id.txtPickerOverviewRoads);
        btnPickerSteps = findViewById(R.id.btnPickerSteps);
        btnPickerStartNav = findViewById(R.id.btnPickerStartNav);
        bigRouteView = findViewById(R.id.bigRouteView);
        txtMiniTurn = findViewById(R.id.txtMiniTurn);
        txtMiniRouteSummary = findViewById(R.id.txtMiniRouteSummary);
        txtBigTurn = findViewById(R.id.txtBigTurn);
        txtBigTurnArrow = findViewById(R.id.txtBigTurnArrow);
        txtBigTurnDist = findViewById(R.id.txtBigTurnDist);
        txtBigRouteSummary = findViewById(R.id.txtBigRouteSummary);
        txtBigRouteNextDist = findViewById(R.id.txtBigRouteNextDist);
        btnBgAudio = findViewById(R.id.btnBgAudio);
        btnBtMix = findViewById(R.id.btnBtMix);
        btnFollowMode = findViewById(R.id.btnFollowMode);
        btnSwitchRoute = findViewById(R.id.btnSwitchRoute);
        btnMiniSwitchRoute = findViewById(R.id.btnMiniSwitchRoute);
        btnCancelRouteInMap = findViewById(R.id.btnCancelRouteInMap);
        btnVoiceNav = findViewById(R.id.btnVoiceNav);
        btnMapZoomIn = findViewById(R.id.btnMapZoomIn);
        btnMapZoomOut = findViewById(R.id.btnMapZoomOut);
        btnMap3D = findViewById(R.id.btnMap3D);
        btnMapCompass = findViewById(R.id.btnMapCompass);
        btnMapTheme = findViewById(R.id.btnMapTheme);
        btnRecenterCar = findViewById(R.id.btnRecenterCar);
        btnSimulateRoute = findViewById(R.id.btnSimulateRoute);
        kbLeftSlot = findViewById(R.id.kbLeftSlot);
        kbRightSlot = findViewById(R.id.kbRightSlot);
        btnKeyboardMode = findViewById(R.id.btnKeyboardMode);
        btnPlay = findViewById(R.id.btnPlay);
        imgSearchGlyph = findViewById(R.id.imgSearchGlyph);
        layoutMapSearchResults = findViewById(R.id.layoutMapSearchResults);
        txtMapSearchHeader = findViewById(R.id.txtMapSearchHeader);
        listMapSearchResults = findViewById(R.id.listMapSearchResults);
        layoutYtSuggestResults = findViewById(R.id.layoutYtSuggestResults);
        txtYtSuggestHeader = findViewById(R.id.txtYtSuggestHeader);
        listYtSuggestResults = findViewById(R.id.listYtSuggestResults);
        speedBubbleView = findViewById(R.id.speedBubbleView);
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private void applyIosTypography(TextView tv, float letterSpacing, boolean tabular) {
        if (tv == null) return;
        try {
            tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        } catch (Exception ignored) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (letterSpacing != 0f) {
                tv.setLetterSpacing(letterSpacing);
            }
            if (tabular) {
                tv.setFontFeatureSettings("tnum");
            }
        }
    }

    private void setupCarPlayChrome() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        wallpaperDarkVariant = prefs.getBoolean(KEY_WALLPAPER_DARK, true);
        wallpaperView.setTheme(
                prefs.getInt(KEY_WALLPAPER_THEME, CarPlayWallpaperView.THEME_IOS18_AURORA),
                wallpaperDarkVariant);
        rightPanelVisible = prefs.getBoolean(KEY_RIGHT_PANEL_VISIBLE, true);
        sideKeyboardMode = OneSideKeyboardHelper.normalizeMode(
                prefs.getInt(OneSideKeyboardHelper.KEY_SIDE_KB_MODE, OneSideKeyboardHelper.MODE_RIGHT));
        preferredQualityHeight = 0;
        preferredCompatTier = COMPAT_TIER_AUDIO_OR_WEB;
        preferredAudioOnly = true;
        preferWebYouTube = false;
        prefs.edit()
                .putBoolean(KEY_AUDIO_ONLY_MODE, true)
                .putBoolean(KEY_AUDIO_ONLY_MIGRATED_127, true)
                .apply();
        randomNextEnabled = prefs.getBoolean(KEY_RANDOM_NEXT, true);
        activeCompatTier = COMPAT_TIER_AUDIO_OR_WEB;
        compatAudioOnlyActive = true;
        currentActiveQualityLabel = "Audio";
        resizeModeIndex = Math.max(0, Math.min(ASPECT_MODES.length - 1, prefs.getInt(KEY_RESIZE_MODE_IDX, 0)));
        backgroundAudioEnabled = prefs.getBoolean(KEY_BG_AUDIO, true);
        btParallelAudioEnabled = prefs.getBoolean(KEY_BT_PARALLEL_AUDIO, true);
        mapDarkStyle = prefs.getBoolean(KEY_MAP_DARK, false);
        mapDisplaySettings.load(prefs, mapDarkStyle);
        mapDarkStyle = mapDisplaySettings.isDarkRendering();
        map3DEnabled = prefs.getBoolean(KEY_MAP_3D, true);
        mapHeadingUp = prefs.getBoolean(KEY_MAP_HEADING_UP, true);
        voiceNavEnabled = prefs.getBoolean(KEY_VOICE_NAV, true);
        virtualNavEnabled = prefs.getBoolean(KEY_VIRTUAL_NAV_ENABLED, false);
        VirtualNavService.syncOverlay(this, virtualNavEnabled);
        showSpeedGaugeEnabled = prefs.getBoolean(KEY_SHOW_SPEED_GAUGE, true);
        showTripStatsEnabled = prefs.getBoolean(KEY_SHOW_TRIP_STATS, true);
        gpsSpeedOffsetKmh = TripTelemetryTracker.clampGpsSpeedOffset(prefs.getInt(KEY_GPS_SPEED_OFFSET, 0));
        updateBgAudioButtonUi();
        updateBtMixButtonUi();
        applyRightPanelVisibility(false);

        if (!prefs.getBoolean("dock_v160_liquid26_set", false)) {
            customDockKeys.clear();
            customDockKeys.addAll(DockCustomizer.DEFAULT_KEYS);
            dockWidthDp = DockCustomizer.DEFAULT_DOCK_WIDTH_DP;
            DockCustomizer.saveDockKeys(prefs, customDockKeys);
            prefs.edit()
                    .putInt(DockCustomizer.KEY_DOCK_WIDTH_DP, dockWidthDp)
                    .putBoolean("dock_v160_liquid26_set", true)
                    .apply();
        } else {
            customDockKeys.clear();
            customDockKeys.addAll(DockCustomizer.loadDockKeys(prefs));
            dockWidthDp = DockCustomizer.clampDockWidthDp(
                    prefs.getInt(DockCustomizer.KEY_DOCK_WIDTH_DP, DockCustomizer.DEFAULT_DOCK_WIDTH_DP));
        }
        splitLeftRatio = SplitLayoutHelper.loadSavedRatio(
                prefs, SplitLayoutHelper.KEY_SPLIT_LEFT_RATIO,
                SplitLayoutHelper.DEFAULT_LEFT_RATIO,
                SplitLayoutHelper.MIN_LEFT_RATIO,
                SplitLayoutHelper.MAX_LEFT_RATIO);
        splitRightTopRatio = SplitLayoutHelper.loadSavedRatio(
                prefs, SplitLayoutHelper.KEY_SPLIT_RIGHT_TOP_RATIO,
                SplitLayoutHelper.DEFAULT_RIGHT_TOP_RATIO,
                SplitLayoutHelper.MIN_RIGHT_TOP_RATIO,
                SplitLayoutHelper.MAX_RIGHT_TOP_RATIO);
        SplitLayoutHelper.applyLinearWeights(cardMedia, rightWidgetsColumn, splitLeftRatio);
        SplitLayoutHelper.applyLinearWeights(telemetryCard, cardNowPlaying, splitRightTopRatio);

        rebuildDockItems();
        setupSplitResizeHandles();
        lastCalendarDayKey = fmtDayKey.format(new Date());
        tripTracker.loadFromPrefs(prefs, lastCalendarDayKey);
        updateTelemetryStatsUi();
        applyTelemetryVisibilityUi();

        if (btnAudioRandomToggle != null) {
            btnAudioRandomToggle.setOnClickListener(v -> {
                randomNextEnabled = !randomNextEnabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_RANDOM_NEXT, randomNextEnabled)
                        .apply();
                updateAudioStageUi();
                Toast.makeText(this,
                        randomNextEnabled ? "Hết bài: Tự chuyển ngẫu nhiên (BẬT)" : "Hết bài: Phát kế tiếp theo danh sách",
                        Toast.LENGTH_SHORT).show();
            });
        }
        if (btnAudioOpenList != null) {
            btnAudioOpenList.setOnClickListener(v -> toggleSearchResultsPanel());
        }
        if (btnAudioHistory != null) {
            btnAudioHistory.setOnClickListener(v -> {
                if (playedTrackHistory.isEmpty() && !searchHistory.isEmpty()) {
                    showYouTubeHistoryPanel(HISTORY_TAB_SEARCHES);
                } else {
                    showYouTubeHistoryPanel(HISTORY_TAB_PLAYED);
                }
            });
        }
        if (btnAudioFavorite != null) {
            btnAudioFavorite.setOnClickListener(v -> toggleActiveTrackFavorite());
        }
        if (btnAudioChannel != null) {
            btnAudioChannel.setOnClickListener(v -> openActiveTrackChannel());
        }
        if (btnAudioTryVideo != null) {
            btnAudioTryVideo.setVisibility(View.GONE);
            btnAudioTryVideo.setOnClickListener(null);
        }

        mediaButtonComponent = new ComponentName(this, MediaButtonReceiver.class);
        MediaButtonReceiver.setActiveHandler(this::handleHardwareMediaKey);
        initSteeringWheelSessionOnly();

        if (imgSearchGlyph != null) {
            imgSearchGlyph.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_SEARCH, 16, 0xFFFF5269));
        }

        ImageView imgMiniRemoteBadge = findViewById(R.id.imgMiniRemoteBadge);
        imgMiniRemoteBadge.setImageDrawable(CarPlayIcons.createSquircleIcon(this, CarPlayIcons.ICON_PHONE_CARPLAY, 28));

        ImageView imgRemoteChevron = findViewById(R.id.imgRemoteChevron);
        imgRemoteChevron.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_CHEVRON, 14, 0xFF8E8E93));

        ImageView imgSheetPhoneIcon = findViewById(R.id.imgSheetPhoneIcon);
        imgSheetPhoneIcon.setImageDrawable(CarPlayIcons.createSquircleIcon(this, CarPlayIcons.ICON_PHONE_CARPLAY, 44));

        btnDashPrev.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PREV, 22, 0xFFFFFFFF));
        btnDashNext.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_NEXT, 22, 0xFFFFFFFF));
        if (btnStagePrev != null) {
            btnStagePrev.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PREV, 20, 0xFFFFFFFF));
        }
        if (btnStageNext != null) {
            btnStageNext.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_NEXT, 20, 0xFFFFFFFF));
        }

        iconPlay = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PLAY, 26, 0xFFFFFFFF);
        iconPause = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PAUSE, 26, 0xFFFFFFFF);
        iconVinylPlayDark = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PLAY, 24, 0xFF141824);
        iconVinylPauseDark = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_PAUSE, 24, 0xFF141824);
        iconFsEnter = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_FULLSCREEN_ON, 18, 0xFFFFFFFF);
        iconFsExit = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_FULLSCREEN_OFF, 18, 0xFFFFFFFF);
        iconHomeGrid = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_SQUARE_HOME, 26, 0xF5FFFFFF);
        iconHomeDash = CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_DASHBOARD, 26, 0xF5FFFFFF);

        btnDashPlayPause.setImageDrawable(iconVinylPlayDark);
        if (btnStagePlayPause != null) {
            btnStagePlayPause.setImageDrawable(iconVinylPlayDark);
        }
        if (btnMediaBack != null) {
            btnMediaBack.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_BACK_ARROW, 18, 0xFFF5E6E4));
            btnMediaBack.setOnClickListener(v -> handleMediaCardBack());
            updateMediaBackButtonUi();
        }
        if (imgTopYtLogo != null) {
            imgTopYtLogo.setImageDrawable(CarPlayIcons.createYouTubeLogoBadge(this, 24, 17));
            imgTopYtLogo.setOnClickListener(v -> returnToYouTubeHub(YT_NAV_HOME));
        }
        if (imgNavYtLogo != null) {
            imgNavYtLogo.setImageDrawable(CarPlayIcons.createYouTubeLogoBadge(this, 28, 19));
        }
        if (btnYtTopHome != null) {
            btnYtTopHome.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_HOME, 16, 0xFFFFFFFF));
            btnYtTopHome.setOnClickListener(v -> returnToYouTubeHub(YT_NAV_HOME));
        }
        if (btnToggleRightPanel != null) {
            btnToggleRightPanel.setImageDrawable(
                    CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_SIDEBAR, 18, 0xFFFFFFFF));
            btnToggleRightPanel.setOnClickListener(v -> toggleRightPanelVisible());
            updateRightPanelToggleButtonUi();
        }
        if (btnKeyboardMode != null) {
            btnKeyboardMode.setImageDrawable(
                    CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_KEYBOARD, 16, 0xFFFFFFFF));
            updateKeyboardModeButtonUi();
        }
        if (btnMapFullscreen != null) {
            btnMapFullscreen.setImageDrawable(iconFsEnter);
        }
        btnCarPlayHome.setImageDrawable(iconHomeGrid);
        updateDockHighlights();
    }

    private void toggleRightPanelVisible() {
        if (sideKeyboardVisible) {
            hideOneSideKeyboard();
        }
        rightPanelVisible = !rightPanelVisible;
        if (rightPanelVisible && isFullscreen) {
            setFullscreen(false);
        }
        applyRightPanelVisibility(true);
    }

    private void applyRightPanelVisibility(boolean savePref) {
        if (savePref) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_RIGHT_PANEL_VISIBLE, rightPanelVisible)
                    .apply();
        }
        if (!isFullscreen && !sideKeyboardVisible) {
            int vis = rightPanelVisible ? View.VISIBLE : View.GONE;
            if (rightWidgetsColumn != null) rightWidgetsColumn.setVisibility(vis);
            if (spacerCards != null) spacerCards.setVisibility(vis);
        }
        updateRightPanelToggleButtonUi();
        updateYouTubeGridColumnsDeferred();
    }

    private void updateYouTubeGridColumnsDeferred() {
        if (gridYtHomeFeed != null) {
            gridYtHomeFeed.post(this::updateYouTubeGridColumns);
        }
    }

    private void updateYouTubeGridColumns() {
        int thresholdPx = CarPlayIcons.dp(this, 780);
        if (gridYtHomeFeed != null) {
            int w = gridYtHomeFeed.getWidth();
            int cols = (w >= thresholdPx || (!rightPanelVisible && w == 0)) ? 3 : 2;
            if (gridYtHomeFeed.getNumColumns() != cols) {
                gridYtHomeFeed.setNumColumns(cols);
            }
        }
        if (gridSearchResults != null) {
            int sw = gridSearchResults.getWidth();
            int cols = (sw >= thresholdPx || (!rightPanelVisible && sw == 0)) ? 3 : 2;
            if (gridSearchResults.getNumColumns() != cols) {
                gridSearchResults.setNumColumns(cols);
            }
        }
    }

    private void updateRightPanelToggleButtonUi() {
        if (btnToggleRightPanel == null) return;
        btnToggleRightPanel.setAlpha(rightPanelVisible ? 1.0f : 0.45f);
        btnToggleRightPanel.setBackgroundResource(rightPanelVisible
                ? R.drawable.bg_carplay_btn_blue
                : R.drawable.bg_carplay_btn_secondary);
    }

    private void updateDockHighlights() {
        boolean sheetOpen = layoutRemoteSheet.getVisibility() == View.VISIBLE;
        boolean ytActive = !isShowingAppGrid && !isShowingWallpaperPicker && !isRouteExpanded && !sheetOpen;
        for (int i = 0; i < dockItemViews.size() && i < customDockKeys.size(); i++) {
            ImageView iv = dockItemViews.get(i);
            String key = customDockKeys.get(i);
            boolean active = false;
            if (DockCustomizer.KEY_MAP.equals(key)) {
                active = isRouteExpanded && !isShowingAppGrid && !isShowingWallpaperPicker && !sheetOpen;
            } else if (DockCustomizer.KEY_MUSIC.equals(key)) {
                active = ytActive;
            } else if (DockCustomizer.KEY_REMOTE.equals(key)) {
                active = sheetOpen;
            } else if (DockCustomizer.KEY_WALLPAPER.equals(key)) {
                active = isShowingWallpaperPicker && !sheetOpen;
            }
            if (DockCustomizer.KEY_CALENDAR.equals(key) && !active) {
                iv.setAlpha(0.95f);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB_MR1) {
                    iv.setScaleX(1.0f);
                    iv.setScaleY(1.0f);
                }
            } else {
                setDockIconActive(iv, active);
            }
        }
        btnCarPlayHome.setImageDrawable((isShowingAppGrid || isShowingWallpaperPicker) ? iconHomeDash : iconHomeGrid);
    }

    private static void setDockIconActive(View iconView, boolean active) {
        if (iconView == null) return;
        iconView.setAlpha(active ? 1.0f : 0.90f);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB_MR1) {
            iconView.setScaleX(1.0f);
            iconView.setScaleY(1.0f);
        }
    }

    private void showAppGridPage(boolean showGrid) {
        if (isShowingWallpaperPicker) {
            hideWallpaperPickerLayoutOnly();
        }
        if (showGrid && isFullscreen) {
            setFullscreen(false);
        }
        isShowingAppGrid = showGrid;
        layoutDashboard.setVisibility(showGrid ? View.GONE : View.VISIBLE);
        layoutAppGrid.setVisibility(showGrid ? View.VISIBLE : View.GONE);
        if (showGrid) {
            hideKeyboard();
            if (!gridTiles.isEmpty() && carPlayGridStage.getChildCount() == 0) {
                setGridPage(currentGridPage, 0);
            }
        } else {
            clearHiddenGridMemory();
        }
        updateDockHighlights();
    }

    private void hideWallpaperPickerLayoutOnly() {
        isShowingWallpaperPicker = false;
        if (layoutWallpaperPicker != null) {
            layoutWallpaperPicker.setVisibility(View.GONE);
            layoutWallpaperPicker.removeAllViews();
        }
    }

    private void showWallpaperPickerPage(boolean show, boolean returnToGrid) {
        if (!show) {
            hideWallpaperPickerLayoutOnly();
            showAppGridPage(wallpaperReturnToGrid);
            return;
        }
        if (isFullscreen) {
            setFullscreen(false);
        }
        wallpaperReturnToGrid = returnToGrid;
        isShowingWallpaperPicker = true;
        isShowingAppGrid = false;
        hideKeyboard();
        layoutDashboard.setVisibility(View.GONE);
        layoutAppGrid.setVisibility(View.GONE);
        clearHiddenGridMemory();
        if (layoutWallpaperPicker != null) {
            layoutWallpaperPicker.setVisibility(View.VISIBLE);
            WallpaperPickerHelper.buildIntoContainer(
                    this,
                    layoutWallpaperPicker,
                    wallpaperView.getThemeIndex(),
                    wallpaperView.isDarkVariant(),
                    new WallpaperPickerHelper.Callback() {
                        @Override
                        public void onWallpaperSelected(int themeIndex, boolean darkVariant) {
                            wallpaperDarkVariant = darkVariant;
                            wallpaperView.setTheme(themeIndex, darkVariant);
                            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                                    .edit()
                                    .putInt(KEY_WALLPAPER_THEME, wallpaperView.getThemeIndex())
                                    .putBoolean(KEY_WALLPAPER_DARK, darkVariant)
                                    .apply();
                        }

                        @Override
                        public void onCloseRequested() {
                            showWallpaperPickerPage(false, false);
                        }
                    });
        }
        updateDockHighlights();
    }

    private void clearHiddenGridMemory() {
        if (carPlayGridStage != null) {
            carPlayGridStage.removeAllViews();
        }
        for (int i = 0; i < gridTiles.size(); i++) {
            gridTiles.get(i).cachedIcon = null;
        }
    }

    private void enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            );
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            );
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            enableImmersiveMode();
        }
    }

    private void startGpsUpdates() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                txtGpsStatus.setText("Chờ cấp quyền GPS...");
                dotGps.setBackgroundResource(R.drawable.bg_dot_amber);
                if (!askedLocationPermission) {
                    askedLocationPermission = true;
                    if (!hasLocalMediaPermission()) {
                        requestPermissions(new String[]{
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.READ_EXTERNAL_STORAGE
                        }, REQ_LOCATION_PERM);
                    } else {
                        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOCATION_PERM);
                    }
                }
                return;
            }
        }
        if (locationManager == null) {
            txtGpsStatus.setText("Thiết bị không có GPS");
            dotGps.setBackgroundResource(R.drawable.bg_dot_red);
            return;
        }
        try {
            seedLastKnownLocation();
            List<String> providers = locationManager.getAllProviders();
            if (providers == null || !providers.contains(LocationManager.GPS_PROVIDER)) {
                txtGpsStatus.setText("Không tìm thấy GPS");
                dotGps.setBackgroundResource(R.drawable.bg_dot_red);
                return;
            }
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                if (hasLastGpsFix) {
                    txtGpsStatus.setText("GPS sẵn sàng");
                    dotGps.setBackgroundResource(R.drawable.bg_dot_green);
                } else {
                    txtGpsStatus.setText("Đang dò tín hiệu GPS...");
                    dotGps.setBackgroundResource(R.drawable.bg_dot_amber);
                }
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 800L, 0f, gpsListener);
            } else {
                txtGpsStatus.setText("GPS đang tắt");
                dotGps.setBackgroundResource(R.drawable.bg_dot_red);
            }
        } catch (SecurityException e) {
            txtGpsStatus.setText("Thiếu quyền vị trí GPS");
            dotGps.setBackgroundResource(R.drawable.bg_dot_red);
        } catch (Exception e) {
            txtGpsStatus.setText("GPS không khả dụng");
            dotGps.setBackgroundResource(R.drawable.bg_dot_red);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION_PERM && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startGpsUpdates();
            if (hasLocalMediaPermission()) {
                refreshUsbStorageAndMediaAsync(false);
            }
        } else if (requestCode == REQ_BT_PERM && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showBluetoothManagerDialog();
        } else if (requestCode == REQ_STORAGE_PERM) {
            if (hasLocalMediaPermission()) {
                loadLocalMediaAsync(true);
                refreshUsbStorageAndMediaAsync(false);
            } else {
                Toast.makeText(this, "Cần cấp quyền bộ nhớ để hiện nhạc & video tải về", Toast.LENGTH_SHORT).show();
            }
            showYouTubeHistoryPanel(HISTORY_TAB_LOCAL);
        }
    }

    private void stopGpsUpdates() {
        if (locationManager != null) {
            try {
                locationManager.removeUpdates(gpsListener);
            } catch (Exception ignored) {
            }
        }
    }

    private static boolean isSoftwareCodecInfo(MediaCodecInfo info) {
        if (info == null) return false;
        String name = info.name != null ? info.name.toLowerCase(Locale.ROOT) : "";
        if (name.startsWith("omx.google.") || name.startsWith("c2.android.") || name.startsWith("omx.ffmpeg.")) {
            return true;
        }
        return !MimeTypes.isVideo(info.mimeType) && info.softwareOnly;
    }

    private static final MediaCodecSelector SOFTWARE_FIRST_CODEC_SELECTOR =
            (mimeType, requiresSecureDecoder, requiresTunnelingDecoder) -> {
                List<MediaCodecInfo> raw = MediaCodecSelector.DEFAULT.getDecoderInfos(
                        mimeType, requiresSecureDecoder, requiresTunnelingDecoder);
                if (!MimeTypes.isVideo(mimeType)) {
                    return raw;
                }
                List<MediaCodecInfo> sw = new ArrayList<>();
                for (MediaCodecInfo info : raw) {
                    if (isSoftwareCodecInfo(info)) {
                        sw.add(info);
                    }
                }
                return sw.isEmpty() ? raw : sw;
            };

    private PlayerView getActivePlayerView() {
        boolean useTex = activeCompatTier >= COMPAT_TIER_SW_TEXTURE && playerViewTexture != null;
        return useTex ? playerViewTexture : playerView;
    }

    private void setupPlayer() {
        playerView = findViewById(R.id.playerView);
        playerViewTexture = findViewById(R.id.playerViewTexture);

        exoDoubleTapDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                PlayerView pv = getActivePlayerView();
                if (webEngineActive || player == null || pv == null) return false;
                boolean rewind = e.getX() < (pv.getWidth() * 0.45f);
                boolean forward = e.getX() > (pv.getWidth() * 0.55f);
                if (!rewind && !forward) return false;
                long delta = rewind ? -10000L : 10000L;
                long dur = player.getDuration() > 0 ? player.getDuration() : Long.MAX_VALUE;
                long target = Math.max(0L, Math.min(dur, player.getCurrentPosition() + delta));
                player.seekTo(target);
                showSeekBadge(rewind ? "↺ -10s" : "+10s ↻");
                return true;
            }
        });

        exoPlayerListener = new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (!webEngineActive) {
                    updateNowPlayingUi();
                    updateMediaSessionState();
                }
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (webEngineActive) return;
                if (playbackState == Player.STATE_BUFFERING) {
                    progressVideo.setVisibility(View.VISIBLE);
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
                } else if (playbackState == Player.STATE_READY) {
                    progressVideo.setVisibility(View.GONE);
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_green);
                    layoutIdleWelcome.setVisibility(View.GONE);
                    updateYouTubeTopBarReturnHomeUi();
                    if (compatAudioOnlyActive) {
                        txtVideoStatus.setText("[Audio] " + currentTrackTitle);
                    } else {
                        txtVideoStatus.setText(currentTrackTitle);
                        if (activeCompatTier >= COMPAT_TIER_SW_SURFACE
                                && activeCompatTier <= COMPAT_TIER_SW_TEXTURE
                                && activeCompatTier != preferredCompatTier) {
                            saveCompatDecoderTier(activeCompatTier);
                        }
                    }
                    updateAudioStageUi();
                    updateAdjustmentButtonsUi();
                } else if (playbackState == Player.STATE_ENDED) {
                    progressVideo.setVisibility(View.GONE);
                    playNextTrackOrRandomRelated(false, requestSeq);
                }
                updateNowPlayingUi();
                updateMediaSessionState();
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                if (webEngineActive) return;
                if (!compatAudioOnlyActive && !preferredAudioOnly
                        && isDecoderOrRenderFailure(error) && tryRecoverFromDecodingError(error)) {
                    return;
                }
                if (error.getCause() instanceof HttpDataSource.InvalidResponseCodeException) {
                    int code = ((HttpDataSource.InvalidResponseCodeException) error.getCause()).responseCode;
                    if ((code == 403 || code == 416) && !hlsFallback403Attempted && currentStreamResult != null
                            && !currentStreamResult.isHls && currentStreamResult.hlsFallbackUrl != null
                            && !currentStreamResult.hlsFallbackUrl.isEmpty() && player != null) {
                        hlsFallback403Attempted = true;
                        currentActiveVideoUrl = currentStreamResult.hlsFallbackUrl;
                        currentActiveQualityLabel = compatAudioOnlyActive ? "Audio" : "HLS";
                        setLoadingState(compatAudioOnlyActive ? "Đang chuyển luồng nhạc dự phòng..." : "Đang chuyển luồng HLS (403)...");
                        MediaSource hlsSrc = buildMediaSource(currentStreamResult.hlsFallbackUrl, null, true);
                        applyExoQualityAndSpeed();
                        updateAdjustmentButtonsUi();
                        updateAudioStageUi();
                        player.setMediaSource(hlsSrc);
                        player.prepare();
                        player.play();
                        return;
                    }
                    if ((code == 403 || code == 416) && !reResolved403Attempted
                            && activeWebVideoId != null && !activeWebVideoId.isEmpty()
                            && YouTubeResolver.extractVideoId(activeWebVideoId) != null) {
                        reResolved403Attempted = true;
                        final long resumePosMs = player != null ? Math.max(0L, player.getCurrentPosition()) : 0L;
                        final int errSeq = requestSeq;
                        final String vid = activeWebVideoId;
                        final String rTitle = currentTrackTitle;
                        final String rAuthor = currentTrackSub;
                        setLoadingState("Đang làm mới luồng phát...");
                        ytResolver.resolve(vid, getEffectiveMaxResolveHeight(), preferredAudioOnly, new YouTubeResolver.ResolveCallback() {
                            @Override
                            public void onSuccess(YouTubeResolver.StreamResult result) {
                                if (errSeq != requestSeq) return;
                                playResolvedStream(result, rTitle, rAuthor);
                                if (resumePosMs > 2000L && player != null) {
                                    player.seekTo(resumePosMs);
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (errSeq != requestSeq) return;
                                if (!webAudioFallbackAttempted) {
                                    webAudioFallbackAttempted = true;
                                    playYouTubeAudioInWebView(vid, rTitle, rAuthor, errSeq);
                                } else if (currentResults.size() > 1) {
                                    playNextTrackOrRandomRelated(false, errSeq);
                                } else {
                                    setErrorState(message);
                                }
                            }
                        });
                        return;
                    }
                }
                progressVideo.setVisibility(View.GONE);
                dotVideo.setBackgroundResource(R.drawable.bg_dot_red);
                if (!webAudioFallbackAttempted && activeWebVideoId != null && !activeWebVideoId.isEmpty()
                        && YouTubeResolver.extractVideoId(activeWebVideoId) != null) {
                    webAudioFallbackAttempted = true;
                    playYouTubeAudioInWebView(activeWebVideoId, currentTrackTitle, currentTrackSub, requestSeq);
                    return;
                }
                if (currentResults.size() > 1) {
                    playNextTrackOrRandomRelated(false, requestSeq);
                    return;
                }
                String detail = error.getErrorCodeName();
                if (error.getCause() instanceof HttpDataSource.InvalidResponseCodeException) {
                    int code = ((HttpDataSource.InvalidResponseCodeException) error.getCause()).responseCode;
                    detail = "HTTP " + code;
                }
                setErrorState("Lỗi phát (" + detail + ")");
            }
        };

        rebuildExoPlayerForTier(activeCompatTier, false);
        setupWebYouTubePlayer();
    }

    private void rebuildExoPlayerForTier(int tier, boolean showVideoSurface) {
        int normalizedTier = tier >= COMPAT_TIER_SW_TEXTURE ? COMPAT_TIER_SW_TEXTURE
                : (tier == COMPAT_TIER_SW_SURFACE ? COMPAT_TIER_SW_SURFACE : COMPAT_TIER_DEFAULT);
        if (playerView != null) {
            playerView.hideController();
            playerView.setPlayer(null);
        }
        if (playerViewTexture != null) {
            playerViewTexture.hideController();
            playerViewTexture.setPlayer(null);
        }
        if (player != null) {
            if (exoPlayerListener != null) {
                player.removeListener(exoPlayerListener);
            }
            player.release();
            player = null;
        }

        // Tuned strictly for 1GB RAM Android 4.x head units: 6MB buffer cap + decoder fallback
        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setAllocator(new DefaultAllocator(true, 16 * 1024))
                .setBufferDurationsMs(3500, 12000, 1200, 2200)
                .setTargetBufferBytes(6 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build();
        DefaultRenderersFactory renderersFactory = new DefaultRenderersFactory(this)
                .setEnableDecoderFallback(true);
        if (normalizedTier >= COMPAT_TIER_SW_SURFACE) {
            renderersFactory.forceDisableMediaCodecAsynchronousQueueing();
            renderersFactory.setMediaCodecSelector(SOFTWARE_FIRST_CODEC_SELECTOR);
        }

        player = new ExoPlayer.Builder(this, renderersFactory)
                .setLoadControl(loadControl)
                .setSeekBackIncrementMs(10000L)
                .setSeekForwardIncrementMs(10000L)
                .build();
        playerBuiltTier = normalizedTier;
        // Không tự dừng nhạc app khi giọng chỉ đường Maps hoặc thông báo Bluetooth phát lên
        player.setWakeMode(C.WAKE_MODE_NETWORK);
        player.setAudioAttributes(
                new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                false
        );
        if (exoPlayerListener != null) {
            player.addListener(exoPlayerListener);
        }

        boolean useTex = normalizedTier >= COMPAT_TIER_SW_TEXTURE && playerViewTexture != null;
        PlayerView activePv = useTex ? playerViewTexture : playerView;
        PlayerView inactivePv = useTex ? playerView : playerViewTexture;
        if (inactivePv != null) {
            inactivePv.setVisibility(View.GONE);
        }
        if (activePv != null) {
            if (showVideoSurface) {
                activePv.setVisibility(View.VISIBLE);
            }
            bindPlayerViewControls(activePv);
            activePv.setPlayer(player);
        }
        applyExoQualityAndSpeed();
    }

    private void ensurePlayerMatchesTier(int tier, boolean showVideoSurface) {
        int needed = tier >= COMPAT_TIER_SW_TEXTURE ? COMPAT_TIER_SW_TEXTURE
                : (tier == COMPAT_TIER_SW_SURFACE ? COMPAT_TIER_SW_SURFACE : COMPAT_TIER_DEFAULT);
        if (player == null || playerBuiltTier != needed) {
            rebuildExoPlayerForTier(needed, showVideoSurface);
        } else {
            boolean useTex = needed >= COMPAT_TIER_SW_TEXTURE && playerViewTexture != null;
            PlayerView activePv = useTex ? playerViewTexture : playerView;
            PlayerView inactivePv = useTex ? playerView : playerViewTexture;
            if (inactivePv != null) {
                inactivePv.hideController();
                inactivePv.setPlayer(null);
                inactivePv.setVisibility(View.GONE);
            }
            if (activePv != null) {
                if (showVideoSurface) {
                    activePv.setVisibility(View.VISIBLE);
                }
                bindPlayerViewControls(activePv);
                if (activePv.getPlayer() != player) {
                    activePv.setPlayer(player);
                }
            }
        }
    }

    private void bindPlayerViewControls(PlayerView pv) {
        if (pv == null) return;
        pv.setControllerShowTimeoutMs(3000);
        pv.setControllerAutoShow(!webEngineActive && currentStreamResult != null);
        pv.setResizeMode(ASPECT_MODES[resizeModeIndex]);
        pv.hideController();

        btnYtPrev = pv.findViewById(R.id.btnYtPrev);
        btnYtNext = pv.findViewById(R.id.btnYtNext);
        btnYtOverlaySettings = pv.findViewById(R.id.btnYtOverlaySettings);
        txtYtOverlayMeta = pv.findViewById(R.id.txtYtOverlayMeta);
        if (btnYtPrev != null) {
            btnYtPrev.setOnClickListener(v -> handleRemoteAction("prev"));
        }
        if (btnYtNext != null) {
            btnYtNext.setOnClickListener(v -> handleRemoteAction("next"));
        }
        if (btnYtOverlaySettings != null) {
            btnYtOverlaySettings.setOnClickListener(v -> showYouTubeSettingsMenu());
        }
        if (exoDoubleTapDetector != null) {
            pv.setOnTouchListener((v, ev) -> {
                exoDoubleTapDetector.onTouchEvent(ev);
                return false;
            });
        }
    }

    private static boolean isDecoderOrRenderFailure(PlaybackException error) {
        if (error == null) return false;
        int code = error.errorCode;
        if (code == PlaybackException.ERROR_CODE_DECODING_FAILED
                || code == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
                || code == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED
                || code == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
                || code == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
                || code == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED
                || code == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED) {
            return true;
        }
        Throwable cause = error.getCause();
        return (cause instanceof MediaCodecDecoderException)
                || (cause instanceof MediaCodecRenderer.DecoderInitializationException);
    }

    private boolean tryRecoverFromDecodingError(PlaybackException error) {
        if (currentStreamResult == null) return false;
        long resumeMs = player != null ? Math.max(0L, player.getCurrentPosition()) : 0L;
        int nextTier = activeCompatTier + 1;

        if (nextTier == COMPAT_TIER_HLS_TEXTURE
                && (currentStreamResult.isHls
                || currentStreamResult.hlsFallbackUrl == null
                || currentStreamResult.hlsFallbackUrl.isEmpty())) {
            nextTier++;
        }
        if (nextTier > COMPAT_TIER_AUDIO_OR_WEB) {
            return false;
        }

        if (nextTier == COMPAT_TIER_SW_SURFACE || nextTier == COMPAT_TIER_SW_TEXTURE) {
            activeCompatTier = nextTier;
            compatAudioOnlyActive = false;
            YouTubeResolver.QualityOption safeOpt = currentStreamResult.findBestForMaxHeight(360);
            String vUrl = safeOpt != null ? safeOpt.videoUrl
                    : (!currentActiveVideoUrl.isEmpty() ? currentActiveVideoUrl : currentStreamResult.videoUrl);
            currentActiveVideoUrl = vUrl != null ? vUrl : "";
            currentActiveQualityLabel = safeOpt != null ? safeOpt.label : currentActiveQualityLabel;
            setLoadingState(nextTier == COMPAT_TIER_SW_SURFACE
                    ? "Đang chuyển giải mã phần mềm..."
                    : "Đang chuyển TextureView tương thích...");
            ensurePlayerMatchesTier(activeCompatTier, true);
            MediaSource source = buildMediaSource(currentActiveVideoUrl, currentStreamResult.audioUrl, currentStreamResult.isHls);
            applyExoQualityAndSpeed();
            updateAdjustmentButtonsUi();
            player.setMediaSource(source);
            if (resumeMs > 0L) player.seekTo(resumeMs);
            player.prepare();
            player.play();
            return true;
        }

        if (nextTier == COMPAT_TIER_HLS_TEXTURE) {
            activeCompatTier = COMPAT_TIER_HLS_TEXTURE;
            compatAudioOnlyActive = false;
            currentActiveVideoUrl = currentStreamResult.hlsFallbackUrl;
            currentActiveQualityLabel = "HLS";
            setLoadingState("Đang chuyển luồng HLS tương thích...");
            ensurePlayerMatchesTier(COMPAT_TIER_SW_TEXTURE, true);
            MediaSource source = buildMediaSource(currentStreamResult.hlsFallbackUrl, null, true);
            applyExoQualityAndSpeed();
            updateAdjustmentButtonsUi();
            player.setMediaSource(source);
            if (resumeMs > 0L) player.seekTo(resumeMs);
            player.prepare();
            player.play();
            return true;
        }

        if (nextTier == COMPAT_TIER_AUDIO_OR_WEB) {
            activeCompatTier = COMPAT_TIER_AUDIO_OR_WEB;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
                    && activeWebVideoId != null && !activeWebVideoId.isEmpty()) {
                Toast.makeText(this, "Đang chuyển sang YouTube Gốc tương thích", Toast.LENGTH_SHORT).show();
                playYouTubeInWebView(activeWebVideoId, currentTrackTitle, currentTrackSub, requestSeq);
                return true;
            }
            boolean hasSepAudio = currentStreamResult.audioUrl != null && !currentStreamResult.audioUrl.isEmpty();
            String audioOrFallback = hasSepAudio ? currentStreamResult.audioUrl : currentActiveVideoUrl;
            if (audioOrFallback != null && !audioOrFallback.isEmpty()) {
                compatAudioOnlyActive = true;
                saveAudioOnlyPreference(true);
                currentActiveQualityLabel = "Audio";
                setLoadingState("Màn xe không giải mã hình — đang phát Chỉ Nhạc...");
                Toast.makeText(this, "Chuyển sang Chỉ phát nhạc (Audio-Only) ổn định trên đầu xe", Toast.LENGTH_LONG).show();
                ensurePlayerMatchesTier(COMPAT_TIER_SW_TEXTURE, true);
                if (playerView != null) playerView.setVisibility(View.GONE);
                if (playerViewTexture != null) playerViewTexture.setVisibility(View.GONE);
                MediaSource source = buildMediaSource(audioOrFallback, null, !hasSepAudio && currentStreamResult.isHls);
                applyExoQualityAndSpeed();
                updateAdjustmentButtonsUi();
                updateAudioStageUi();
                player.setMediaSource(source);
                if (resumeMs > 0L) player.seekTo(resumeMs);
                player.prepare();
                player.play();
                updateMediaSessionState();
                return true;
            }
        }
        return false;
    }

    private void saveAudioOnlyPreference(boolean enabled) {
        // Strictly Audio-Only across head unit builds to avoid video decoder failures.
        preferredAudioOnly = true;
        compatAudioOnlyActive = true;
        preferWebYouTube = false;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_AUDIO_ONLY_MODE, true)
                .apply();
    }

    private void saveCompatDecoderTier(int tier) {
        preferredCompatTier = Math.max(COMPAT_TIER_DEFAULT, Math.min(COMPAT_TIER_SW_TEXTURE, tier));
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_COMPAT_DECODER_TIER, preferredCompatTier)
                .apply();
    }

    private String getCompatTierLabel(int tier) {
        if (tier == COMPAT_TIER_SW_SURFACE) return "Phần mềm CPU (SW)";
        if (tier >= COMPAT_TIER_SW_TEXTURE) return "Phần mềm + TextureView";
        return "Tự động (Mặc định)";
    }

    private void showSeekBadge(String text) {
        if (txtSeekBadge == null) return;
        txtSeekBadge.setText(text);
        txtSeekBadge.setVisibility(View.VISIBLE);
        mainHandler.removeCallbacks(hideSeekBadgeTask);
        mainHandler.postDelayed(hideSeekBadgeTask, 700L);
    }

    private final Runnable hideSeekBadgeTask = () -> {
        if (txtSeekBadge != null) {
            txtSeekBadge.setVisibility(View.GONE);
        }
    };

    private void setupWebYouTubePlayer() {
        if (youtubeWebView == null) {
            return;
        }
        WebSettings ws = youtubeWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        youtubeWebView.addJavascriptInterface(new AndroidYtBridge(), "AndroidYtBridge");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            ws.setMediaPlaybackRequiresUserGesture(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        youtubeWebView.setBackgroundColor(Color.BLACK);
        youtubeWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
                if (newProgress >= 35 && webEngineActive && webFallbackMobileMode) {
                    String u = view.getUrl();
                    if (u != null && u.contains("m.youtube.com/watch")) {
                        injectMobileTheaterHook();
                    }
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (webAudioOnlyMode) {
                    if (callback != null) callback.onCustomViewHidden();
                    return;
                }
                if (webCustomView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                webCustomView = view;
                webCustomCallback = callback;
                webFullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                webFullscreenContainer.setVisibility(View.VISIBLE);
                enableImmersiveMode();
            }

            @Override
            public void onHideCustomView() {
                if (webCustomView == null) return;
                webFullscreenContainer.removeView(webCustomView);
                webFullscreenContainer.setVisibility(View.GONE);
                webCustomView = null;
                if (webCustomCallback != null) {
                    webCustomCallback.onCustomViewHidden();
                    webCustomCallback = null;
                }
                enableImmersiveMode();
            }
        });
        youtubeWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return shouldBlockNavigation(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && request != null && request.getUrl() != null) {
                    return shouldBlockNavigation(request.getUrl().toString());
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (!webEngineActive) return;
                if (url != null && url.contains("/yt-embed")) {
                    webEmbedLoaded = true;
                    evalWebJs("ytSetRate(" + SPEED_VALUES[speedIndex] + ");");
                } else if (webFallbackMobileMode && url != null && url.contains("m.youtube.com/watch")) {
                    injectMobileTheaterHook();
                }
            }
        });
    }

    private boolean shouldBlockNavigation(String url) {
        if (url == null) return true;
        return !(url.startsWith("http://localhost")
                || url.startsWith("https://www.youtube.com")
                || url.startsWith("https://m.youtube.com")
                || url.startsWith("https://music.youtube.com")
                || url.startsWith("https://consent.youtube.com")
                || url.startsWith("https://youtu.be")
                || url.startsWith("https://www.youtube-nocookie.com"));
    }

    private void injectMobileTheaterHook() {
        String js = "(function(){"
                + "if(window.__carYtHook)return;window.__carYtHook=true;"
                + "window.__carUserPaused=false;"
                + "window.__carTargetVolume=" + getCurrentMixedVolume() + ";"
                + "var st=document.createElement('style');"
                + "st.innerHTML='ytm-mobile-topbar-renderer,.ytm-autonav-bar,ytm-comments-entry-point-header-renderer{display:none!important;}';"
                + "document.head.appendChild(st);"
                + "setInterval(function(){"
                + "  var skipBtn=document.querySelector('.ytp-ad-skip-button,.ytp-skip-ad-button,.ytp-ad-skip-button-modern');"
                + "  if(skipBtn){try{skipBtn.click();}catch(e){}}"
                + "  var btns=document.querySelectorAll('.ytp-unmute,button,[role=\"button\"]');"
                + "  for(var bi=0;bi<btns.length;bi++){"
                + "    var b=btns[bi];if(!b||b.offsetParent===null)continue;"
                + "    var lbl=((b.getAttribute('aria-label')||'')+' '+(b.innerText||b.textContent||'')).toLowerCase();"
                + "    if(b.classList.contains('ytp-unmute')||lbl.indexOf('unmute')>=0||lbl.indexOf('bật tiếng')>=0"
                + "       ||lbl.indexOf('accept all')>=0||lbl.indexOf('chấp nhận tất cả')>=0||lbl.indexOf('tôi đồng ý')>=0){"
                + "      try{b.click();}catch(e){}"
                + "    }"
                + "  }"
                + "  var v=document.querySelector('video');"
                + "  if(!v)return;"
                + "  if(!v.__carBound){v.__carBound=true;v.__carEndedSent=false;v.__carStarted=false;v.__carLastTime=-1;v.__carPlayTries=0;v.__carStallTicks=0;"
                + "    v.playbackRate=" + SPEED_VALUES[speedIndex] + ";"
                + "    try{v.muted=false;v.volume=(window.__carTargetVolume!=null?window.__carTargetVolume:1.0);}catch(e){}"
                + "    v.play().catch(function(){});"
                + "    v.addEventListener('ended',function(){if(v.__carEndedSent)return;v.__carEndedSent=true;try{window.AndroidYtBridge.onYtState(0,Math.round((v.currentTime||0)*1000),Math.round((v.duration||0)*1000),document.title);}catch(e){}});"
                + "  }"
                + "  if(!window.__carUserPaused){"
                + "    if(v.muted){try{v.muted=false;}catch(e){}}"
                + "    var tv=(window.__carTargetVolume!=null?window.__carTargetVolume:1.0);"
                + "    if(Math.abs((v.volume||0)-tv)>0.02){try{v.volume=tv;}catch(e){}}"
                + "    if(v.paused&&!v.ended){"
                + "      v.__carPlayTries=(v.__carPlayTries||0)+1;"
                + "      v.play().catch(function(){if(v.__carPlayTries>=2){try{window.AndroidYtBridge.onYtNeedsGesture();}catch(e){}}});"
                + "      if(v.readyState>=1&&(v.__carPlayTries===1||(v.__carPlayTries%3)===0)){"
                + "        var pb=document.querySelector('button.ytp-large-play-button,button[aria-label*=\"Play\"],button[aria-label*=\"Phát\"],.player-control-play-pause-icon');"
                + "        if(pb){try{pb.click();}catch(e){}}"
                + "        if(v.__carPlayTries===3){try{window.AndroidYtBridge.onYtNeedsGesture();}catch(e){}}"
                + "      }"
                + "    }"
                + "  }"
                + "  var ct=v.currentTime||0;"
                + "  var advanced=(ct>0.15&&ct>v.__carLastTime+0.02);"
                + "  if(advanced){v.__carStarted=true;v.__carStallTicks=0;}else if(!v.paused){v.__carStallTicks=(v.__carStallTicks||0)+1;}"
                + "  v.__carLastTime=ct;"
                + "  var adPlaying=!!document.querySelector('.ad-showing,.ad-interrupting');"
                + "  var trulyPlaying=(!adPlaying&&!v.ended&&!v.paused&&v.readyState>=2&&(v.__carStarted||ct>0.15)&&v.__carStallTicks<3);"
                + "  var code=adPlaying?3:(v.ended?0:(v.paused?2:(trulyPlaying?1:3)));"
                + "  var curMs=adPlaying?0:Math.round(ct*1000);"
                + "  var durMs=adPlaying?0:Math.round((v.duration||0)*1000);"
                + "  try{window.AndroidYtBridge.onYtState(code,curMs,durMs,document.title);}catch(e){}"
                + "},800);"
                + "})();";
        evalWebJs(js);
    }

    private void evalWebJs(String script) {
        if (youtubeWebView == null || !webEngineActive) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            youtubeWebView.evaluateJavascript(script, null);
        } else {
            youtubeWebView.loadUrl("javascript:" + script);
        }
    }

    private final class AndroidYtBridge {
        @JavascriptInterface
        public void onYtReady(final String title, final long durationMs) {
            mainHandler.post(() -> {
                if (!webEngineActive) return;
                progressVideo.setVisibility(View.GONE);
                dotVideo.setBackgroundResource(R.drawable.bg_dot_green);
                layoutIdleWelcome.setVisibility(View.GONE);
                if (durationMs > 0) webDurationMs = durationMs;
                if (title != null && !title.isEmpty() && currentTrackTitle.startsWith("YouTube Video")) {
                    currentTrackTitle = title;
                    txtVideoStatus.setText(title);
                }
                evalWebJs("ytSetRate(" + SPEED_VALUES[speedIndex] + ");");
                updateNowPlayingUi();
            });
        }

        @JavascriptInterface
        public void onYtState(final int state, final long curMs, final long durMs, final String title) {
            mainHandler.post(() -> {
                if (!webEngineActive) return;
                webPositionMs = Math.max(0L, curMs);
                if (durMs > 0) webDurationMs = durMs;
                if (title != null && !title.isEmpty()
                        && (currentTrackTitle.startsWith("YouTube") || currentTrackTitle.startsWith("Đang tải"))) {
                    String cleanTitle = title.replace(" - YouTube", "").trim();
                    if (!cleanTitle.isEmpty()) {
                        currentTrackTitle = cleanTitle;
                    }
                }
                if (state == 1) { // PLAYING
                    webIsPlaying = true;
                    progressVideo.setVisibility(View.GONE);
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_green);
                    layoutIdleWelcome.setVisibility(View.GONE);
                    updateYouTubeTopBarReturnHomeUi();
                    txtVideoStatus.setText(webAudioOnlyMode ? ("[Audio] " + currentTrackTitle) : currentTrackTitle);
                    updateAudioStageUi();
                    updateMediaSessionState();
                } else if (state == 2) { // PAUSED
                    webIsPlaying = false;
                    progressVideo.setVisibility(View.GONE);
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
                    updateAudioStageUi();
                    updateMediaSessionState();
                } else if (state == 3) { // BUFFERING
                    progressVideo.setVisibility(View.VISIBLE);
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
                } else if (state == 0) { // ENDED
                    webIsPlaying = false;
                    progressVideo.setVisibility(View.GONE);
                    playNextTrackOrRandomRelated(false, requestSeq);
                    updateMediaSessionState();
                }
                updateNowPlayingUi();
            });
        }

        @JavascriptInterface
        public void onYtRate(final String rateStr) {
            mainHandler.post(() -> {
                try {
                    float r = Float.parseFloat(rateStr);
                    for (int i = 0; i < SPEED_VALUES.length; i++) {
                        if (Math.abs(SPEED_VALUES[i] - r) < 0.05f) {
                            speedIndex = i;
                            updateAdjustmentButtonsUi();
                            break;
                        }
                    }
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void onYtNeedsGesture() {
            mainHandler.post(() -> {
                if (!webEngineActive || !webAudioOnlyMode || webGestureAttempted || youtubeWebView == null) return;
                webGestureAttempted = true;
                int w = youtubeWebView.getWidth();
                int h = youtubeWebView.getHeight();
                if (w > 20 && h > 20) {
                    long downTime = android.os.SystemClock.uptimeMillis();
                    float x = w * 0.5f;
                    float y = h * 0.28f;
                    MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
                    MotionEvent up = MotionEvent.obtain(downTime, downTime + 40L, MotionEvent.ACTION_UP, x, y, 0);
                    youtubeWebView.dispatchTouchEvent(down);
                    youtubeWebView.dispatchTouchEvent(up);
                    down.recycle();
                    up.recycle();
                }
            });
        }

        @JavascriptInterface
        public void onYtError(final int code) {
            mainHandler.post(() -> {
                if (!webEngineActive) return;
                if (!webFallbackMobileMode && (code == 101 || code == 150 || code == 152 || code == 153 || code == 5)) {
                    webFallbackMobileMode = true;
                    webEmbedLoaded = false;
                    setLoadingState("Đang chuyển sang YouTube Mobile...");
                    youtubeWebView.loadUrl("https://m.youtube.com/watch?v=" + activeWebVideoId);
                    return;
                }
                progressVideo.setVisibility(View.GONE);
                dotVideo.setBackgroundResource(R.drawable.bg_dot_red);
                if (currentPlayIndex >= 0 && currentPlayIndex + 1 < currentResults.size() && currentPlayIndex + 1 < 5) {
                    tryPlayListFromIndex(currentResults, currentPlayIndex + 1, requestSeq);
                } else {
                    setErrorState("Video bị hạn chế nhúng (" + code + ")");
                }
            });
        }
    }

    private int getEffectiveMaxResolveHeight() {
        if (preferredQualityHeight > 0) {
            if (activeCompatTier >= COMPAT_TIER_SW_SURFACE && preferredQualityHeight > 360) {
                return 360;
            }
            return preferredQualityHeight;
        }
        if (activeCompatTier >= COMPAT_TIER_SW_SURFACE) {
            return 360;
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? 720 : 480;
    }

    private void applyExoQualityAndSpeed() {
        if (player == null) return;
        int h = getEffectiveMaxResolveHeight();
        int w = h >= 1080 ? 1920 : (h >= 720 ? 1280 : (h >= 480 ? 854 : 640));
        int maxBr = h >= 1080 ? 6_000_000 : (h >= 720 ? 3_000_000 : 1_400_000);
        player.setTrackSelectionParameters(
                player.getTrackSelectionParameters()
                        .buildUpon()
                        .setMaxVideoSize(w, h)
                        .setMaxVideoBitrate(maxBr)
                        .setPreferredVideoMimeType(MimeTypes.VIDEO_H264)
                        .setPreferredAudioMimeType(MimeTypes.AUDIO_AAC)
                        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, compatAudioOnlyActive)
                        .build()
        );
        player.setPlaybackSpeed(SPEED_VALUES[speedIndex]);
    }

    private void updateAdjustmentButtonsUi() {
        String qLabel = (playingLocalPlaylist && !compatAudioOnlyActive) ? "Video" : "Audio";

        if (btnQuality != null) {
            btnQuality.setText(qLabel);
            btnQuality.setTextColor(0xFF30D158);
            btnQuality.setClickable(false);
            btnQuality.setFocusable(false);
        }
        if (btnAspect != null) {
            btnAspect.setVisibility(View.GONE);
        }
        if (btnPlayerMode != null) {
            btnPlayerMode.setVisibility(View.GONE);
        }
        if (btnSortMode != null) {
            btnSortMode.setVisibility(View.GONE);
        }
        if (btnAudioTryVideo != null) {
            btnAudioTryVideo.setVisibility(View.GONE);
        }
        if (btnYtOverlaySettings != null) {
            btnYtOverlaySettings.setText("⚙ " + qLabel);
        }
        if (txtYtOverlayMeta != null) {
            txtYtOverlayMeta.setText(qLabel);
        }
    }

    private final YouTubeCardAdapter.Listener sharedYtCardListener = new YouTubeCardAdapter.Listener() {
        @Override
        public void onCardClicked(YouTubeResolver.SearchItem item, int position) {
            if (item == null) return;
            String pub = item.publishedText != null ? item.publishedText : "";
            if (pub.startsWith(YouTubeCardAdapter.CHANNEL_CARD_PREFIX)) {
                openYouTubeChannel(item.channelId, item.author);
                return;
            }
            if (pub.startsWith("VIDEO") || pub.startsWith("NHẠC")) {
                if (layoutSearchResults != null) layoutSearchResults.setVisibility(View.GONE);
                playLocalItemByUriOrTitle(item);
                return;
            }
            String vid = YouTubeResolver.extractVideoId(item.videoId);
            if (vid == null || vid.isEmpty()) {
                setSearchInputSilently(item.title);
                handleSearchOrPlay();
                return;
            }
            boolean fromSearchOverlay = layoutSearchResults != null && layoutSearchResults.getVisibility() == View.VISIBLE;
            cameFromSearchResults = fromSearchOverlay;
            if (fromSearchOverlay) {
                layoutSearchResults.setVisibility(View.GONE);
                if (activeSearchPanelTab == HISTORY_TAB_RESULTS) {
                    int realIdx = currentResults.indexOf(item);
                    if (realIdx < 0) realIdx = position;
                    currentPlayIndex = realIdx;
                    preferRelatedRadioNext = true;
                    resolveAndPlay(item.videoId, item.title, item.author, realIdx);
                    return;
                }
            } else {
                syncPlaybackQueueFromList(welcomeFeedItems, position);
            }
            preferRelatedRadioNext = !fromSearchOverlay && activeYtNavTab == YT_NAV_HOME;
            resolveAndPlay(item.videoId, item.title, item.author, currentPlayIndex);
        }

        @Override
        public void onFavoriteToggled(YouTubeResolver.SearchItem item) {
            if (ytLibrary == null || item == null) return;
            boolean added = ytLibrary.toggleFavorite(item);
            if (added) {
                ytHomeFeedDirty = true;
                String ch = YouTubeLibraryStore.sanitizeChannelName(item.author);
                if (!ch.isEmpty()) {
                    ytLibrary.recordRecentChannel(item.channelId, ch, item.videoId);
                }
            }
            if (welcomeFeedAdapter != null) welcomeFeedAdapter.notifyDataSetChanged();
            if (searchAdapter != null) searchAdapter.notifyDataSetChanged();
            if (activeYtNavTab == YT_NAV_FAVORITES) {
                renderWelcomePlayedFeed();
            }
            updateAudioStageUi();
            Toast.makeText(MainActivity.this,
                    added ? "Đã thêm vào Video yêu thích" : "Đã bỏ khỏi Video yêu thích",
                    Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onOpenChannel(YouTubeResolver.SearchItem item) {
            if (item == null) return;
            openYouTubeChannel(item.channelId, item.author);
        }

        @Override
        public void onMoreActions(YouTubeResolver.SearchItem item, int position) {
            showYouTubeCardActionsDialog(item);
        }

        @Override
        public boolean isFavorite(String videoId) {
            return ytLibrary != null && ytLibrary.isFavorite(videoId);
        }

        @Override
        public String getActiveVideoId() {
            return activeWebVideoId;
        }

        @Override
        public void bindThumbnail(String videoId, ImageView targetImg) {
            fetchYouTubeThumbAsync(videoId, targetImg, null);
        }
    };

    private void setupSearchUi() {
        searchAdapter = new YouTubeCardAdapter(this, visibleListItems, sharedYtCardListener);
        if (gridSearchResults != null) {
            gridSearchResults.setAdapter(searchAdapter);
        }
        welcomeFeedAdapter = new YouTubeCardAdapter(this, welcomeFeedItems, sharedYtCardListener);
        if (gridYtHomeFeed != null) {
            gridYtHomeFeed.setAdapter(welcomeFeedAdapter);
            gridYtHomeFeed.post(this::updateYouTubeGridColumns);
        }
        setupYouTubeNavRail();
        if (btnTabResults != null) {
            btnTabResults.setOnClickListener(v -> showYouTubeHistoryPanel(HISTORY_TAB_RESULTS));
        }
        if (btnTabPlayed != null) {
            btnTabPlayed.setOnClickListener(v -> showYouTubeHistoryPanel(HISTORY_TAB_PLAYED));
        }
        if (btnTabSearches != null) {
            btnTabSearches.setOnClickListener(v -> showYouTubeHistoryPanel(HISTORY_TAB_SEARCHES));
        }
        if (btnTabLocal != null) {
            btnTabLocal.setOnClickListener(v -> openLocalMediaBrowser());
        }
        if (btnClearHistory != null) {
            btnClearHistory.setOnClickListener(v -> clearActiveHistoryTab());
        }
        if (btnPlay != null) {
            btnPlay.setOnClickListener(v -> {
                if (isRouteExpanded) {
                    handleMapBarSearch();
                } else {
                    handleSearchOrPlay();
                }
            });
        }
        findViewById(R.id.btnClearSearch).setOnClickListener(v -> {
            setSearchInputSilently("");
            if (isRouteExpanded) {
                mapSearchDraft = "";
                if (layoutMapSearchResults != null) {
                    layoutMapSearchResults.setVisibility(View.GONE);
                }
            } else {
                ytSearchDraft = "";
                hideYtSuggestPanel();
            }
            if (oneSideKeyboard != null && sideKeyboardVisible) {
                oneSideKeyboard.syncPreview();
            }
            edtVideoId.requestFocus();
        });
        setupMapBarSearchControls();
        setupYtSuggestControls();
        setupOneSideKeyboardControls();
        Button btnCloseSearchView = findViewById(R.id.btnCloseSearch);
        if (btnCloseSearchView != null) {
            btnCloseSearchView.setVisibility(View.VISIBLE);
            btnCloseSearchView.setText("Trang chủ");
            btnCloseSearchView.setOnClickListener(v -> returnToYouTubeHub(YT_NAV_HOME));
        }
        if (btnBackToAudioStage != null) {
            btnBackToAudioStage.setOnClickListener(v -> hideSearchPanelSafely());
        }
        btnShowResults.setOnClickListener(v -> toggleSearchResultsPanel());
        if (btnSortMode != null) {
            sortNewestFirst = false;
            btnSortMode.setVisibility(View.GONE);
            btnSortMode.setOnClickListener(null);
        }
        if (btnQuality != null) {
            btnQuality.setOnClickListener(null);
            btnQuality.setClickable(false);
            btnQuality.setFocusable(false);
        }
        if (btnAspect != null) {
            btnAspect.setVisibility(View.GONE);
            btnAspect.setOnClickListener(null);
        }
        if (btnPlayerMode != null) {
            btnPlayerMode.setVisibility(View.GONE);
            btnPlayerMode.setOnClickListener(null);
        }
        updateAdjustmentButtonsUi();
        loadYouTubeHistories();
        loadYouTubeHomeFeed(false);

        edtVideoId.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                if (isRouteExpanded) {
                    handleMapBarSearch();
                } else {
                    handleSearchOrPlay();
                }
                return true;
            }
            return false;
        });
    }

    private void setupOneSideKeyboardControls() {
        syncEdtSoftInputPolicy();
        if (edtVideoId != null) {
            edtVideoId.setOnTouchListener((v, event) -> {
                if (sideKeyboardMode != OneSideKeyboardHelper.MODE_SYSTEM
                        && event.getActionMasked() == MotionEvent.ACTION_UP) {
                    v.post(() -> {
                        if (!isFinishing()) {
                            hideSystemKeyboard();
                            showOneSideKeyboard();
                        }
                    });
                }
                return false;
            });
            edtVideoId.setOnClickListener(v -> {
                if (sideKeyboardMode != OneSideKeyboardHelper.MODE_SYSTEM) {
                    hideSystemKeyboard();
                    showOneSideKeyboard();
                } else {
                    hideOneSideKeyboard();
                }
            });
        }
        if (btnKeyboardMode != null) {
            btnKeyboardMode.setOnClickListener(v -> {
                if (sideKeyboardVisible) {
                    hideOneSideKeyboard();
                } else {
                    if (sideKeyboardMode == OneSideKeyboardHelper.MODE_SYSTEM) {
                        saveSideKeyboardMode(OneSideKeyboardHelper.MODE_RIGHT);
                    }
                    showOneSideKeyboard();
                }
            });
            btnKeyboardMode.setOnLongClickListener(v -> {
                showKeyboardModeChooserDialog();
                return true;
            });
        }
    }

    private void syncEdtSoftInputPolicy() {
        if (edtVideoId == null) return;
        OneSideKeyboardHelper.configureNoFullscreenIme(edtVideoId, EditorInfo.IME_ACTION_SEARCH);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            edtVideoId.setShowSoftInputOnFocus(sideKeyboardMode == OneSideKeyboardHelper.MODE_SYSTEM);
        }
    }

    private void saveSideKeyboardMode(int mode) {
        sideKeyboardMode = OneSideKeyboardHelper.normalizeMode(mode);
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(OneSideKeyboardHelper.KEY_SIDE_KB_MODE, sideKeyboardMode)
                .apply();
        syncEdtSoftInputPolicy();
        updateKeyboardModeButtonUi();
    }

    private void showKeyboardModeChooserDialog() {
        showDarkChoiceDialog(
                "Chế độ Bàn phím Tìm kiếm",
                new String[]{
                        "Bàn phím 1 bên • Bên phải (Khuyên dùng)",
                        "Bàn phím 1 bên • Bên trái",
                        "Bàn phím hệ thống (Tắt toàn màn hình)"
                },
                sideKeyboardMode,
                idx -> {
                    saveSideKeyboardMode(idx);
                    if (idx == OneSideKeyboardHelper.MODE_SYSTEM) {
                        hideOneSideKeyboard();
                        showSystemImeOnSearch();
                    } else {
                        showOneSideKeyboard();
                    }
                });
    }

    private void updateKeyboardModeButtonUi() {
        if (btnKeyboardMode == null) return;
        btnKeyboardMode.setBackgroundResource(sideKeyboardVisible
                ? R.drawable.bg_carplay_btn_blue
                : R.drawable.bg_carplay_transport_btn);
        btnKeyboardMode.setAlpha(sideKeyboardMode == OneSideKeyboardHelper.MODE_SYSTEM ? 0.65f : 1.0f);
    }

    private void showOneSideKeyboard() {
        if (edtVideoId == null) return;
        if (isShowingAppGrid) showAppGridPage(false);
        if (isShowingWallpaperPicker) showWallpaperPickerPage(false, false);
        if (isFullscreen) setFullscreen(false);

        edtVideoId.requestFocus();
        hideSystemKeyboard();
        if (sideKeyboardMode == OneSideKeyboardHelper.MODE_SYSTEM) {
            saveSideKeyboardMode(OneSideKeyboardHelper.MODE_RIGHT);
        }
        if (oneSideKeyboard == null) {
            oneSideKeyboard = new OneSideKeyboardHelper(this, new OneSideKeyboardHelper.HostCallback() {
                @Override
                public void onSubmitSearch() {
                    if (isRouteExpanded) handleMapBarSearch();
                    else handleSearchOrPlay();
                }

                @Override
                public void onCloseRequested() {
                    hideOneSideKeyboard();
                }

                @Override
                public void onSwitchSide(int nextMode) {
                    saveSideKeyboardMode(nextMode);
                    showOneSideKeyboard();
                }

                @Override
                public void onUseSystemKeyboard() {
                    saveSideKeyboardMode(OneSideKeyboardHelper.MODE_SYSTEM);
                    hideOneSideKeyboard();
                    showSystemImeOnSearch();
                }
            });
        }

        sideKeyboardVisible = true;
        boolean mapMode = isRouteExpanded || searchBarInMapMode;
        if (sideKeyboardMode == OneSideKeyboardHelper.MODE_LEFT && kbLeftSlot != null) {
            if (kbRightSlot != null) {
                kbRightSlot.setVisibility(View.GONE);
                kbRightSlot.removeAllViews();
            }
            if (rightWidgetsColumn != null) rightWidgetsColumn.setVisibility(View.GONE);
            if (spacerCards != null) spacerCards.setVisibility(View.GONE);
            kbLeftSlot.setVisibility(View.VISIBLE);
            SplitLayoutHelper.applyLinearWeights(kbLeftSlot, cardMedia, 0.50f);
            oneSideKeyboard.attachAndRender(kbLeftSlot, edtVideoId, OneSideKeyboardHelper.MODE_LEFT, mapMode);
        } else if (kbRightSlot != null) {
            if (kbLeftSlot != null) {
                kbLeftSlot.setVisibility(View.GONE);
                kbLeftSlot.removeAllViews();
            }
            if (rightWidgetsColumn != null) rightWidgetsColumn.setVisibility(View.GONE);
            if (spacerCards != null) spacerCards.setVisibility(View.VISIBLE);
            kbRightSlot.setVisibility(View.VISIBLE);
            SplitLayoutHelper.applyLinearWeights(cardMedia, kbRightSlot, 0.50f);
            oneSideKeyboard.attachAndRender(kbRightSlot, edtVideoId, OneSideKeyboardHelper.MODE_RIGHT, mapMode);
        }
        updateKeyboardModeButtonUi();
        updateMediaBackButtonUi();
        updateYouTubeGridColumnsDeferred();
    }

    private void hideOneSideKeyboard() {
        if (oneSideKeyboard != null) {
            oneSideKeyboard.stopRepeatDelete();
        }
        if (!sideKeyboardVisible) return;
        sideKeyboardVisible = false;
        if (kbLeftSlot != null) {
            kbLeftSlot.setVisibility(View.GONE);
            kbLeftSlot.removeAllViews();
        }
        if (kbRightSlot != null) {
            kbRightSlot.setVisibility(View.GONE);
            kbRightSlot.removeAllViews();
        }
        SplitLayoutHelper.applyLinearWeights(cardMedia, rightWidgetsColumn, splitLeftRatio);
        applyRightPanelVisibility(false);
        updateKeyboardModeButtonUi();
        updateMediaBackButtonUi();
        updateYouTubeGridColumnsDeferred();
    }

    private void showSystemImeOnSearch() {
        if (edtVideoId == null) return;
        OneSideKeyboardHelper.configureNoFullscreenIme(edtVideoId, EditorInfo.IME_ACTION_SEARCH);
        edtVideoId.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(edtVideoId, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void syncSearchBarMode(boolean mapMode) {
        if (edtVideoId == null) return;
        if (mapMode == searchBarInMapMode) return;
        String currentText = edtVideoId.getText() != null ? edtVideoId.getText().toString() : "";
        if (mapMode) {
            ytSearchDraft = currentText;
            searchBarInMapMode = true;
            hideYtSuggestPanel();
            setSearchInputSilently(mapSearchDraft);
            edtVideoId.setHint("Tìm điểm đến trên bản đồ (gõ không dấu)...");
            if (btnPlay != null) {
                btnPlay.setText("Tìm đường");
                btnPlay.setBackgroundResource(R.drawable.bg_carplay_btn_blue);
            }
            if (imgSearchGlyph != null) {
                imgSearchGlyph.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_SEARCH, 16, 0xFF30D158));
            }
        } else {
            mapSearchDraft = currentText;
            searchBarInMapMode = false;
            if (pendingMapBarSuggest != null) {
                mainHandler.removeCallbacks(pendingMapBarSuggest);
            }
            if (layoutMapSearchResults != null) {
                layoutMapSearchResults.setVisibility(View.GONE);
            }
            setSearchInputSilently(ytSearchDraft);
            edtVideoId.setHint("Tìm bài hát mới, MV hoặc dán link YouTube...");
            if (btnPlay != null) {
                btnPlay.setText("Tìm");
                btnPlay.setBackgroundResource(R.drawable.bg_carplay_btn_pink);
            }
            if (imgSearchGlyph != null) {
                imgSearchGlyph.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_SEARCH, 16, 0xFFFF5269));
            }
        }
        if (oneSideKeyboard != null && sideKeyboardVisible) {
            oneSideKeyboard.updateMapMode(mapMode);
        }
    }

    private void setupMapBarSearchControls() {
        View btnCloseMapSearch = findViewById(R.id.btnCloseMapSearch);
        if (btnCloseMapSearch != null) {
            btnCloseMapSearch.setOnClickListener(v -> {
                if (layoutMapSearchResults != null) {
                    layoutMapSearchResults.setVisibility(View.GONE);
                }
            });
        }
        if (listMapSearchResults != null) {
            mapBarSearchAdapter = new ArrayAdapter<RouteResolver.PlaceResult>(this, 0, mapBarSearchItems) {
                @Override
                public View getView(int position, View convertView, ViewGroup parent) {
                    LinearLayout row;
                    ImageView ivPin;
                    TextView tvName;
                    TextView tvSub;
                    if (convertView instanceof LinearLayout && convertView.getTag() instanceof Object[]) {
                        row = (LinearLayout) convertView;
                        Object[] tags = (Object[]) convertView.getTag();
                        ivPin = (ImageView) tags[0];
                        tvName = (TextView) tags[1];
                        tvSub = (TextView) tags[2];
                    } else {
                        row = new LinearLayout(MainActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(CarPlayIcons.dp(MainActivity.this, 8),
                                CarPlayIcons.dp(MainActivity.this, 6),
                                CarPlayIcons.dp(MainActivity.this, 8),
                                CarPlayIcons.dp(MainActivity.this, 6));
                        ivPin = new ImageView(MainActivity.this);
                        ivPin.setScaleType(ImageView.ScaleType.CENTER);
                        int box = CarPlayIcons.dp(MainActivity.this, 26);
                        GradientDrawable pinBg = new GradientDrawable();
                        pinBg.setShape(GradientDrawable.OVAL);
                        pinBg.setColor(0x260A84FF);
                        ivPin.setBackgroundDrawable(pinBg);
                        ivPin.setImageDrawable(createRouteGlyphDrawable(ROUTE_GLYPH_PIN, 0xFF64D2FF, 14));
                        row.addView(ivPin, new LinearLayout.LayoutParams(box, box));

                        LinearLayout col = new LinearLayout(MainActivity.this);
                        col.setOrientation(LinearLayout.VERTICAL);
                        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        colLp.leftMargin = CarPlayIcons.dp(MainActivity.this, 8);
                        col.setLayoutParams(colLp);

                        tvName = new TextView(MainActivity.this);
                        tvName.setTextColor(0xFFFFFFFF);
                        tvName.setTextSize(12.5f);
                        tvName.setTypeface(tvName.getTypeface(), android.graphics.Typeface.BOLD);
                        tvName.setSingleLine(true);
                        tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);

                        tvSub = new TextView(MainActivity.this);
                        tvSub.setTextColor(0xFF98A2B3);
                        tvSub.setTextSize(10.5f);
                        tvSub.setSingleLine(true);
                        tvSub.setEllipsize(android.text.TextUtils.TruncateAt.END);

                        col.addView(tvName);
                        col.addView(tvSub);
                        row.addView(col);
                        row.setTag(new Object[]{ivPin, tvName, tvSub});
                    }
                    RouteResolver.PlaceResult p = getItem(position);
                    if (p != null) {
                        tvName.setText(p.name);
                        String sub = p.subtitle != null ? p.subtitle : "";
                        if (hasLastGpsFix) {
                            String dTxt = "~" + RouteResolver.formatDistance(
                                    RouteResolver.distanceMeters(lastCarLat, lastCarLon, p.lat, p.lon));
                            sub = sub.isEmpty() ? dTxt : (sub + " • " + dTxt);
                        }
                        tvSub.setText(sub);
                    }
                    return row;
                }
            };
            listMapSearchResults.setAdapter(mapBarSearchAdapter);
            listMapSearchResults.setOnItemClickListener((parent, view, position, id) -> {
                if (position < 0 || position >= mapBarSearchItems.size()) return;
                RouteResolver.PlaceResult picked = mapBarSearchItems.get(position);
                if (layoutMapSearchResults != null) {
                    layoutMapSearchResults.setVisibility(View.GONE);
                }
                mapSearchDraft = "";
                setSearchInputSilently("");
                hideKeyboard();
                launchCarRouteToTarget("", "", picked.lat, picked.lon, picked.name, picked.name);
            });
        }

        if (edtVideoId != null) {
            edtVideoId.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (oneSideKeyboard != null && sideKeyboardVisible) {
                        oneSideKeyboard.syncPreview();
                    }
                    if (suppressYtSuggestOnce) return;
                    final String q = s.toString().trim();
                    if (searchBarInMapMode || isRouteExpanded) {
                        if (pendingMapBarSuggest != null) {
                            mainHandler.removeCallbacks(pendingMapBarSuggest);
                        }
                        final int seq = ++mapBarSuggestSeq;
                        if (q.isEmpty()) {
                            if (layoutMapSearchResults != null) {
                                layoutMapSearchResults.setVisibility(View.GONE);
                            }
                            return;
                        }
                        if (q.length() < 2 || q.startsWith("http://") || q.startsWith("https://")) {
                            return;
                        }
                        Runnable task = () -> fetchMapBarPlaces(q, seq, false);
                        pendingMapBarSuggest = task;
                        mainHandler.postDelayed(task, 320L);
                    } else {
                        scheduleYtKeywordSuggestions(q);
                    }
                }
            });
        }
    }

    private void setSearchInputSilently(String text) {
        if (edtVideoId == null) return;
        suppressYtSuggestOnce = true;
        String safe = text != null ? text : "";
        edtVideoId.setText(safe);
        edtVideoId.setSelection(safe.length());
        suppressYtSuggestOnce = false;
        if (oneSideKeyboard != null && sideKeyboardVisible) {
            oneSideKeyboard.syncPreview();
        }
    }

    private void hideYtSuggestPanel() {
        if (pendingYtSuggest != null) {
            mainHandler.removeCallbacks(pendingYtSuggest);
        }
        ytSuggestSeq++;
        if (layoutYtSuggestResults != null) {
            layoutYtSuggestResults.setVisibility(View.GONE);
        }
    }

    private void setupYtSuggestControls() {
        View btnCloseYtSuggest = findViewById(R.id.btnCloseYtSuggest);
        if (btnCloseYtSuggest != null) {
            btnCloseYtSuggest.setOnClickListener(v -> hideYtSuggestPanel());
        }
        if (listYtSuggestResults != null) {
            ytSuggestAdapter = new ArrayAdapter<String>(this, 0, ytSuggestItems) {
                @Override
                public View getView(int position, View convertView, ViewGroup parent) {
                    LinearLayout row;
                    ImageView ivIcon;
                    TextView tvKw;
                    TextView tvTag;
                    if (convertView instanceof LinearLayout && convertView.getTag() instanceof Object[]) {
                        row = (LinearLayout) convertView;
                        Object[] tags = (Object[]) convertView.getTag();
                        ivIcon = (ImageView) tags[0];
                        tvKw = (TextView) tags[1];
                        tvTag = (TextView) tags[2];
                    } else {
                        row = new LinearLayout(MainActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setBackgroundResource(R.drawable.bg_list_row_selector);
                        row.setPadding(CarPlayIcons.dp(MainActivity.this, 8),
                                CarPlayIcons.dp(MainActivity.this, 7),
                                CarPlayIcons.dp(MainActivity.this, 8),
                                CarPlayIcons.dp(MainActivity.this, 7));

                        ivIcon = new ImageView(MainActivity.this);
                        ivIcon.setScaleType(ImageView.ScaleType.CENTER);
                        int box = CarPlayIcons.dp(MainActivity.this, 26);
                        GradientDrawable bg = new GradientDrawable();
                        bg.setShape(GradientDrawable.OVAL);
                        bg.setColor(0x2CFA2D48);
                        ivIcon.setBackgroundDrawable(bg);
                        ivIcon.setImageDrawable(CarPlayIcons.createGlyph(MainActivity.this, CarPlayIcons.GLYPH_SEARCH, 13, 0xFFFF5269));
                        row.addView(ivIcon, new LinearLayout.LayoutParams(box, box));

                        tvKw = new TextView(MainActivity.this);
                        tvKw.setTextColor(0xFFFFFFFF);
                        tvKw.setTextSize(12.5f);
                        tvKw.setTypeface(tvKw.getTypeface(), android.graphics.Typeface.BOLD);
                        tvKw.setSingleLine(true);
                        tvKw.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        LinearLayout.LayoutParams kwLp = new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        kwLp.leftMargin = CarPlayIcons.dp(MainActivity.this, 8);
                        kwLp.rightMargin = CarPlayIcons.dp(MainActivity.this, 6);
                        row.addView(tvKw, kwLp);

                        tvTag = new TextView(MainActivity.this);
                        tvTag.setTextSize(10f);
                        tvTag.setTextColor(0xFFAEAEB2);
                        row.addView(tvTag);

                        row.setTag(new Object[]{ivIcon, tvKw, tvTag});
                    }
                    String kw = getItem(position);
                    if (kw != null) {
                        tvKw.setText(kw);
                        boolean fromHistory = false;
                        for (int i = 0; i < searchHistory.size(); i++) {
                            if (kw.equalsIgnoreCase(searchHistory.get(i))) {
                                fromHistory = true;
                                break;
                            }
                        }
                        tvTag.setText(fromHistory ? "Đã tìm" : "Gợi ý");
                        tvTag.setTextColor(fromHistory ? 0xFF64D2FF : 0xFFAEAEB2);
                    }
                    return row;
                }
            };
            listYtSuggestResults.setAdapter(ytSuggestAdapter);
            listYtSuggestResults.setOnItemClickListener((parent, view, position, id) -> {
                if (position < 0 || position >= ytSuggestItems.size()) return;
                String picked = ytSuggestItems.get(position);
                hideYtSuggestPanel();
                setSearchInputSilently(picked);
                ytSearchDraft = picked;
                handleSearchOrPlay();
            });
        }
    }

    private void scheduleYtKeywordSuggestions(final String q) {
        if (pendingYtSuggest != null) {
            mainHandler.removeCallbacks(pendingYtSuggest);
        }
        final int seq = ++ytSuggestSeq;
        if (q.isEmpty() || q.startsWith("http://") || q.startsWith("https://")
                || YouTubeResolver.extractVideoId(q) != null) {
            if (layoutYtSuggestResults != null) {
                layoutYtSuggestResults.setVisibility(View.GONE);
            }
            return;
        }
        final List<String> localMatches = buildLocalYtSuggestions(q);
        updateYtSuggestUi(q, localMatches);

        Runnable task = () -> ytResolver.suggestKeywords(q, cloudList -> {
            if (isFinishing() || searchBarInMapMode || isRouteExpanded || seq != ytSuggestSeq) return;
            List<String> merged = new ArrayList<>();
            if (cloudList != null) {
                for (String s : cloudList) {
                    if (s != null && !s.trim().isEmpty() && !containsIgnoreCase(merged, s.trim())) {
                        merged.add(s.trim());
                    }
                }
            }
            for (String loc : localMatches) {
                if (!containsIgnoreCase(merged, loc)) {
                    merged.add(loc);
                }
                if (merged.size() >= 10) break;
            }
            if (merged.isEmpty()) {
                merged.addAll(localMatches);
            }
            if (merged.size() > 10) {
                merged = new ArrayList<>(merged.subList(0, 10));
            }
            updateYtSuggestUi(q, merged);
        });
        pendingYtSuggest = task;
        mainHandler.postDelayed(task, 200L);
    }

    private void updateYtSuggestUi(String q, List<String> items) {
        ytSuggestItems.clear();
        if (items != null) {
            ytSuggestItems.addAll(items);
        }
        if (ytSuggestAdapter != null) {
            ytSuggestAdapter.notifyDataSetChanged();
        }
        if (txtYtSuggestHeader != null) {
            txtYtSuggestHeader.setText("Gợi ý cho \"" + q + "\" (chạm để tìm)");
        }
        if (layoutYtSuggestResults != null) {
            layoutYtSuggestResults.setVisibility(ytSuggestItems.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private List<String> buildLocalYtSuggestions(String q) {
        String normQ = stripDiacriticsLower(q);
        List<String> startsWith = new ArrayList<>();
        List<String> contains = new ArrayList<>();
        if (normQ.isEmpty()) return startsWith;

        List<String> pool = new ArrayList<>();
        for (int i = 0; i < searchHistory.size(); i++) {
            pool.add(searchHistory.get(i));
        }
        for (int i = 0; i < playedTrackHistory.size(); i++) {
            String t = playedTrackHistory.get(i).title;
            if (t != null && !t.trim().isEmpty()) {
                pool.add(t.trim());
            }
        }
        for (String p : LOCAL_YT_POPULAR_KEYWORDS) {
            pool.add(p);
        }

        for (int i = 0; i < pool.size(); i++) {
            String cand = pool.get(i);
            if (cand == null) continue;
            cand = cand.trim();
            if (cand.isEmpty()) continue;
            String normCand = stripDiacriticsLower(cand);
            if (normCand.startsWith(normQ)) {
                if (!containsIgnoreCase(startsWith, cand)) startsWith.add(cand);
            } else if (normCand.contains(normQ)) {
                if (!containsIgnoreCase(startsWith, cand) && !containsIgnoreCase(contains, cand)) {
                    contains.add(cand);
                }
            }
        }
        List<String> out = new ArrayList<>(startsWith);
        for (int i = 0; i < contains.size() && out.size() < 8; i++) {
            out.add(contains.get(i));
        }
        if (out.size() > 8) {
            return new ArrayList<>(out.subList(0, 8));
        }
        return out;
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (int i = 0; i < list.size(); i++) {
            if (value.equalsIgnoreCase(list.get(i))) return true;
        }
        return false;
    }

    private static String stripDiacriticsLower(String input) {
        if (input == null) return "";
        String norm = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD);
        String stripped = norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return stripped.replace('\u0111', 'd').replace('\u0110', 'D')
                .toLowerCase(Locale.ROOT).trim();
    }

    private void handleMapBarSearch() {
        String q = edtVideoId != null ? edtVideoId.getText().toString().trim() : "";
        if (q.isEmpty()) {
            showCarRoutePlannerDialog();
            return;
        }
        hideKeyboard();
        if (q.startsWith("http://") || q.startsWith("https://")) {
            if (layoutMapSearchResults != null) {
                layoutMapSearchResults.setVisibility(View.GONE);
            }
            launchCarRouteToTarget("", "", Double.NaN, Double.NaN, "", q);
            return;
        }
        final int seq = ++mapBarSuggestSeq;
        if (txtMapSearchHeader != null) {
            txtMapSearchHeader.setText("Đang tìm điểm đến \"" + q + "\"...");
        }
        if (layoutMapSearchResults != null) {
            layoutMapSearchResults.setVisibility(View.VISIBLE);
        }
        fetchMapBarPlaces(q, seq, true);
    }

    private void fetchMapBarPlaces(final String q, final int seq, final boolean autoFallbackRoute) {
        new Thread(() -> {
            try {
                final List<RouteResolver.PlaceResult> found = routeResolver.searchPlacesBlocking(
                        q, lastCarLat, lastCarLon, hasLastGpsFix);
                mainHandler.post(() -> {
                    if (isFinishing() || !isRouteExpanded || seq != mapBarSuggestSeq) return;
                    mapBarSearchItems.clear();
                    if (found != null && !found.isEmpty()) {
                        mapBarSearchItems.addAll(found);
                        if (mapBarSearchAdapter != null) mapBarSearchAdapter.notifyDataSetChanged();
                        if (txtMapSearchHeader != null) {
                            txtMapSearchHeader.setText("Tìm thấy " + found.size() + " điểm đến (chạm để dẫn đường)");
                        }
                        if (layoutMapSearchResults != null) {
                            layoutMapSearchResults.setVisibility(View.VISIBLE);
                        }
                    } else if (autoFallbackRoute) {
                        if (layoutMapSearchResults != null) {
                            layoutMapSearchResults.setVisibility(View.GONE);
                        }
                        launchCarRouteToTarget("", "", Double.NaN, Double.NaN, "", q);
                    }
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void loadYouTubeHistories() {
        searchHistory.clear();
        playedTrackHistory.clear();
        recentPlayedVideoIds.clear();
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            JSONArray sArr = new JSONArray(prefs.getString(KEY_YT_SEARCH_HISTORY, "[]"));
            for (int i = 0; i < sArr.length() && searchHistory.size() < 20; i++) {
                String kw = sArr.optString(i, "").trim();
                if (!kw.isEmpty()) searchHistory.add(kw);
            }
            JSONArray pArr = new JSONArray(prefs.getString(KEY_YT_PLAY_HISTORY, "[]"));
            for (int i = 0; i < pArr.length() && playedTrackHistory.size() < 30; i++) {
                JSONObject o = pArr.optJSONObject(i);
                if (o == null) continue;
                String vid = o.optString("vid", "").trim();
                String title = o.optString("title", "").trim();
                String author = o.optString("author", "YouTube").trim();
                String cid = o.optString("cid", "").trim();
                if (!vid.isEmpty() && !title.isEmpty()) {
                    playedTrackHistory.add(new YouTubeResolver.SearchItem(vid, title, author, "", "Đã nghe", cid));
                    if (!recentPlayedVideoIds.contains(vid)) {
                        recentPlayedVideoIds.add(vid);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        renderWelcomeSearchChips();
        updateShowResultsButtonState();
        refreshYtHistoryJsonCache();
    }

    private void saveSearchHistoryPrefs() {
        try {
            JSONArray arr = new JSONArray();
            for (String kw : searchHistory) {
                arr.put(kw);
            }
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_YT_SEARCH_HISTORY, arr.toString())
                    .apply();
        } catch (Exception ignored) {
        }
        refreshYtHistoryJsonCache();
    }

    private void savePlayHistoryPrefs() {
        try {
            JSONArray arr = new JSONArray();
            int start = Math.max(0, playedTrackHistory.size() - 30);
            for (int i = start; i < playedTrackHistory.size(); i++) {
                YouTubeResolver.SearchItem it = playedTrackHistory.get(i);
                JSONObject o = new JSONObject();
                o.put("vid", it.videoId);
                o.put("title", it.title);
                o.put("author", it.author);
                o.put("cid", it.channelId);
                arr.put(o);
            }
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_YT_PLAY_HISTORY, arr.toString())
                    .apply();
        } catch (Exception ignored) {
        }
        refreshYtHistoryJsonCache();
    }

    private void refreshYtHistoryJsonCache() {
        try {
            JSONObject root = new JSONObject();
            root.put("ok", true);
            JSONArray resArr = new JSONArray();
            for (YouTubeResolver.SearchItem it : currentResults) {
                JSONObject o = new JSONObject();
                o.put("videoId", it.videoId);
                o.put("title", it.title);
                o.put("author", it.author);
                o.put("duration", it.durationText);
                resArr.put(o);
            }
            JSONArray playArr = new JSONArray();
            for (int i = playedTrackHistory.size() - 1; i >= 0; i--) {
                YouTubeResolver.SearchItem it = playedTrackHistory.get(i);
                JSONObject o = new JSONObject();
                o.put("videoId", it.videoId);
                o.put("title", it.title);
                o.put("author", it.author);
                o.put("duration", "");
                playArr.put(o);
            }
            JSONArray searchArr = new JSONArray();
            for (String kw : searchHistory) {
                searchArr.put(kw);
            }
            root.put("results", resArr);
            root.put("played", playArr);
            root.put("searches", searchArr);
            cachedYtHistoryJson = root.toString();
        } catch (Exception ignored) {
        }
    }

    private void recordSearchQuery(String query) {
        if (query == null) return;
        String clean = query.trim();
        if (clean.length() < 2) return;
        for (int i = searchHistory.size() - 1; i >= 0; i--) {
            if (searchHistory.get(i).equalsIgnoreCase(clean)) {
                searchHistory.remove(i);
            }
        }
        searchHistory.add(0, clean);
        while (searchHistory.size() > 20) {
            searchHistory.remove(searchHistory.size() - 1);
        }
        ytHomeFeedDirty = true;
        saveSearchHistoryPrefs();
        renderWelcomeSearchChips();
        updateShowResultsButtonState();
        if (layoutSearchResults != null && layoutSearchResults.getVisibility() == View.VISIBLE
                && activeSearchPanelTab == HISTORY_TAB_SEARCHES) {
            refreshSearchPanelList();
        }
    }

    private static final String[][] CURATED_WELCOME_TOPICS = new String[][]{
            {"", "Tất cả"},
            {"Nhạc trẻ remix", "Nhạc Trẻ Remix"},
            {"Liên khúc Bolero trữ tình", "Bolero Trữ Tình"},
            {"Lofi chill lái xe", "Lofi Chill"},
            {"Sơn Tùng MTP", "Sơn Tùng M-TP"},
            {"Nhạc vàng bất hủ", "Nhạc Vàng"},
            {"Nhạc miền tây", "Miền Tây"}
    };

    private void setupYouTubeNavRail() {
        if (imgYtNavHome != null) {
            imgYtNavHome.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_HOME, 17, 0xFFFFFFFF));
        }
        if (imgYtNavHistory != null) {
            imgYtNavHistory.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_HISTORY, 17, 0xFFD1D5DB));
        }
        if (imgYtNavPlaylist != null) {
            imgYtNavPlaylist.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_PLAYLIST, 17, 0xFFD1D5DB));
        }
        if (imgYtNavFavorite != null) {
            imgYtNavFavorite.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_HEART_FILLED, 16, 0xFFFF2D55));
        }
        if (imgYtNavChannel != null) {
            imgYtNavChannel.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_CHANNEL, 17, 0xFF64D2FF));
        }
        if (imgYtNavLocal != null) {
            imgYtNavLocal.setImageDrawable(CarPlayIcons.createGlyph(this, CarPlayIcons.GLYPH_YT_LOCAL, 17, 0xFFFFD60A));
        }
        if (btnYtNavHome != null) btnYtNavHome.setOnClickListener(v -> switchYtNavTab(YT_NAV_HOME));
        if (btnYtNavHistory != null) btnYtNavHistory.setOnClickListener(v -> switchYtNavTab(YT_NAV_HISTORY));
        if (txtYtNavYouHeader != null) txtYtNavYouHeader.setOnClickListener(v -> switchYtNavTab(YT_NAV_HISTORY));
        if (btnYtNavPlaylists != null) btnYtNavPlaylists.setOnClickListener(v -> switchYtNavTab(YT_NAV_PLAYLISTS));
        if (btnYtNavFavorites != null) btnYtNavFavorites.setOnClickListener(v -> switchYtNavTab(YT_NAV_FAVORITES));
        if (btnYtNavChannels != null) btnYtNavChannels.setOnClickListener(v -> switchYtNavTab(YT_NAV_CHANNELS));
        if (btnYtNavLocal != null) btnYtNavLocal.setOnClickListener(v -> switchYtNavTab(YT_NAV_LOCAL));
        updateYouTubeNavHighlights();
    }

    private void switchYtNavTab(int tab) {
        switchYtNavTabInternal(tab, true);
    }

    private void switchYtNavTabInternal(int tab, boolean pushHistory) {
        if (pushHistory && activeYtNavTab != tab) {
            if (ytTabBackStack.isEmpty() || ytTabBackStack.get(ytTabBackStack.size() - 1) != activeYtNavTab) {
                ytTabBackStack.add(activeYtNavTab);
                if (ytTabBackStack.size() > 10) ytTabBackStack.remove(0);
            }
        }
        activeYtNavTab = tab;
        if (tab != YT_NAV_CHANNELS) {
            openChannelId = "";
            openChannelName = "";
        }
        if (tab == YT_NAV_LOCAL && localMediaItems.isEmpty() && hasLocalMediaPermission()) {
            loadLocalMediaAsync(false);
        } else if (tab == YT_NAV_LOCAL && !hasLocalMediaPermission()) {
            requestLocalMediaPermissions();
        }
        if (tab == YT_NAV_HOME && (ytHomeLoadedItems.isEmpty() || (ytHomeFeedDirty && selectedHomeTopicQuery.isEmpty()))) {
            loadYouTubeHomeFeed(ytHomeFeedDirty);
        }
        updateYouTubeNavHighlights();
        renderWelcomeSearchChips();
        updateMediaBackButtonUi();
    }

    private void returnToYouTubeHub(int tab) {
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);
        hideYtSuggestPanel();
        if (layoutSearchResults != null) {
            layoutSearchResults.setVisibility(View.GONE);
        }
        if (layoutAudioStage != null) {
            layoutAudioStage.setVisibility(View.GONE);
        }
        if (playerView != null) playerView.setVisibility(View.GONE);
        if (playerViewTexture != null) playerViewTexture.setVisibility(View.GONE);
        if (youtubeWebView != null) youtubeWebView.setVisibility(View.GONE);
        if (layoutIdleWelcome != null) {
            layoutIdleWelcome.setVisibility(View.VISIBLE);
        }
        if (tab == YT_NAV_HOME) {
            ytTabBackStack.clear();
        }
        switchYtNavTabInternal(tab, false);
        updateYouTubeTopBarReturnHomeUi();
        updateYouTubeGridColumnsDeferred();
        updateDockHighlights();
    }

    private void updateYouTubeTopBarReturnHomeUi() {
        if (btnYtTopHome != null) {
            boolean welcomeVisible = layoutIdleWelcome != null && layoutIdleWelcome.getVisibility() == View.VISIBLE;
            btnYtTopHome.setVisibility(welcomeVisible ? View.GONE : View.VISIBLE);
        }
        updateMediaBackButtonUi();
    }

    private boolean canMediaCardStepBack() {
        if (sideKeyboardVisible) return true;
        if (layoutYtSuggestResults != null && layoutYtSuggestResults.getVisibility() == View.VISIBLE) return true;
        if (layoutMapSearchResults != null && layoutMapSearchResults.getVisibility() == View.VISIBLE) return true;
        if (isRouteExpanded) return true;
        if (layoutSearchResults != null && layoutSearchResults.getVisibility() == View.VISIBLE) return true;
        if (layoutIdleWelcome == null || layoutIdleWelcome.getVisibility() != View.VISIBLE) return true;
        if (activeYtNavTab == YT_NAV_CHANNELS && !openChannelName.isEmpty()) return true;
        if (activeYtNavTab != YT_NAV_HOME) return true;
        return !selectedHomeTopicQuery.isEmpty();
    }

    private void updateMediaBackButtonUi() {
        if (btnMediaBack == null) return;
        boolean canBack = canMediaCardStepBack();
        btnMediaBack.setAlpha(canBack ? 1.0f : 0.45f);
    }

    private void handleMediaCardBack() {
        if (sideKeyboardVisible) {
            hideOneSideKeyboard();
            return;
        }
        if (layoutYtSuggestResults != null && layoutYtSuggestResults.getVisibility() == View.VISIBLE) {
            hideYtSuggestPanel();
            updateMediaBackButtonUi();
            return;
        }
        if (layoutMapSearchResults != null && layoutMapSearchResults.getVisibility() == View.VISIBLE) {
            layoutMapSearchResults.setVisibility(View.GONE);
            updateMediaBackButtonUi();
            return;
        }
        if (isRouteExpanded) {
            setRouteExpanded(false);
            return;
        }
        if (layoutSearchResults != null && layoutSearchResults.getVisibility() == View.VISIBLE) {
            hideSearchPanelSafely();
            return;
        }
        if (layoutIdleWelcome == null || layoutIdleWelcome.getVisibility() != View.VISIBLE) {
            if (cameFromSearchResults && !currentResults.isEmpty()) {
                cameFromSearchResults = false;
                showYouTubeHistoryPanel(HISTORY_TAB_RESULTS);
            } else {
                returnToYouTubeHub(activeYtNavTab);
            }
            return;
        }
        if (activeYtNavTab == YT_NAV_CHANNELS && !openChannelName.isEmpty()) {
            openChannelId = "";
            openChannelName = "";
            if (!ytTabBackStack.isEmpty()) {
                int prev = ytTabBackStack.remove(ytTabBackStack.size() - 1);
                if (prev != YT_NAV_CHANNELS) {
                    switchYtNavTabInternal(prev, false);
                    return;
                }
            }
            renderWelcomePlayedFeed();
            updateMediaBackButtonUi();
            return;
        }
        if (activeYtNavTab != YT_NAV_HOME) {
            int prev = !ytTabBackStack.isEmpty() ? ytTabBackStack.remove(ytTabBackStack.size() - 1) : YT_NAV_HOME;
            switchYtNavTabInternal(prev, false);
            return;
        }
        if (!selectedHomeTopicQuery.isEmpty()) {
            selectedHomeTopicQuery = "";
            renderWelcomeSearchChips();
            loadYouTubeHomeFeed(true);
            return;
        }
        updateMediaBackButtonUi();
    }

    private void updateYouTubeNavHighlights() {
        applyNavTabPill(btnYtNavHome, txtYtNavHome, activeYtNavTab == YT_NAV_HOME, 0xFFFFFFFF);
        applyNavTabPill(btnYtNavHistory, txtYtNavHistory, activeYtNavTab == YT_NAV_HISTORY, 0xFFFFFFFF);
        applyNavTabPill(btnYtNavPlaylists, txtYtNavPlaylists, activeYtNavTab == YT_NAV_PLAYLISTS, 0xFFFFFFFF);
        applyNavTabPill(btnYtNavFavorites, txtYtNavFavorites, activeYtNavTab == YT_NAV_FAVORITES, 0xFFFF6B81);
        applyNavTabPill(btnYtNavChannels, txtYtNavChannels, activeYtNavTab == YT_NAV_CHANNELS, 0xFF64D2FF);
        applyNavTabPill(btnYtNavLocal, txtYtNavLocal, activeYtNavTab == YT_NAV_LOCAL, 0xFFFFD60A);
    }

    private static void applyNavTabPill(View container, TextView label, boolean active, int activeColor) {
        if (container != null) {
            container.setBackgroundResource(active ? R.drawable.bg_yt_nav_active : 0);
        }
        if (label != null) {
            label.setTextColor(active ? activeColor : 0xFFB8BFC9);
            label.setTypeface(label.getTypeface(), active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    private boolean hasPersonalizedHistorySeeds() {
        if (!playedTrackHistory.isEmpty() || !searchHistory.isEmpty()) return true;
        return ytLibrary != null && !ytLibrary.getFavorites().isEmpty();
    }

    private void loadYouTubeHomeFeed(boolean forceNetwork) {
        if (ytLibrary != null && ytHomeLoadedItems.isEmpty() && selectedHomeTopicQuery.isEmpty()) {
            List<YouTubeResolver.SearchItem> cached = ytLibrary.getHomeCache();
            if (!cached.isEmpty()) {
                ytHomeLoadedItems.addAll(cached);
                if (activeYtNavTab == YT_NAV_HOME) {
                    renderWelcomePlayedFeed();
                }
            }
        }
        boolean hasSeeds = hasPersonalizedHistorySeeds();
        boolean needsInitialPersonalized = hasSeeds && !ytHomePersonalizedRefreshed && selectedHomeTopicQuery.isEmpty();
        if (!forceNetwork && !ytHomeLoadedItems.isEmpty() && selectedHomeTopicQuery.isEmpty()
                && !ytHomeFeedDirty && !needsInitialPersonalized) {
            return;
        }
        if (ytResolver == null) return;
        final int seq = ++ytFeedSeq;
        final boolean isAllHome = selectedHomeTopicQuery.isEmpty();
        ytHomeLoading = true;
        if (isAllHome) {
            ytHomeFeedDirty = false;
            if (hasSeeds) ytHomePersonalizedRefreshed = true;
        }
        if (activeYtNavTab == YT_NAV_HOME) {
            renderWelcomePlayedFeed();
        }
        YouTubeResolver.SearchCallback cb = new YouTubeResolver.SearchCallback() {
            @Override
            public void onSuccess(List<YouTubeResolver.SearchItem> items) {
                if (isFinishing() || seq != ytFeedSeq) return;
                ytHomeLoading = false;
                if (items != null && !items.isEmpty()) {
                    ytHomeLoadedItems.clear();
                    ytHomeLoadedItems.addAll(items);
                    if (ytLibrary != null && isAllHome) {
                        ytLibrary.saveHomeCache(items);
                    }
                }
                if (activeYtNavTab == YT_NAV_HOME) {
                    renderWelcomePlayedFeed();
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || seq != ytFeedSeq) return;
                ytHomeLoading = false;
                if (activeYtNavTab == YT_NAV_HOME) {
                    renderWelcomePlayedFeed();
                }
            }
        };
        if (isAllHome && hasSeeds) {
            List<YouTubeResolver.SearchItem> favs = ytLibrary != null
                    ? ytLibrary.getFavorites() : Collections.<YouTubeResolver.SearchItem>emptyList();
            ytResolver.fetchPersonalizedHomeFeed(playedTrackHistory, searchHistory, favs, cb);
        } else {
            ytResolver.fetchHomeFeed(selectedHomeTopicQuery, cb);
        }
    }

    private void openYouTubeChannel(String channelId, String channelName) {
        String cleanName = YouTubeLibraryStore.sanitizeChannelName(channelName);
        if (cleanName.isEmpty() && (channelId == null || channelId.isEmpty())) {
            Toast.makeText(this, "Video này chưa có thông tin kênh", Toast.LENGTH_SHORT).show();
            return;
        }
        if (cleanName.isEmpty()) cleanName = "Kênh YouTube";
        openChannelId = channelId != null ? channelId.trim() : "";
        openChannelName = cleanName;
        openChannelVideos.clear();

        if (ytLibrary != null) {
            ytLibrary.recordRecentChannel(openChannelId, openChannelName, "");
        }
        if (layoutSearchResults != null) {
            layoutSearchResults.setVisibility(View.GONE);
        }
        if (layoutAudioStage != null) {
            layoutAudioStage.setVisibility(View.GONE);
        }
        if (layoutIdleWelcome != null) {
            layoutIdleWelcome.setVisibility(View.VISIBLE);
        }
        if (activeYtNavTab != YT_NAV_CHANNELS
                && (ytTabBackStack.isEmpty() || ytTabBackStack.get(ytTabBackStack.size() - 1) != activeYtNavTab)) {
            ytTabBackStack.add(activeYtNavTab);
            if (ytTabBackStack.size() > 10) ytTabBackStack.remove(0);
        }
        activeYtNavTab = YT_NAV_CHANNELS;
        updateYouTubeNavHighlights();
        updateYouTubeTopBarReturnHomeUi();
        renderWelcomeSearchChips();

        final int seq = ++ytFeedSeq;
        ytHomeLoading = true;
        renderWelcomePlayedFeed();
        ytResolver.fetchChannelVideos(openChannelId, openChannelName, new YouTubeResolver.SearchCallback() {
            @Override
            public void onSuccess(List<YouTubeResolver.SearchItem> items) {
                if (isFinishing() || seq != ytFeedSeq) return;
                ytHomeLoading = false;
                openChannelVideos.clear();
                if (items != null) {
                    openChannelVideos.addAll(items);
                    if (!items.isEmpty() && openChannelId.isEmpty() && !items.get(0).channelId.isEmpty()) {
                        openChannelId = items.get(0).channelId;
                    }
                }
                if (activeYtNavTab == YT_NAV_CHANNELS && !openChannelName.isEmpty()) {
                    renderWelcomePlayedFeed();
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || seq != ytFeedSeq) return;
                ytHomeLoading = false;
                if (activeYtNavTab == YT_NAV_CHANNELS && !openChannelName.isEmpty()) {
                    renderWelcomePlayedFeed();
                }
            }
        });
    }

    private void renderWelcomeSearchChips() {
        if (scrollWelcomeSearchHistory == null || layoutWelcomeSearchChips == null) {
            renderWelcomePlayedFeed();
            return;
        }
        layoutWelcomeSearchChips.removeAllViews();
        if (activeYtNavTab == YT_NAV_HOME) {
            scrollWelcomeSearchHistory.setVisibility(View.VISIBLE);
            List<String> added = new ArrayList<>();
            int idx = 0;
            addHomeFilterChip("Tất cả", "", idx++ == 0, selectedHomeTopicQuery.isEmpty());
            added.add("");
            int recentCount = 0;
            for (String kw : searchHistory) {
                if (recentCount >= 5) break;
                if (added.contains(kw.toLowerCase(Locale.ROOT))) continue;
                boolean active = selectedHomeTopicQuery.equalsIgnoreCase(kw);
                addHomeFilterChip("🕒 " + kw, kw, idx++ == 0, active);
                added.add(kw.toLowerCase(Locale.ROOT));
                recentCount++;
            }
            for (String[] topic : CURATED_WELCOME_TOPICS) {
                if (topic[0].isEmpty() || added.contains(topic[0].toLowerCase(Locale.ROOT))) continue;
                boolean active = selectedHomeTopicQuery.equalsIgnoreCase(topic[0]);
                addHomeFilterChip(topic[1], topic[0], idx++ == 0, active);
                added.add(topic[0].toLowerCase(Locale.ROOT));
            }
        } else if (activeYtNavTab == YT_NAV_PLAYLISTS && ytLibrary != null) {
            List<YouTubeLibraryStore.Playlist> pls = ytLibrary.getPlaylists();
            scrollWelcomeSearchHistory.setVisibility(pls.isEmpty() ? View.GONE : View.VISIBLE);
            if (!pls.isEmpty() && (selectedPlaylistId.isEmpty() || ytLibrary.findPlaylistById(selectedPlaylistId) == null)) {
                selectedPlaylistId = pls.get(0).id;
            }
            for (int i = 0; i < pls.size(); i++) {
                final YouTubeLibraryStore.Playlist pl = pls.get(i);
                boolean act = pl.id.equals(selectedPlaylistId);
                addSimpleChip(pl.name + " (" + pl.items.size() + ")", i == 0, act, v -> {
                    selectedPlaylistId = pl.id;
                    renderWelcomeSearchChips();
                });
            }
        } else {
            scrollWelcomeSearchHistory.setVisibility(View.GONE);
        }
        renderWelcomePlayedFeed();
    }

    private void addHomeFilterChip(String label, final String topicQuery, boolean isFirst, boolean active) {
        addSimpleChip(label, isFirst, active, v -> {
            selectedHomeTopicQuery = topicQuery;
            renderWelcomeSearchChips();
            loadYouTubeHomeFeed(true);
        });
    }

    private void addSimpleChip(String label, boolean isFirst, boolean active, View.OnClickListener listener) {
        if (layoutWelcomeSearchChips == null) return;
        Button chip = new Button(this);
        chip.setAllCaps(false);
        chip.setSingleLine(true);
        chip.setText(label);
        chip.setTextColor(active ? 0xFF0B0E17 : 0xFFE5E5EA);
        chip.setTextSize(10.5f);
        chip.setTypeface(chip.getTypeface(), active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        if (active) {
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(0xFFFFFFFF);
            pill.setCornerRadius(CarPlayIcons.dp(this, 14));
            chip.setBackgroundDrawable(pill);
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip);
        }
        chip.setPadding(CarPlayIcons.dp(this, 11), 0, CarPlayIcons.dp(this, 11), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, CarPlayIcons.dp(this, 27));
        if (!isFirst) lp.leftMargin = CarPlayIcons.dp(this, 6);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(listener);
        layoutWelcomeSearchChips.addView(chip);
    }

    private void renderWelcomePlayedFeed() {
        if (gridYtHomeFeed == null) return;
        welcomeFeedItems.clear();
        if (btnYtActionSecondary != null) btnYtActionSecondary.setVisibility(View.GONE);
        if (btnYtActionPrimary != null) btnYtActionPrimary.setVisibility(View.GONE);

        if (activeYtNavTab == YT_NAV_HOME) {
            boolean personalized = hasPersonalizedHistorySeeds();
            if (!ytHomeLoadedItems.isEmpty()) {
                welcomeFeedItems.addAll(ytHomeLoadedItems);
                if (txtWelcomeFeedHeader != null) {
                    String suffix = !selectedHomeTopicQuery.isEmpty()
                            ? selectedHomeTopicQuery
                            : (personalized ? "Đề xuất theo lịch sử nghe & tìm kiếm" : "Đề xuất YouTube");
                    txtWelcomeFeedHeader.setText(ytHomeLoading ? ("Đang tải: " + suffix + "...") : ("Trang chủ • " + suffix));
                }
            } else if (!playedTrackHistory.isEmpty()) {
                int max = Math.min(18, playedTrackHistory.size());
                for (int i = playedTrackHistory.size() - 1; i >= playedTrackHistory.size() - max; i--) {
                    YouTubeResolver.SearchItem it = playedTrackHistory.get(i);
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem(
                            it.videoId, it.title, it.author, it.durationText, "Đã nghe gần đây", it.channelId));
                }
                if (txtWelcomeFeedHeader != null) {
                    txtWelcomeFeedHeader.setText(ytHomeLoading ? "Đang tạo đề xuất theo lịch sử nghe..." : "Trang chủ • Đề xuất từ bài đã nghe");
                }
            } else {
                for (String kw : searchHistory) {
                    if (welcomeFeedItems.size() >= 6) break;
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem("", kw, "Từ khóa đã tìm", "", ""));
                }
                if (welcomeFeedItems.isEmpty()) {
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem("", "Liên Khúc Nhạc Trẻ Remix TikTok Triệu View", "YouTube Mix", "", ""));
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem("", "Tuyển Tập Nhạc Vàng Bolero Trữ Tình Chọn Lọc", "YouTube Mix", "", ""));
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem("", "Nhạc Lofi Chill Thư Giãn Khi Lái Xe", "YouTube Mix", "", ""));
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem("", "Tuyển Tập Sơn Tùng M-TP Hits", "YouTube Mix", "", ""));
                }
                if (txtWelcomeFeedHeader != null) {
                    txtWelcomeFeedHeader.setText(ytHomeLoading ? "Đang tải đề xuất YouTube..." : "Trang chủ • Chọn chủ đề để khám phá");
                }
            }
            if (btnYtActionPrimary != null) {
                btnYtActionPrimary.setVisibility(View.VISIBLE);
                btnYtActionPrimary.setText("↻ Làm mới");
                btnYtActionPrimary.setOnClickListener(v -> loadYouTubeHomeFeed(true));
            }
        } else if (activeYtNavTab == YT_NAV_HISTORY) {
            for (int i = playedTrackHistory.size() - 1; i >= 0; i--) {
                YouTubeResolver.SearchItem it = playedTrackHistory.get(i);
                welcomeFeedItems.add(new YouTubeResolver.SearchItem(
                        it.videoId, it.title, it.author, it.durationText, "Video đã xem", it.channelId));
            }
            if (txtWelcomeFeedHeader != null) {
                txtWelcomeFeedHeader.setText(welcomeFeedItems.isEmpty()
                        ? "Video đã xem • Chưa có video nào"
                        : "Video đã xem (" + welcomeFeedItems.size() + ")");
            }
            if (!welcomeFeedItems.isEmpty() && btnYtActionPrimary != null) {
                btnYtActionPrimary.setVisibility(View.VISIBLE);
                btnYtActionPrimary.setText("Xóa lịch sử");
                btnYtActionPrimary.setOnClickListener(v -> {
                    playedTrackHistory.clear();
                    recentPlayedVideoIds.clear();
                    savePlayHistoryPrefs();
                    renderWelcomePlayedFeed();
                    updateShowResultsButtonState();
                    Toast.makeText(this, "Đã xóa lịch sử video đã xem", Toast.LENGTH_SHORT).show();
                });
            }
        } else if (activeYtNavTab == YT_NAV_FAVORITES) {
            List<YouTubeResolver.SearchItem> favs = ytLibrary != null ? ytLibrary.getFavorites() : Collections.<YouTubeResolver.SearchItem>emptyList();
            welcomeFeedItems.addAll(favs);
            if (txtWelcomeFeedHeader != null) {
                txtWelcomeFeedHeader.setText(favs.isEmpty()
                        ? "Video yêu thích • Chạm ♡ trên video để thêm"
                        : "Video yêu thích (" + favs.size() + ")");
            }
            if (!favs.isEmpty() && btnYtActionPrimary != null) {
                btnYtActionPrimary.setVisibility(View.VISIBLE);
                btnYtActionPrimary.setText("▶ Phát tất cả");
                btnYtActionPrimary.setOnClickListener(v -> {
                    syncPlaybackQueueFromList(welcomeFeedItems, 0);
                    preferRelatedRadioNext = false;
                    resolveAndPlay(welcomeFeedItems.get(0).videoId, welcomeFeedItems.get(0).title, welcomeFeedItems.get(0).author, 0);
                });
            }
        } else if (activeYtNavTab == YT_NAV_PLAYLISTS) {
            YouTubeLibraryStore.Playlist pl = ytLibrary != null ? ytLibrary.findPlaylistById(selectedPlaylistId) : null;
            if (pl != null) {
                welcomeFeedItems.addAll(pl.items);
                if (txtWelcomeFeedHeader != null) {
                    txtWelcomeFeedHeader.setText(pl.items.isEmpty()
                            ? "Danh sách \"" + pl.name + "\" trống — bấm ⋮ trên video để thêm"
                            : pl.name + " (" + pl.items.size() + " video)");
                }
                if (!pl.items.isEmpty() && btnYtActionSecondary != null) {
                    btnYtActionSecondary.setVisibility(View.VISIBLE);
                    btnYtActionSecondary.setText("▶ Phát tất cả");
                    btnYtActionSecondary.setOnClickListener(v -> {
                        syncPlaybackQueueFromList(welcomeFeedItems, 0);
                        preferRelatedRadioNext = false;
                        resolveAndPlay(welcomeFeedItems.get(0).videoId, welcomeFeedItems.get(0).title, welcomeFeedItems.get(0).author, 0);
                    });
                }
            } else if (txtWelcomeFeedHeader != null) {
                txtWelcomeFeedHeader.setText("Danh sách phát");
            }
            if (btnYtActionPrimary != null) {
                btnYtActionPrimary.setVisibility(View.VISIBLE);
                btnYtActionPrimary.setText("+ Tạo DS mới");
                btnYtActionPrimary.setOnClickListener(v -> showCreatePlaylistDialog(null));
            }
        } else if (activeYtNavTab == YT_NAV_CHANNELS) {
            if (!openChannelName.isEmpty()) {
                welcomeFeedItems.addAll(openChannelVideos);
                if (txtWelcomeFeedHeader != null) {
                    txtWelcomeFeedHeader.setText(ytHomeLoading
                            ? ("Đang tải kênh " + openChannelName + "...")
                            : ("Kênh: " + openChannelName + " (" + openChannelVideos.size() + ")"));
                }
                if (btnYtActionSecondary != null) {
                    btnYtActionSecondary.setVisibility(View.VISIBLE);
                    btnYtActionSecondary.setText("← Kênh");
                    btnYtActionSecondary.setOnClickListener(v -> {
                        openChannelId = "";
                        openChannelName = "";
                        renderWelcomePlayedFeed();
                    });
                }
                if (btnYtActionPrimary != null && ytLibrary != null) {
                    boolean followed = ytLibrary.isChannelFollowed(openChannelId, openChannelName);
                    btnYtActionPrimary.setVisibility(View.VISIBLE);
                    btnYtActionPrimary.setText(followed ? "✓ Đang theo dõi" : "+ Theo dõi kênh");
                    btnYtActionPrimary.setOnClickListener(v -> {
                        String thumbVid = !openChannelVideos.isEmpty() ? openChannelVideos.get(0).videoId : "";
                        boolean nowFollowed = ytLibrary.toggleFollowChannel(openChannelId, openChannelName, thumbVid);
                        renderWelcomePlayedFeed();
                        Toast.makeText(this,
                                nowFollowed ? ("Đã theo dõi kênh " + openChannelName) : ("Đã bỏ theo dõi " + openChannelName),
                                Toast.LENGTH_SHORT).show();
                    });
                }
            } else {
                List<YouTubeLibraryStore.ChannelEntry> chs = ytLibrary != null
                        ? ytLibrary.getChannelsWithFallback(playedTrackHistory)
                        : Collections.<YouTubeLibraryStore.ChannelEntry>emptyList();
                for (YouTubeLibraryStore.ChannelEntry ch : chs) {
                    welcomeFeedItems.add(new YouTubeResolver.SearchItem(
                            ch.thumbVideoId,
                            ch.name,
                            ch.name,
                            ch.followed ? "✓ Theo dõi" : "Mở kênh",
                            YouTubeCardAdapter.CHANNEL_CARD_PREFIX + (ch.followed ? "followed" : "recent"),
                            ch.channelId));
                }
                if (txtWelcomeFeedHeader != null) {
                    txtWelcomeFeedHeader.setText(chs.isEmpty()
                            ? "Truy cập kênh • Xem video hoặc bấm 'Tìm kênh'"
                            : "Kênh đã theo dõi & Gần đây (" + chs.size() + ")");
                }
                if (btnYtActionPrimary != null) {
                    btnYtActionPrimary.setVisibility(View.VISIBLE);
                    btnYtActionPrimary.setText("+ Tìm kênh");
                    btnYtActionPrimary.setOnClickListener(v -> showOpenChannelPromptDialog());
                }
            }
        } else if (activeYtNavTab == YT_NAV_LOCAL) {
            for (LocalMediaRepository.LocalMediaItem m : localMediaItems) {
                welcomeFeedItems.add(new YouTubeResolver.SearchItem(
                        m.uriString,
                        m.title,
                        m.subtitle,
                        m.durationText,
                        m.isVideo ? "VIDEO • Offline" : "NHẠC • Offline"));
            }
            if (txtWelcomeFeedHeader != null) {
                txtWelcomeFeedHeader.setText(welcomeFeedItems.isEmpty()
                        ? "Nhạc & Video trên xe (chưa thấy tệp offline)"
                        : "Nhạc & Video trên xe (" + welcomeFeedItems.size() + ")");
            }
            if (btnYtActionPrimary != null) {
                btnYtActionPrimary.setVisibility(View.VISIBLE);
                btnYtActionPrimary.setText("↻ Quét xe");
                btnYtActionPrimary.setOnClickListener(v -> {
                    if (hasLocalMediaPermission()) loadLocalMediaAsync(true);
                    else requestLocalMediaPermissions();
                });
            }
        }

        if (welcomeFeedAdapter != null) {
            welcomeFeedAdapter.notifyDataSetChanged();
        }
        updateYouTubeGridColumnsDeferred();
    }

    private void syncPlaybackQueueFromList(List<YouTubeResolver.SearchItem> source, int startIdx) {
        if (source == null || source.isEmpty()) return;
        List<YouTubeResolver.SearchItem> playable = new ArrayList<>();
        int mappedIdx = 0;
        for (int i = 0; i < source.size(); i++) {
            YouTubeResolver.SearchItem it = source.get(i);
            if (it == null) continue;
            String vid = YouTubeResolver.extractVideoId(it.videoId);
            String pub = it.publishedText != null ? it.publishedText : "";
            if (vid != null && !vid.isEmpty() && !pub.startsWith(YouTubeCardAdapter.CHANNEL_CARD_PREFIX)) {
                if (i == startIdx) mappedIdx = playable.size();
                playable.add(it);
            }
        }
        if (!playable.isEmpty()) {
            currentResults.clear();
            currentResults.addAll(playable);
            currentPlayIndex = Math.max(0, Math.min(playable.size() - 1, mappedIdx));
            updateShowResultsButtonState();
        }
    }

    private void playLocalItemByUriOrTitle(YouTubeResolver.SearchItem item) {
        if (item == null || localMediaItems.isEmpty()) return;
        for (int i = 0; i < localMediaItems.size(); i++) {
            LocalMediaRepository.LocalMediaItem lm = localMediaItems.get(i);
            if ((item.videoId != null && item.videoId.equals(lm.uriString))
                    || (item.title != null && item.title.equals(lm.title))) {
                playLocalMediaItem(i, localMediaItems);
                return;
            }
        }
    }

    private void showYouTubeCardActionsDialog(final YouTubeResolver.SearchItem item) {
        if (item == null || isFinishing()) return;
        String pub = item.publishedText != null ? item.publishedText : "";
        if (pub.startsWith(YouTubeCardAdapter.CHANNEL_CARD_PREFIX) && ytLibrary != null) {
            final boolean followed = ytLibrary.isChannelFollowed(item.channelId, item.author);
            showDarkChoiceDialog(item.author,
                    new String[]{"Mở tất cả video của kênh", followed ? "Bỏ theo dõi kênh" : "Theo dõi kênh"},
                    -1, idx -> {
                        if (idx == 0) {
                            openYouTubeChannel(item.channelId, item.author);
                        } else if (idx == 1) {
                            ytLibrary.toggleFollowChannel(item.channelId, item.author, item.videoId);
                            renderWelcomePlayedFeed();
                        }
                    });
            return;
        }
        final boolean isFav = ytLibrary != null && ytLibrary.isFavorite(item.videoId);
        final String channelName = YouTubeLibraryStore.sanitizeChannelName(item.author);
        final boolean viewingPlaylist = layoutIdleWelcome != null && layoutIdleWelcome.getVisibility() == View.VISIBLE
                && activeYtNavTab == YT_NAV_PLAYLISTS && !selectedPlaylistId.isEmpty();

        List<String> opts = new ArrayList<>();
        opts.add("▶ Phát video / nhạc này");
        opts.add(isFav ? "♥ Bỏ khỏi Video yêu thích" : "♡ Thêm vào Video yêu thích");
        opts.add("≡+ Thêm vào Danh sách phát...");
        if (!channelName.isEmpty()) {
            opts.add("📺 Truy cập kênh: " + channelName);
        }
        if (viewingPlaylist) {
            opts.add("🗑 Xóa khỏi danh sách phát này");
        }
        showDarkChoiceDialog(item.title, opts.toArray(new String[0]), -1, idx -> {
            if (idx == 0) {
                resolveAndPlay(item.videoId, item.title, item.author, currentResults.indexOf(item));
            } else if (idx == 1) {
                sharedYtCardListener.onFavoriteToggled(item);
            } else if (idx == 2) {
                showAddToPlaylistDialog(item);
            } else if (!channelName.isEmpty() && idx == 3) {
                openYouTubeChannel(item.channelId, channelName);
            } else if (viewingPlaylist && idx == opts.size() - 1 && ytLibrary != null) {
                ytLibrary.removeFromPlaylist(selectedPlaylistId, item.videoId);
                renderWelcomeSearchChips();
                Toast.makeText(this, "Đã xóa khỏi danh sách phát", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showAddToPlaylistDialog(final YouTubeResolver.SearchItem item) {
        if (ytLibrary == null || item == null) return;
        final List<YouTubeLibraryStore.Playlist> pls = ytLibrary.getPlaylists();
        String[] labels = new String[pls.size() + 1];
        for (int i = 0; i < pls.size(); i++) {
            labels[i] = pls.get(i).name + " (" + pls.get(i).items.size() + " video)";
        }
        labels[pls.size()] = "+ Tạo danh sách phát mới...";
        showDarkChoiceDialog("Thêm vào Danh sách phát", labels, -1, idx -> {
            if (idx == pls.size()) {
                showCreatePlaylistDialog(item);
            } else if (idx >= 0 && idx < pls.size()) {
                YouTubeLibraryStore.Playlist target = pls.get(idx);
                ytLibrary.addToPlaylist(target.id, item);
                if (activeYtNavTab == YT_NAV_PLAYLISTS) renderWelcomeSearchChips();
                Toast.makeText(this, "Đã thêm vào \"" + target.name + "\"", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showCreatePlaylistDialog(final YouTubeResolver.SearchItem pendingItem) {
        if (isFinishing() || ytLibrary == null) return;
        final EditText input = new EditText(this);
        input.setHint("Ví dụ: Nhạc Đường Dài, Bolero Xe...");
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF7D8590);
        input.setSingleLine(true);
        OneSideKeyboardHelper.configureNoFullscreenIme(input, EditorInfo.IME_ACTION_DONE);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tạo Danh sách phát mới")
                .setView(input)
                .setPositiveButton("Tạo", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    YouTubeLibraryStore.Playlist created = ytLibrary.createPlaylist(name);
                    if (created != null) {
                        selectedPlaylistId = created.id;
                        if (pendingItem != null) {
                            ytLibrary.addToPlaylist(created.id, pendingItem);
                        }
                        if (activeYtNavTab == YT_NAV_PLAYLISTS) {
                            renderWelcomeSearchChips();
                        }
                        Toast.makeText(this, "Đã tạo \"" + created.name + "\"", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setOnDismissListener(d -> enableImmersiveMode());
        dialog.show();
    }

    private void showOpenChannelPromptDialog() {
        if (isFinishing()) return;
        final EditText input = new EditText(this);
        input.setHint("Nhập tên kênh (VD: Sơn Tùng M-TP, Thúy Nga...)");
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF7D8590);
        input.setSingleLine(true);
        OneSideKeyboardHelper.configureNoFullscreenIme(input, EditorInfo.IME_ACTION_SEARCH);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Truy cập Kênh YouTube")
                .setView(input)
                .setPositiveButton("Mở kênh", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        openYouTubeChannel("", name);
                    }
                })
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setOnDismissListener(d -> enableImmersiveMode());
        dialog.show();
    }

    private void toggleActiveTrackFavorite() {
        if (ytLibrary == null) return;
        String vid = YouTubeResolver.extractVideoId(activeWebVideoId);
        if (vid == null || vid.isEmpty()) {
            Toast.makeText(this, "Chưa phát video YouTube để yêu thích", Toast.LENGTH_SHORT).show();
            return;
        }
        String chId = findKnownChannelIdForVideo(vid);
        boolean added = ytLibrary.toggleFavorite(new YouTubeResolver.SearchItem(
                vid, currentTrackTitle, currentTrackSub, "", "Đã thích", chId));
        if (welcomeFeedAdapter != null) welcomeFeedAdapter.notifyDataSetChanged();
        if (searchAdapter != null) searchAdapter.notifyDataSetChanged();
        updateAudioStageUi();
        Toast.makeText(this, added ? "Đã lưu vào Video yêu thích" : "Đã bỏ khỏi Video yêu thích", Toast.LENGTH_SHORT).show();
    }

    private void openActiveTrackChannel() {
        String vid = YouTubeResolver.extractVideoId(activeWebVideoId);
        String chId = vid != null ? findKnownChannelIdForVideo(vid) : "";
        String author = YouTubeLibraryStore.sanitizeChannelName(currentTrackSub);
        if (author.isEmpty() && currentPlayIndex >= 0 && currentPlayIndex < currentResults.size()) {
            YouTubeResolver.SearchItem cur = currentResults.get(currentPlayIndex);
            author = YouTubeLibraryStore.sanitizeChannelName(cur.author);
            if (chId.isEmpty()) chId = cur.channelId;
        }
        if (author.isEmpty() && chId.isEmpty()) {
            returnToYouTubeHub(YT_NAV_CHANNELS);
            return;
        }
        openYouTubeChannel(chId, author);
    }

    private String findKnownChannelIdForVideo(String vid) {
        if (vid == null || vid.isEmpty()) return "";
        for (YouTubeResolver.SearchItem it : currentResults) {
            if (vid.equals(it.videoId) && !it.channelId.isEmpty()) return it.channelId;
        }
        for (YouTubeResolver.SearchItem it : ytHomeLoadedItems) {
            if (vid.equals(it.videoId) && !it.channelId.isEmpty()) return it.channelId;
        }
        for (YouTubeResolver.SearchItem it : playedTrackHistory) {
            if (vid.equals(it.videoId) && !it.channelId.isEmpty()) return it.channelId;
        }
        return "";
    }

    private void updateShowResultsButtonState() {
        refreshYtHistoryJsonCache();
        if (btnShowResults == null) return;
        boolean hasAny = !currentResults.isEmpty() || !playedTrackHistory.isEmpty()
                || !searchHistory.isEmpty() || !localMediaItems.isEmpty();
        btnShowResults.setVisibility(hasAny ? View.VISIBLE : View.GONE);
    }

    private boolean hasLocalMediaPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
                    || checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void requestLocalMediaPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_VIDEO
            }, REQ_STORAGE_PERM);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_STORAGE_PERM);
        }
    }

    private void openLocalMediaBrowser() {
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !hasLocalMediaPermission()) {
            requestLocalMediaPermissions();
            return;
        }
        showYouTubeHistoryPanel(HISTORY_TAB_LOCAL);
        loadLocalMediaAsync(true);
    }

    private void loadLocalMediaAsync(final boolean openOrRefresh) {
        if (localMediaScanning) return;
        localMediaScanning = true;
        new Thread(() -> {
            final List<LocalMediaRepository.LocalMediaItem> scanned =
                    LocalMediaRepository.scanDownloadedMedia(getApplicationContext());
            mainHandler.post(() -> {
                localMediaScanning = false;
                localMediaScannedOnce = true;
                localMediaItems.clear();
                localMediaItems.addAll(scanned);
                updateShowResultsButtonState();
                if (activeYtNavTab == YT_NAV_LOCAL && layoutIdleWelcome != null && layoutIdleWelcome.getVisibility() == View.VISIBLE) {
                    renderWelcomePlayedFeed();
                }
                if (openOrRefresh && layoutSearchResults != null
                        && layoutSearchResults.getVisibility() == View.VISIBLE
                        && activeSearchPanelTab == HISTORY_TAB_LOCAL) {
                    refreshSearchPanelList();
                } else if (btnTabLocal != null) {
                    btnTabLocal.setText("Trên xe" + (localMediaItems.isEmpty() ? "" : (" (" + localMediaItems.size() + ")")));
                }
            });
        }).start();
    }

    private void showYouTubeHistoryPanel(int tabIndex) {
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);
        activeSearchPanelTab = tabIndex;
        if (layoutIdleWelcome != null) {
            layoutIdleWelcome.setVisibility(View.GONE);
        }
        refreshSearchPanelList();
        if (layoutSearchResults != null) {
            layoutSearchResults.setVisibility(View.VISIBLE);
        }
        updateYouTubeTopBarReturnHomeUi();
        updateYouTubeGridColumnsDeferred();
        updateDockHighlights();
    }

    private void refreshSearchPanelList() {
        visibleListItems.clear();
        if (activeSearchPanelTab == HISTORY_TAB_PLAYED) {
            for (int i = playedTrackHistory.size() - 1; i >= 0; i--) {
                YouTubeResolver.SearchItem it = playedTrackHistory.get(i);
                visibleListItems.add(new YouTubeResolver.SearchItem(
                        it.videoId, it.title, it.author, "", "Đã nghe • Chạm để phát lại"));
            }
            if (txtResultsHeader != null) {
                txtResultsHeader.setText(visibleListItems.isEmpty()
                        ? "Chưa có lịch sử đã nghe nào"
                        : "Lịch sử đã nghe (" + visibleListItems.size() + " bài gần nhất)");
            }
        } else if (activeSearchPanelTab == HISTORY_TAB_SEARCHES) {
            for (String kw : searchHistory) {
                visibleListItems.add(new YouTubeResolver.SearchItem(
                        "", kw, "Từ khóa đã tìm", "", "Chạm để tìm lại"));
            }
            if (txtResultsHeader != null) {
                txtResultsHeader.setText(visibleListItems.isEmpty()
                        ? "Chưa có lịch sử tìm kiếm nào"
                        : "Lịch sử tìm kiếm (" + visibleListItems.size() + " từ khóa)");
            }
        } else if (activeSearchPanelTab == HISTORY_TAB_LOCAL) {
            for (LocalMediaRepository.LocalMediaItem m : localMediaItems) {
                visibleListItems.add(new YouTubeResolver.SearchItem(
                        m.uriString,
                        m.title,
                        m.subtitle,
                        m.durationText,
                        m.isVideo ? "VIDEO • Offline" : "NHẠC • Offline"));
            }
            if (txtResultsHeader != null) {
                if (!hasLocalMediaPermission()) {
                    txtResultsHeader.setText("Chưa cấp quyền bộ nhớ — chạm lại tab Trên xe để cấp quyền");
                } else if (localMediaScanning && !localMediaScannedOnce) {
                    txtResultsHeader.setText("Đang quét nhạc & video đã tải về trên xe...");
                } else if (visibleListItems.isEmpty()) {
                    txtResultsHeader.setText("Chưa thấy nhạc hoặc video tải về trong bộ nhớ / USB xe");
                } else {
                    txtResultsHeader.setText("Nhạc & Video trên xe (" + visibleListItems.size() + " tệp offline)");
                }
            }
        } else {
            visibleListItems.addAll(currentResults);
            if (txtResultsHeader != null) {
                txtResultsHeader.setText(visibleListItems.isEmpty()
                        ? "Chưa có kết quả tìm kiếm mới — hãy nhập tên bài hoặc xem tab Đã nghe / Đã tìm / Trên xe"
                        : "Kết quả tìm kiếm (" + visibleListItems.size() + " bài)");
            }
        }
        if (searchAdapter != null) {
            searchAdapter.notifyDataSetChanged();
        }
        if (btnTabResults != null) {
            boolean act = activeSearchPanelTab == HISTORY_TAB_RESULTS;
            btnTabResults.setBackgroundResource(act ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
            btnTabResults.setTextColor(act ? 0xFFFFFFFF : 0xFFAEAEB2);
            btnTabResults.setText("Kết quả" + (currentResults.isEmpty() ? "" : (" (" + currentResults.size() + ")")));
        }
        if (btnTabPlayed != null) {
            boolean act = activeSearchPanelTab == HISTORY_TAB_PLAYED;
            btnTabPlayed.setBackgroundResource(act ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
            btnTabPlayed.setTextColor(act ? 0xFFFFFFFF : 0xFFAEAEB2);
            btnTabPlayed.setText("Đã nghe" + (playedTrackHistory.isEmpty() ? "" : (" (" + playedTrackHistory.size() + ")")));
        }
        if (btnTabSearches != null) {
            boolean act = activeSearchPanelTab == HISTORY_TAB_SEARCHES;
            btnTabSearches.setBackgroundResource(act ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
            btnTabSearches.setTextColor(act ? 0xFFFFFFFF : 0xFFAEAEB2);
            btnTabSearches.setText("Đã tìm" + (searchHistory.isEmpty() ? "" : (" (" + searchHistory.size() + ")")));
        }
        if (btnTabLocal != null) {
            boolean act = activeSearchPanelTab == HISTORY_TAB_LOCAL;
            btnTabLocal.setBackgroundResource(act ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
            btnTabLocal.setTextColor(act ? 0xFFFFFFFF : 0xFFFFD60A);
            btnTabLocal.setText("Trên xe" + (localMediaItems.isEmpty() ? "" : (" (" + localMediaItems.size() + ")")));
        }
        if (btnClearHistory != null) {
            boolean canClear = (activeSearchPanelTab == HISTORY_TAB_PLAYED && !playedTrackHistory.isEmpty())
                    || (activeSearchPanelTab == HISTORY_TAB_SEARCHES && !searchHistory.isEmpty());
            btnClearHistory.setVisibility(canClear ? View.VISIBLE : View.GONE);
        }
        if (btnBackToAudioStage != null) {
            btnBackToAudioStage.setVisibility(hasActiveTrackLoaded() ? View.VISIBLE : View.GONE);
        }
    }

    private boolean hasActiveTrackLoaded() {
        return currentStreamResult != null
                || (webEngineActive && activeWebVideoId != null && !activeWebVideoId.isEmpty())
                || isAnyPlaying();
    }

    private void hideSearchPanelSafely() {
        if (layoutSearchResults != null) {
            layoutSearchResults.setVisibility(View.GONE);
        }
        if (hasActiveTrackLoaded()) {
            if (layoutIdleWelcome != null) {
                layoutIdleWelcome.setVisibility(View.GONE);
            }
            updateAudioStageUi();
        } else {
            if (layoutIdleWelcome != null) {
                layoutIdleWelcome.setVisibility(View.VISIBLE);
            }
            if (layoutAudioStage != null) {
                layoutAudioStage.setVisibility(View.GONE);
            }
        }
        updateYouTubeTopBarReturnHomeUi();
        updateYouTubeGridColumnsDeferred();
        updateDockHighlights();
    }

    private void clearActiveHistoryTab() {
        if (activeSearchPanelTab == HISTORY_TAB_PLAYED) {
            playedTrackHistory.clear();
            recentPlayedVideoIds.clear();
            ytHomeFeedDirty = true;
            savePlayHistoryPrefs();
            renderWelcomePlayedFeed();
            Toast.makeText(this, "Đã xóa lịch sử đã nghe", Toast.LENGTH_SHORT).show();
        } else if (activeSearchPanelTab == HISTORY_TAB_SEARCHES) {
            searchHistory.clear();
            ytHomeFeedDirty = true;
            saveSearchHistoryPrefs();
            renderWelcomeSearchChips();
            Toast.makeText(this, "Đã xóa lịch sử tìm kiếm", Toast.LENGTH_SHORT).show();
        }
        updateShowResultsButtonState();
        refreshSearchPanelList();
    }

    private void toggleSearchResultsPanel() {
        if (isShowingAppGrid) {
            showAppGridPage(false);
        }
        if (isRouteExpanded) {
            setRouteExpanded(false);
        }
        hideYtSuggestPanel();
        if (layoutSearchResults.getVisibility() == View.VISIBLE) {
            hideSearchPanelSafely();
        } else if (playingLocalPlaylist && !localMediaItems.isEmpty()) {
            showYouTubeHistoryPanel(HISTORY_TAB_LOCAL);
        } else if (!currentResults.isEmpty()) {
            showYouTubeHistoryPanel(HISTORY_TAB_RESULTS);
        } else if (!playedTrackHistory.isEmpty()) {
            showYouTubeHistoryPanel(HISTORY_TAB_PLAYED);
        } else if (!searchHistory.isEmpty()) {
            showYouTubeHistoryPanel(HISTORY_TAB_SEARCHES);
        } else if (!localMediaItems.isEmpty()) {
            showYouTubeHistoryPanel(HISTORY_TAB_LOCAL);
        } else {
            focusSearchInput();
        }
    }

    private void focusSearchInput() {
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);
        if (isFullscreen) setFullscreen(false);
        if (sideKeyboardMode == OneSideKeyboardHelper.MODE_SYSTEM) {
            showSystemImeOnSearch();
        } else {
            showOneSideKeyboard();
        }
    }

    private void setupPresetButtons() {
        findViewById(R.id.btnPresetVpop).setOnClickListener(v -> quickPlayKeyword("nhac tre moi nhat 2026"));
        findViewById(R.id.btnPresetRemix).setOnClickListener(v -> quickPlayKeyword("nhac remix tiktok moi nhat"));
        findViewById(R.id.btnPresetChill).setOnClickListener(v -> quickPlayKeyword("nhac chill lofi viet"));
        findViewById(R.id.btnPresetBolero).setOnClickListener(v -> quickPlayKeyword("nhac bolero hay nhat"));
    }

    private void setupTransportControls() {
        bindTransportRow(btnDashPrev, btnDashRew, btnDashPlayPause, btnDashFwd, btnDashNext);
        bindTransportRow(btnStagePrev, btnStageRew, btnStagePlayPause, btnStageFwd, btnStageNext);
        bindSeekBarScrubListener(progressNowPlaying);
        bindSeekBarScrubListener(progressAudioStage);
    }

    private void bindTransportRow(View prev, View rew, View playPause, View fwd, View next) {
        if (prev != null) prev.setOnClickListener(v -> handleRemoteAction("prev"));
        if (rew != null) {
            rew.setOnClickListener(v -> {
                seekActivePlaybackBy(-15000L);
                showSeekBadge("↺ -15s");
            });
        }
        if (playPause != null) playPause.setOnClickListener(v -> handleRemoteAction("toggle"));
        if (fwd != null) {
            fwd.setOnClickListener(v -> {
                seekActivePlaybackBy(15000L);
                showSeekBadge("+15s ↻");
            });
        }
        if (next != null) next.setOnClickListener(v -> handleRemoteAction("next"));
    }

    private void bindSeekBarScrubListener(SeekBar sb) {
        if (sb == null) return;
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    long dur = getActiveDurationMs();
                    if (dur > 0L) {
                        String preview = formatDurationMs((dur * progress) / 1000L);
                        if (txtTimeCur != null) txtTimeCur.setText(preview);
                        if (txtStageTimeCur != null) txtStageTimeCur.setText(preview);
                    }
                    if (seekBar != progressNowPlaying && progressNowPlaying != null) {
                        progressNowPlaying.setProgress(progress);
                    }
                    if (seekBar != progressAudioStage && progressAudioStage != null) {
                        progressAudioStage.setProgress(progress);
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                isUserSeekingNowPlaying = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                isUserSeekingNowPlaying = false;
                long dur = getActiveDurationMs();
                if (dur > 0L) {
                    long target = (dur * seekBar.getProgress()) / 1000L;
                    seekActivePlaybackToMs(target);
                    showSeekBadge("⏩ " + formatDurationMs(target));
                }
            }
        });
    }

    private void setupRemoteSheet() {
        findViewById(R.id.btnRemoteCard).setOnClickListener(v -> showRemoteSheet());
        layoutRemoteSheet.setOnClickListener(v -> hideRemoteSheet());
        findViewById(R.id.btnSheetClose).setOnClickListener(v -> hideRemoteSheet());
        findViewById(R.id.btnSheetOpenWifi).setOnClickListener(v -> {
            if (activeRemoteMode == 1) {
                CarHotspotHelper.openSystemTetherSettings(this);
            } else {
                hideRemoteSheet();
                openSettings(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi");
            }
        });
        if (btnSheetMirrorApp != null) {
            btnSheetMirrorApp.setVisibility(isAnyMirrorAppInstalled(getPackageManager()) ? View.VISIBLE : View.GONE);
            btnSheetMirrorApp.setOnClickListener(v -> launchInstalledMirrorApp());
        }
        if (btnSheetSwitchIp != null) {
            btnSheetSwitchIp.setOnClickListener(v -> {
                if (activeRemoteMode == 1) {
                    hotspotShowWebQr = !hotspotShowWebQr;
                    renderRemoteSheetContent(false);
                } else {
                    selectedRemoteIpIndex++;
                    renderRemoteSheetContent(true);
                }
            });
        }
        if (btnSheetEditHotspot != null) {
            btnSheetEditHotspot.setOnClickListener(v -> {
                if (carHotspotHelper != null) {
                    RemoteSheetHelper.showHotspotConfigDialog(
                            this, carHotspotHelper, () -> renderRemoteSheetContent(true));
                }
            });
        }
        if (btnSheetRefreshIp != null) {
            btnSheetRefreshIp.setOnClickListener(v -> {
                renderRemoteSheetContent(true);
                Toast.makeText(this, "Đã cập nhật mã QR kết nối iPhone", Toast.LENGTH_SHORT).show();
            });
        }
        if (btnSheetModeWifi != null) btnSheetModeWifi.setOnClickListener(v -> switchRemoteMode(0));
        if (btnSheetModeHotspot != null) btnSheetModeHotspot.setOnClickListener(v -> switchRemoteMode(1));
        if (btnSheetModeAction != null) {
            btnSheetModeAction.setOnClickListener(v -> handleRemoteModePrimaryAction());
        }
    }

    private void switchRemoteMode(int mode) {
        activeRemoteMode = Math.max(0, Math.min(1, mode));
        hotspotShowWebQr = false;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_REMOTE_MODE, activeRemoteMode)
                .apply();
        renderRemoteSheetContent(true);
    }

    private void handleRemoteModePrimaryAction() {
        if (activeRemoteMode == 1 && carHotspotHelper != null) {
            if (carHotspotHelper.isHotspotActive()) {
                carHotspotHelper.stopHotspot();
                hotspotShowWebQr = false;
                renderRemoteSheetContent(true);
            } else {
                carHotspotHelper.startHotspot((active, ssid, pass, msg) -> mainHandler.post(() -> {
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                    renderRemoteSheetContent(true);
                    if (active) {
                        mainHandler.postDelayed(() -> {
                            if (!isFinishing()) renderRemoteSheetContent(true);
                        }, 900L);
                    }
                }));
            }
        }
    }

    private void handleSearchOrPlay() {
        hideYtSuggestPanel();
        String query = edtVideoId.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(this, "Nhập tên bài hát hoặc link YouTube", Toast.LENGTH_SHORT).show();
            return;
        }
        hideKeyboard();
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);

        if (YouTubeResolver.isDirectMediaUrl(query) || YouTubeResolver.extractVideoId(query) != null) {
            layoutSearchResults.setVisibility(View.GONE);
            preferRelatedRadioNext = true;
            resolveAndPlay(query, null, "YouTube Direct", -1);
            return;
        }

        final int seq = ++requestSeq;
        recordSearchQuery(query);
        setLoadingState("Đang tìm: " + query + "...");
        ytResolver.search(query, false, new YouTubeResolver.SearchCallback() {
            @Override
            public void onSuccess(List<YouTubeResolver.SearchItem> items) {
                if (seq != requestSeq) return;
                progressVideo.setVisibility(View.GONE);
                currentResults.clear();
                currentResults.addAll(items);
                updateShowResultsButtonState();

                if (items.isEmpty()) {
                    setErrorState("Không tìm thấy video nào");
                } else {
                    dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
                    txtVideoStatus.setText("Tìm thấy " + items.size() + " bài - Chọn để phát");
                    showYouTubeHistoryPanel(HISTORY_TAB_RESULTS);
                }
            }

            @Override
            public void onError(String message) {
                if (seq != requestSeq) return;
                setErrorState(message);
            }
        });
    }

    private void quickPlayKeyword(String keyword) {
        hideKeyboard();
        hideYtSuggestPanel();
        if (isShowingAppGrid) showAppGridPage(false);
        if (isRouteExpanded) setRouteExpanded(false);
        setSearchInputSilently(keyword);
        ytSearchDraft = keyword;
        recordSearchQuery(keyword);
        final int seq = ++requestSeq;
        setLoadingState("Đang tìm & phát: " + keyword + "...");
        ytResolver.search(keyword, false, new YouTubeResolver.SearchCallback() {
            @Override
            public void onSuccess(List<YouTubeResolver.SearchItem> items) {
                if (seq != requestSeq) return;
                currentResults.clear();
                currentResults.addAll(items);
                updateShowResultsButtonState();
                if (items.isEmpty()) {
                    setErrorState("Không tìm thấy video");
                    return;
                }
                preferRelatedRadioNext = false;
                activeSearchPanelTab = HISTORY_TAB_RESULTS;
                refreshSearchPanelList();
                layoutSearchResults.setVisibility(View.GONE);
                tryPlayListFromIndex(items, 0, seq);
            }

            @Override
            public void onError(String message) {
                if (seq != requestSeq) return;
                setErrorState(message);
            }
        });
    }

    private void tryPlayListFromIndex(final List<YouTubeResolver.SearchItem> items, final int index, final int seq) {
        int cap = items != null ? Math.min(6, items.size()) : 0;
        tryPlayListFromIndex(items, index, seq, cap);
    }

    private void tryPlayListFromIndex(final List<YouTubeResolver.SearchItem> items, final int index, final int seq, final int attemptsRemaining) {
        if (seq != requestSeq) return;
        if (items == null || items.isEmpty() || index < 0 || index >= items.size() || attemptsRemaining <= 0) {
            setErrorState("Không lấy được luồng phát, bấm DS để chọn bài khác");
            return;
        }
        webAudioFallbackAttempted = false;
        reResolved403Attempted = false;
        playingLocalPlaylist = false;
        preferredAudioOnly = true;
        compatAudioOnlyActive = true;
        currentLocalIndex = -1;
        currentPlayIndex = index;
        final YouTubeResolver.SearchItem item = items.get(index);
        if (item.videoId != null && !item.videoId.isEmpty()) {
            activeWebVideoId = item.videoId;
        }
        if (preferWebYouTube && item.videoId != null && !item.videoId.isEmpty()) {
            playYouTubeInWebView(item.videoId, item.title, item.author, seq);
            return;
        }
        setLoadingState((preferredAudioOnly ? "Đang tải nhạc: " : "Đang tải: ") + item.title);
        currentTrackTitle = item.title;
        currentTrackSub = item.author != null && !item.author.isEmpty() ? item.author : "YouTube";
        updateAudioStageUi();
        updateNowPlayingUi();

        ytResolver.resolve(item.videoId, getEffectiveMaxResolveHeight(), preferredAudioOnly, new YouTubeResolver.ResolveCallback() {
            @Override
            public void onSuccess(YouTubeResolver.StreamResult result) {
                if (seq != requestSeq) return;
                playResolvedStream(result, item.title, item.author);
            }

            @Override
            public void onError(String message) {
                if (seq != requestSeq) return;
                String low = message != null ? message.toLowerCase(Locale.ROOT) : "";
                boolean botOrBlock = low.contains("robot") || low.contains("đăng nhập")
                        || low.contains("login") || low.contains("403");
                if ((botOrBlock || attemptsRemaining <= 1 || items.size() == 1)
                        && YouTubeResolver.extractVideoId(item.videoId) != null) {
                    playYouTubeAudioInWebView(item.videoId, item.title, item.author, seq);
                    return;
                }
                int nextIdx = (index + 1) % items.size();
                tryPlayListFromIndex(items, nextIdx, seq, attemptsRemaining - 1);
            }
        });
    }

    private void resolveAndPlay(String inputOrVideoId, final String overrideTitle, final String overrideAuthor, final int listIndex) {
        webAudioFallbackAttempted = false;
        reResolved403Attempted = false;
        playingLocalPlaylist = false;
        currentLocalIndex = -1;
        currentPlayIndex = listIndex;
        final int seq = ++requestSeq;
        if (LocalMediaRepository.isLocalMediaUri(inputOrVideoId)) {
            boolean vidGuess = inputOrVideoId.toLowerCase(Locale.ROOT).endsWith(".mp4")
                    || inputOrVideoId.toLowerCase(Locale.ROOT).endsWith(".mkv")
                    || inputOrVideoId.toLowerCase(Locale.ROOT).endsWith(".avi");
            playLocalMediaItem(0, Collections.singletonList(new LocalMediaRepository.LocalMediaItem(
                    inputOrVideoId,
                    overrideTitle != null && !overrideTitle.isEmpty() ? overrideTitle : "Tệp trên xe",
                    overrideAuthor != null ? overrideAuthor : "Trên xe",
                    "",
                    vidGuess,
                    0L)));
            return;
        }
        preferredAudioOnly = true;
        compatAudioOnlyActive = true;
        final String directVid = YouTubeResolver.extractVideoId(inputOrVideoId);
        if (directVid != null) {
            activeWebVideoId = directVid;
        }
        if (preferWebYouTube && directVid != null && !YouTubeResolver.isDirectMediaUrl(inputOrVideoId)) {
            playYouTubeInWebView(directVid, overrideTitle, overrideAuthor, seq);
            return;
        }

        setLoadingState(preferredAudioOnly ? "Đang tải nhạc Audio..." : "Đang lấy luồng H.264...");
        if (overrideTitle != null && !overrideTitle.isEmpty()) {
            currentTrackTitle = overrideTitle;
            currentTrackSub = overrideAuthor != null && !overrideAuthor.isEmpty() ? overrideAuthor : "YouTube";
            updateAudioStageUi();
            updateNowPlayingUi();
        }
        ytResolver.resolve(inputOrVideoId, getEffectiveMaxResolveHeight(), preferredAudioOnly, new YouTubeResolver.ResolveCallback() {
            @Override
            public void onSuccess(YouTubeResolver.StreamResult result) {
                if (seq != requestSeq) return;
                playResolvedStream(result, overrideTitle, overrideAuthor);
            }

            @Override
            public void onError(String message) {
                if (seq != requestSeq) return;
                if (directVid != null && !YouTubeResolver.isDirectMediaUrl(inputOrVideoId)) {
                    playYouTubeAudioInWebView(directVid, overrideTitle, overrideAuthor, seq);
                    return;
                }
                setErrorState(message);
            }
        });
    }

    private void playYouTubeAudioInWebView(final String videoId, String overrideTitle, String overrideAuthor, final int seq) {
        if (seq != requestSeq) return;
        final String safeVid = YouTubeResolver.extractVideoId(videoId);
        if (safeVid == null || safeVid.isEmpty()) {
            setErrorState("Không lấy được luồng YouTube hợp lệ");
            return;
        }
        webAudioFallbackAttempted = true;
        activeWebVideoId = safeVid;
        currentStreamResult = null;
        currentTrackTitle = (overrideTitle != null && !overrideTitle.isEmpty()) ? overrideTitle : ("YouTube • " + safeVid);
        currentTrackSub = (overrideAuthor != null && !overrideAuthor.isEmpty()) ? overrideAuthor : "YouTube Music";
        preferredAudioOnly = true;
        compatAudioOnlyActive = true;

        webEngineActive = true;
        webFallbackMobileMode = true;
        webAudioOnlyMode = true;
        webEmbedLoaded = false;
        webIsPlaying = false;
        webUserPaused = false;
        webGestureAttempted = false;
        trackConfirmedAdvancing = false;
        trackPlayRequestedMs = System.currentTimeMillis();
        webPositionMs = 0L;
        webDurationMs = 0L;

        if (player != null) {
            player.pause();
            player.stop();
        }
        if (playerView != null) {
            playerView.hideController();
            playerView.setVisibility(View.GONE);
        }
        if (playerViewTexture != null) {
            playerViewTexture.hideController();
            playerViewTexture.setVisibility(View.GONE);
        }
        if (layoutIdleWelcome != null) {
            layoutIdleWelcome.setVisibility(View.GONE);
        }
        if (youtubeWebView != null) {
            youtubeWebView.setVisibility(View.VISIBLE);
            youtubeWebView.setClickable(false);
            youtubeWebView.setFocusable(false);
            youtubeWebView.stopLoading();
            youtubeWebView.loadUrl("https://m.youtube.com/watch?v=" + safeVid);
            long[] hookDelays = new long[]{1200L, 2600L, 4500L, 7000L};
            for (long d : hookDelays) {
                mainHandler.postDelayed(() -> {
                    if (!isFinishing() && seq == requestSeq && webEngineActive && webFallbackMobileMode) {
                        injectMobileTheaterHook();
                    }
                }, d);
            }
        }
        updateAudioStageUi();
        recordTrackPlayed(safeVid, currentTrackTitle, currentTrackSub);
        claimSteeringWheelMediaFocus();
        setLoadingState("[Audio] " + currentTrackTitle);
        updateNowPlayingUi();
        updateMediaSessionState();
    }

    private void playYouTubeInWebView(final String videoId, String overrideTitle, String overrideAuthor, final int seq) {
        final String safeVid = videoId.replaceAll("[^a-zA-Z0-9_-]", "");
        activeWebVideoId = safeVid;
        currentTrackTitle = (overrideTitle != null && !overrideTitle.isEmpty()) ? overrideTitle : ("YouTube • " + safeVid);
        currentTrackSub = (overrideAuthor != null && !overrideAuthor.isEmpty()) ? overrideAuthor : "YouTube Gốc";

        webEngineActive = true;
        webFallbackMobileMode = false;
        webAudioOnlyMode = false;
        webIsPlaying = false;
        webPositionMs = 0L;
        webDurationMs = 0L;

        if (player != null) {
            player.pause();
            player.stop();
        }
        if (playerView != null) {
            playerView.hideController();
            playerView.setVisibility(View.GONE);
        }
        if (playerViewTexture != null) {
            playerViewTexture.hideController();
            playerViewTexture.setVisibility(View.GONE);
        }
        if (layoutAudioStage != null) {
            layoutAudioStage.setVisibility(View.GONE);
        }
        layoutIdleWelcome.setVisibility(View.GONE);
        youtubeWebView.setClickable(true);
        youtubeWebView.setFocusable(true);
        youtubeWebView.setVisibility(View.VISIBLE);
        recordTrackPlayed(safeVid, currentTrackTitle, currentTrackSub);
        claimSteeringWheelMediaFocus();
        setLoadingState(currentTrackTitle);
        updateNowPlayingUi();
        updateMediaSessionState();

        if (webEmbedLoaded) {
            youtubeWebView.loadUrl("javascript:ytLoad('" + safeVid + "')");
            return;
        }
        new Thread(() -> {
            final int port = remoteServer != null ? remoteServer.waitUntilReadyPort(1500L) : 8080;
            mainHandler.post(() -> {
                if (isFinishing() || seq != requestSeq || !webEngineActive) return;
                youtubeWebView.loadUrl("http://localhost:" + port + "/yt-embed?v=" + safeVid);
            });
        }).start();
    }

    private void playLocalMediaItem(int index, List<LocalMediaRepository.LocalMediaItem> items) {
        if (items == null || items.isEmpty()) return;
        int safeIdx = Math.max(0, Math.min(items.size() - 1, index));
        LocalMediaRepository.LocalMediaItem item = items.get(safeIdx);
        ++requestSeq;
        playingLocalPlaylist = true;
        currentLocalIndex = safeIdx;
        activeWebVideoId = "";
        webAudioFallbackAttempted = true;

        boolean wasWebActive = webEngineActive || webEmbedLoaded || webAudioOnlyMode;
        webEngineActive = false;
        webFallbackMobileMode = false;
        webAudioOnlyMode = false;
        webIsPlaying = false;
        if (youtubeWebView != null && (wasWebActive || youtubeWebView.getVisibility() == View.VISIBLE)) {
            youtubeWebView.stopLoading();
            youtubeWebView.setVisibility(View.GONE);
            youtubeWebView.loadUrl("about:blank");
            webEmbedLoaded = false;
        }

        boolean audioMode = !item.isVideo;
        compatAudioOnlyActive = audioMode;
        preferredAudioOnly = audioMode;
        preferWebYouTube = false;
        hlsFallback403Attempted = false;
        activeCompatTier = audioMode ? COMPAT_TIER_DEFAULT : preferredCompatTier;
        currentStreamResult = new YouTubeResolver.StreamResult(
                item.title,
                item.uriString,
                audioMode ? item.uriString : null,
                false,
                Collections.emptyList(),
                null);
        currentActiveVideoUrl = item.uriString;
        currentActiveQualityLabel = audioMode ? "Audio" : "Video";
        currentTrackTitle = item.title;
        currentTrackSub = item.subtitle != null && !item.subtitle.isEmpty() ? item.subtitle : (audioMode ? "Nhạc trên xe" : "Video trên xe");

        if (layoutIdleWelcome != null) {
            layoutIdleWelcome.setVisibility(View.GONE);
        }
        int buildTier = audioMode ? COMPAT_TIER_DEFAULT : preferredCompatTier;
        ensurePlayerMatchesTier(buildTier, !audioMode);
        if (audioMode) {
            if (playerView != null) {
                playerView.hideController();
                playerView.setVisibility(View.GONE);
            }
            if (playerViewTexture != null) {
                playerViewTexture.hideController();
                playerViewTexture.setVisibility(View.GONE);
            }
            updateAudioStageUi();
        } else {
            if (layoutAudioStage != null) {
                layoutAudioStage.setVisibility(View.GONE);
            }
            PlayerView activePv = getActivePlayerView();
            if (activePv != null) {
                activePv.setVisibility(View.VISIBLE);
                activePv.setControllerAutoShow(true);
            }
        }
        txtVideoStatus.setText((audioMode ? "[Nhạc xe] " : "[Video xe] ") + currentTrackTitle);
        dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
        progressVideo.setVisibility(View.VISIBLE);

        MediaSource source = buildMediaSource(item.uriString, null, false);
        trackConfirmedAdvancing = false;
        trackPlayRequestedMs = System.currentTimeMillis();
        applyExoQualityAndSpeed();
        applyCurrentMixedVolumeToPlayer();
        player.setMediaSource(source);
        player.prepare();
        player.play();
        claimSteeringWheelMediaFocus();
        updateAdjustmentButtonsUi();
        updateAudioStageUi();
        updateNowPlayingUi();
        updateMediaSessionState();
    }

    private void playResolvedStream(YouTubeResolver.StreamResult result, String overrideTitle, String overrideAuthor) {
        boolean wasWebActive = webEngineActive || webEmbedLoaded || webAudioOnlyMode;
        webEngineActive = false;
        webFallbackMobileMode = false;
        webAudioOnlyMode = false;
        webIsPlaying = false;
        if (youtubeWebView != null && (wasWebActive || youtubeWebView.getVisibility() == View.VISIBLE)) {
            youtubeWebView.stopLoading();
            youtubeWebView.setVisibility(View.GONE);
            youtubeWebView.loadUrl("about:blank");
            webEmbedLoaded = false;
        }

        currentStreamResult = result;
        preferredAudioOnly = true;
        preferWebYouTube = false;
        boolean audioMode = true;
        compatAudioOnlyActive = true;
        hlsFallback403Attempted = false;
        activeCompatTier = COMPAT_TIER_AUDIO_OR_WEB;
        YouTubeResolver.QualityOption chosen = result.findBestForMaxHeight(getEffectiveMaxResolveHeight());
        String chosenVideoUrl = chosen != null ? chosen.videoUrl : result.videoUrl;
        currentActiveVideoUrl = chosenVideoUrl != null ? chosenVideoUrl : "";
        currentActiveQualityLabel = audioMode
                ? "Audio"
                : (chosen != null ? chosen.label : (result.isHls ? "Auto" : "MP4"));

        String displayTitle = (overrideTitle != null && !overrideTitle.isEmpty())
                ? overrideTitle
                : result.title;
        currentTrackTitle = displayTitle != null && !displayTitle.isEmpty() ? displayTitle : "YouTube Video";
        currentTrackSub = (overrideAuthor != null && !overrideAuthor.isEmpty()) ? overrideAuthor : "YouTube CarPlay";

        layoutIdleWelcome.setVisibility(View.GONE);
        int buildTier = audioMode ? COMPAT_TIER_DEFAULT : activeCompatTier;
        ensurePlayerMatchesTier(buildTier, true);
        if (audioMode) {
            if (playerView != null) {
                playerView.hideController();
                playerView.setVisibility(View.GONE);
            }
            if (playerViewTexture != null) {
                playerViewTexture.hideController();
                playerViewTexture.setVisibility(View.GONE);
            }
            updateAudioStageUi();
        } else {
            if (layoutAudioStage != null) {
                layoutAudioStage.setVisibility(View.GONE);
            }
            PlayerView activePv = getActivePlayerView();
            if (activePv != null) {
                activePv.setVisibility(View.VISIBLE);
                activePv.setControllerAutoShow(true);
            }
        }
        txtVideoStatus.setText(audioMode ? ("[Audio] " + currentTrackTitle) : currentTrackTitle);
        dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
        progressVideo.setVisibility(View.VISIBLE);

        MediaSource source;
        if (audioMode) {
            boolean hasSepAudio = result.audioUrl != null && !result.audioUrl.isEmpty();
            String audioPlayUrl = hasSepAudio ? result.audioUrl : chosenVideoUrl;
            source = buildMediaSource(audioPlayUrl, null, !hasSepAudio && result.isHls);
        } else {
            source = buildMediaSource(chosenVideoUrl, result.audioUrl, result.isHls);
        }
        trackConfirmedAdvancing = false;
        trackPlayRequestedMs = System.currentTimeMillis();
        applyExoQualityAndSpeed();
        applyCurrentMixedVolumeToPlayer();
        player.setMediaSource(source);
        player.prepare();
        player.play();
        recordTrackPlayed(activeWebVideoId, currentTrackTitle, currentTrackSub);
        claimSteeringWheelMediaFocus();
        updateAdjustmentButtonsUi();
        updateAudioStageUi();
        updateNowPlayingUi();
        updateMediaSessionState();
    }

    private MediaSource buildMediaSource(String videoUrl, String audioUrl, boolean isHls) {
        DataSource.Factory dsFactory = playbackDataSourceFactory != null ? playbackDataSourceFactory : httpDataSourceFactory;
        if (audioUrl != null && !audioUrl.isEmpty()) {
            MediaSource videoSrc = new ProgressiveMediaSource.Factory(dsFactory)
                    .createMediaSource(MediaItem.fromUri(videoUrl));
            MediaSource audioSrc = new ProgressiveMediaSource.Factory(dsFactory)
                    .createMediaSource(MediaItem.fromUri(audioUrl));
            return new MergingMediaSource(videoSrc, audioSrc);
        }
        if (isHls) {
            return new HlsMediaSource.Factory(dsFactory)
                    .createMediaSource(MediaItem.fromUri(videoUrl));
        }
        return new ProgressiveMediaSource.Factory(dsFactory)
                .createMediaSource(MediaItem.fromUri(videoUrl));
    }

    private void updateAudioStageUi() {
        if (layoutAudioStage == null) return;
        boolean showStage = (!webEngineActive || webAudioOnlyMode) && (compatAudioOnlyActive || preferredAudioOnly);
        if (showStage && layoutIdleWelcome != null && layoutIdleWelcome.getVisibility() == View.VISIBLE) {
            showStage = false;
        }
        layoutAudioStage.setVisibility(showStage ? View.VISIBLE : View.GONE);
        boolean playing = isAnyPlaying();
        if (vinylAudioStage != null) {
            vinylAudioStage.setPlaying(showStage && playing);
        }
        if (btnStagePlayPause != null) {
            btnStagePlayPause.setImageDrawable(playing ? iconVinylPauseDark : iconVinylPlayDark);
        }
        refreshActiveArtwork();
        if (!showStage) return;
        if (playerView != null) {
            playerView.hideController();
            playerView.setVisibility(View.GONE);
        }
        if (playerViewTexture != null) {
            playerViewTexture.hideController();
            playerViewTexture.setVisibility(View.GONE);
        }
        if (txtAudioStageTitle != null) {
            txtAudioStageTitle.setText(currentTrackTitle);
        }
        if (txtAudioStageSub != null) {
            String artist = (currentTrackSub != null && !currentTrackSub.isEmpty()) ? currentTrackSub : "YouTube Music";
            String state = playing ? "Đang quay đĩa Vinyl" : "Tạm dừng • Tiết kiệm 4G";
            txtAudioStageSub.setText(artist + " • " + state);
        }
        if (btnAudioRandomToggle != null) {
            btnAudioRandomToggle.setText(randomNextEnabled ? "Ngẫu nhiên: BẬT" : "Kế tiếp: Tuần tự");
            btnAudioRandomToggle.setBackgroundResource(
                    randomNextEnabled ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
            btnAudioRandomToggle.setTextColor(randomNextEnabled ? 0xFFFFFFFF : 0xFFFFD60A);
        }
        if (btnAudioFavorite != null) {
            boolean isFav = ytLibrary != null && ytLibrary.isFavorite(activeWebVideoId);
            btnAudioFavorite.setText(isFav ? "♥ Đã thích" : "♡ Thích");
            btnAudioFavorite.setTextColor(isFav ? 0xFFFFFFFF : 0xFFFF6B81);
            btnAudioFavorite.setBackgroundResource(
                    isFav ? R.drawable.bg_carplay_btn_pink : R.drawable.bg_carplay_btn_secondary);
        }
        if (btnAudioChannel != null) {
            String ch = YouTubeLibraryStore.sanitizeChannelName(currentTrackSub);
            btnAudioChannel.setText(ch.isEmpty() ? "Kênh" : ("📺 " + (ch.length() > 14 ? ch.substring(0, 14) + "…" : ch)));
        }
        updateYouTubeTopBarReturnHomeUi();
    }

    private void refreshActiveArtwork() {
        String safeVid = (!playingLocalPlaylist && activeWebVideoId != null)
                ? YouTubeResolver.extractVideoId(activeWebVideoId) : null;
        if (safeVid == null || safeVid.isEmpty()) {
            lastArtworkLoadedVideoId = "";
            if (vinylAudioStage != null) vinylAudioStage.setArtworkBitmap(null);
            return;
        }
        Bitmap cachedRaw = ytThumbCache.get("raw_" + safeVid);
        if (cachedRaw != null && !cachedRaw.isRecycled()) {
            if (vinylAudioStage != null) vinylAudioStage.setArtworkBitmap(cachedRaw);
            lastArtworkLoadedVideoId = safeVid;
            return;
        }
        if (safeVid.equals(lastArtworkLoadedVideoId)) return;
        lastArtworkLoadedVideoId = safeVid;
        fetchYouTubeThumbAsync(safeVid, null, vinylAudioStage);
    }

    private void fetchYouTubeThumbAsync(
            final String videoId,
            final ImageView targetImg,
            final VinylRecordView targetVinyl) {
        if (videoId == null || videoId.isEmpty() || sharedHttpClient == null) return;
        Bitmap cachedRaw = ytThumbCache.get("raw_" + videoId);
        Bitmap cachedRnd = ytThumbCache.get("rnd_" + videoId);
        if (cachedRaw != null && !cachedRaw.isRecycled() && cachedRnd != null && !cachedRnd.isRecycled()) {
            if (targetVinyl != null) targetVinyl.setArtworkBitmap(cachedRaw);
            if (targetImg != null && videoId.equals(targetImg.getTag())) {
                targetImg.setImageBitmap(cachedRnd);
            }
            return;
        }
        if (targetImg != null) {
            List<java.lang.ref.WeakReference<ImageView>> list = ytThumbWaiters.get(videoId);
            if (list == null) {
                list = new ArrayList<>();
                ytThumbWaiters.put(videoId, list);
            }
            list.add(new java.lang.ref.WeakReference<>(targetImg));
        }
        if (!ytThumbInFlight.add(videoId)) return;
        thumbExecutor.execute(() -> {
            Bitmap raw = null;
            Bitmap rounded = null;
            try {
                String url = "https://i.ytimg.com/vi/" + videoId + "/mqdefault.jpg";
                Request req = new Request.Builder().url(url).build();
                try (Response resp = sharedHttpClient.newCall(req).execute()) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inSampleSize = 1;
                        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                        try (InputStream is = resp.body().byteStream()) {
                            raw = BitmapFactory.decodeStream(is, null, opts);
                        }
                    }
                }
                if (raw != null && !raw.isRecycled()) {
                    rounded = buildRoundedBitmap(raw, CarPlayIcons.dp(MainActivity.this, 10));
                    ytThumbCache.put("raw_" + videoId, raw);
                    if (rounded != null) ytThumbCache.put("rnd_" + videoId, rounded);
                }
            } catch (Exception ignored) {
            } finally {
                ytThumbInFlight.remove(videoId);
            }
            final Bitmap finalRaw = raw;
            final Bitmap finalRounded = rounded != null ? rounded : raw;
            mainHandler.post(() -> {
                List<java.lang.ref.WeakReference<ImageView>> waiters = ytThumbWaiters.remove(videoId);
                if (isFinishing() || finalRaw == null) return;
                if (waiters != null) {
                    for (java.lang.ref.WeakReference<ImageView> ref : waiters) {
                        ImageView iv = ref.get();
                        if (iv != null && videoId.equals(iv.getTag())) {
                            iv.setImageBitmap(finalRounded);
                        }
                    }
                }
                if (targetImg != null && videoId.equals(targetImg.getTag())) {
                    targetImg.setImageBitmap(finalRounded);
                }
                if (targetVinyl != null && videoId.equals(YouTubeResolver.extractVideoId(activeWebVideoId))) {
                    targetVinyl.setArtworkBitmap(finalRaw);
                }
            });
        });
    }

    private static Bitmap buildRoundedBitmap(Bitmap src, float radiusPx) {
        if (src == null || src.isRecycled()) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0) return src;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Rect rect = new Rect(0, 0, w, h);
        RectF rectF = new RectF(rect);
        c.drawARGB(0, 0, 0, 0);
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(rectF, radiusPx, radiusPx, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        c.drawBitmap(src, rect, rect, p);
        return out;
    }

    private void replayCurrentTrackWithNewMode() {
        if (activeWebVideoId != null && !activeWebVideoId.isEmpty()) {
            resolveAndPlay(activeWebVideoId, currentTrackTitle, currentTrackSub, currentPlayIndex);
        } else if (currentPlayIndex >= 0 && currentPlayIndex < currentResults.size()) {
            YouTubeResolver.SearchItem cur = currentResults.get(currentPlayIndex);
            resolveAndPlay(cur.videoId, cur.title, cur.author, currentPlayIndex);
        } else {
            updateAdjustmentButtonsUi();
            updateAudioStageUi();
        }
    }

    private void recordTrackPlayed(String videoId, String title, String author) {
        if (videoId == null || videoId.isEmpty()) return;
        recentPlayedVideoIds.remove(videoId);
        recentPlayedVideoIds.add(videoId);
        while (recentPlayedVideoIds.size() > 40) {
            recentPlayedVideoIds.remove(0);
        }
        if (!playedTrackHistory.isEmpty()) {
            YouTubeResolver.SearchItem last = playedTrackHistory.get(playedTrackHistory.size() - 1);
            if (videoId.equals(last.videoId)) return;
        }
        for (int i = playedTrackHistory.size() - 1; i >= 0; i--) {
            if (videoId.equals(playedTrackHistory.get(i).videoId)) {
                playedTrackHistory.remove(i);
            }
        }
        String safeTitle = (title != null && !title.isEmpty()) ? title : ("YouTube • " + videoId);
        String safeAuthor = (author != null && !author.isEmpty()) ? author : "YouTube";
        String knownChannelId = findKnownChannelIdForVideo(videoId);
        playedTrackHistory.add(new YouTubeResolver.SearchItem(videoId, safeTitle, safeAuthor, "", "Đã nghe", knownChannelId));
        while (playedTrackHistory.size() > 30) {
            playedTrackHistory.remove(0);
        }
        ytHomeFeedDirty = true;
        if (ytLibrary != null) {
            ytLibrary.recordRecentChannel(knownChannelId, safeAuthor, videoId);
        }
        savePlayHistoryPrefs();
        renderWelcomePlayedFeed();
        updateShowResultsButtonState();
        if (layoutSearchResults != null && layoutSearchResults.getVisibility() == View.VISIBLE
                && activeSearchPanelTab == HISTORY_TAB_PLAYED) {
            refreshSearchPanelList();
        }
    }

    private List<Integer> findUnplayedCandidateIndices(List<YouTubeResolver.SearchItem> items, String currentVid) {
        List<Integer> distinct = new ArrayList<>();
        List<Integer> similar = new ArrayList<>();
        if (items == null) return distinct;
        String curPrefix = currentTrackTitle != null ? currentTrackTitle.trim().toLowerCase(Locale.ROOT) : "";
        if (curPrefix.length() > 16) curPrefix = curPrefix.substring(0, 16);
        for (int i = 0; i < items.size(); i++) {
            YouTubeResolver.SearchItem it = items.get(i);
            if (it == null || it.videoId == null || it.videoId.isEmpty()) continue;
            if (currentVid != null && currentVid.equals(it.videoId)) continue;
            if (!recentPlayedVideoIds.contains(it.videoId)) {
                String candTitle = it.title != null ? it.title.trim().toLowerCase(Locale.ROOT) : "";
                if (!curPrefix.isEmpty() && curPrefix.length() >= 8 && candTitle.startsWith(curPrefix)) {
                    similar.add(i);
                } else {
                    distinct.add(i);
                }
            }
        }
        return !distinct.isEmpty() ? distinct : similar;
    }

    private void playNextTrackOrRandomRelated(boolean userTriggered, final int expectedSeq) {
        if (!userTriggered && expectedSeq != requestSeq) return;
        if (playingLocalPlaylist && !localMediaItems.isEmpty()) {
            int n = localMediaItems.size();
            int nextIdx;
            if (n > 1 && randomNextEnabled) {
                int alt = shuffleRandom.nextInt(n);
                nextIdx = (alt == currentLocalIndex) ? ((alt + 1) % n) : alt;
            } else {
                nextIdx = (currentLocalIndex + 1) % n;
            }
            playLocalMediaItem(nextIdx, localMediaItems);
            return;
        }
        final String curVid = activeWebVideoId;
        if (curVid != null && !curVid.isEmpty() && !recentPlayedVideoIds.contains(curVid)) {
            recentPlayedVideoIds.add(curVid);
        }

        if (currentResults.isEmpty() && (curVid == null || curVid.isEmpty())) {
            if (userTriggered) {
                quickPlayKeyword("nhac tre remix hay nhat");
            }
            return;
        }

        List<Integer> unplayed = findUnplayedCandidateIndices(currentResults, curVid);
        boolean shouldFetchRelated = !preferWebYouTube && curVid != null && !curVid.isEmpty()
                && (preferRelatedRadioNext || currentResults.size() <= 1 || unplayed.isEmpty());
        if (!shouldFetchRelated && preferWebYouTube && curVid != null && !curVid.isEmpty()
                && (preferRelatedRadioNext || currentResults.size() <= 1 || unplayed.isEmpty())) {
            shouldFetchRelated = true;
        }

        if (shouldFetchRelated) {
            loadRelatedRadioAndPlayNext(curVid, currentTrackTitle, expectedSeq);
            return;
        }

        if (!unplayed.isEmpty()) {
            int chosenIdx;
            if (randomNextEnabled) {
                chosenIdx = unplayed.get(shuffleRandom.nextInt(unplayed.size()));
            } else {
                chosenIdx = unplayed.get(0);
                for (int idx : unplayed) {
                    if (idx > currentPlayIndex) {
                        chosenIdx = idx;
                        break;
                    }
                }
            }
            tryPlayListFromIndex(currentResults, chosenIdx, requestSeq);
            return;
        }

        if (currentResults.size() > 1) {
            int nextIdx;
            if (randomNextEnabled) {
                int alt = shuffleRandom.nextInt(currentResults.size());
                nextIdx = (alt == currentPlayIndex) ? ((alt + 1) % currentResults.size()) : alt;
            } else {
                nextIdx = (currentPlayIndex + 1) % currentResults.size();
            }
            tryPlayListFromIndex(currentResults, nextIdx, requestSeq);
        } else {
            dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
            updateAudioStageUi();
        }
    }

    private void loadRelatedRadioAndPlayNext(final String seedVid, final String fallbackTitle, final int baseSeq) {
        final int fetchSeq = ++requestSeq;
        setLoadingState("Đang tìm bài ngẫu nhiên liên quan...");
        ytResolver.fetchRelatedTracks(seedVid, fallbackTitle, new YouTubeResolver.SearchCallback() {
            @Override
            public void onSuccess(List<YouTubeResolver.SearchItem> items) {
                if (fetchSeq != requestSeq) return;
                if (items != null && !items.isEmpty()) {
                    currentResults.clear();
                    currentResults.addAll(items);
                    updateShowResultsButtonState();
                    if (activeSearchPanelTab == HISTORY_TAB_RESULTS) {
                        refreshSearchPanelList();
                    }
                    txtResultsHeader.setText("Ngẫu nhiên liên quan (" + items.size() + " bài)");
                    preferRelatedRadioNext = false;

                    List<Integer> unplayed = findUnplayedCandidateIndices(currentResults, seedVid);
                    int pickIdx;
                    if (!unplayed.isEmpty()) {
                        pickIdx = randomNextEnabled
                                ? unplayed.get(shuffleRandom.nextInt(unplayed.size()))
                                : unplayed.get(0);
                    } else {
                        pickIdx = randomNextEnabled ? shuffleRandom.nextInt(currentResults.size()) : 0;
                    }
                    YouTubeResolver.SearchItem picked = currentResults.get(pickIdx);
                    Toast.makeText(MainActivity.this, "Đang chuyển: " + picked.title, Toast.LENGTH_SHORT).show();
                    tryPlayListFromIndex(currentResults, pickIdx, fetchSeq);
                    return;
                }
                fallbackNextWithoutRelated(fetchSeq, baseSeq);
            }

            @Override
            public void onError(String message) {
                if (fetchSeq != requestSeq) return;
                fallbackNextWithoutRelated(fetchSeq, baseSeq);
            }
        });
    }

    private void fallbackNextWithoutRelated(int expectedSeq, int ignored) {
        if (currentResults.size() > 1) {
            int nextIdx;
            if (randomNextEnabled) {
                int alt = shuffleRandom.nextInt(currentResults.size());
                nextIdx = (alt == currentPlayIndex) ? ((alt + 1) % currentResults.size()) : alt;
            } else {
                nextIdx = (currentPlayIndex + 1) % currentResults.size();
            }
            tryPlayListFromIndex(currentResults, nextIdx, expectedSeq);
        } else {
            setErrorState("Hết bài — chưa lấy được bài tiếp theo");
        }
    }

    private void playPrevTrackFromHistory() {
        if (playingLocalPlaylist && !localMediaItems.isEmpty()) {
            int n = localMediaItems.size();
            int prevIdx = currentLocalIndex > 0 ? currentLocalIndex - 1 : n - 1;
            playLocalMediaItem(prevIdx, localMediaItems);
            return;
        }
        if (playedTrackHistory.size() >= 2) {
            playedTrackHistory.remove(playedTrackHistory.size() - 1);
            YouTubeResolver.SearchItem prev = playedTrackHistory.remove(playedTrackHistory.size() - 1);
            int idxInList = -1;
            for (int i = 0; i < currentResults.size(); i++) {
                if (prev.videoId.equals(currentResults.get(i).videoId)) {
                    idxInList = i;
                    break;
                }
            }
            resolveAndPlay(prev.videoId, prev.title, prev.author, idxInList);
            return;
        }
        if (!currentResults.isEmpty()) {
            int prevIdx = currentPlayIndex > 0 ? currentPlayIndex - 1 : currentResults.size() - 1;
            YouTubeResolver.SearchItem prevItem = currentResults.get(prevIdx);
            resolveAndPlay(prevItem.videoId, prevItem.title, prevItem.author, prevIdx);
        } else {
            Toast.makeText(this, "Chưa có bài trước đó", Toast.LENGTH_SHORT).show();
        }
    }

    private float getCurrentMixedVolume() {
        return bluetoothAudioMixHelper != null ? bluetoothAudioMixHelper.getCurrentMixedVolume() : 1.0f;
    }

    private void applyCurrentMixedVolumeToPlayer() {
        if (player != null) {
            try {
                player.setVolume(getCurrentMixedVolume());
            } catch (Exception ignored) {
            }
        }
    }

    private final AudioManager.OnAudioFocusChangeListener mediaAudioFocusListener = focusChange -> {
        if (bluetoothAudioMixHelper != null) {
            bluetoothAudioMixHelper.onAudioFocusChange(focusChange, btParallelAudioEnabled);
        }
        if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
            audioFocusGranted = true;
        } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
            audioFocusGranted = false;
            if (BluetoothAudioMixHelper.shouldPauseOnPermanentFocusLoss(btParallelAudioEnabled)) {
                pauseActivePlayback();
            }
        }
    };

    private void setActiveMediaVolume(float volume) {
        if (player != null) {
            try {
                player.setVolume(volume);
            } catch (Exception ignored) {
            }
        }
        if (webEngineActive) {
            if (webFallbackMobileMode) {
                evalWebJs("window.__carTargetVolume=" + volume
                        + ";var v=document.querySelector('video');if(v){v.volume=" + volume + ";}");
            } else {
                int pct = Math.max(0, Math.min(100, Math.round(volume * 100f)));
                evalWebJs("try{if(window.ytPlayer&&ytPlayer.setVolume)ytPlayer.setVolume(" + pct + ");}catch(e){}"
                        + "var v=document.querySelector('video');if(v){v.volume=" + volume + ";}");
            }
        }
    }

    private void pauseActivePlayback() {
        if (webEngineActive) {
            webIsPlaying = false;
            webUserPaused = true;
            evalWebJs(webFallbackMobileMode
                    ? "window.__carUserPaused=true;var v=document.querySelector('video');if(v){v.pause();}"
                    : "ytPause();");
        } else if (player != null) {
            player.pause();
        }
        releaseAudioFocusOnly();
        updateNowPlayingUi();
        updateMediaSessionState();
    }

    @SuppressWarnings("deprecation")
    private void initSteeringWheelSessionOnly() {
        if (mediaButtonComponent == null) {
            mediaButtonComponent = new ComponentName(this, MediaButtonReceiver.class);
        }
        MediaButtonReceiver.setActiveHandler(this::handleHardwareMediaKey);
        if (audioManager != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            try {
                audioManager.registerMediaButtonEventReceiver(mediaButtonComponent);
            } catch (Exception ignored) {
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && mediaSessionBridge == null) {
            try {
                mediaSessionBridge = new MediaSessionLollipopBridge(
                        this, mainHandler, mediaButtonComponent, this::handleHardwareMediaKey);
            } catch (Throwable ignored) {
                mediaSessionBridge = null;
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void claimSteeringWheelMediaFocus() {
        initSteeringWheelSessionOnly();
        if (!BluetoothAudioMixHelper.shouldClaimExclusiveAudioFocus(btParallelAudioEnabled)) {
            releaseAudioFocusOnly();
            return;
        }
        if (audioManager != null) {
            try {
                int res = audioManager.requestAudioFocus(
                        mediaAudioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                audioFocusGranted = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED);
            } catch (Exception ignored) {
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void releaseAudioFocusOnly() {
        if (audioManager != null && audioFocusGranted) {
            try {
                audioManager.abandonAudioFocus(mediaAudioFocusListener);
            } catch (Exception ignored) {
            }
            audioFocusGranted = false;
        }
    }

    @SuppressWarnings("deprecation")
    private void releaseSteeringWheelMediaFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && mediaSessionBridge != null) {
            try {
                ((MediaSessionLollipopBridge) mediaSessionBridge).release();
            } catch (Throwable ignored) {
            }
            mediaSessionBridge = null;
        }
        if (audioManager != null) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP && mediaButtonComponent != null) {
                try {
                    audioManager.unregisterMediaButtonEventReceiver(mediaButtonComponent);
                } catch (Exception ignored) {
                }
            }
            try {
                audioManager.abandonAudioFocus(mediaAudioFocusListener);
            } catch (Exception ignored) {
            }
            audioFocusGranted = false;
        }
    }

    private void updateMediaSessionState() {
        boolean playing = isAnyPlaying();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && mediaSessionBridge != null) {
            try {
                ((MediaSessionLollipopBridge) mediaSessionBridge).updatePlayback(
                        currentTrackTitle, currentTrackSub, playing,
                        getActivePositionMs(), getActiveDurationMs());
            } catch (Throwable ignored) {
            }
        }
        syncBackgroundAudioService(playing);
    }

    private void syncBackgroundAudioService(boolean playing) {
        BackgroundAudioService.syncPlayback(
                this,
                playing && backgroundAudioEnabled,
                playing,
                currentTrackTitle,
                currentTrackSub,
                btParallelAudioEnabled);
    }

    private void handleHardwareMediaKey(int keyCode) {
        long now = android.os.SystemClock.uptimeMillis();
        if (keyCode == lastMediaKeyCode && (now - lastMediaKeyTimeMs) < 220L) {
            return;
        }
        lastMediaKeyCode = keyCode;
        lastMediaKeyTimeMs = now;

        switch (keyCode) {
            case KeyEvent.KEYCODE_MEDIA_NEXT:
                showSeekBadge("⏭ Bài tiếp");
                handleRemoteAction("next");
                break;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                showSeekBadge("⏮ Bài trước");
                handleRemoteAction("prev");
                break;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_HEADSETHOOK:
                handleRemoteAction("toggle");
                break;
            case KeyEvent.KEYCODE_MEDIA_PLAY:
                claimSteeringWheelMediaFocus();
                if (!trackConfirmedAdvancing) {
                    trackPlayRequestedMs = System.currentTimeMillis();
                }
                if (webEngineActive) {
                    webIsPlaying = true;
                    webUserPaused = false;
                    if (webFallbackMobileMode) {
                        evalWebJs("var v=document.querySelector('video');if(v){window.__carUserPaused=false;v.play().catch(function(){});}");
                    } else {
                        evalWebJs("ytPlay();");
                    }
                } else if (player != null) {
                    player.play();
                }
                updateNowPlayingUi();
                updateMediaSessionState();
                break;
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_STOP:
                pauseActivePlayback();
                break;
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                seekActivePlaybackBy(15000L);
                showSeekBadge("+15s ↻");
                break;
            case KeyEvent.KEYCODE_MEDIA_REWIND:
                handleRemoteAction("rew");
                showSeekBadge("↺ -15s");
                break;
            default:
                break;
        }
    }

    private void seekActivePlaybackBy(long deltaMs) {
        if (webEngineActive) {
            long sec = deltaMs / 1000L;
            if (webFallbackMobileMode) {
                evalWebJs("var v=document.querySelector('video');if(v){v.currentTime=Math.max(0,v.currentTime+(" + sec + "));}");
            } else {
                evalWebJs("ytSeekBy(" + sec + ");");
            }
        } else if (player != null) {
            long dur = player.getDuration() > 0 ? player.getDuration() : Long.MAX_VALUE;
            long target = Math.max(0L, Math.min(dur, player.getCurrentPosition() + deltaMs));
            player.seekTo(target);
        }
        updateNowPlayingUi();
        updateMediaSessionState();
        refreshRemoteSnapshot();
    }

    private void seekActivePlaybackToMs(long targetMs) {
        long safeTarget = Math.max(0L, targetMs);
        if (webEngineActive) {
            long deltaSec = (safeTarget - Math.max(0L, webPositionMs)) / 1000L;
            if (webFallbackMobileMode) {
                evalWebJs("var v=document.querySelector('video');if(v){v.currentTime=" + (safeTarget / 1000L) + ";}");
            } else {
                evalWebJs("ytSeekBy(" + deltaSec + ");");
            }
            webPositionMs = safeTarget;
        } else if (player != null) {
            long dur = player.getDuration() > 0 ? player.getDuration() : Long.MAX_VALUE;
            safeTarget = Math.min(dur, safeTarget);
            player.seekTo(safeTarget);
        }
        updateNowPlayingUi();
        updateMediaSessionState();
        refreshRemoteSnapshot();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event != null) {
            int code = event.getKeyCode();
            boolean directMedia = MediaButtonReceiver.isHandledMediaKey(code);
            boolean notTyping = !(getCurrentFocus() instanceof EditText);
            boolean canUseAltSwc = notTyping && (code == KeyEvent.KEYCODE_CHANNEL_UP
                    || code == KeyEvent.KEYCODE_CHANNEL_DOWN
                    || code == KeyEvent.KEYCODE_PAGE_UP
                    || code == KeyEvent.KEYCODE_PAGE_DOWN);
            if (directMedia || canUseAltSwc) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    int normalized = code;
                    if (code == KeyEvent.KEYCODE_CHANNEL_UP || code == KeyEvent.KEYCODE_PAGE_UP) {
                        normalized = KeyEvent.KEYCODE_MEDIA_NEXT;
                    } else if (code == KeyEvent.KEYCODE_CHANNEL_DOWN || code == KeyEvent.KEYCODE_PAGE_DOWN) {
                        normalized = KeyEvent.KEYCODE_MEDIA_PREVIOUS;
                    }
                    handleHardwareMediaKey(normalized);
                }
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private static final class MediaSessionLollipopBridge {
        private final MediaSession session;

        MediaSessionLollipopBridge(
                Context context,
                final Handler handler,
                ComponentName mbrComponent,
                final MediaButtonReceiver.MediaKeyHandler keyHandler) {
            session = new MediaSession(context.getApplicationContext(), "CarKitKatLauncher");
            session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                    | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            try {
                Intent mbrIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
                mbrIntent.setComponent(mbrComponent);
                mbrIntent.setPackage(context.getPackageName());
                PendingIntent pi = PendingIntent.getBroadcast(
                        context.getApplicationContext(), 0, mbrIntent, PendingIntent.FLAG_UPDATE_CURRENT);
                session.setMediaButtonReceiver(pi);
            } catch (Exception ignored) {
            }
            session.setCallback(new MediaSession.Callback() {
                @Override
                public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                    if (mediaButtonIntent != null
                            && Intent.ACTION_MEDIA_BUTTON.equals(mediaButtonIntent.getAction())) {
                        KeyEvent ev = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                        if (ev != null && MediaButtonReceiver.isHandledMediaKey(ev.getKeyCode())) {
                            if (ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) {
                                final int code = ev.getKeyCode();
                                handler.post(() -> keyHandler.onMediaKey(code));
                            }
                            return true;
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent);
                }

                @Override
                public void onPlay() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY));
                }

                @Override
                public void onPause() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE));
                }

                @Override
                public void onStop() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_STOP));
                }

                @Override
                public void onSkipToNext() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT));
                }

                @Override
                public void onSkipToPrevious() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
                }

                @Override
                public void onFastForward() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD));
                }

                @Override
                public void onRewind() {
                    handler.post(() -> keyHandler.onMediaKey(KeyEvent.KEYCODE_MEDIA_REWIND));
                }
            }, handler);
            session.setActive(true);
        }

        void updatePlayback(String title, String artist, boolean playing, long posMs, long durMs) {
            long actions = PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_STOP
                    | PlaybackState.ACTION_FAST_FORWARD
                    | PlaybackState.ACTION_REWIND;
            PlaybackState state = new PlaybackState.Builder()
                    .setActions(actions)
                    .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                            Math.max(0L, posMs), 1.0f)
                    .build();
            session.setPlaybackState(state);

            MediaMetadata.Builder meta = new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title != null ? title : "YouTube CarPlay")
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, artist != null ? artist : "YouTube");
            if (durMs > 0L) {
                meta.putLong(MediaMetadata.METADATA_KEY_DURATION, durMs);
            }
            session.setMetadata(meta.build());
        }

        void release() {
            session.setActive(false);
            session.release();
        }
    }

    private interface ChoiceIndexListener {
        void onChosen(int index);
    }

    private void showDarkChoiceDialog(String title, String[] items, int checkedIndex, final ChoiceIndexListener listener) {
        if (isFinishing()) return;
        int pad = CarPlayIcons.dp(this, 14);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF151926);
        bg.setCornerRadius(CarPlayIcons.dp(this, 14));
        bg.setStroke(CarPlayIcons.dp(this, 1), 0x33FFFFFF);
        root.setBackgroundDrawable(bg);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(tvTitle.getTypeface(), android.graphics.Typeface.BOLD);
        tvTitle.setPadding(CarPlayIcons.dp(this, 6), 0, 0, CarPlayIcons.dp(this, 10));
        root.addView(tvTitle);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(root)
                .create();
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnDismissListener(d -> enableImmersiveMode());

        int rowH = CarPlayIcons.dp(this, 42);
        int gap = CarPlayIcons.dp(this, 6);
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean active = (i == checkedIndex);
            TextView row = new TextView(this);
            row.setText((active ? "✓  " : "    ") + items[i]);
            row.setTextColor(active ? 0xFF64D2FF : 0xFFE5E5EA);
            row.setTextSize(14f);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(CarPlayIcons.dp(this, 12), 0, CarPlayIcons.dp(this, 12), 0);

            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setColor(active ? 0x2664D2FF : 0x12FFFFFF);
            rowBg.setCornerRadius(CarPlayIcons.dp(this, 10));
            row.setBackgroundDrawable(rowBg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, rowH);
            if (i > 0) lp.topMargin = gap;
            row.setLayoutParams(lp);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                listener.onChosen(idx);
            });
            list.addView(row);
        }

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }
    }

    private void showYouTubeSettingsMenu() {
        String[] menu = new String[]{
                randomNextEnabled ? "Hết bài: Tự chuyển ngẫu nhiên (BẬT)" : "Hết bài: Phát kế tiếp (TẮT)",
                rightPanelVisible ? "Thanh công cụ bên phải: Đang HIỆN (Chạm để ẩn)" : "Thanh công cụ bên phải: Đang ẨN (Chạm để hiện)"
        };
        showDarkChoiceDialog("Điều chỉnh phát nhạc & Giao diện", menu, -1, idx -> {
            if (idx == 0) {
                randomNextEnabled = !randomNextEnabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_RANDOM_NEXT, randomNextEnabled)
                        .apply();
                updateAudioStageUi();
                Toast.makeText(this,
                        randomNextEnabled ? "Đã bật: Tự chuyển bài ngẫu nhiên" : "Đã chuyển: Phát tuần tự",
                        Toast.LENGTH_SHORT).show();
            } else if (idx == 1) {
                toggleRightPanelVisible();
            }
        });
    }

    private void showCompatDecoderPickerDialog() {
        saveAudioOnlyPreference(true);
        Toast.makeText(this, "Đang chạy chế độ Chỉ phát nhạc (Audio-Only)", Toast.LENGTH_SHORT).show();
    }

    private void showQualityPickerDialog() {
        saveAudioOnlyPreference(true);
        Toast.makeText(this, "Chế độ Chỉ phát nhạc (Audio)", Toast.LENGTH_SHORT).show();
    }

    private void savePreferredQuality(int height) {
        preferredQualityHeight = height;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_PREFERRED_QUALITY_H, height)
                .apply();
    }

    private void switchActiveQuality(YouTubeResolver.QualityOption chosen, boolean isAuto) {
        if (chosen == null || currentStreamResult == null || player == null || webEngineActive) {
            updateAdjustmentButtonsUi();
            return;
        }
        currentActiveQualityLabel = chosen.label;
        if (chosen.videoUrl.equals(currentActiveVideoUrl)) {
            updateAdjustmentButtonsUi();
            Toast.makeText(this, "Chất lượng: " + (isAuto ? ("Tự động (" + chosen.label + ")") : chosen.label), Toast.LENGTH_SHORT).show();
            return;
        }
        long resumePosMs = Math.max(0L, player.getCurrentPosition());
        boolean wasPlaying = player.getPlayWhenReady();
        currentActiveVideoUrl = chosen.videoUrl;
        updateAdjustmentButtonsUi();

        MediaSource source = buildMediaSource(chosen.videoUrl, currentStreamResult.audioUrl, false);
        progressVideo.setVisibility(View.VISIBLE);
        dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
        player.setMediaSource(source);
        player.seekTo(resumePosMs);
        player.prepare();
        player.setPlayWhenReady(wasPlaying);
        applyExoQualityAndSpeed();
        Toast.makeText(this, "Đã chuyển sang " + currentActiveQualityLabel, Toast.LENGTH_SHORT).show();
    }

    private void cycleAspectRatio() {
        resizeModeIndex = (resizeModeIndex + 1) % ASPECT_MODES.length;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_RESIZE_MODE_IDX, resizeModeIndex)
                .apply();
        if (playerView != null) {
            playerView.setResizeMode(ASPECT_MODES[resizeModeIndex]);
        }
        if (playerViewTexture != null) {
            playerViewTexture.setResizeMode(ASPECT_MODES[resizeModeIndex]);
        }
        updateAdjustmentButtonsUi();
        Toast.makeText(this, "Khung hình: " + ASPECT_LABELS[resizeModeIndex], Toast.LENGTH_SHORT).show();
    }

    private void setLoadingState(String message) {
        layoutIdleWelcome.setVisibility(View.GONE);
        txtVideoStatus.setText(message);
        progressVideo.setVisibility(View.VISIBLE);
        dotVideo.setBackgroundResource(R.drawable.bg_dot_amber);
        updateYouTubeTopBarReturnHomeUi();
    }

    private void setErrorState(String message) {
        txtVideoStatus.setText(message);
        currentTrackSub = message;
        progressVideo.setVisibility(View.GONE);
        dotVideo.setBackgroundResource(R.drawable.bg_dot_red);
        if (!hasActiveTrackLoaded()
                && (layoutSearchResults == null || layoutSearchResults.getVisibility() != View.VISIBLE)) {
            if (layoutIdleWelcome != null) {
                layoutIdleWelcome.setVisibility(View.VISIBLE);
            }
        }
        updateYouTubeTopBarReturnHomeUi();
        updateNowPlayingUi();
    }

    private void setFullscreen(boolean fullscreen) {
        if (fullscreen && isShowingAppGrid) {
            showAppGridPage(false);
        }
        isFullscreen = fullscreen;
        int rightVis = (fullscreen || !rightPanelVisible) ? View.GONE : View.VISIBLE;
        int searchVis = fullscreen ? View.GONE : View.VISIBLE;
        // Thanh tác vụ bên trái luôn hiển thị cố định dù phóng to bất kỳ app nào
        if (dockPanel != null) dockPanel.setVisibility(View.VISIBLE);
        if (dockResizeHandle != null) dockResizeHandle.setVisibility(View.VISIBLE);
        rightWidgetsColumn.setVisibility(rightVis);
        spacerCards.setVisibility(rightVis);
        searchBar.setVisibility(searchVis);
        if (btnMapFullscreen != null) {
            btnMapFullscreen.setImageDrawable(fullscreen ? iconFsExit : iconFsEnter);
        }
        updateYouTubeGridColumnsDeferred();
        if (fullscreen) {
            hideKeyboard();
        }
        enableImmersiveMode();
    }

    private void hideSystemKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        }
    }

    private void hideKeyboard() {
        hideSystemKeyboard();
        hideOneSideKeyboard();
    }

    private void setupDockButtons() {
        if (btnDashOpenMap != null) {
            btnDashOpenMap.setOnClickListener(v -> {
                if (isShowingAppGrid) showAppGridPage(false);
                setRouteExpanded(true);
            });
        }
        if (btnMapFullscreen != null) {
            btnMapFullscreen.setOnClickListener(v -> setFullscreen(!isFullscreen));
        }
        btnCarPlayHome.setOnClickListener(v -> {
            if (isShowingWallpaperPicker) {
                showWallpaperPickerPage(false, false);
            } else {
                showAppGridPage(!isShowingAppGrid);
            }
        });
        btnCarPlayHome.setOnLongClickListener(v -> {
            openDockCustomizeDialog();
            return true;
        });
        if (dockPanel != null) {
            dockPanel.setOnLongClickListener(v -> {
                openDockCustomizeDialog();
                return true;
            });
        }
    }

    private void setupSplitResizeHandles() {
        SplitLayoutHelper.attachDockWidthDragHandle(dockResizeHandle, dockPanel, (widthDp, committed) -> {
            dockWidthDp = widthDp;
            applyDockSizing(committed);
            if (committed) {
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putInt(DockCustomizer.KEY_DOCK_WIDTH_DP, dockWidthDp)
                        .apply();
            }
        });
        SplitLayoutHelper.attachWeightDragHandle(
                spacerCards, layoutDashboard, cardMedia, rightWidgetsColumn, true,
                SplitLayoutHelper.MIN_LEFT_RATIO,
                SplitLayoutHelper.MAX_LEFT_RATIO,
                SplitLayoutHelper.DEFAULT_LEFT_RATIO,
                (ratio, committed) -> {
                    splitLeftRatio = ratio;
                    if (committed) {
                        SplitLayoutHelper.saveRatio(
                                getSharedPreferences(PREFS_NAME, MODE_PRIVATE),
                                SplitLayoutHelper.KEY_SPLIT_LEFT_RATIO, ratio);
                        updateYouTubeGridColumnsDeferred();
                    }
                });
        SplitLayoutHelper.attachWeightDragHandle(
                spacerRightCards, rightWidgetsColumn, telemetryCard, cardNowPlaying, false,
                SplitLayoutHelper.MIN_RIGHT_TOP_RATIO,
                SplitLayoutHelper.MAX_RIGHT_TOP_RATIO,
                SplitLayoutHelper.DEFAULT_RIGHT_TOP_RATIO,
                (ratio, committed) -> {
                    splitRightTopRatio = ratio;
                    if (committed) {
                        SplitLayoutHelper.saveRatio(
                                getSharedPreferences(PREFS_NAME, MODE_PRIVATE),
                                SplitLayoutHelper.KEY_SPLIT_RIGHT_TOP_RATIO, ratio);
                    }
                });
    }

    private void rebuildDockItems() {
        if (dockItemsContainer == null) return;
        dockItemsContainer.removeAllViews();
        dockItemViews.clear();
        for (int i = 0; i < customDockKeys.size(); i++) {
            final String key = customDockKeys.get(i);
            ImageView iv = new ImageView(this);
            iv.setContentDescription(DockCustomizer.resolveLabel(this, key));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setClickable(true);
            iv.setFocusable(true);
            iv.setOnClickListener(v -> executeDockKey(key));
            iv.setOnLongClickListener(v -> {
                handleDockIconLongPress(key);
                return true;
            });
            dockItemsContainer.addView(iv);
            dockItemViews.add(iv);
        }
        lastAppliedDockDrawableDp = -1;
        applyDockSizing(true);
        if (dockPanel != null) {
            dockPanel.post(() -> {
                if (!isFinishing()) applyDockSizing(true);
            });
        }
        updateDockHighlights();
    }

    private void executeDockKey(String key) {
        if (key == null) return;
        if (DockCustomizer.KEY_MAP.equals(key)) {
            if (isShowingAppGrid) showAppGridPage(false);
            setRouteExpanded(!isRouteExpanded);
        } else if (DockCustomizer.KEY_MUSIC.equals(key)) {
            if (isRouteExpanded) setRouteExpanded(false);
            if (isShowingAppGrid) {
                showAppGridPage(false);
            } else {
                toggleSearchResultsPanel();
            }
        } else if (DockCustomizer.KEY_CALENDAR.equals(key)) {
            showAppleCalendarDialog();
        } else if (DockCustomizer.KEY_REMOTE.equals(key)) {
            showRemoteSheet();
        } else if (DockCustomizer.KEY_WIFI.equals(key)) {
            openSettings(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi");
        } else if (DockCustomizer.KEY_BLUETOOTH.equals(key)) {
            showBluetoothManagerDialog();
        } else if (DockCustomizer.KEY_LOCAL.equals(key)) {
            openLocalMediaBrowser();
        } else if (DockCustomizer.KEY_SPEED.equals(key)) {
            showSpeedBubbleDialog();
        } else if (DockCustomizer.KEY_WALLPAPER.equals(key)) {
            showWallpaperPickerPage(true, false);
        } else if (DockCustomizer.KEY_SETTINGS.equals(key)) {
            openCarSettingsModal(SettingsModalHelper.TAB_WIDGETS);
        } else if (DockCustomizer.KEY_HOME.equals(key)) {
            showHomeLauncherMenu();
        } else if (key.startsWith(DockCustomizer.PKG_PREFIX)) {
            String pkg = key.substring(DockCustomizer.PKG_PREFIX.length());
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                try {
                    startActivity(launch);
                } catch (Exception e) {
                    Toast.makeText(this, "Không mở được ứng dụng", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Ứng dụng chưa được cài trên xe", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleDockIconLongPress(final String key) {
        if (DockCustomizer.KEY_MUSIC.equals(key)) {
            showDarkChoiceDialog("Tùy chọn biểu tượng Nhạc",
                    new String[]{"Mở SmartTube / Phát thay thế", "Tùy chỉnh thanh bên trái (Thêm / Bớt app)"},
                    -1, idx -> {
                        if (idx == 0) launchSmartTubeIfInstalled();
                        else openDockCustomizeDialog();
                    });
        } else if (DockCustomizer.KEY_WIFI.equals(key)) {
            showDarkChoiceDialog("Tùy chọn Wi-Fi & Thanh trái",
                    new String[]{"Mở quản lý Bluetooth loa xe", "Tùy chỉnh thanh bên trái (Thêm / Bớt app)"},
                    -1, idx -> {
                        if (idx == 0) showBluetoothManagerDialog();
                        else openDockCustomizeDialog();
                    });
        } else {
            openDockCustomizeDialog();
        }
    }

    private void openDockCustomizeDialog() {
        DockCustomizer.showCustomizeDialog(this, customDockKeys, dockWidthDp, rightPanelVisible,
                new DockCustomizer.HostCallback() {
            @Override
            public void onDockItemsUpdated(List<String> newKeys) {
                customDockKeys.clear();
                customDockKeys.addAll(newKeys);
                DockCustomizer.saveDockKeys(getSharedPreferences(PREFS_NAME, MODE_PRIVATE), customDockKeys);
                rebuildDockItems();
            }

            @Override
            public void onDockWidthUpdated(int newWidthDp, boolean commitPrefs) {
                dockWidthDp = DockCustomizer.clampDockWidthDp(newWidthDp);
                applyDockSizing(commitPrefs);
                if (commitPrefs) {
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                            .edit()
                            .putInt(DockCustomizer.KEY_DOCK_WIDTH_DP, dockWidthDp)
                            .apply();
                }
            }

            @Override
            public void onRightPanelToggled(boolean visible) {
                rightPanelVisible = visible;
                applyRightPanelVisibility(true);
            }

            @Override
            public List<DockCustomizer.DockOption> collectInstalledAppOptions() {
                List<DockCustomizer.DockOption> out = new ArrayList<>();
                for (CarPlayTile tile : gridTiles) {
                    if (tile.packageName != null && !tile.packageName.isEmpty()) {
                        out.add(new DockCustomizer.DockOption(
                                DockCustomizer.PKG_PREFIX + tile.packageName,
                                tile.label, 0, tile.resolveInfo));
                    }
                }
                return out;
            }
        });
    }

    /** Sizes dock width, clock text, and all custom dock icons smoothly across screen sizes & item counts. */
    private void applyDockSizing(boolean refreshDrawables) {
        if (dockPanel == null) return;
        float density = getResources().getDisplayMetrics().density;
        int availH = dockPanel.getHeight() > 0 ? dockPanel.getHeight() : getResources().getDisplayMetrics().heightPixels;
        SplitLayoutHelper.DockMetrics m = SplitLayoutHelper.computeDockMetrics(
                dockWidthDp, availH, density, Math.max(1, customDockKeys.size()));

        if (dockPanel.getLayoutParams() != null) {
            dockPanel.getLayoutParams().width = m.dockWidthPx;
            dockPanel.requestLayout();
        }
        if (txtClock != null) {
            txtClock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, m.clockSp);
        }
        boolean drawIcons = refreshDrawables && Math.abs(m.iconDrawableDp - lastAppliedDockDrawableDp) >= 2;
        if (drawIcons) {
            lastAppliedDockDrawableDp = m.iconDrawableDp;
        }
        for (int i = 0; i < dockItemViews.size() && i < customDockKeys.size(); i++) {
            ImageView iv = dockItemViews.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(m.iconBoxPx, m.iconBoxPx);
            if (i > 0) lp.topMargin = m.iconGapPx;
            iv.setLayoutParams(lp);
            iv.setPadding(m.iconPadPx, m.iconPadPx, m.iconPadPx, m.iconPadPx);
            if (drawIcons || iv.getDrawable() == null) {
                iv.setImageDrawable(DockCustomizer.resolveDockIcon(this, customDockKeys.get(i), Math.max(28, m.iconDrawableDp)));
            }
        }
        if (btnCarPlayHome != null && btnCarPlayHome.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnCarPlayHome.getLayoutParams();
            lp.width = m.homeBoxPx;
            lp.height = m.homeBoxPx;
            btnCarPlayHome.setPadding(m.homePadPx, m.homePadPx, m.homePadPx, m.homePadPx);
            btnCarPlayHome.setLayoutParams(lp);
        }
    }

    private void refreshCalendarIcons() {
        for (int i = 0; i < dockItemViews.size() && i < customDockKeys.size(); i++) {
            if (DockCustomizer.KEY_CALENDAR.equals(customDockKeys.get(i))) {
                int iconDp = lastAppliedDockDrawableDp > 0 ? lastAppliedDockDrawableDp : DOCK_ICON_SIZE_DP;
                dockItemViews.get(i).setImageDrawable(
                        CarPlayIcons.createDockGlassIcon(this, CarPlayIcons.ICON_CALENDAR, iconDp));
            }
        }
        for (int i = 0; i < gridTiles.size(); i++) {
            CarPlayTile t = gridTiles.get(i);
            if (t.iconType == CarPlayIcons.ICON_CALENDAR) {
                t.cachedIcon = null;
            }
        }
        if (isShowingAppGrid && !gridTiles.isEmpty()) {
            setGridPage(currentGridPage, 0);
        }
    }

    private void showAppleCalendarDialog() {
        final java.util.Calendar todayCal = java.util.Calendar.getInstance();
        final java.util.Calendar viewCal = (java.util.Calendar) todayCal.clone();
        viewCal.set(java.util.Calendar.DAY_OF_MONTH, 1);

        int padOuter = CarPlayIcons.dp(this, 16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padOuter, padOuter, padOuter, CarPlayIcons.dp(this, 12));
        GradientDrawable rootBg = new GradientDrawable();
        rootBg.setColor(0xFFF9F9FB);
        rootBg.setCornerRadius(CarPlayIcons.dp(this, 18));
        root.setBackground(rootBg);

        // Apple Widget Top Row: Today Summary (Left) + Month Grid (Right)
        LinearLayout split = new LinearLayout(this);
        split.setOrientation(LinearLayout.HORIZONTAL);
        split.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(split);

        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        leftCol.setPadding(CarPlayIcons.dp(this, 4), 0, CarPlayIcons.dp(this, 14), 0);
        split.addView(leftCol, new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 128), ViewGroup.LayoutParams.WRAP_CONTENT));

        int dowToday = todayCal.get(java.util.Calendar.DAY_OF_WEEK);
        String wdToday;
        switch (dowToday) {
            case java.util.Calendar.MONDAY: wdToday = "THỨ HAI"; break;
            case java.util.Calendar.TUESDAY: wdToday = "THỨ BA"; break;
            case java.util.Calendar.WEDNESDAY: wdToday = "THỨ TƯ"; break;
            case java.util.Calendar.THURSDAY: wdToday = "THỨ NĂM"; break;
            case java.util.Calendar.FRIDAY: wdToday = "THỨ SÁU"; break;
            case java.util.Calendar.SATURDAY: wdToday = "THỨ BẢY"; break;
            default: wdToday = "CHỦ NHẬT"; break;
        }
        TextView tvWd = new TextView(this);
        tvWd.setText(wdToday);
        tvWd.setTextColor(0xFFFF3B30);
        tvWd.setTextSize(12f);
        tvWd.setTypeface(null, android.graphics.Typeface.BOLD);
        leftCol.addView(tvWd);

        TextView tvDayBig = new TextView(this);
        tvDayBig.setText(String.valueOf(todayCal.get(java.util.Calendar.DAY_OF_MONTH)));
        tvDayBig.setTextColor(0xFF1C1C1E);
        tvDayBig.setTextSize(42f);
        tvDayBig.setIncludeFontPadding(false);
        tvDayBig.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.BOLD));
        leftCol.addView(tvDayBig);

        TextView tvSub = new TextView(this);
        tvSub.setText(String.format(Locale.US, "Thg %d, %d",
                todayCal.get(java.util.Calendar.MONTH) + 1,
                todayCal.get(java.util.Calendar.YEAR)));
        tvSub.setTextColor(0xFF8E8E93);
        tvSub.setTextSize(12f);
        leftCol.addView(tvSub);

        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        split.addView(rightCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tvMonthHeader = new TextView(this);
        tvMonthHeader.setTextColor(0xFFFF3B30);
        tvMonthHeader.setTextSize(12.5f);
        tvMonthHeader.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMonthHeader.setPadding(CarPlayIcons.dp(this, 4), 0, 0, CarPlayIcons.dp(this, 6));
        rightCol.addView(tvMonthHeader);

        // Weekday column titles T2..CN
        LinearLayout wkHeader = new LinearLayout(this);
        wkHeader.setOrientation(LinearLayout.HORIZONTAL);
        String[] cols = new String[]{"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (int c = 0; c < 7; c++) {
            TextView wtv = new TextView(this);
            wtv.setText(cols[c]);
            wtv.setGravity(Gravity.CENTER);
            wtv.setTextSize(10.5f);
            wtv.setTypeface(null, android.graphics.Typeface.BOLD);
            wtv.setTextColor(c >= 5 ? 0xFFAEAEB2 : 0xFF1C1C1E);
            wkHeader.addView(wtv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        rightCol.addView(wkHeader);

        final LinearLayout gridRows = new LinearLayout(this);
        gridRows.setOrientation(LinearLayout.VERTICAL);
        rightCol.addView(gridRows);

        final Runnable renderMonth = () -> {
            int y = viewCal.get(java.util.Calendar.YEAR);
            int m = viewCal.get(java.util.Calendar.MONTH);
            tvMonthHeader.setText(String.format(Locale.US, "THÁNG %d, %d", m + 1, y));
            gridRows.removeAllViews();

            java.util.Calendar probe = (java.util.Calendar) viewCal.clone();
            probe.set(java.util.Calendar.DAY_OF_MONTH, 1);
            int firstDow = probe.get(java.util.Calendar.DAY_OF_WEEK);
            int leadOffset = (firstDow == java.util.Calendar.SUNDAY) ? 6 : (firstDow - java.util.Calendar.MONDAY);
            int maxDays = probe.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            int rows = (int) Math.ceil((leadOffset + maxDays) / 7.0);
            int cellPx = CarPlayIcons.dp(MainActivity.this, 26);

            int tY = todayCal.get(java.util.Calendar.YEAR);
            int tM = todayCal.get(java.util.Calendar.MONTH);
            int tD = todayCal.get(java.util.Calendar.DAY_OF_MONTH);

            int dayNum = 1;
            for (int r = 0; r < rows; r++) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                row.setPadding(0, CarPlayIcons.dp(MainActivity.this, 2), 0, CarPlayIcons.dp(MainActivity.this, 2));
                for (int c = 0; c < 7; c++) {
                    int slot = r * 7 + c;
                    TextView tv = new TextView(MainActivity.this);
                    tv.setGravity(Gravity.CENTER);
                    tv.setTextSize(11.5f);
                    tv.setTypeface(null, android.graphics.Typeface.BOLD);
                    if (slot < leadOffset || dayNum > maxDays) {
                        tv.setText("");
                    } else {
                        final int d = dayNum++;
                        tv.setText(String.valueOf(d));
                        boolean isToday = (y == tY && m == tM && d == tD);
                        if (isToday) {
                            GradientDrawable circle = new GradientDrawable();
                            circle.setShape(GradientDrawable.OVAL);
                            circle.setColor(0xFFFF3B30);
                            tv.setBackground(circle);
                            tv.setTextColor(0xFFFFFFFF);
                        } else {
                            tv.setTextColor(c >= 5 ? 0xFF8E8E93 : 0xFF1C1C1E);
                        }
                    }
                    LinearLayout wrap = new LinearLayout(MainActivity.this);
                    wrap.setGravity(Gravity.CENTER);
                    wrap.addView(tv, new LinearLayout.LayoutParams(cellPx, cellPx));
                    row.addView(wrap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                }
                gridRows.addView(row);
            }
        };
        renderMonth.run();

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        navRow.setPadding(0, CarPlayIcons.dp(this, 10), 0, 0);
        root.addView(navRow);

        Button btnPrevM = new Button(this);
        btnPrevM.setText("‹ Tháng trước");
        btnPrevM.setAllCaps(false);
        btnPrevM.setTextSize(11.5f);
        btnPrevM.setTextColor(0xFF007AFF);
        btnPrevM.setBackground(null);
        btnPrevM.setOnClickListener(v -> {
            viewCal.add(java.util.Calendar.MONTH, -1);
            renderMonth.run();
        });
        navRow.addView(btnPrevM);

        Button btnTodayM = new Button(this);
        btnTodayM.setText("Hôm nay");
        btnTodayM.setAllCaps(false);
        btnTodayM.setTextSize(11.5f);
        btnTodayM.setTypeface(null, android.graphics.Typeface.BOLD);
        btnTodayM.setTextColor(0xFFFF3B30);
        btnTodayM.setBackground(null);
        btnTodayM.setOnClickListener(v -> {
            viewCal.setTimeInMillis(todayCal.getTimeInMillis());
            viewCal.set(java.util.Calendar.DAY_OF_MONTH, 1);
            renderMonth.run();
        });
        navRow.addView(btnTodayM);

        Button btnNextM = new Button(this);
        btnNextM.setText("Tháng sau ›");
        btnNextM.setAllCaps(false);
        btnNextM.setTextSize(11.5f);
        btnNextM.setTextColor(0xFF007AFF);
        btnNextM.setBackground(null);
        btnNextM.setOnClickListener(v -> {
            viewCal.add(java.util.Calendar.MONTH, 1);
            renderMonth.run();
        });
        navRow.addView(btnNextM);

        final android.app.Dialog dlg = new android.app.Dialog(this);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dlg.setContentView(root);
        dlg.setCancelable(true);
        Button btnCloseCal = new Button(this);
        btnCloseCal.setText("Đóng");
        btnCloseCal.setAllCaps(false);
        btnCloseCal.setTextSize(11.5f);
        btnCloseCal.setTypeface(null, android.graphics.Typeface.BOLD);
        btnCloseCal.setTextColor(0xFFFFFFFF);
        GradientDrawable blueBtn = new GradientDrawable();
        blueBtn.setColor(0xFF007AFF);
        blueBtn.setCornerRadius(CarPlayIcons.dp(this, 12));
        btnCloseCal.setBackground(blueBtn);
        btnCloseCal.setMinimumHeight(0);
        btnCloseCal.setMinHeight(0);
        btnCloseCal.setPadding(CarPlayIcons.dp(this, 12), CarPlayIcons.dp(this, 5),
                CarPlayIcons.dp(this, 12), CarPlayIcons.dp(this, 5));
        btnCloseCal.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeLp.leftMargin = CarPlayIcons.dp(this, 8);
        navRow.addView(btnCloseCal, closeLp);

        dlg.show();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dlg.getWindow().setLayout(CarPlayIcons.dp(this, 430), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void launchSmartTubeIfInstalled() {
        Intent intent = getPackageManager().getLaunchIntentForPackage("com.teamsmart.videomanager.tv");
        if (intent == null) {
            intent = getPackageManager().getLaunchIntentForPackage("com.liskovsoft.smarttubetv.beta");
        }
        if (intent != null) {
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Không mở được SmartTube", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Chưa cài SmartTube", Toast.LENGTH_SHORT).show();
        }
    }

    private RemoteServer.Listener createRemoteRpcListener() {
        return new RemoteServer.Listener() {
            @Override
            public RemoteServer.StatusSnapshot getStatus() {
                return latestSnapshot;
            }

            @Override
            public List<YouTubeResolver.SearchItem> searchYouTube(String query, boolean newestFirst) throws Exception {
                final List<YouTubeResolver.SearchItem> list = ytResolver.searchBlocking(query, false);
                mainHandler.post(() -> {
                    recordSearchQuery(query);
                    currentResults.clear();
                    currentResults.addAll(list);
                    updateShowResultsButtonState();
                    activeSearchPanelTab = HISTORY_TAB_RESULTS;
                    refreshSearchPanelList();
                });
                return list;
            }

            @Override
            public void playFromRemote(String inputOrVideoId, String title) {
                mainHandler.post(() -> {
                    if (isShowingAppGrid) showAppGridPage(false);
                    layoutSearchResults.setVisibility(View.GONE);
                    int idx = -1;
                    String author = "YouTube Remote";
                    for (int i = 0; i < currentResults.size(); i++) {
                        if (currentResults.get(i).videoId.equals(inputOrVideoId)) {
                            idx = i;
                            author = currentResults.get(i).author;
                            break;
                        }
                    }
                    preferRelatedRadioNext = (idx < 0);
                    resolveAndPlay(inputOrVideoId, title != null && !title.isEmpty() ? title : null, author, idx);
                });
            }

            @Override
            public void performAction(String action) {
                mainHandler.post(() -> handleRemoteAction(action));
            }

            @Override
            public void seekFromRemote(final long positionMs) {
                mainHandler.post(() -> {
                    seekActivePlaybackToMs(positionMs);
                    showSeekBadge("⏩ " + formatDurationMs(positionMs));
                });
            }

            @Override
            public String getYouTubeHistoryJson() {
                return cachedYtHistoryJson;
            }

            @Override
            public String getLocalMediaJson() {
                try {
                    if (localMediaItems.isEmpty() && hasLocalMediaPermission() && !localMediaScanning) {
                        mainHandler.post(() -> loadLocalMediaAsync(false));
                    }
                    JSONArray arr = new JSONArray();
                    List<LocalMediaRepository.LocalMediaItem> copy = new ArrayList<>(localMediaItems);
                    for (LocalMediaRepository.LocalMediaItem m : copy) {
                        if (m == null) continue;
                        JSONObject o = new JSONObject();
                        o.put("uri", m.uriString != null ? m.uriString : "");
                        o.put("title", m.title != null ? m.title : "");
                        o.put("subtitle", m.subtitle != null ? m.subtitle : "");
                        o.put("duration", m.durationText != null ? m.durationText : "");
                        o.put("isVideo", m.isVideo);
                        arr.put(o);
                    }
                    JSONObject res = new JSONObject();
                    res.put("ok", true);
                    res.put("items", arr);
                    return res.toString();
                } catch (Exception e) {
                    return "{\"ok\":false,\"items\":[]}";
                }
            }

            @Override
            public void playLocalMediaFromRemote(final String uriOrTitle) {
                mainHandler.post(() -> {
                    if (uriOrTitle == null || uriOrTitle.isEmpty()) return;
                    if (isShowingAppGrid) showAppGridPage(false);
                    for (int i = 0; i < localMediaItems.size(); i++) {
                        LocalMediaRepository.LocalMediaItem lm = localMediaItems.get(i);
                        if (lm != null && (uriOrTitle.equals(lm.uriString) || uriOrTitle.equals(lm.title))) {
                            playLocalMediaItem(i, localMediaItems);
                            return;
                        }
                    }
                });
            }

            @Override
            public String searchPlacesJson(String query) throws Exception {
                List<RouteResolver.PlaceResult> list = routeResolver.searchPlacesBlocking(
                        query, lastCarLat, lastCarLon, hasLastGpsFix);
                JSONArray arr = new JSONArray();
                for (RouteResolver.PlaceResult p : list) {
                    arr.put(placeToJson(p));
                }
                JSONObject res = new JSONObject();
                res.put("ok", true);
                res.put("places", arr);
                return res.toString();
            }

            @Override
            public String getRoutePresetsJson() {
                return buildRoutePresetsJson();
            }

            @Override
            public String saveRoutePresetJson(
                    String slot, String name, String subtitle, double lat, double lon) throws Exception {
                if (!"home".equals(slot) && !"work".equals(slot)) {
                    throw new Exception("Loại địa điểm không hợp lệ");
                }
                String key = "home".equals(slot) ? KEY_SAVED_HOME_PLACE : KEY_SAVED_WORK_PLACE;
                if (name == null || name.trim().isEmpty() || Double.isNaN(lat) || Double.isNaN(lon)) {
                    savePresetPlace(key, null);
                } else {
                    final RouteResolver.PlaceResult saved = new RouteResolver.PlaceResult(
                            name.trim(), subtitle != null ? subtitle.trim() : "", lat, lon);
                    savePresetPlace(key, saved);
                    final String label = "home".equals(slot) ? "Nhà riêng" : "Nơi làm việc";
                    mainHandler.post(() -> Toast.makeText(
                            MainActivity.this, "Đã lưu " + label + ": " + saved.name, Toast.LENGTH_SHORT).show());
                }
                return buildRoutePresetsJson();
            }

            @Override
            public String startRouteJson(
                    String originQuery,
                    String viaQuery,
                    double destLat,
                    double destLon,
                    String destName,
                    String destQuery) throws Exception {
                List<RouteResolver.RouteData> routes = resolveRoutesBlocking(
                        originQuery, viaQuery, destLat, destLon, destName, destQuery);
                candidateRoutes = routes;
                selectedRouteIndex = 0;
                mainHandler.post(() -> {
                    if (!routes.isEmpty()) {
                        RouteResolver.RouteData best = routes.get(0);
                        saveRecentDestPlace(new RouteResolver.PlaceResult(
                                best.destName,
                                best.roadSummary != null && !best.roadSummary.isEmpty()
                                        ? best.roadSummary
                                        : "Điểm đến gần đây",
                                best.destLat,
                                best.destLon));
                    }
                    applyRoutesOnMainThread(routes, 0);
                });
                return buildRouteResponseJson(routes, 0);
            }

            @Override
            public String selectRouteJson(int index) throws Exception {
                List<RouteResolver.RouteData> routes = candidateRoutes;
                if (routes == null || routes.isEmpty()) {
                    throw new Exception("Chưa có tuyến đường nào để đổi");
                }
                int idx = Math.max(0, Math.min(routes.size() - 1, index));
                selectedRouteIndex = idx;
                mainHandler.post(() -> applyRoutesOnMainThread(routes, idx));
                return buildRouteResponseJson(routes, idx);
            }

            @Override
            public void onServerReady(int port) {
                mainHandler.post(() -> {
                    updateRemoteConnectionDisplays();
                    registerCarPlayNsdService(port);
                });
            }
        };
    }

    private android.net.nsd.NsdManager carNsdManager;
    private android.net.nsd.NsdManager.RegistrationListener carNsdListener;

    private void registerCarPlayNsdService(int port) {
        if (port <= 0 || isFinishing()) return;
        unregisterCarPlayNsdService();
        try {
            android.net.nsd.NsdManager mgr = (android.net.nsd.NsdManager)
                    getApplicationContext().getSystemService(Context.NSD_SERVICE);
            if (mgr == null) return;
            android.net.nsd.NsdServiceInfo info = new android.net.nsd.NsdServiceInfo();
            info.setServiceName("CarPlay Xe");
            info.setServiceType("_carplay._tcp.");
            info.setPort(port);
            android.net.nsd.NsdManager.RegistrationListener listener =
                    new android.net.nsd.NsdManager.RegistrationListener() {
                        @Override
                        public void onServiceRegistered(android.net.nsd.NsdServiceInfo s) {
                        }

                        @Override
                        public void onRegistrationFailed(android.net.nsd.NsdServiceInfo s, int err) {
                        }

                        @Override
                        public void onServiceUnregistered(android.net.nsd.NsdServiceInfo s) {
                        }

                        @Override
                        public void onUnregistrationFailed(android.net.nsd.NsdServiceInfo s, int err) {
                        }
                    };
            mgr.registerService(info, android.net.nsd.NsdManager.PROTOCOL_DNS_SD, listener);
            carNsdManager = mgr;
            carNsdListener = listener;
        } catch (Throwable ignored) {
        }
    }

    private void unregisterCarPlayNsdService() {
        try {
            if (carNsdManager != null && carNsdListener != null) {
                carNsdManager.unregisterService(carNsdListener);
            }
        } catch (Throwable ignored) {
        }
        carNsdListener = null;
    }

    private void startRemoteServer() {
        RemoteServer.Listener rpcListener = createRemoteRpcListener();
        remoteServer = new RemoteServer(rpcListener);
        remoteServer.start();
        updateRemoteConnectionDisplays();
        mainHandler.postDelayed(this::refreshRemoteSnapshot, 500L);
    }

    private boolean networkReceiverRegistered = false;
    private final BroadcastReceiver networkStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            mainHandler.post(MainActivity.this::updateSignalAndRemoteStatus);
            NetHealthChecker.onConnectivityBroadcast(MainActivity.this, () -> mainHandler.post(() -> {
                if (isFinishing()) return;
                if (!NetHealthChecker.shouldAttemptOnline(MainActivity.this)) {
                    CarPlayRouteView.clearSharedTileCache();
                }
                if (bigRouteView != null) bigRouteView.invalidate();
            }));
        }
    };

    private void registerNetworkStatusMonitor() {
        if (networkReceiverRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.RSSI_CHANGED_ACTION);
        try {
            registerReceiver(networkStatusReceiver, filter);
            networkReceiverRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private void unregisterNetworkStatusMonitor() {
        if (!networkReceiverRegistered) return;
        networkReceiverRegistered = false;
        try {
            unregisterReceiver(networkStatusReceiver);
        } catch (Throwable ignored) {
        }
    }

    private boolean usbReceiverRegistered = false;
    private volatile boolean usbRescanInFlight = false;
    private final Runnable usbBootRetryTask = () -> refreshUsbStorageAndMediaAsync(false);

    private final BroadcastReceiver usbMediaMountReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String act = intent.getAction();
            boolean mounted = Intent.ACTION_MEDIA_MOUNTED.equals(act)
                    || Intent.ACTION_MEDIA_SCANNER_FINISHED.equals(act);
            mainHandler.removeCallbacks(usbBootRetryTask);
            mainHandler.postDelayed(() -> refreshUsbStorageAndMediaAsync(mounted), mounted ? 600L : 300L);
        }
    };

    private final BroadcastReceiver usbHardwareAttachReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            mainHandler.removeCallbacks(usbBootRetryTask);
            // Android 4.2 vold takes ~2s after USB attach to mount the partition
            mainHandler.postDelayed(() -> refreshUsbStorageAndMediaAsync(true), 2200L);
        }
    };

    private void registerUsbStorageMonitor() {
        if (usbReceiverRegistered) return;
        try {
            IntentFilter mediaFilter = new IntentFilter();
            mediaFilter.addAction(Intent.ACTION_MEDIA_MOUNTED);
            mediaFilter.addAction(Intent.ACTION_MEDIA_SCANNER_FINISHED);
            mediaFilter.addAction(Intent.ACTION_MEDIA_UNMOUNTED);
            mediaFilter.addAction(Intent.ACTION_MEDIA_EJECT);
            mediaFilter.addAction(Intent.ACTION_MEDIA_REMOVED);
            mediaFilter.addDataScheme("file");
            registerReceiver(usbMediaMountReceiver, mediaFilter);

            IntentFilter usbHwFilter = new IntentFilter();
            usbHwFilter.addAction("android.hardware.usb.action.USB_DEVICE_ATTACHED");
            registerReceiver(usbHardwareAttachReceiver, usbHwFilter);
            usbReceiverRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private void unregisterUsbStorageMonitor() {
        mainHandler.removeCallbacks(usbBootRetryTask);
        if (!usbReceiverRegistered) return;
        usbReceiverRegistered = false;
        try {
            unregisterReceiver(usbMediaMountReceiver);
        } catch (Throwable ignored) {
        }
        try {
            unregisterReceiver(usbHardwareAttachReceiver);
        } catch (Throwable ignored) {
        }
    }

    private void refreshUsbStorageAndMediaAsync(final boolean notifyUser) {
        if (usbRescanInFlight || isFinishing()) return;
        usbRescanInFlight = true;
        new Thread(() -> {
            boolean wasAvail = offlineVectorTileProvider != null && offlineVectorTileProvider.isAvailable();
            if (offlineMapStore != null) {
                offlineMapStore.resolveOrInitRootDir();
            }
            boolean nowAvail = offlineVectorTileProvider != null && offlineVectorTileProvider.reloadFromStore(offlineMapStore);
            if (trafficAlertStore != null) {
                trafficAlertStore.importLocalKmlAndGeoJsonFiles(offlineMapStore);
            }
            mainHandler.post(() -> {
                usbRescanInFlight = false;
                if (isFinishing()) return;
                if (nowAvail != wasAvail || notifyUser) {
                    CarPlayRouteView.clearSharedTileCache();
                    if (bigRouteView != null) bigRouteView.invalidate();
                    updateMapChromeButtons();
                }
                if (hasLocalMediaPermission()) {
                    loadLocalMediaAsync(false);
                }
                if ((!wasAvail && nowAvail) || notifyUser) {
                    String msg = nowAvail
                            ? "Đã nhận USB: nạp bản đồ & nhạc/video trên xe"
                            : UsbStorageHelper.describeDetectedUsbRoots();
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    @SuppressWarnings("deprecation")
    private void updateSignalAndRemoteStatus() {
        int bars = 0;
        boolean wifiConnected = false;
        boolean cellularConnected = false;
        try {
            if (connectivityManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    Network[] nets = connectivityManager.getAllNetworks();
                    if (nets != null) {
                        for (Network net : nets) {
                            NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(net);
                            if (caps == null) continue;
                            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                                NetworkInfo ni = connectivityManager.getNetworkInfo(net);
                                if (ni == null || ni.isConnected()) {
                                    wifiConnected = true;
                                }
                            } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                                NetworkInfo ni = connectivityManager.getNetworkInfo(net);
                                if (ni == null || ni.isConnected()) {
                                    cellularConnected = true;
                                }
                            }
                        }
                    }
                } else {
                    NetworkInfo wifiInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
                    wifiConnected = wifiInfo != null && wifiInfo.isConnected();
                    NetworkInfo cellInfo = connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_MOBILE);
                    cellularConnected = cellInfo != null && cellInfo.isConnected();
                }
            }
            if (wifiManager == null || !wifiManager.isWifiEnabled()) {
                wifiConnected = false;
            }
            if (wifiConnected) {
                WifiInfo info = wifiManager.getConnectionInfo();
                if (info != null && info.getRssi() > -127 && info.getRssi() < 0) {
                    bars = Math.max(1, Math.min(4, WifiManager.calculateSignalLevel(info.getRssi(), 5)));
                } else {
                    bars = 3;
                }
            } else if (cellularConnected) {
                bars = 3;
            }
        } catch (Exception ignored) {
        }
        boolean hasIp = !RemoteServer.getCachedIpv4Addresses().isEmpty();
        boolean remoteOnline = hasIp && remoteServer != null;
        if (signalStatusView != null) {
            signalStatusView.setStatus(bars, wifiConnected, cellularConnected, remoteOnline);
        }
    }

    private boolean isAnyPlaying() {
        return webEngineActive ? webIsPlaying : (player != null && player.isPlaying());
    }

    private long getActivePositionMs() {
        return webEngineActive ? webPositionMs : (player != null ? Math.max(0L, player.getCurrentPosition()) : 0L);
    }

    private long getActiveDurationMs() {
        if (webEngineActive) return webDurationMs;
        long dur = player != null ? player.getDuration() : 0L;
        return dur > 0 ? dur : 0L;
    }

    private void updateNowPlayingUi() {
        if (txtNowPlayingTitle != null) {
            txtNowPlayingTitle.setText(currentTrackTitle);
        }
        if (txtNowPlayingSub != null) {
            txtNowPlayingSub.setText(currentTrackSub);
        }
        boolean playing = isAnyPlaying();
        if (btnDashPlayPause != null) {
            btnDashPlayPause.setImageDrawable(playing ? iconVinylPauseDark : iconVinylPlayDark);
        }
        if (btnStagePlayPause != null) {
            btnStagePlayPause.setImageDrawable(playing ? iconVinylPauseDark : iconVinylPlayDark);
        }
        long pos = getActivePositionMs();
        long dur = getActiveDurationMs();
        String durText = formatDurationMs(dur);
        if (txtTimeDur != null) txtTimeDur.setText(durText);
        if (txtStageTimeDur != null) txtStageTimeDur.setText(durText);
        if (!isUserSeekingNowPlaying) {
            String curText = formatDurationMs(pos);
            if (txtTimeCur != null) txtTimeCur.setText(curText);
            if (txtStageTimeCur != null) txtStageTimeCur.setText(curText);
            int permille = dur > 0 ? (int) Math.min(1000L, (pos * 1000L) / dur) : 0;
            if (progressNowPlaying != null) progressNowPlaying.setProgress(permille);
            if (progressAudioStage != null) progressAudioStage.setProgress(permille);
        }
        if (vinylAudioStage != null) {
            vinylAudioStage.setPlaying(playing && layoutAudioStage != null && layoutAudioStage.getVisibility() == View.VISIBLE);
        }
        if (layoutAudioStage != null && layoutAudioStage.getVisibility() == View.VISIBLE) {
            updateAudioStageUi();
        } else {
            refreshActiveArtwork();
        }
    }

    private static String formatDurationMs(long ms) {
        if (ms <= 0L) return "00:00";
        long totalSec = ms / 1000L;
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long s = totalSec % 60L;
        if (h > 0L) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    private void refreshRemoteSnapshot() {
        RemoteServer.StatusSnapshot snap = new RemoteServer.StatusSnapshot();
        snap.title = txtVideoStatus != null ? txtVideoStatus.getText().toString() : "";
        snap.speedKmh = latestSpeedKmh;
        snap.isFullscreen = isFullscreen;
        snap.isPlaying = isAnyPlaying();
        snap.positionMs = getActivePositionMs();
        snap.durationMs = getActiveDurationMs();
        snap.backgroundAudio = backgroundAudioEnabled;
        snap.gpsLocked = hasLastGpsFix;
        RouteResolver.RouteData r = activeRoute;
        if (r != null) {
            snap.routeActive = true;
            snap.routeDest = r.destName;
            snap.routeIndex = selectedRouteIndex;
            snap.routeCount = candidateRoutes != null ? candidateRoutes.size() : 1;
            snap.routeSummary = RouteResolver.formatDistance(r.totalDistanceMeters)
                    + " • " + RouteResolver.formatEta(r.totalDurationSec);
            if (!r.steps.isEmpty()) {
                int idx = Math.max(0, Math.min(r.steps.size() - 1, activeStepIndex));
                RouteResolver.RouteStep st = r.steps.get(idx);
                snap.routeNextTurn = RouteResolver.maneuverArrow(st.maneuverType, st.modifier) + " " + st.instructionVi;
                snap.routeNextDist = RouteResolver.formatDistance(st.distanceMeters);
            }
        }
        if (audioManager != null) {
            try {
                int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                snap.volumePercent = max > 0 ? Math.round((cur * 100f) / max) : 50;
            } catch (Exception ignored) {
            }
        }
        latestSnapshot = snap;
        updateRemoteConnectionDisplays();
    }

    private void updateRemoteConnectionDisplays() {
        if (remoteServer == null) return;
        String url = remoteServer.getPrimaryUrl();
        if (txtRemoteHint != null) {
            if (url != null && !url.isEmpty()) {
                txtRemoteHint.setText(url);
            } else {
                txtRemoteHint.setText("Chạm để nối iPhone");
            }
        }
        if (layoutRemoteSheet != null && layoutRemoteSheet.getVisibility() == View.VISIBLE) {
            renderRemoteSheetContent(false);
        }
    }

    private void handleRemoteAction(String action) {
        if (action == null) return;
        switch (action) {
            case "toggle":
                if (webEngineActive) {
                    webIsPlaying = !webIsPlaying;
                    webUserPaused = !webIsPlaying;
                    if (webIsPlaying) {
                        claimSteeringWheelMediaFocus();
                        if (!trackConfirmedAdvancing) {
                            trackPlayRequestedMs = System.currentTimeMillis();
                        }
                    } else {
                        releaseAudioFocusOnly();
                    }
                    if (webFallbackMobileMode) {
                        evalWebJs("var v=document.querySelector('video');if(v){window.__carUserPaused="
                                + (webIsPlaying ? "false" : "true")
                                + ";" + (webIsPlaying ? "v.play().catch(function(){});" : "v.pause();") + "}");
                    } else {
                        evalWebJs("ytToggle();");
                    }
                } else if (player != null) {
                    if (player.isPlaying() || player.getPlayWhenReady()) {
                        player.pause();
                        releaseAudioFocusOnly();
                    } else {
                        claimSteeringWheelMediaFocus();
                        if (!trackConfirmedAdvancing) {
                            trackPlayRequestedMs = System.currentTimeMillis();
                        }
                        player.play();
                    }
                }
                updateMediaSessionState();
                break;
            case "next":
                playNextTrackOrRandomRelated(true, requestSeq);
                break;
            case "prev":
                playPrevTrackFromHistory();
                break;
            case "rew":
                seekActivePlaybackBy(-15000L);
                showSeekBadge("↺ -15s");
                break;
            case "fwd":
                seekActivePlaybackBy(15000L);
                showSeekBadge("+15s ↻");
                break;
            case "fullscreen":
                setFullscreen(!isFullscreen);
                break;
            case "vol_up":
                adjustVolume(AudioManager.ADJUST_RAISE);
                break;
            case "vol_down":
                adjustVolume(AudioManager.ADJUST_LOWER);
                break;
            case "bg_audio":
                toggleBackgroundAudio();
                break;
            case "route_expand":
                setRouteExpanded(!isRouteExpanded);
                break;
            case "route_clear":
                clearActiveRoute();
                break;
        }
        updateNowPlayingUi();
        refreshRemoteSnapshot();
    }

    private void seedLastKnownLocation() {
        if (locationManager == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            Location loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (loc == null) {
                loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (gpsStabilizer.acceptSeed(loc)) {
                lastCarLat = gpsStabilizer.lat;
                lastCarLon = gpsStabilizer.lon;
                lastCarBearing = gpsStabilizer.bearingDeg;
                hasLastGpsFix = true;
                tripTracker.seedInitialGps(lastCarLat, lastCarLon, System.currentTimeMillis(), fmtDayKey.format(new Date()));
            }
        } catch (Exception ignored) {
        }
    }

    private void setupRouteControls() {
        if (btnBgAudio != null) {
            btnBgAudio.setOnClickListener(v -> toggleBackgroundAudio());
        }
        if (btnBtMix != null) {
            btnBtMix.setOnClickListener(v -> toggleBtParallelAudio());
        }
        if (bigRouteView != null) {
            bigRouteView.setInteractive(true);
            bigRouteView.setDisplaySettings(mapDisplaySettings);
            bigRouteView.setDarkStyle(mapDarkStyle);
            bigRouteView.setHeadingUpEnabled(mapHeadingUp);
            bigRouteView.setMode3DEnabled(map3DEnabled);
            bigRouteView.setCameraChangedListener(this::updateMapChromeButtons);
        }
        if (layoutHudNavCenter != null) {
            layoutHudNavCenter.setOnClickListener(v -> setRouteExpanded(true));
        }
        View btnCloseMini = findViewById(R.id.btnCloseMiniRoute);
        if (btnCloseMini != null) {
            btnCloseMini.setOnClickListener(v -> clearActiveRoute());
        }
        View btnCollapse = findViewById(R.id.btnCollapseRoute);
        if (btnCollapse != null) {
            btnCollapse.setOnClickListener(v -> setRouteExpanded(false));
        }
        if (btnCancelRouteInMap != null) {
            btnCancelRouteInMap.setOnClickListener(v -> clearActiveRoute(true));
        }
        if (btnSwitchRoute != null) {
            btnSwitchRoute.setOnClickListener(v -> showRouteSelectDialog());
        }
        if (btnMiniSwitchRoute != null) {
            btnMiniSwitchRoute.setOnClickListener(v -> showRouteSelectDialog());
        }
        View btnPickOnCar = findViewById(R.id.btnPickRouteOnCar);
        if (btnPickOnCar != null) {
            btnPickOnCar.setOnClickListener(v -> showCarRoutePlannerDialog());
        }
        if (btnFollowMode != null) {
            btnFollowMode.setOnClickListener(v -> {
                if (bigRouteView == null) return;
                boolean next = !bigRouteView.isFollowCarMode();
                bigRouteView.setFollowCarMode(next);
                updateMapChromeButtons();
            });
        }
        if (btnMapZoomIn != null) {
            btnMapZoomIn.setOnClickListener(v -> {
                if (bigRouteView != null) bigRouteView.zoomIn();
            });
        }
        if (btnMapZoomOut != null) {
            btnMapZoomOut.setOnClickListener(v -> {
                if (bigRouteView != null) bigRouteView.zoomOut();
            });
        }
        if (btnRecenterCar != null) {
            btnRecenterCar.setOnClickListener(v -> {
                if (bigRouteView == null) return;
                bigRouteView.recenterOnCar();
                updateMapChromeButtons();
            });
        }
        if (btnMap3D != null) {
            btnMap3D.setOnClickListener(v -> {
                map3DEnabled = !map3DEnabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_MAP_3D, map3DEnabled)
                        .apply();
                if (bigRouteView != null) bigRouteView.setMode3DEnabled(map3DEnabled);
                updateMapChromeButtons();
            });
        }
        if (btnMapCompass != null) {
            btnMapCompass.setOnClickListener(v -> {
                mapHeadingUp = !mapHeadingUp;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_MAP_HEADING_UP, mapHeadingUp)
                        .apply();
                if (bigRouteView != null) bigRouteView.setHeadingUpEnabled(mapHeadingUp);
                updateMapChromeButtons();
                Toast.makeText(this, mapHeadingUp
                        ? "Bản đồ tự xoay theo hướng xe (Google Maps)"
                        : "Đã khóa hướng Bắc cố định", Toast.LENGTH_SHORT).show();
            });
        }
        if (btnMapTheme != null) {
            btnMapTheme.setOnClickListener(v -> {
                mapDarkStyle = !mapDarkStyle;
                mapDisplaySettings.mapType = mapDarkStyle
                        ? MapDisplaySettings.MAP_TYPE_DARK
                        : MapDisplaySettings.MAP_TYPE_STANDARD;
                applyAndSaveMapDisplaySettingsInternal();
            });
        }
        if (btnMapLayerPopover != null) {
            btnMapLayerPopover.setOnClickListener(v -> {
                if (layoutMapTypePopover == null) return;
                boolean show = layoutMapTypePopover.getVisibility() != View.VISIBLE;
                layoutMapTypePopover.setVisibility(show ? View.VISIBLE : View.GONE);
                if (show && layoutMapStepsSheet != null) {
                    layoutMapStepsSheet.setVisibility(View.GONE);
                }
                updateMapChromeButtons();
            });
        }
        bindMapTypePopButton(btnPopMapStandard, MapDisplaySettings.MAP_TYPE_STANDARD);
        bindMapTypePopButton(btnPopMapDark, MapDisplaySettings.MAP_TYPE_DARK);
        bindMapTypePopButton(btnPopMapSatellite, MapDisplaySettings.MAP_TYPE_SATELLITE);
        bindMapTypePopButton(btnPopMapTraffic, MapDisplaySettings.MAP_TYPE_TRAFFIC);
        if (btnMapStepsToggle != null) {
            btnMapStepsToggle.setOnClickListener(v -> toggleMapStepsSheet());
        }
        if (btnVoiceNav != null) {
            btnVoiceNav.setOnClickListener(v -> {
                voiceNavEnabled = !voiceNavEnabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_VOICE_NAV, voiceNavEnabled)
                        .apply();
                updateMapChromeButtons();
                if (voiceNavEnabled) {
                    lastSpokenStepIndex = -1;
                    lastSpokenCloseTurn = false;
                    if (voiceNavigator != null) {
                        String prompt = "Đã bật chỉ dẫn.";
                        RouteResolver.RouteData rt = activeRoute;
                        if (rt != null && !rt.steps.isEmpty()) {
                            int idx = VoiceNavigator.findNextActionableStepIndex(rt.steps, activeStepIndex);
                            if (idx >= 0) {
                                RouteResolver.RouteStep nxt = rt.steps.get(idx);
                                double dist = RouteResolver.distanceAlongRouteToStep(
                                        nxt, rt.polyLats, rt.polyLons, 0,
                                        lastCarLat, lastCarLon, lastCarLat, lastCarLon, hasLastGpsFix);
                                RouteResolver.RouteStep fol = (idx + 1 < rt.steps.size()) ? rt.steps.get(idx + 1) : null;
                                prompt = VoiceNavigator.buildDecisiveTurnPrompt(
                                        nxt, fol, dist, dist <= 50.0, rt.destName);
                                lastSpokenStepIndex = idx;
                                lastSpokenCloseTurn = (dist <= 50.0);
                            }
                        }
                        lastSpokenVoiceAtMs = android.os.SystemClock.uptimeMillis();
                        voiceNavigator.speakImmediate(prompt);
                    }
                    Toast.makeText(this, "Đã bật giọng đọc chỉ đường", Toast.LENGTH_SHORT).show();
                } else if (voiceNavigator != null) {
                    voiceNavigator.stop();
                }
            });
        }
        if (btnSimulateRoute != null) {
            btnSimulateRoute.setOnClickListener(v -> toggleRouteSimulation());
        }
        if (bigRouteView != null) {
            bigRouteView.setOnCandidateRouteTapListener(this::selectPreviewRouteCandidate);
        }
        if (btnPickerBack != null) {
            btnPickerBack.setOnClickListener(v -> {
                showRoutePreviewPanel(false);
                updateMapChromeButtons();
            });
        }
        if (btnPickerEditDest != null) {
            btnPickerEditDest.setOnClickListener(v -> showCarRoutePlannerDialog());
        }
        if (btnPickerSteps != null) {
            btnPickerSteps.setOnClickListener(v -> toggleMapStepsSheet());
        }
        if (btnPickerStartNav != null) {
            btnPickerStartNav.setOnClickListener(v -> startNavigationFromPreview());
        }
        updateMapChromeButtons();
    }

    private void updateMapChromeButtons() {
        boolean dark = mapDarkStyle;
        int cardBgRes = dark ? R.drawable.bg_apple_map_dark_card : R.drawable.bg_apple_map_card;
        int chipBgRes = dark ? R.drawable.bg_chip : R.drawable.bg_apple_chip_light;
        int primaryText = dark ? 0xFFFFFFFF : 0xFF1C1C1E;
        int secondaryText = dark ? 0xFFAEAEB2 : 0xFF636366;
        int accentBlue = dark ? 0xFF0A84FF : 0xFF007AFF;
        int accentGreen = dark ? 0xFF30D158 : 0xFF1B9E4B;
        int accentRed = dark ? 0xFFFF453A : 0xFFFF3B30;

        if (layoutRouteExpanded != null) {
            layoutRouteExpanded.setBackgroundColor(dark ? 0xFF141826 : 0xFFF5F4EE);
        }
        if (layoutMapTopBanner != null) layoutMapTopBanner.setBackgroundResource(cardBgRes);
        if (layoutMapThenPill != null) layoutMapThenPill.setBackgroundResource(cardBgRes);
        if (txtMapThenText != null) txtMapThenText.setTextColor(primaryText);
        if (layoutMapRightCapsule != null) layoutMapRightCapsule.setBackgroundResource(cardBgRes);
        if (layoutMapZoomCapsule != null) layoutMapZoomCapsule.setBackgroundResource(cardBgRes);
        if (layoutMapBottomCard != null) layoutMapBottomCard.setBackgroundResource(cardBgRes);
        if (layoutMapTypePopover != null) layoutMapTypePopover.setBackgroundResource(cardBgRes);
        if (layoutMapStepsSheet != null) layoutMapStepsSheet.setBackgroundResource(cardBgRes);
        if (layoutMapCurrentRoad != null) layoutMapCurrentRoad.setBackgroundResource(cardBgRes);
        if (btnMapLayerPopover != null) {
            btnMapLayerPopover.setBackgroundResource(cardBgRes);
            btnMapLayerPopover.setTextColor(primaryText);
        }
        if (btnMapFullscreen != null) {
            btnMapFullscreen.setBackgroundResource(cardBgRes);
            btnMapFullscreen.setColorFilter(primaryText, PorterDuff.Mode.SRC_IN);
        }
        if (txtMapRoadName != null) txtMapRoadName.setTextColor(dark ? 0xFF60A5FA : 0xFF1D4ED8);
        if (txtMapRoadSub != null) txtMapRoadSub.setTextColor(secondaryText);

        if (txtBigTurnArrow != null) {
            txtBigTurnArrow.setBackgroundResource(
                    activeRoute != null ? R.drawable.bg_nav_green_banner : R.drawable.bg_carplay_btn_blue);
        }
        if (txtBigTurnDist != null) {
            txtBigTurnDist.setTextColor(primaryText);
            if (activeRoute == null) {
                txtBigTurnDist.setText(dark ? "Bản Đồ Đêm" : "Bản Đồ Việt Nam");
            }
        }
        if (txtBigTurn != null) txtBigTurn.setTextColor(secondaryText);
        if (txtBigRouteSummary != null) txtBigRouteSummary.setTextColor(primaryText);
        if (txtBigRouteNextDist != null) txtBigRouteNextDist.setTextColor(secondaryText);

        if (btnMapZoomIn != null) btnMapZoomIn.setTextColor(accentBlue);
        if (btnMapZoomOut != null) btnMapZoomOut.setTextColor(accentBlue);

        if (btnFollowMode != null && bigRouteView != null) {
            boolean follow = bigRouteView.isFollowCarMode();
            btnFollowMode.setBackgroundResource(chipBgRes);
            btnFollowMode.setText(follow ? "Theo xe" : "Toàn tuyến");
            btnFollowMode.setTextColor(follow ? accentGreen : primaryText);
        }
        if (btnMap3D != null) {
            btnMap3D.setText(map3DEnabled ? "3D" : "2D");
            btnMap3D.setTextColor(map3DEnabled ? accentBlue : secondaryText);
        }
        if (btnMapCompass != null) {
            btnMapCompass.setText(mapHeadingUp ? "Xoay" : "Bắc");
            btnMapCompass.setTextColor(mapHeadingUp ? accentBlue : primaryText);
        }
        if (btnMapTheme != null) {
            String tShort;
            if (mapDisplaySettings.mapType == MapDisplaySettings.MAP_TYPE_SATELLITE) tShort = "Vệ tinh";
            else if (mapDisplaySettings.mapType == MapDisplaySettings.MAP_TYPE_TRAFFIC) tShort = "G.Thông";
            else if (dark) tShort = "Tối";
            else tShort = "Sáng";
            btnMapTheme.setText(tShort);
            btnMapTheme.setTextColor(dark ? 0xFF64D2FF : 0xFFFF9500);
        }
        if (btnVoiceNav != null) {
            btnVoiceNav.setBackgroundResource(cardBgRes);
            btnVoiceNav.setText(voiceNavEnabled ? "🔊" : "🔇");
            btnVoiceNav.setTextColor(voiceNavEnabled ? accentGreen : secondaryText);
        }
        updateMapTypePopButtonsUi();
        if (btnSwitchRoute != null) {
            btnSwitchRoute.setBackgroundResource(chipBgRes);
            btnSwitchRoute.setTextColor(accentBlue);
        }
        if (btnCancelRouteInMap != null) {
            btnCancelRouteInMap.setBackgroundResource(chipBgRes);
            btnCancelRouteInMap.setTextColor(accentRed);
        }
        if (btnSimulateRoute != null) {
            btnSimulateRoute.setBackgroundResource(chipBgRes);
            btnSimulateRoute.setText(simulatingRoute ? "Dừng thử" : "Chạy thử");
            btnSimulateRoute.setTextColor(simulatingRoute ? accentRed : accentGreen);
        }
        if (btnRecenterCar != null && bigRouteView != null) {
            boolean manual = bigRouteView.getCameraMode() == CarPlayRouteView.CAMERA_MANUAL;
            btnRecenterCar.setBackgroundResource(chipBgRes);
            btnRecenterCar.setTextColor(manual ? accentBlue : primaryText);
        }
    }

    private void bindMapTypePopButton(Button btn, final int targetMapType) {
        if (btn == null) return;
        btn.setOnClickListener(v -> {
            mapDisplaySettings.mapType = targetMapType;
            mapDarkStyle = mapDisplaySettings.isDarkRendering();
            applyAndSaveMapDisplaySettingsInternal();
            if (layoutMapTypePopover != null) {
                layoutMapTypePopover.setVisibility(View.GONE);
            }
        });
    }

    private void updateMapTypePopButtonsUi() {
        Button[] btns = {btnPopMapStandard, btnPopMapDark, btnPopMapSatellite, btnPopMapTraffic};
        String[] baseNames = {"Chuẩn", "Đêm", "Vệ tinh", "Giao thông"};
        for (int i = 0; i < btns.length; i++) {
            Button b = btns[i];
            if (b == null) continue;
            boolean active = mapDisplaySettings.mapType == i;
            b.setText(active ? (baseNames[i] + " ✓") : baseNames[i]);
            b.setBackgroundResource(active ? R.drawable.bg_carplay_btn_blue : R.drawable.bg_apple_chip_light);
            b.setTextColor(active ? 0xFFFFFFFF : 0xFF1F2937);
        }
    }

    private void applyAndSaveMapDisplaySettingsInternal() {
        mapDarkStyle = mapDisplaySettings.isDarkRendering();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        mapDisplaySettings.save(prefs);
        prefs.edit().putBoolean(KEY_MAP_DARK, mapDarkStyle).apply();
        if (bigRouteView != null) {
            bigRouteView.setDisplaySettings(mapDisplaySettings);
            bigRouteView.setDarkStyle(mapDarkStyle);
            bigRouteView.invalidate();
        }
        updateMapChromeButtons();
        updateRouteProgressFromCarPosition();
    }

    private void toggleMapStepsSheet() {
        if (layoutMapStepsSheet == null || activeRoute == null || activeRoute.steps == null) return;
        boolean show = layoutMapStepsSheet.getVisibility() != View.VISIBLE;
        if (show) {
            if (layoutMapTypePopover != null) layoutMapTypePopover.setVisibility(View.GONE);
            ViewGroup.LayoutParams rawLp = layoutMapStepsSheet.getLayoutParams();
            if (rawLp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) rawLp;
                mlp.leftMargin = CarPlayIcons.dp(this, routePreviewVisible ? 286 : 8);
                mlp.bottomMargin = CarPlayIcons.dp(this, routePreviewVisible ? 12 : 58);
                layoutMapStepsSheet.setLayoutParams(mlp);
            }
            if (listMapStepsSheet != null) {
                List<String> rows = new ArrayList<>();
                int start = Math.max(0, activeStepIndex);
                for (int i = start; i < activeRoute.steps.size(); i++) {
                    RouteResolver.RouteStep st = activeRoute.steps.get(i);
                    String arrow = RouteResolver.maneuverArrow(st.maneuverType, st.modifier);
                    String dist = st.distanceMeters > 0 ? (" (" + RouteResolver.formatDistance(st.distanceMeters) + ")") : "";
                    rows.add(arrow + "  " + st.instructionVi + dist);
                }
                if (rows.isEmpty()) rows.add("Đang đi thẳng tới " + activeRoute.destName);
                ArrayAdapter<String> adp = new ArrayAdapter<String>(
                        this, android.R.layout.simple_list_item_1, rows) {
                    @Override
                    public View getView(int position, View convertView, android.view.ViewGroup parent) {
                        TextView tv = (TextView) super.getView(position, convertView, parent);
                        tv.setTextColor(mapDarkStyle ? 0xFFF3F4F6 : 0xFF111827);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                        tv.setPadding(8, 6, 8, 6);
                        return tv;
                    }
                };
                listMapStepsSheet.setAdapter(adp);
            }
            layoutMapStepsSheet.setVisibility(View.VISIBLE);
        } else {
            layoutMapStepsSheet.setVisibility(View.GONE);
        }
    }

    private void maybeRefreshRoadAndSpeedLimitAsync(final double lat, final double lon, boolean force) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0.0 && lon == 0.0)) return;
        long now = android.os.SystemClock.uptimeMillis();
        if (!force && roadLookupInFlight) return;
        if (!force && (now - lastRoadLookupAtMs) < 1800L) return;
        if (!force && !Double.isNaN(lastRoadLookupLat)
                && RouteResolver.distanceMeters(lat, lon, lastRoadLookupLat, lastRoadLookupLon) < 35.0
                && (now - lastRoadLookupAtMs) < 9000L) {
            return;
        }
        roadLookupInFlight = true;
        lastRoadLookupAtMs = now;
        lastRoadLookupLat = lat;
        lastRoadLookupLon = lon;
        new Thread(() -> {
            String road = "";
            try {
                if (offlineVectorTileProvider != null && offlineVectorTileProvider.isAvailable()) {
                    String[] info = offlineVectorTileProvider.queryRoadInfoAt(lat, lon);
                    if (info != null && info[0] != null) {
                        road = info[0].trim();
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                final String finalRoad = road;
                mainHandler.post(() -> {
                    roadLookupInFlight = false;
                    if (isFinishing()) return;
                    if (!finalRoad.isEmpty()) {
                        activeRoadName = finalRoad;
                    }
                    updateCurrentRoadBannerUi();
                });
            }
        }).start();
    }

    private void updateCurrentRoadBannerUi() {
        if (txtMapRoadName == null || txtMapRoadSub == null) return;
        String primary = activeRoadName;
        if ((primary == null || primary.isEmpty()) && activeRoute != null && activeRoute.steps != null
                && activeStepIndex >= 0 && activeStepIndex < activeRoute.steps.size()) {
            RouteResolver.RouteStep st = activeRoute.steps.get(activeStepIndex);
            if (st != null && st.streetName != null && !st.streetName.isEmpty()) {
                primary = st.streetName;
            }
        }
        if (primary == null || primary.isEmpty()) {
            primary = hasLastGpsFix ? "Tuyến đường hiện tại" : "Chưa có tín hiệu GPS";
        }
        txtMapRoadName.setText(primary);
        if (activeRoute != null && mapDisplaySettings.showDestCard) {
            txtMapRoadSub.setText("Hướng tới: " + activeRoute.destName);
        } else {
            txtMapRoadSub.setText("Bản đồ Việt Nam • Ngoại tuyến/Trực tuyến");
        }
    }

    private void setupSpeedBubble() {
        if (carSpeedGauge != null) {
            carSpeedGauge.setOnClickListener(v -> showSpeedBubbleDialog());
        }
        bindTelemetryResetAction(R.id.btnResetTripDist, "Đã đặt lại chuyến đi", () -> tripTracker.resetTripDistance());
        bindTelemetryResetAction(R.id.btnResetTodayDist, "Đã đặt lại quãng đường hôm nay", () -> tripTracker.resetTodayDistance());
        bindTelemetryResetAction(R.id.btnResetDriveTime, "Đã đặt lại thời gian lái xe", () -> tripTracker.resetDriveTime());
        bindTelemetryResetAction(R.id.btnResetAvgSpeed, "Đã đặt lại tốc độ trung bình", () -> tripTracker.resetAverageSpeed());
        if (speedBubbleView == null) return;

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        inAppSpeedBubbleEnabled = prefs.getBoolean(KEY_IN_APP_BUBBLE, true);
        boolean defaultSysBubble = SpeedBubbleService.canDrawSystemOverlay(this);
        sysSpeedBubbleEnabled = prefs.getBoolean(KEY_SYS_SPEED_BUBBLE, defaultSysBubble);

        speedBubbleView.setSpeedData(getDisplaySpeedKmh(), false);
        speedBubbleView.setVisibility(inAppSpeedBubbleEnabled ? View.VISIBLE : View.GONE);

        final float savedTx = prefs.getFloat(KEY_BUBBLE_TX, 0f);
        final float savedTy = prefs.getFloat(KEY_BUBBLE_TY, 0f);
        speedBubbleView.post(() -> clampBubbleTranslation(savedTx, savedTy, false));
        speedBubbleView.postDelayed(() -> clampBubbleTranslation(
                speedBubbleView.getTranslationX(), speedBubbleView.getTranslationY(), false), 350L);

        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        speedBubbleView.setOnTouchListener(new View.OnTouchListener() {
            private float startTx;
            private float startTy;
            private float downRawX;
            private float downRawY;
            private boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startTx = v.getTranslationX();
                        startTy = v.getTranslationY();
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (!dragging && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                            dragging = true;
                        }
                        if (dragging) {
                            clampBubbleTranslation(startTx + dx, startTy + dy, false);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (dragging) {
                            clampBubbleTranslation(v.getTranslationX(), v.getTranslationY(), true);
                        } else {
                            showSpeedBubbleDialog();
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });

        if (sysSpeedBubbleEnabled && SpeedBubbleService.canDrawSystemOverlay(this)) {
            SpeedBubbleService.syncOverlay(this, false, getDisplaySpeedKmh());
        }
    }

    private void clampBubbleTranslation(float targetTx, float targetTy, boolean persist) {
        if (speedBubbleView == null) return;
        View parent = (View) speedBubbleView.getParent();
        if (parent != null && parent.getWidth() > 0 && speedBubbleView.getWidth() > 0) {
            float minTx = -speedBubbleView.getLeft();
            float maxTx = Math.max(minTx, parent.getWidth() - speedBubbleView.getRight());
            float minTy = -speedBubbleView.getTop();
            float maxTy = Math.max(minTy, parent.getHeight() - speedBubbleView.getBottom());
            targetTx = Math.max(minTx, Math.min(maxTx, targetTx));
            targetTy = Math.max(minTy, Math.min(maxTy, targetTy));
        }
        speedBubbleView.setTranslationX(targetTx);
        speedBubbleView.setTranslationY(targetTy);
        if (persist) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putFloat(KEY_BUBBLE_TX, targetTx)
                    .putFloat(KEY_BUBBLE_TY, targetTy)
                    .apply();
        }
    }

    private void showSpeedBubbleDialog() {
        openCarSettingsModal(SettingsModalHelper.TAB_WIDGETS);
    }

    private void applyTelemetryVisibilityUi() {
        if (carSpeedGauge != null) {
            carSpeedGauge.setVisibility(showSpeedGaugeEnabled ? View.VISIBLE : View.GONE);
        }
        int statsVis = showTripStatsEnabled ? View.VISIBLE : View.GONE;
        if (colTripLeft != null) colTripLeft.setVisibility(statsVis);
        if (colTripRight != null) colTripRight.setVisibility(statsVis);
    }

    private void resetSplitLayoutDefaults() {
        dockWidthDp = DockCustomizer.DEFAULT_DOCK_WIDTH_DP;
        splitLeftRatio = SplitLayoutHelper.DEFAULT_LEFT_RATIO;
        splitRightTopRatio = SplitLayoutHelper.DEFAULT_RIGHT_TOP_RATIO;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putInt(DockCustomizer.KEY_DOCK_WIDTH_DP, dockWidthDp)
                .apply();
        SplitLayoutHelper.saveRatio(prefs, SplitLayoutHelper.KEY_SPLIT_LEFT_RATIO, splitLeftRatio);
        SplitLayoutHelper.saveRatio(prefs, SplitLayoutHelper.KEY_SPLIT_RIGHT_TOP_RATIO, splitRightTopRatio);
        applyDockSizing(true);
        SplitLayoutHelper.applyLinearWeights(cardMedia, rightWidgetsColumn, splitLeftRatio);
        SplitLayoutHelper.applyLinearWeights(telemetryCard, cardNowPlaying, splitRightTopRatio);
        updateYouTubeGridColumnsDeferred();
        Toast.makeText(this, "Đã đặt lại tỷ lệ chia màn hình mặc định", Toast.LENGTH_SHORT).show();
    }

    private void openCarSettingsModal(int initialTab) {
        SettingsModalHelper.show(this, initialTab, new SettingsModalHelper.HostBridge() {
            @Override
            public boolean isSpeedGaugeShown() {
                return showSpeedGaugeEnabled;
            }

            @Override
            public void setSpeedGaugeShown(boolean shown) {
                showSpeedGaugeEnabled = shown;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_SHOW_SPEED_GAUGE, shown)
                        .apply();
                applyTelemetryVisibilityUi();
            }

            @Override
            public boolean isTripStatsShown() {
                return showTripStatsEnabled;
            }

            @Override
            public void setTripStatsShown(boolean shown) {
                showTripStatsEnabled = shown;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_SHOW_TRIP_STATS, shown)
                        .apply();
                applyTelemetryVisibilityUi();
            }

            @Override
            public int getGpsSpeedOffsetKmh() {
                return gpsSpeedOffsetKmh;
            }

            @Override
            public void setGpsSpeedOffsetKmh(int offsetKmh) {
                gpsSpeedOffsetKmh = TripTelemetryTracker.clampGpsSpeedOffset(offsetKmh);
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putInt(KEY_GPS_SPEED_OFFSET, gpsSpeedOffsetKmh)
                        .apply();
                lastUiSpeedKmh = -1;
                updateSpeedUi(simulatingRoute ? simSpeedKmh : latestSpeedKmh);
            }

            @Override
            public int getRawGpsSpeedKmh() {
                return simulatingRoute ? simSpeedKmh : latestSpeedKmh;
            }

            @Override
            public int getDisplaySpeedKmh() {
                return MainActivity.this.getDisplaySpeedKmh();
            }

            @Override
            public boolean isInAppBubbleEnabled() {
                return inAppSpeedBubbleEnabled;
            }

            @Override
            public void setInAppBubbleEnabled(boolean enabled) {
                inAppSpeedBubbleEnabled = enabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_IN_APP_BUBBLE, enabled)
                        .apply();
                syncMapSpeedGaugeLayout(enabled);
                if (speedBubbleView != null) {
                    speedBubbleView.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean isSysBubbleEnabled() {
                return sysSpeedBubbleEnabled;
            }

            @Override
            public void toggleSysBubble() {
                if (sysSpeedBubbleEnabled) {
                    setSystemSpeedBubbleEnabled(false);
                    Toast.makeText(MainActivity.this, "Đã tắt bong bóng tốc độ nổi", Toast.LENGTH_SHORT).show();
                } else if (SpeedBubbleService.canDrawSystemOverlay(MainActivity.this)) {
                    setSystemSpeedBubbleEnabled(true);
                    Toast.makeText(MainActivity.this, "Đã bật bong bóng nổi trên mọi app!", Toast.LENGTH_SHORT).show();
                } else if (Build.VERSION.SDK_INT >= 23) {
                    Toast.makeText(MainActivity.this,
                            "Hãy bật 'Hiển thị trên ứng dụng khác' cho Car Launcher", Toast.LENGTH_LONG).show();
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, REQ_OVERLAY_PERM);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Máy không hỗ trợ màn hình cấp quyền nổi", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void resetBubblePosition() {
                clampBubbleTranslation(0f, 0f, true);
                Toast.makeText(MainActivity.this, "Đã đưa bong bóng về góc mặc định", Toast.LENGTH_SHORT).show();
            }

            @Override
            public boolean isRightPanelVisible() {
                return rightPanelVisible;
            }

            @Override
            public void setRightPanelVisible(boolean visible) {
                rightPanelVisible = visible;
                applyRightPanelVisibility(true);
            }

            @Override
            public void openWallpaperPicker() {
                showWallpaperPickerPage(true, isShowingAppGrid);
            }

            @Override
            public void resetSplitLayoutDefaults() {
                MainActivity.this.resetSplitLayoutDefaults();
            }

            @Override
            public boolean isMapDarkStyle() {
                return mapDarkStyle;
            }

            @Override
            public void setMapDarkStyle(boolean dark) {
                mapDarkStyle = dark;
                if (dark) {
                    mapDisplaySettings.mapType = MapDisplaySettings.MAP_TYPE_DARK;
                } else if (mapDisplaySettings.mapType == MapDisplaySettings.MAP_TYPE_DARK) {
                    mapDisplaySettings.mapType = MapDisplaySettings.MAP_TYPE_STANDARD;
                }
                applyAndSaveMapDisplaySettingsInternal();
            }

            @Override
            public boolean isMap3DEnabled() {
                return map3DEnabled;
            }

            @Override
            public void setMap3DEnabled(boolean enabled3D) {
                map3DEnabled = enabled3D;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_MAP_3D, enabled3D)
                        .apply();
                if (bigRouteView != null) bigRouteView.setMode3DEnabled(enabled3D);
                updateMapChromeButtons();
            }

            @Override
            public boolean isMapHeadingUp() {
                return mapHeadingUp;
            }

            @Override
            public void setMapHeadingUp(boolean headingUp) {
                mapHeadingUp = headingUp;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_MAP_HEADING_UP, headingUp)
                        .apply();
                if (bigRouteView != null) bigRouteView.setHeadingUpEnabled(headingUp);
                updateMapChromeButtons();
            }

            @Override
            public boolean isVoiceNavEnabled() {
                return voiceNavEnabled;
            }

            @Override
            public void setVoiceNavEnabled(boolean enabled) {
                voiceNavEnabled = enabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_VOICE_NAV, enabled)
                        .apply();
                updateMapChromeButtons();
                if (!enabled && voiceNavigator != null) {
                    voiceNavigator.stop();
                }
            }

            @Override
            public MapDisplaySettings getMapDisplaySettings() {
                return mapDisplaySettings;
            }

            @Override
            public void applyAndSaveMapDisplaySettings() {
                applyAndSaveMapDisplaySettingsInternal();
            }

            @Override
            public boolean isVirtualNavEnabled() {
                return virtualNavEnabled;
            }

            @Override
            public void setVirtualNavEnabled(boolean enabled) {
                requestVirtualNavEnabled(enabled);
            }

            @Override
            public boolean isAccessibilityBackReady() {
                return CarNavAccessibilityService.isServiceEnabled(MainActivity.this);
            }

            @Override
            public void openAccessibilitySettings() {
                openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Trợ năng (Phím ảo)");
            }

            @Override
            public boolean isBackgroundAudioEnabled() {
                return backgroundAudioEnabled;
            }

            @Override
            public void setBackgroundAudioEnabled(boolean enabled) {
                if (backgroundAudioEnabled != enabled) {
                    toggleBackgroundAudio();
                }
            }

            @Override
            public boolean isBtParallelAudioEnabled() {
                return btParallelAudioEnabled;
            }

            @Override
            public void setBtParallelAudioEnabled(boolean enabled) {
                if (btParallelAudioEnabled != enabled) {
                    toggleBtParallelAudio();
                }
            }

            @Override
            public boolean isRandomNextEnabled() {
                return randomNextEnabled;
            }

            @Override
            public void setRandomNextEnabled(boolean enabled) {
                randomNextEnabled = enabled;
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_RANDOM_NEXT, enabled)
                        .apply();
                updateAudioStageUi();
            }

            @Override
            public void openBluetoothManager() {
                showBluetoothManagerDialog();
            }

            @Override
            public int getDockWidthDp() {
                return dockWidthDp;
            }

            @Override
            public int getDockItemCount() {
                return customDockKeys.size();
            }

            @Override
            public void openDockCustomizeDialog() {
                MainActivity.this.openDockCustomizeDialog();
            }

            @Override
            public int getSideKeyboardMode() {
                return sideKeyboardMode;
            }

            @Override
            public void setSideKeyboardMode(int mode) {
                saveSideKeyboardMode(mode);
            }

            @Override
            public void openRemoteQrSheet() {
                showRemoteSheet();
            }

            @Override
            public void openDefaultHomePicker() {
                showHomeLauncherMenu();
            }

            @Override
            public void openAndroidSystemSettings() {
                openSettings(Settings.ACTION_SETTINGS, "Hệ thống");
            }

            @Override
            public String getAppVersionLabel() {
                return "v1.70 (CarPlay Launcher)";
            }

            @Override
            public void onModalDismissed() {
                enableImmersiveMode();
            }
        });
    }

    private void requestVirtualNavEnabled(boolean enabled) {
        if (!enabled) {
            applyVirtualNavEnabled(false);
            Toast.makeText(this, "Đã tắt phím ảo bên trái màn hình", Toast.LENGTH_SHORT).show();
            return;
        }
        if (SpeedBubbleService.canDrawSystemOverlay(this)) {
            applyVirtualNavEnabled(true);
            Toast.makeText(this, "Đã bật phím ảo bên trái màn hình!", Toast.LENGTH_SHORT).show();
        } else if (Build.VERSION.SDK_INT >= 23) {
            Toast.makeText(this,
                    "Hãy bật 'Hiển thị trên ứng dụng khác' cho Car Launcher", Toast.LENGTH_LONG).show();
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, REQ_OVERLAY_PERM_VIRTUAL_NAV);
            } catch (Exception e) {
                Toast.makeText(this, "Máy không hỗ trợ màn hình cấp quyền nổi", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void applyVirtualNavEnabled(boolean enabled) {
        virtualNavEnabled = enabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_VIRTUAL_NAV_ENABLED, enabled)
                .apply();
        VirtualNavService.syncOverlay(this, enabled);
    }

    private void setSystemSpeedBubbleEnabled(boolean enabled) {
        sysSpeedBubbleEnabled = enabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SYS_SPEED_BUBBLE, enabled)
                .apply();
        if (enabled) {
            SpeedBubbleService.syncOverlay(this, false, getDisplaySpeedKmh());
        } else {
            SpeedBubbleService.stopOverlay(this);
        }
    }

    private void bindTelemetryResetAction(int viewId, final String toastMsg, final Runnable resetAction) {
        View btn = findViewById(viewId);
        if (btn == null) return;
        btn.setOnClickListener(v -> {
            resetAction.run();
            tripTracker.saveToPrefs(getSharedPreferences(PREFS_NAME, MODE_PRIVATE));
            telemetryDirty = false;
            updateTelemetryStatsUi();
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        });
    }

    private void updateTelemetryStatsUi() {
        if (txtTripDist != null) txtTripDist.setText(tripTracker.getFormattedTripDistance());
        if (txtTodayDist != null) txtTodayDist.setText(tripTracker.getFormattedTodayDistance());
        if (txtDriveTime != null) txtDriveTime.setText(tripTracker.getFormattedDriveTime());
        if (txtAvgSpeed != null) txtAvgSpeed.setText(tripTracker.getFormattedAverageSpeed());
    }

    private int getDisplaySpeedKmh() {
        int raw = simulatingRoute ? simSpeedKmh : latestSpeedKmh;
        return TripTelemetryTracker.adjustSpeedWithOffset(raw, gpsSpeedOffsetKmh);
    }

    private int lastUiSpeedKmh = -1;

    private void updateSpeedUi(int rawSpeedKmh) {
        int displaySpeed = TripTelemetryTracker.adjustSpeedWithOffset(rawSpeedKmh, gpsSpeedOffsetKmh);
        if (displaySpeed == lastUiSpeedKmh) {
            return;
        }
        lastUiSpeedKmh = displaySpeed;
        if (carSpeedGauge != null) {
            carSpeedGauge.setSpeed(displaySpeed);
        }
        if (speedBubbleView != null) {
            speedBubbleView.setSpeedData(displaySpeed, false);
        }
        if (mapSpeedSignGauge != null) {
            mapSpeedSignGauge.setTelemetry(displaySpeed, 0, mapDarkStyle);
        }
        if (sysSpeedBubbleEnabled) {
            SpeedBubbleService.pushSpeed(displaySpeed);
        }
    }

    private final Runnable routeSimTick = new Runnable() {
        @Override
        public void run() {
            if (!simulatingRoute) return;
            RouteResolver.RouteData route = activeRoute;
            if (route == null || route.polyLats == null || route.polyLats.length < 2) {
                stopRouteSimulation();
                return;
            }
            double[] lats = route.polyLats;
            double[] lons = route.polyLons;
            double speedMps = 14.5; // ~52 km/h realistic urban driving
            double distStepM = speedMps * 0.25;

            while (distStepM > 0 && simPolyIdx < lats.length - 1) {
                double segM = RouteResolver.distanceMeters(
                        lats[simPolyIdx], lons[simPolyIdx], lats[simPolyIdx + 1], lons[simPolyIdx + 1]);
                if (segM < 0.5) {
                    simPolyIdx++;
                    simFrac = 0.0;
                    continue;
                }
                double remSegM = segM * (1.0 - simFrac);
                if (distStepM < remSegM) {
                    simFrac += distStepM / segM;
                    distStepM = 0.0;
                } else {
                    distStepM -= remSegM;
                    simPolyIdx++;
                    simFrac = 0.0;
                }
            }

            if (simPolyIdx >= lats.length - 1) {
                simLat = lats[lats.length - 1];
                simLon = lons[lons.length - 1];
                simSpeedKmh = 0;
                updateSpeedUi(0);
                updateRouteProgressFromCarPosition();
                if (voiceNavEnabled && voiceNavigator != null) {
                    voiceNavigator.speakImmediate("Đã đến điểm đích!");
                }
                Toast.makeText(MainActivity.this, "Chạy thử hoàn tất: Đã đến đích!", Toast.LENGTH_SHORT).show();
                stopRouteSimulation();
                return;
            }

            simLat = lats[simPolyIdx] + (lats[simPolyIdx + 1] - lats[simPolyIdx]) * simFrac;
            simLon = lons[simPolyIdx] + (lons[simPolyIdx + 1] - lons[simPolyIdx]) * simFrac;
            float targetBearing = RouteResolver.bearingDeg(
                    lats[simPolyIdx], lons[simPolyIdx], lats[simPolyIdx + 1], lons[simPolyIdx + 1]);
            simBearing = targetBearing;
            simSpeedKmh = 50;

            updateSpeedUi(simSpeedKmh);
            tripTracker.onSimulatedSample(simLat, simLon, simSpeedKmh,
                    System.currentTimeMillis(), fmtDayKey.format(new Date()));
            telemetryDirty = true;
            updateTelemetryStatsUi();
            updateRouteProgressFromCarPosition();
            mainHandler.postDelayed(this, 250L);
        }
    };

    private void toggleRouteSimulation() {
        if (simulatingRoute) {
            stopRouteSimulation();
            return;
        }
        RouteResolver.RouteData route = activeRoute;
        if (route == null || route.polyLats == null || route.polyLats.length < 2) {
            Toast.makeText(this, "Chưa có lộ trình để chạy thử", Toast.LENGTH_SHORT).show();
            return;
        }
        if (routePreviewVisible) {
            showRoutePreviewPanel(false);
        }
        simulatingRoute = true;
        simPolyIdx = 0;
        simFrac = 0.0;
        simLat = route.polyLats[0];
        simLon = route.polyLons[0];
        simBearing = RouteResolver.bearingDeg(
                route.polyLats[0], route.polyLons[0], route.polyLats[1], route.polyLons[1]);
        simSpeedKmh = 50;
        tripTracker.resetSimulationAnchor();
        tripTracker.onSimulatedSample(simLat, simLon, simSpeedKmh,
                System.currentTimeMillis(), fmtDayKey.format(new Date()));
        activeStepIndex = 0;
        hasLastTurn = false;
        lastSpokenStepIndex = -1;
        lastSpokenCloseTurn = false;
        if (bigRouteView != null) {
            bigRouteView.resetProgressIndex();
            bigRouteView.recenterOnCar();
        }
        updateSpeedUi(simSpeedKmh);
        updateMapChromeButtons();
        if (voiceNavEnabled && voiceNavigator != null) {
            String startMsg = "Bắt đầu dẫn đường.";
            int firstTurnIdx = VoiceNavigator.findNextActionableStepIndex(route.steps, 1);
            if (firstTurnIdx >= 0) {
                RouteResolver.RouteStep firstTurn = route.steps.get(firstTurnIdx);
                double leadDist = RouteResolver.distanceAlongRouteToStep(
                        firstTurn, route.polyLats, route.polyLons, 0,
                        simLat, simLon, simLat, simLon, true);
                RouteResolver.RouteStep fol = (firstTurnIdx + 1 < route.steps.size())
                        ? route.steps.get(firstTurnIdx + 1) : null;
                startMsg = "Bắt đầu dẫn đường. " + VoiceNavigator.buildDecisiveTurnPrompt(
                        firstTurn, fol, Math.max(leadDist, firstTurn.distanceMeters), false, route.destName);
                lastSpokenStepIndex = firstTurnIdx;
                lastSpokenCloseTurn = false;
                lastSpokenVoiceAtMs = android.os.SystemClock.uptimeMillis();
            }
            voiceNavigator.speakImmediate(startMsg);
        }
        mainHandler.removeCallbacks(routeSimTick);
        mainHandler.post(routeSimTick);
    }

    private void stopRouteSimulation() {
        if (!simulatingRoute) return;
        simulatingRoute = false;
        mainHandler.removeCallbacks(routeSimTick);
        tripTracker.resetSimulationAnchor();
        if (telemetryDirty) {
            tripTracker.saveToPrefs(getSharedPreferences(PREFS_NAME, MODE_PRIVATE));
            telemetryDirty = false;
        }
        updateSpeedUi(latestSpeedKmh);
        updateMapChromeButtons();
        updateRouteProgressFromCarPosition();
    }

    private void maybeSpeakTurnPrompt(int stepIdx, RouteResolver.RouteStep step, double distToStepM) {
        if (!voiceNavEnabled || step == null || voiceNavigator == null) return;
        if (!VoiceNavigator.isActionableVoiceStep(step)) return;

        RouteResolver.RouteData rt = activeRoute;
        RouteResolver.RouteStep follow = (rt != null && rt.steps != null && stepIdx + 1 < rt.steps.size())
                ? rt.steps.get(stepIdx + 1) : null;
        String destName = rt != null ? rt.destName : "";
        int alertM = (mapDisplaySettings != null ? mapDisplaySettings.turnAlertDistMeters : 50);
        boolean isArrive = "arrive".equalsIgnoreCase(step.maneuverType);
        double closeThresholdM = isArrive ? Math.max(45.0, alertM) : alertM;
        double preWarnThresholdM = isArrive ? 180.0 : 320.0;
        long nowMs = android.os.SystemClock.uptimeMillis();

        if (distToStepM <= closeThresholdM && (stepIdx != lastSpokenStepIndex || !lastSpokenCloseTurn)) {
            lastSpokenStepIndex = stepIdx;
            lastSpokenCloseTurn = true;
            lastSpokenVoiceAtMs = nowMs;
            voiceNavigator.speakImmediate(
                    VoiceNavigator.buildDecisiveTurnPrompt(step, follow, distToStepM, true, destName));
        } else if (stepIdx != lastSpokenStepIndex && distToStepM <= preWarnThresholdM
                && (nowMs - lastSpokenVoiceAtMs) >= 2800L) {
            lastSpokenStepIndex = stepIdx;
            lastSpokenCloseTurn = false;
            lastSpokenVoiceAtMs = nowMs;
            voiceNavigator.speak(
                    VoiceNavigator.buildDecisiveTurnPrompt(step, follow, distToStepM, false, destName));
        }
    }

    private void toggleBackgroundAudio() {
        backgroundAudioEnabled = !backgroundAudioEnabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_BG_AUDIO, backgroundAudioEnabled)
                .apply();
        updateBgAudioButtonUi();
        syncBackgroundAudioService(isAnyPlaying());
        refreshRemoteSnapshot();
        Toast.makeText(this, backgroundAudioEnabled
                ? "Phát nền BẬT: Nhạc giữ nguyên khi thoát app / mở app khác"
                : "Phát nền TẮT: Tự tạm dừng khi rời màn hình", Toast.LENGTH_SHORT).show();
    }

    private void updateBgAudioButtonUi() {
        if (btnBgAudio == null) return;
        btnBgAudio.setText(backgroundAudioEnabled ? "Nền: BẬT" : "Nền: TẮT");
        btnBgAudio.setTextColor(backgroundAudioEnabled ? 0xFF30D158 : 0xFFAEAEB2);
    }

    private void toggleBtParallelAudio() {
        btParallelAudioEnabled = !btParallelAudioEnabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_BT_PARALLEL_AUDIO, btParallelAudioEnabled)
                .apply();
        if (btParallelAudioEnabled) {
            releaseAudioFocusOnly();
            initSteeringWheelSessionOnly();
        } else if (isAnyPlaying()) {
            claimSteeringWheelMediaFocus();
        }
        updateBtMixButtonUi();
        syncBackgroundAudioService(isAnyPlaying());
        Toast.makeText(this, btParallelAudioEnabled
                ? "Mix Bluetooth BẬT: Nhạc + Bluetooth ĐT chạy song song & tự nhỏ mượt khi BT báo"
                : "Mix Bluetooth TẮT: Giữ tiếng độc quyền, tự dừng nếu nguồn khác chen vào",
                Toast.LENGTH_SHORT).show();
    }

    private void updateBtMixButtonUi() {
        if (btnBtMix == null) return;
        btnBtMix.setText(btParallelAudioEnabled ? "Mix BT: BẬT" : "Mix BT: TẮT");
        btnBtMix.setTextColor(btParallelAudioEnabled ? 0xFF64D2FF : 0xFFAEAEB2);
    }

    private List<RouteResolver.RouteData> resolveRoutesBlocking(
            String originQuery,
            String viaQuery,
            double destLat,
            double destLon,
            String destName,
            String destQuery) throws Exception {
        double oLat;
        double oLon;
        String oName;
        if (originQuery != null && !originQuery.trim().isEmpty()) {
            List<RouteResolver.PlaceResult> origins = routeResolver.searchPlacesBlocking(
                    originQuery.trim(), lastCarLat, lastCarLon, hasLastGpsFix);
            if (origins.isEmpty()) {
                throw new Exception("Không tìm thấy điểm đi: " + originQuery);
            }
            RouteResolver.PlaceResult o = origins.get(0);
            oLat = o.lat;
            oLon = o.lon;
            oName = o.name;
        } else {
            if (!hasLastGpsFix) {
                seedLastKnownLocation();
            }
            if (!hasLastGpsFix) {
                throw new Exception("Đầu xe chưa khóa được GPS — hãy nhập Điểm đi hoặc ra chỗ thoáng");
            }
            oLat = lastCarLat;
            oLon = lastCarLon;
            oName = "Vị trí xe";
        }

        double viaLat = Double.NaN;
        double viaLon = Double.NaN;
        String viaName = "";
        if (viaQuery != null && !viaQuery.trim().isEmpty()) {
            List<RouteResolver.PlaceResult> vias = routeResolver.searchPlacesBlocking(
                    viaQuery.trim(), oLat, oLon, true);
            if (vias.isEmpty()) {
                throw new Exception("Không tìm thấy điểm đi qua: " + viaQuery);
            }
            RouteResolver.PlaceResult v = vias.get(0);
            viaLat = v.lat;
            viaLon = v.lon;
            viaName = v.name;
        }

        double dLat = destLat;
        double dLon = destLon;
        String dName = destName != null ? destName : "";
        if (Double.isNaN(dLat) || Double.isNaN(dLon)) {
            if (destQuery == null || destQuery.trim().isEmpty()) {
                throw new Exception("Chưa có điểm đến hợp lệ");
            }
            List<RouteResolver.PlaceResult> dests = routeResolver.searchPlacesBlocking(
                    destQuery.trim(), oLat, oLon, true);
            if (dests.isEmpty()) {
                throw new Exception("Không tìm thấy điểm đến");
            }
            RouteResolver.PlaceResult d = dests.get(0);
            dLat = d.lat;
            dLon = d.lon;
            if (dName.isEmpty()) dName = d.name;
        }
        if (dName.isEmpty()) dName = String.format(Locale.US, "%.4f, %.4f", dLat, dLon);

        return routeResolver.computeRoutesBlocking(
                oLat, oLon, oName, viaLat, viaLon, viaName, dLat, dLon, dName);
    }

    private String buildRouteResponseJson(List<RouteResolver.RouteData> routes, int selIdx) throws Exception {
        RouteResolver.RouteData route = routes.get(selIdx);
        String summary = RouteResolver.formatDistance(route.totalDistanceMeters)
                + " • " + RouteResolver.formatEta(route.totalDurationSec);

        JSONArray routesArr = new JSONArray();
        for (int i = 0; i < routes.size(); i++) {
            RouteResolver.RouteData rt = routes.get(i);
            JSONObject ro = new JSONObject();
            ro.put("index", i);
            ro.put("active", i == selIdx);
            ro.put("summary", RouteResolver.formatDistance(rt.totalDistanceMeters)
                    + " • " + RouteResolver.formatEta(rt.totalDurationSec));
            ro.put("roads", rt.roadSummary);
            routesArr.put(ro);
        }

        JSONArray stepsArr = new JSONArray();
        for (RouteResolver.RouteStep st : route.steps) {
            JSONObject so = new JSONObject();
            so.put("arrow", RouteResolver.maneuverArrow(st.maneuverType, st.modifier));
            so.put("text", st.instructionVi);
            so.put("dist", RouteResolver.formatDistance(st.distanceMeters));
            stepsArr.put(so);
        }

        JSONObject res = new JSONObject();
        res.put("ok", true);
        res.put("dest", route.destName);
        res.put("selectedIndex", selIdx);
        res.put("summary", summary);
        res.put("routes", routesArr);
        res.put("steps", stepsArr);
        return res.toString();
    }

    private void applyRoutesOnMainThread(List<RouteResolver.RouteData> routes, int selIdx) {
        applyRoutesOnMainThread(routes, selIdx, false, false);
    }

    private void applyRoutesOnMainThread(List<RouteResolver.RouteData> routes, int selIdx, boolean isReroute) {
        applyRoutesOnMainThread(routes, selIdx, isReroute, false);
    }

    private void applyRoutesOnMainThread(
            List<RouteResolver.RouteData> routes, int selIdx, boolean isReroute, boolean showPreview) {
        if (routes == null || routes.isEmpty()) return;
        int idx = Math.max(0, Math.min(routes.size() - 1, selIdx));
        selectedRouteIndex = idx;
        RouteResolver.RouteData route = routes.get(idx);
        activeRoute = route;
        activeStepIndex = 0;
        if (!isReroute) {
            routeSessionGen++;
            rerouteInProgress = false;
            viaStopCompleted = false;
            boolean atOrigin = "Vị trí xe".equals(route.originName)
                    || (hasLastGpsFix && RouteResolver.distanceMeters(lastCarLat, lastCarLon, route.originLat, route.originLon) <= 120.0);
            resetOffRouteTracking(atOrigin || !hasLastGpsFix);
        } else {
            resetOffRouteTracking(true);
        }

        if (!isReroute && layoutRemoteSheet != null && layoutRemoteSheet.getVisibility() == View.VISIBLE) {
            hideRemoteSheet();
        }
        if (layoutHudNavCenter != null) layoutHudNavCenter.setVisibility(View.VISIBLE);
        if (btnCancelRouteInMap != null) btnCancelRouteInMap.setVisibility(View.VISIBLE);
        if (bigRouteView != null) {
            bigRouteView.setRoutePreviewMode(!isReroute && showPreview);
            bigRouteView.setRoutes(routes, idx);
        }

        boolean multi = routes.size() > 1;
        if (btnSwitchRoute != null) {
            btnSwitchRoute.setVisibility(multi ? View.VISIBLE : View.GONE);
            btnSwitchRoute.setText("Tuyến " + (idx + 1) + "/" + routes.size());
        }
        if (btnMiniSwitchRoute != null) {
            btnMiniSwitchRoute.setVisibility(multi ? View.VISIBLE : View.GONE);
            btnMiniSwitchRoute.setText((idx + 1) + "/" + routes.size());
        }

        stopRouteSimulation();
        lastSpokenStepIndex = -1;
        lastSpokenCloseTurn = false;
        if (btnSimulateRoute != null) {
            btnSimulateRoute.setVisibility(View.VISIBLE);
        }
        updateRouteProgressFromCarPosition();
        refreshRemoteSnapshot();
        if (voiceNavigator != null) {
            voiceNavigator.prefetchRoutePrompts(route);
        }
        if (!isReroute && showPreview) {
            showRoutePreviewPanel(true);
        } else if (!isReroute) {
            showRoutePreviewPanel(false);
        }
        if (isReroute) {
            if (voiceNavEnabled && voiceNavigator != null) {
                String msg = "Đã chuyển lộ trình mới.";
                int firstTurnIdx = VoiceNavigator.findNextActionableStepIndex(route.steps, 1);
                if (firstTurnIdx >= 0) {
                    RouteResolver.RouteStep nxt = route.steps.get(firstTurnIdx);
                    double dist = RouteResolver.distanceAlongRouteToStep(
                            nxt, route.polyLats, route.polyLons, 0,
                            lastCarLat, lastCarLon, lastCarLat, lastCarLon, true);
                    RouteResolver.RouteStep fol = (firstTurnIdx + 1 < route.steps.size())
                            ? route.steps.get(firstTurnIdx + 1) : null;
                    msg += " " + VoiceNavigator.buildDecisiveTurnPrompt(
                            nxt, fol, Math.max(dist, nxt.distanceMeters), dist <= 50.0, route.destName);
                    lastSpokenStepIndex = firstTurnIdx;
                    lastSpokenCloseTurn = (dist <= 50.0);
                    lastSpokenVoiceAtMs = android.os.SystemClock.uptimeMillis();
                }
                voiceNavigator.speak(msg);
            }
            Toast.makeText(this,
                    "Đã đổi hướng mới • " + RouteResolver.formatDistance(route.totalDistanceMeters),
                    Toast.LENGTH_SHORT).show();
        } else {
            String bestTag = (idx == 0 && routes.size() > 1) ? " (Tối ưu)" : "";
            Toast.makeText(this,
                    "Tuyến " + (idx + 1) + bestTag + " • "
                            + RouteResolver.formatDistance(route.totalDistanceMeters)
                            + ": " + route.destName,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showRouteSelectDialog() {
        final List<RouteResolver.RouteData> routes = candidateRoutes;
        if (routes == null || routes.isEmpty()) {
            Toast.makeText(this, "Chưa có tuyến đường để so sánh", Toast.LENGTH_SHORT).show();
            return;
        }
        setRouteExpanded(true);
        showRoutePreviewPanel(true);
    }

    private void selectPreviewRouteCandidate(int index) {
        final List<RouteResolver.RouteData> routes = candidateRoutes;
        if (routes == null || routes.isEmpty()) return;
        int safeIdx = Math.max(0, Math.min(routes.size() - 1, index));
        applyRoutesOnMainThread(routes, safeIdx, false, true);
    }

    private void startNavigationFromPreview() {
        showRoutePreviewPanel(false);
        if (bigRouteView != null) {
            bigRouteView.setRoutePreviewMode(false);
            bigRouteView.recenterOnCar();
        }
        updateMapChromeButtons();
        updateRouteProgressFromCarPosition();
        RouteResolver.RouteData route = activeRoute;
        if (voiceNavEnabled && voiceNavigator != null && route != null) {
            String msg = "Bắt đầu dẫn đường.";
            int firstTurnIdx = VoiceNavigator.findNextActionableStepIndex(route.steps, 1);
            if (firstTurnIdx >= 0) {
                RouteResolver.RouteStep firstTurn = route.steps.get(firstTurnIdx);
                RouteResolver.RouteStep fol = (firstTurnIdx + 1 < route.steps.size())
                        ? route.steps.get(firstTurnIdx + 1) : null;
                double d = RouteResolver.distanceAlongRouteToStep(
                        firstTurn, route.polyLats, route.polyLons, 0,
                        lastCarLat, lastCarLon, lastCarLat, lastCarLon, hasLastGpsFix);
                if (d <= 0.0) d = firstTurn.distanceMeters;
                msg = "Bắt đầu dẫn đường. " + VoiceNavigator.buildDecisiveTurnPrompt(
                        firstTurn, fol, d, d <= 50.0, route.destName);
                lastSpokenStepIndex = firstTurnIdx;
                lastSpokenCloseTurn = (d <= 50.0);
                lastSpokenVoiceAtMs = android.os.SystemClock.uptimeMillis();
            }
            voiceNavigator.speakImmediate(msg);
        }
    }

    private void syncMapSpeedGaugeLayout(boolean gaugeEnabled) {
        if (mapSpeedSignGauge == null) return;
        ViewGroup.LayoutParams rawLp = mapSpeedSignGauge.getLayoutParams();
        if (rawLp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) rawLp;
            int targetLeft = CarPlayIcons.dp(this, routePreviewVisible ? 282 : 228);
            if (mlp.leftMargin != targetLeft) {
                mlp.leftMargin = targetLeft;
                mapSpeedSignGauge.setLayoutParams(mlp);
            }
        }
        mapSpeedSignGauge.setVisibility(gaugeEnabled ? View.VISIBLE : View.GONE);
    }

    private void showRoutePreviewPanel(boolean show) {
        routePreviewVisible = show && activeRoute != null;
        if (layoutMapRoutePickerPanel != null) {
            layoutMapRoutePickerPanel.setVisibility(routePreviewVisible ? View.VISIBLE : View.GONE);
        }
        if (bigRouteView != null) {
            bigRouteView.setRoutePreviewMode(routePreviewVisible);
        }
        syncMapSpeedGaugeLayout(inAppSpeedBubbleEnabled);
        if (routePreviewVisible) {
            if (layoutMapTopBanner != null) layoutMapTopBanner.setVisibility(View.GONE);
            if (layoutMapThenPill != null) layoutMapThenPill.setVisibility(View.GONE);
            if (layoutMapBottomCard != null) layoutMapBottomCard.setVisibility(View.GONE);
            if (layoutMapCurrentRoad != null) layoutMapCurrentRoad.setVisibility(View.GONE);
            if (layoutMapTypePopover != null) layoutMapTypePopover.setVisibility(View.GONE);
            if (layoutMapSearchResults != null) layoutMapSearchResults.setVisibility(View.GONE);
            renderRoutePickerPanel();
        } else {
            if (layoutMapTopBanner != null) layoutMapTopBanner.setVisibility(View.VISIBLE);
            if (layoutMapBottomCard != null) layoutMapBottomCard.setVisibility(View.VISIBLE);
            if (layoutMapCurrentRoad != null) layoutMapCurrentRoad.setVisibility(View.VISIBLE);
        }
    }

    private void renderRoutePickerPanel() {
        List<RouteResolver.RouteData> routes = candidateRoutes;
        if (routes == null || routes.isEmpty()) return;
        int selIdx = Math.max(0, Math.min(routes.size() - 1, selectedRouteIndex));
        RouteResolver.RouteData sel = routes.get(selIdx);

        if (txtPickerOrigin != null) {
            String orig = (sel.originName != null && !sel.originName.isEmpty()) ? sel.originName : "Vị trí của tôi";
            txtPickerOrigin.setText("●  " + orig);
        }
        if (txtPickerDest != null) {
            String dst = (sel.destName != null && !sel.destName.isEmpty()) ? sel.destName : "Điểm đến";
            txtPickerDest.setText("◎  " + dst);
        }
        if (txtPickerRouteCount != null) {
            txtPickerRouteCount.setText(routes.size() + " tuyến gợi ý");
        }
        if (txtPickerOverviewDist != null) {
            txtPickerOverviewDist.setText(RouteResolver.formatDistance(sel.totalDistanceMeters));
        }
        if (txtPickerOverviewTime != null) {
            long etaMs = System.currentTimeMillis() + Math.max(60L, Math.round(sel.totalDurationSec)) * 1000L;
            txtPickerOverviewTime.setText(RouteResolver.formatEta(sel.totalDurationSec) + " • " + fmtClock.format(new Date(etaMs)));
        }
        if (txtPickerOverviewRoads != null) {
            String sum = (sel.roadSummary != null && !sel.roadSummary.isEmpty()) ? sel.roadSummary : "Lộ trình đề xuất";
            txtPickerOverviewRoads.setText("Qua: " + sum);
        }

        if (containerPickerRouteCards == null) return;
        containerPickerRouteCards.removeAllViews();
        int cardW = CarPlayIcons.dp(this, 136);
        int padH = CarPlayIcons.dp(this, 8);
        int padV = CarPlayIcons.dp(this, 6);
        int gap = CarPlayIcons.dp(this, 6);
        View selectedCardView = null;

        for (int i = 0; i < routes.size(); i++) {
            final int routeIdx = i;
            RouteResolver.RouteData rt = routes.get(i);
            boolean isSelected = (i == selIdx);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(padH, padV, padH, padV);
            card.setBackgroundResource(isSelected
                    ? R.drawable.bg_route_card_selected
                    : R.drawable.bg_route_card_unselected);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    cardW, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < routes.size() - 1) lp.rightMargin = gap;
            card.setLayoutParams(lp);
            if (isSelected) selectedCardView = card;

            TextView tvRoads = new TextView(this);
            String title = (rt.roadSummary != null && !rt.roadSummary.isEmpty())
                    ? rt.roadSummary : ("Tuyến đường " + (i + 1));
            tvRoads.setText((i == 0 ? "★ " : "") + title);
            tvRoads.setTextColor(isSelected ? 0xFFFFFFFF : 0xFFE2E8F0);
            tvRoads.setTextSize(10.2f);
            tvRoads.setTypeface(null, android.graphics.Typeface.BOLD);
            tvRoads.setMaxLines(2);
            tvRoads.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(tvRoads);

            TextView tvMeta = new TextView(this);
            tvMeta.setText(RouteResolver.formatDistance(rt.totalDistanceMeters)
                    + " • " + RouteResolver.formatEta(rt.totalDurationSec));
            tvMeta.setTextColor(isSelected ? 0xFF93C5FD : 0xFF94A3B8);
            tvMeta.setTextSize(9.5f);
            LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            metaLp.topMargin = CarPlayIcons.dp(this, 3);
            tvMeta.setLayoutParams(metaLp);
            card.addView(tvMeta);

            card.setOnClickListener(v -> selectPreviewRouteCandidate(routeIdx));
            containerPickerRouteCards.addView(card);
        }
        final View targetCard = selectedCardView;
        if (targetCard != null && containerPickerRouteCards.getParent() instanceof HorizontalScrollView) {
            final HorizontalScrollView hsv = (HorizontalScrollView) containerPickerRouteCards.getParent();
            hsv.post(() -> {
                int x = Math.max(0, targetCard.getLeft() - CarPlayIcons.dp(MainActivity.this, 8));
                hsv.smoothScrollTo(x, 0);
            });
        }
    }

    private static JSONObject placeToJson(RouteResolver.PlaceResult p) {
        JSONObject o = new JSONObject();
        try {
            o.put("name", p.name != null ? p.name : "");
            o.put("subtitle", p.subtitle != null ? p.subtitle : "");
            o.put("sub", p.subtitle != null ? p.subtitle : "");
            o.put("lat", p.lat);
            o.put("lon", p.lon);
        } catch (Exception ignored) {
        }
        return o;
    }

    private RouteResolver.PlaceResult parsePlaceJson(JSONObject o, String defaultSub) {
        if (o == null) return null;
        String name = o.optString("name", "").trim();
        String sub = o.optString("subtitle", "").trim();
        if (sub.isEmpty()) sub = o.optString("sub", "").trim();
        double lat = o.optDouble("lat", Double.NaN);
        double lon = o.optDouble("lon", Double.NaN);
        if (name.isEmpty() || Double.isNaN(lat) || Double.isNaN(lon)) return null;
        return new RouteResolver.PlaceResult(name, sub.isEmpty() ? defaultSub : sub, lat, lon);
    }

    private RouteResolver.PlaceResult loadSavedPresetPlace(String key) {
        try {
            String raw = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(key, "");
            if (raw == null || raw.trim().isEmpty()) return null;
            return parsePlaceJson(new JSONObject(raw), "");
        } catch (Exception ignored) {
            return null;
        }
    }

    private void savePresetPlace(String key, RouteResolver.PlaceResult place) {
        try {
            SharedPreferences.Editor ed = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
            if (place == null || place.name == null || place.name.trim().isEmpty()) {
                ed.remove(key);
            } else {
                ed.putString(key, placeToJson(place).toString());
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }

    private List<RouteResolver.PlaceResult> loadRecentDestPlaces() {
        List<RouteResolver.PlaceResult> out = new ArrayList<>();
        try {
            String raw = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(KEY_RECENT_DESTS, "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < 8; i++) {
                RouteResolver.PlaceResult parsed = parsePlaceJson(arr.optJSONObject(i), "Đã tìm gần đây");
                if (parsed != null) out.add(parsed);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveRecentDestPlace(RouteResolver.PlaceResult place) {
        if (place == null || place.name == null || place.name.trim().isEmpty()) return;
        if (Double.isNaN(place.lat) || Double.isNaN(place.lon)) return;
        try {
            List<RouteResolver.PlaceResult> existing = loadRecentDestPlaces();
            JSONArray next = new JSONArray();
            next.put(placeToJson(new RouteResolver.PlaceResult(
                    place.name.trim(), place.subtitle != null ? place.subtitle : "", place.lat, place.lon)));
            String targetName = place.name.trim().toLowerCase(Locale.ROOT);
            for (RouteResolver.PlaceResult old : existing) {
                if (next.length() >= 8) break;
                if (old.name.trim().toLowerCase(Locale.ROOT).equals(targetName)) continue;
                if (RouteResolver.distanceMeters(place.lat, place.lon, old.lat, old.lon) < 250.0) continue;
                next.put(placeToJson(old));
            }
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_RECENT_DESTS, next.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private String buildRoutePresetsJson() {
        JSONObject root = new JSONObject();
        try {
            root.put("ok", true);
            RouteResolver.PlaceResult home = loadSavedPresetPlace(KEY_SAVED_HOME_PLACE);
            RouteResolver.PlaceResult work = loadSavedPresetPlace(KEY_SAVED_WORK_PLACE);
            root.put("home", home != null ? placeToJson(home) : JSONObject.NULL);
            root.put("work", work != null ? placeToJson(work) : JSONObject.NULL);
            JSONArray recArr = new JSONArray();
            for (RouteResolver.PlaceResult p : loadRecentDestPlaces()) {
                recArr.put(placeToJson(p));
            }
            root.put("recent", recArr);
            JSONArray sugArr = new JSONArray();
            List<RouteResolver.PlaceResult> hubs = RouteResolver.getSuggestedQuickPlaces(
                    lastCarLat, lastCarLon, hasLastGpsFix);
            for (int i = 0; i < hubs.size() && i < 8; i++) {
                sugArr.put(placeToJson(hubs.get(i)));
            }
            root.put("suggested", sugArr);
        } catch (Exception ignored) {
        }
        return root.toString();
    }

    private void launchCarRouteToTarget(
            final String origQ,
            final String viaQ,
            final double destLat,
            final double destLon,
            final String destName,
            final String destQuery) {
        if (txtBigTurn != null) txtBigTurn.setText("Đang tìm đường ngắn nhất...");
        routeSessionGen++;
        rerouteInProgress = false;
        new Thread(() -> {
            try {
                final List<RouteResolver.RouteData> routes = resolveRoutesBlocking(
                        origQ, viaQ, destLat, destLon, destName, destQuery);
                candidateRoutes = routes;
                selectedRouteIndex = 0;
                mainHandler.post(() -> {
                    if (isFinishing()) return;
                    if (!routes.isEmpty()) {
                        RouteResolver.RouteData best = routes.get(0);
                        saveRecentDestPlace(new RouteResolver.PlaceResult(
                                best.destName,
                                best.roadSummary != null && !best.roadSummary.isEmpty()
                                        ? best.roadSummary
                                        : "Điểm đến gần đây",
                                best.destLat,
                                best.destLon));
                    }
                    applyRoutesOnMainThread(routes, 0, false, true);
                    setRouteExpanded(true);
                });
            } catch (final Exception e) {
                mainHandler.post(() -> {
                    if (isFinishing()) return;
                    String msg = e.getMessage() != null ? e.getMessage() : "Không tìm được đường";
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                    if (txtBigTurn != null && activeRoute == null) {
                        txtBigTurn.setText("🗺 Bản đồ CarPlay Dark");
                    }
                });
            }
        }).start();
    }

    private static final int ROUTE_GLYPH_BACK = 0;
    private static final int ROUTE_GLYPH_SWAP = 1;
    private static final int ROUTE_GLYPH_HOME = 2;
    private static final int ROUTE_GLYPH_WORK = 3;
    private static final int ROUTE_GLYPH_MORE = 4;
    private static final int ROUTE_GLYPH_CLOCK = 5;
    private static final int ROUTE_GLYPH_PIN = 6;
    private static final int ROUTE_GLYPH_EDIT = 7;

    private static final class RouteSuggestItem {
        final RouteResolver.PlaceResult place;
        final boolean recent;

        RouteSuggestItem(RouteResolver.PlaceResult place, boolean recent) {
            this.place = place;
            this.recent = recent;
        }
    }

    private Drawable createRouteGlyphDrawable(final int kind, final int color, int sizeDp) {
        final int px = CarPlayIcons.dp(this, sizeDp);
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas c) {
                int w = getBounds().width() > 0 ? getBounds().width() : px;
                int h = getBounds().height() > 0 ? getBounds().height() : px;
                float cx = w * 0.5f;
                float cy = h * 0.5f;
                float s = Math.min(w, h) * 0.42f;
                paint.setColor(color);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);

                if (kind == ROUTE_GLYPH_BACK) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(2f, s * 0.28f));
                    Path p = new Path();
                    p.moveTo(cx + s * 0.35f, cy - s * 0.72f);
                    p.lineTo(cx - s * 0.42f, cy);
                    p.lineTo(cx + s * 0.35f, cy + s * 0.72f);
                    c.drawPath(p, paint);
                } else if (kind == ROUTE_GLYPH_SWAP) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1.8f, s * 0.24f));
                    float lx = cx - s * 0.36f;
                    float rx = cx + s * 0.36f;
                    c.drawLine(lx, cy + s * 0.65f, lx, cy - s * 0.65f, paint);
                    c.drawLine(lx - s * 0.28f, cy - s * 0.32f, lx, cy - s * 0.68f, paint);
                    c.drawLine(lx + s * 0.28f, cy - s * 0.32f, lx, cy - s * 0.68f, paint);
                    c.drawLine(rx, cy - s * 0.65f, rx, cy + s * 0.65f, paint);
                    c.drawLine(rx - s * 0.28f, cy + s * 0.32f, rx, cy + s * 0.68f, paint);
                    c.drawLine(rx + s * 0.28f, cy + s * 0.32f, rx, cy + s * 0.68f, paint);
                } else if (kind == ROUTE_GLYPH_HOME) {
                    paint.setStyle(Paint.Style.FILL_AND_STROKE);
                    paint.setStrokeWidth(Math.max(1.5f, s * 0.16f));
                    Path p = new Path();
                    p.moveTo(cx, cy - s * 0.78f);
                    p.lineTo(cx - s * 0.78f, cy - s * 0.05f);
                    p.lineTo(cx - s * 0.56f, cy - s * 0.05f);
                    p.lineTo(cx - s * 0.56f, cy + s * 0.72f);
                    p.lineTo(cx - s * 0.18f, cy + s * 0.72f);
                    p.lineTo(cx - s * 0.18f, cy + s * 0.22f);
                    p.lineTo(cx + s * 0.18f, cy + s * 0.22f);
                    p.lineTo(cx + s * 0.18f, cy + s * 0.72f);
                    p.lineTo(cx + s * 0.56f, cy + s * 0.72f);
                    p.lineTo(cx + s * 0.56f, cy - s * 0.05f);
                    p.lineTo(cx + s * 0.78f, cy - s * 0.05f);
                    p.close();
                    c.drawPath(p, paint);
                } else if (kind == ROUTE_GLYPH_WORK) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1.8f, s * 0.22f));
                    c.drawRect(cx - s * 0.72f, cy - s * 0.35f, cx + s * 0.72f, cy + s * 0.62f, paint);
                    c.drawRect(cx - s * 0.32f, cy - s * 0.68f, cx + s * 0.32f, cy - s * 0.35f, paint);
                    c.drawLine(cx - s * 0.70f, cy + s * 0.08f, cx + s * 0.70f, cy + s * 0.08f, paint);
                } else if (kind == ROUTE_GLYPH_MORE) {
                    paint.setStyle(Paint.Style.FILL);
                    float r = Math.max(1.5f, s * 0.20f);
                    c.drawCircle(cx - s * 0.56f, cy, r, paint);
                    c.drawCircle(cx, cy, r, paint);
                    c.drawCircle(cx + s * 0.56f, cy, r, paint);
                } else if (kind == ROUTE_GLYPH_CLOCK) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1.6f, s * 0.22f));
                    c.drawCircle(cx, cy, s * 0.78f, paint);
                    c.drawLine(cx, cy, cx, cy - s * 0.42f, paint);
                    c.drawLine(cx, cy, cx + s * 0.34f, cy + s * 0.20f, paint);
                } else if (kind == ROUTE_GLYPH_PIN) {
                    paint.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, cy - s * 0.18f, s * 0.58f, paint);
                    Path tip = new Path();
                    tip.moveTo(cx - s * 0.48f, cy);
                    tip.lineTo(cx, cy + s * 0.85f);
                    tip.lineTo(cx + s * 0.48f, cy);
                    tip.close();
                    c.drawPath(tip, paint);
                    paint.setColor(0xFF141926);
                    c.drawCircle(cx, cy - s * 0.18f, s * 0.22f, paint);
                } else {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1.5f, s * 0.22f));
                    c.drawLine(cx - s * 0.55f, cy + s * 0.55f, cx + s * 0.45f, cy - s * 0.45f, paint);
                    c.drawLine(cx - s * 0.55f, cy + s * 0.55f, cx - s * 0.18f, cy + s * 0.50f, paint);
                }
            }

            @Override
            public void setAlpha(int alpha) {
                paint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(ColorFilter cf) {
                paint.setColorFilter(cf);
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }

            @Override
            public int getIntrinsicWidth() {
                return px;
            }

            @Override
            public int getIntrinsicHeight() {
                return px;
            }
        };
    }

    private LinearLayout makeRoutePresetSlot(
            int iconKind,
            int iconTint,
            int iconBgColor,
            String title,
            TextView[] outSub,
            ImageView[] outEdit) {
        LinearLayout slot = new LinearLayout(this);
        slot.setOrientation(LinearLayout.HORIZONTAL);
        slot.setGravity(Gravity.CENTER_VERTICAL);
        slot.setPadding(CarPlayIcons.dp(this, 8), CarPlayIcons.dp(this, 7),
                CarPlayIcons.dp(this, 6), CarPlayIcons.dp(this, 7));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(0xFF192030);
        sbg.setCornerRadius(CarPlayIcons.dp(this, 11));
        sbg.setStroke(CarPlayIcons.dp(this, 1), 0x26FFFFFF);
        slot.setBackgroundDrawable(sbg);

        FrameLayout icoWrap = new FrameLayout(this);
        GradientDrawable cbg = new GradientDrawable();
        cbg.setShape(GradientDrawable.OVAL);
        cbg.setColor(iconBgColor);
        icoWrap.setBackgroundDrawable(cbg);
        int icoSize = CarPlayIcons.dp(this, 28);
        LinearLayout.LayoutParams icoLp = new LinearLayout.LayoutParams(icoSize, icoSize);
        icoWrap.setLayoutParams(icoLp);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(createRouteGlyphDrawable(iconKind, iconTint, 16));
        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(
                CarPlayIcons.dp(this, 16), CarPlayIcons.dp(this, 16), Gravity.CENTER);
        icoWrap.addView(iv, ivLp);
        slot.addView(icoWrap);

        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams txtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        txtLp.leftMargin = CarPlayIcons.dp(this, 7);
        txtCol.setLayoutParams(txtLp);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(12f);
        tvTitle.setTypeface(tvTitle.getTypeface(), android.graphics.Typeface.BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txtCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText("Đặt địa điểm");
        tvSub.setTextColor(0xFF8E99AD);
        tvSub.setTextSize(10.5f);
        tvSub.setSingleLine(true);
        tvSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txtCol.addView(tvSub);
        if (outSub != null && outSub.length > 0) outSub[0] = tvSub;
        slot.addView(txtCol);

        if (outEdit != null && outEdit.length > 0) {
            ImageView ed = new ImageView(this);
            ed.setImageDrawable(createRouteGlyphDrawable(ROUTE_GLYPH_EDIT, 0xFF98A2B3, 13));
            ed.setPadding(CarPlayIcons.dp(this, 5), CarPlayIcons.dp(this, 5),
                    CarPlayIcons.dp(this, 5), CarPlayIcons.dp(this, 5));
            ed.setVisibility(View.GONE);
            outEdit[0] = ed;
            slot.addView(ed);
        }
        return slot;
    }

    private void showCarRoutePlannerDialog() {
        if (isFinishing()) return;
        int pad = CarPlayIcons.dp(this, 12);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF121622);
        bg.setCornerRadius(CarPlayIcons.dp(this, 16));
        bg.setStroke(CarPlayIcons.dp(this, 1), 0x33FFFFFF);
        root.setBackgroundDrawable(bg);

        // Top Google-Maps Location Card (< | blue dot : red pin | Origin + Dest | Swap)
        LinearLayout topCard = new LinearLayout(this);
        topCard.setOrientation(LinearLayout.HORIZONTAL);
        topCard.setGravity(Gravity.CENTER_VERTICAL);
        topCard.setPadding(CarPlayIcons.dp(this, 8), CarPlayIcons.dp(this, 8),
                CarPlayIcons.dp(this, 8), CarPlayIcons.dp(this, 8));
        GradientDrawable topBg = new GradientDrawable();
        topBg.setColor(0xFF181F2F);
        topBg.setCornerRadius(CarPlayIcons.dp(this, 14));
        topBg.setStroke(CarPlayIcons.dp(this, 1), 0x26FFFFFF);
        topCard.setBackgroundDrawable(topBg);
        root.addView(topCard);

        ImageView btnBack = new ImageView(this);
        GradientDrawable backBg = new GradientDrawable();
        backBg.setShape(GradientDrawable.OVAL);
        backBg.setColor(0xFF232B3E);
        btnBack.setBackgroundDrawable(backBg);
        btnBack.setScaleType(ImageView.ScaleType.CENTER);
        btnBack.setImageDrawable(createRouteGlyphDrawable(ROUTE_GLYPH_BACK, 0xFFFFFFFF, 16));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 34), CarPlayIcons.dp(this, 34));
        btnBack.setLayoutParams(backLp);
        topCard.addView(btnBack);

        LinearLayout trackCol = new LinearLayout(this);
        trackCol.setOrientation(LinearLayout.VERTICAL);
        trackCol.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 22), ViewGroup.LayoutParams.WRAP_CONTENT);
        trackLp.leftMargin = CarPlayIcons.dp(this, 4);
        trackCol.setLayoutParams(trackLp);

        View blueDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(0xFF1A73E8);
        dotBg.setStroke(CarPlayIcons.dp(this, 2), 0xFFFFFFFF);
        blueDot.setBackgroundDrawable(dotBg);
        trackCol.addView(blueDot, new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 11), CarPlayIcons.dp(this, 11)));

        TextView tvDots = new TextView(this);
        tvDots.setText("⋮");
        tvDots.setTextColor(0xFF8E8E93);
        tvDots.setTextSize(11f);
        tvDots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dotsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dotsLp.topMargin = CarPlayIcons.dp(this, 3);
        dotsLp.bottomMargin = CarPlayIcons.dp(this, 3);
        trackCol.addView(tvDots, dotsLp);

        ImageView pinMarker = new ImageView(this);
        pinMarker.setImageDrawable(createRouteGlyphDrawable(ROUTE_GLYPH_PIN, 0xFFFF453A, 15));
        trackCol.addView(pinMarker, new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 15), CarPlayIcons.dp(this, 15)));
        topCard.addView(trackCol);

        LinearLayout inputCol = new LinearLayout(this);
        inputCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams inputColLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        inputColLp.leftMargin = CarPlayIcons.dp(this, 4);
        inputColLp.rightMargin = CarPlayIcons.dp(this, 6);
        inputCol.setLayoutParams(inputColLp);

        final EditText edOrigin = makeDarkDialogInput("Vị trí của bạn (GPS xe)");
        ((LinearLayout.LayoutParams) edOrigin.getLayoutParams()).topMargin = 0;
        final EditText edDest = makeDarkDialogInput("Chọn điểm đến › (gõ không dấu...)");
        edDest.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        inputCol.addView(edOrigin);
        inputCol.addView(edDest);
        topCard.addView(inputCol);

        ImageView btnSwap = new ImageView(this);
        GradientDrawable swapBg = new GradientDrawable();
        swapBg.setShape(GradientDrawable.OVAL);
        swapBg.setColor(0xFF232B3E);
        swapBg.setStroke(CarPlayIcons.dp(this, 1), 0x33FFFFFF);
        btnSwap.setBackgroundDrawable(swapBg);
        btnSwap.setScaleType(ImageView.ScaleType.CENTER);
        btnSwap.setImageDrawable(createRouteGlyphDrawable(ROUTE_GLYPH_SWAP, 0xFFE5E5EA, 17));
        btnSwap.setLayoutParams(new LinearLayout.LayoutParams(
                CarPlayIcons.dp(this, 36), CarPlayIcons.dp(this, 36)));
        topCard.addView(btnSwap);

        // Saved Places Row (Nhà riêng | Nơi làm việc | Điểm qua)
        LinearLayout savedBar = new LinearLayout(this);
        savedBar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = CarPlayIcons.dp(this, 8);
        savedBar.setLayoutParams(sbLp);

        final TextView[] tvHomeSubRef = new TextView[1];
        final ImageView[] btnHomeEditRef = new ImageView[1];
        final LinearLayout slotHome = makeRoutePresetSlot(
                ROUTE_GLYPH_HOME, 0xFF64D2FF, 0x260A84FF, "Nhà riêng", tvHomeSubRef, btnHomeEditRef);
        LinearLayout.LayoutParams s1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        s1Lp.rightMargin = CarPlayIcons.dp(this, 5);
        slotHome.setLayoutParams(s1Lp);

        final TextView[] tvWorkSubRef = new TextView[1];
        final ImageView[] btnWorkEditRef = new ImageView[1];
        final LinearLayout slotWork = makeRoutePresetSlot(
                ROUTE_GLYPH_WORK, 0xFF30D158, 0x2630D158, "Nơi làm việc", tvWorkSubRef, btnWorkEditRef);
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        s2Lp.rightMargin = CarPlayIcons.dp(this, 5);
        slotWork.setLayoutParams(s2Lp);

        final TextView[] tvViaSubRef = new TextView[1];
        final LinearLayout slotVia = makeRoutePresetSlot(
                ROUTE_GLYPH_MORE, 0xFFD1D5DB, 0x26FFFFFF, "Điểm qua", tvViaSubRef, null);
        tvViaSubRef[0].setText("Thêm đường");
        LinearLayout.LayoutParams s3Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);
        slotVia.setLayoutParams(s3Lp);

        savedBar.addView(slotHome);
        savedBar.addView(slotWork);
        savedBar.addView(slotVia);
        root.addView(savedBar);

        final EditText edVia = makeDarkDialogInput("Điểm muốn đi qua / Cầu / Đường (tùy chọn)");
        edVia.setVisibility(View.GONE);
        root.addView(edVia);

        // Build unified initial "Gần đây" + fallback hubs list
        final List<RouteSuggestItem> initialItems = new ArrayList<>();
        List<RouteResolver.PlaceResult> recentPlaces = loadRecentDestPlaces();
        for (RouteResolver.PlaceResult rp : recentPlaces) {
            initialItems.add(new RouteSuggestItem(rp, true));
        }
        List<RouteResolver.PlaceResult> quickPlaces = RouteResolver.getSuggestedQuickPlaces(
                lastCarLat, lastCarLon, hasLastGpsFix);
        for (RouteResolver.PlaceResult qp : quickPlaces) {
            boolean dup = false;
            for (RouteSuggestItem ex : initialItems) {
                if (RouteResolver.distanceMeters(ex.place.lat, ex.place.lon, qp.lat, qp.lon) < 300.0) {
                    dup = true;
                    break;
                }
            }
            if (!dup) initialItems.add(new RouteSuggestItem(qp, false));
            if (initialItems.size() >= 12) break;
        }

        // Divider + "Gần đây" header
        View divider = new View(this);
        divider.setBackgroundColor(0x1FFFFFFF);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, CarPlayIcons.dp(this, 1));
        divLp.topMargin = CarPlayIcons.dp(this, 8);
        root.addView(divider, divLp);

        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hdrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hdrLp.topMargin = CarPlayIcons.dp(this, 6);
        hdrLp.bottomMargin = CarPlayIcons.dp(this, 4);
        hdrRow.setLayoutParams(hdrLp);

        final TextView tvSuggestHint = new TextView(this);
        tvSuggestHint.setText(recentPlaces.isEmpty() ? "Gợi ý điểm đến" : "Gần đây");
        tvSuggestHint.setTextColor(0xFFFFFFFF);
        tvSuggestHint.setTextSize(12.5f);
        tvSuggestHint.setTypeface(tvSuggestHint.getTypeface(), android.graphics.Typeface.BOLD);
        tvSuggestHint.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdrRow.addView(tvSuggestHint);

        final TextView btnCancelAssign = new TextView(this);
        btnCancelAssign.setText("Hủy đặt");
        btnCancelAssign.setTextColor(0xFFFF9F0A);
        btnCancelAssign.setTextSize(11.5f);
        btnCancelAssign.setTypeface(btnCancelAssign.getTypeface(), android.graphics.Typeface.BOLD);
        btnCancelAssign.setPadding(CarPlayIcons.dp(this, 8), CarPlayIcons.dp(this, 2),
                CarPlayIcons.dp(this, 4), CarPlayIcons.dp(this, 2));
        btnCancelAssign.setVisibility(View.GONE);
        hdrRow.addView(btnCancelAssign);
        root.addView(hdrRow);

        final List<RouteSuggestItem> suggestItems = new ArrayList<>(initialItems);
        final ArrayAdapter<RouteSuggestItem> suggestAdapter =
                new ArrayAdapter<RouteSuggestItem>(this, 0, suggestItems) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        LinearLayout row;
                        ImageView ivIcon;
                        TextView tvName;
                        TextView tvSub;
                        if (convertView instanceof LinearLayout && convertView.getTag() instanceof Object[]) {
                            row = (LinearLayout) convertView;
                            Object[] tags = (Object[]) convertView.getTag();
                            ivIcon = (ImageView) tags[0];
                            tvName = (TextView) tags[1];
                            tvSub = (TextView) tags[2];
                        } else {
                            row = new LinearLayout(MainActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(CarPlayIcons.dp(MainActivity.this, 10),
                                    CarPlayIcons.dp(MainActivity.this, 7),
                                    CarPlayIcons.dp(MainActivity.this, 10),
                                    CarPlayIcons.dp(MainActivity.this, 7));

                            ivIcon = new ImageView(MainActivity.this);
                            ivIcon.setScaleType(ImageView.ScaleType.CENTER);
                            int iconBox = CarPlayIcons.dp(MainActivity.this, 30);
                            row.addView(ivIcon, new LinearLayout.LayoutParams(iconBox, iconBox));

                            LinearLayout col = new LinearLayout(MainActivity.this);
                            col.setOrientation(LinearLayout.VERTICAL);
                            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                            colLp.leftMargin = CarPlayIcons.dp(MainActivity.this, 10);
                            col.setLayoutParams(colLp);

                            tvName = new TextView(MainActivity.this);
                            tvName.setTextColor(0xFFFFFFFF);
                            tvName.setTextSize(13f);
                            tvName.setTypeface(tvName.getTypeface(), android.graphics.Typeface.BOLD);
                            tvName.setSingleLine(true);
                            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);

                            tvSub = new TextView(MainActivity.this);
                            tvSub.setTextColor(0xFF98A2B3);
                            tvSub.setTextSize(11f);
                            tvSub.setSingleLine(true);
                            tvSub.setEllipsize(android.text.TextUtils.TruncateAt.END);

                            col.addView(tvName);
                            col.addView(tvSub);
                            row.addView(col);
                            row.setTag(new Object[]{ivIcon, tvName, tvSub});
                        }
                        RouteSuggestItem rowItem = getItem(position);
                        if (rowItem != null && rowItem.place != null) {
                            RouteResolver.PlaceResult item = rowItem.place;
                            GradientDrawable rBg = new GradientDrawable();
                            rBg.setShape(GradientDrawable.OVAL);
                            rBg.setColor(rowItem.recent ? 0xFF21283B : 0x260A84FF);
                            ivIcon.setBackgroundDrawable(rBg);
                            ivIcon.setImageDrawable(createRouteGlyphDrawable(
                                    rowItem.recent ? ROUTE_GLYPH_CLOCK : ROUTE_GLYPH_PIN,
                                    rowItem.recent ? 0xFFCBD5E1 : 0xFF64D2FF,
                                    15));

                            tvName.setText(item.name);
                            String subTxt = item.subtitle != null ? item.subtitle : "";
                            if (hasLastGpsFix) {
                                double dM = RouteResolver.distanceMeters(lastCarLat, lastCarLon, item.lat, item.lon);
                                String distTag = "~" + RouteResolver.formatDistance(dM);
                                subTxt = subTxt.isEmpty() ? distTag : (subTxt + " • " + distTag);
                            }
                            tvSub.setText(subTxt);
                        }
                        return row;
                    }
                };

        final ListView lvDestSuggest = new ListView(this);
        lvDestSuggest.setAdapter(suggestAdapter);
        lvDestSuggest.setDivider(new android.graphics.drawable.ColorDrawable(0x1AFFFFFF));
        lvDestSuggest.setDividerHeight(CarPlayIcons.dp(this, 1));
        GradientDrawable listBg = new GradientDrawable();
        listBg.setColor(0xFF161B29);
        listBg.setCornerRadius(CarPlayIcons.dp(this, 12));
        listBg.setStroke(CarPlayIcons.dp(this, 1), 0x22FFFFFF);
        lvDestSuggest.setBackgroundDrawable(listBg);
        int listHeightDp = getResources().getDisplayMetrics().heightPixels >= 720 ? 172 : 134;
        lvDestSuggest.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, CarPlayIcons.dp(this, listHeightDp)));
        root.addView(lvDestSuggest);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = CarPlayIcons.dp(this, 8);
        btnRow.setLayoutParams(brLp);

        TextView tvFooterNote = new TextView(this);
        tvFooterNote.setText("Gõ không dấu để gợi ý nhanh");
        tvFooterNote.setTextColor(0xFF8E8E93);
        tvFooterNote.setTextSize(11f);
        tvFooterNote.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnRow.addView(tvFooterNote);

        Button btnCancel = new Button(this);
        btnCancel.setText("Đóng");
        btnCancel.setTextColor(0xFFE5E5EA);
        btnCancel.setBackgroundResource(R.drawable.bg_carplay_btn_secondary);
        btnCancel.setPadding(CarPlayIcons.dp(this, 14), 0, CarPlayIcons.dp(this, 14), 0);
        btnCancel.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, CarPlayIcons.dp(this, 34)));

        Button btnGo = new Button(this);
        btnGo.setText("Tìm đường ngắn nhất");
        btnGo.setTextColor(0xFFFFFFFF);
        btnGo.setBackgroundResource(R.drawable.bg_carplay_btn_blue);
        btnGo.setPadding(CarPlayIcons.dp(this, 14), 0, CarPlayIcons.dp(this, 14), 0);
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, CarPlayIcons.dp(this, 34));
        goLp.leftMargin = CarPlayIcons.dp(this, 8);
        btnGo.setLayoutParams(goLp);

        btnRow.addView(btnCancel);
        btnRow.addView(btnGo);
        root.addView(btnRow);

        final AlertDialog dialog = new AlertDialog.Builder(this).setView(root).create();
        final boolean[] dialogClosed = new boolean[]{false};
        final int[] suggestSeq = new int[]{0};
        final Runnable[] pendingSuggest = new Runnable[1];
        final String[] assignSlot = new String[]{""};
        final RouteResolver.PlaceResult[] savedHome = new RouteResolver.PlaceResult[]{
                loadSavedPresetPlace(KEY_SAVED_HOME_PLACE)
        };
        final RouteResolver.PlaceResult[] savedWork = new RouteResolver.PlaceResult[]{
                loadSavedPresetPlace(KEY_SAVED_WORK_PLACE)
        };

        final Runnable refreshPresetUi = () -> {
            tvHomeSubRef[0].setText(savedHome[0] != null ? savedHome[0].name : "Đặt địa điểm");
            tvHomeSubRef[0].setTextColor(savedHome[0] != null ? 0xFF64D2FF : 0xFF8E99AD);
            btnHomeEditRef[0].setVisibility(savedHome[0] != null ? View.VISIBLE : View.GONE);

            tvWorkSubRef[0].setText(savedWork[0] != null ? savedWork[0].name : "Đặt địa điểm");
            tvWorkSubRef[0].setTextColor(savedWork[0] != null ? 0xFF30D158 : 0xFF8E99AD);
            btnWorkEditRef[0].setVisibility(savedWork[0] != null ? View.VISIBLE : View.GONE);

            String viaTxt = edVia.getText().toString().trim();
            tvViaSubRef[0].setText(viaTxt.isEmpty() ? "Thêm đường" : viaTxt);
        };
        refreshPresetUi.run();

        final Runnable exitAssignMode = () -> {
            assignSlot[0] = "";
            btnCancelAssign.setVisibility(View.GONE);
            String curQ = edDest.getText().toString().trim();
            if (curQ.isEmpty()) {
                tvSuggestHint.setText(recentPlaces.isEmpty() ? "Gợi ý điểm đến" : "Gần đây");
            } else {
                tvSuggestHint.setText("Gợi ý cho \"" + curQ + "\"");
            }
            tvSuggestHint.setTextColor(0xFFFFFFFF);
        };

        btnCancelAssign.setOnClickListener(v -> exitAssignMode.run());

        LinearLayout[] presetSlots = new LinearLayout[]{slotHome, slotWork};
        ImageView[] presetEdits = new ImageView[]{btnHomeEditRef[0], btnWorkEditRef[0]};
        final String[] slotKeys = new String[]{"home", "work"};
        final String[] slotLabels = new String[]{"Nhà riêng", "Nơi làm việc"};
        for (int idx = 0; idx < 2; idx++) {
            final int sIdx = idx;
            final RouteResolver.PlaceResult[] slotRef = (idx == 0) ? savedHome : savedWork;
            final Runnable startAssign = () -> {
                assignSlot[0] = slotKeys[sIdx];
                tvSuggestHint.setText("Chọn địa điểm để lưu làm " + slotLabels[sIdx] + ":");
                tvSuggestHint.setTextColor(0xFF64D2FF);
                btnCancelAssign.setVisibility(View.VISIBLE);
                edDest.requestFocus();
            };
            presetSlots[idx].setOnClickListener(v -> {
                if (slotRef[0] != null) {
                    dialog.dismiss();
                    launchCarRouteToTarget(
                            edOrigin.getText().toString().trim(),
                            edVia.getText().toString().trim(),
                            slotRef[0].lat, slotRef[0].lon, slotRef[0].name, slotRef[0].name);
                } else {
                    startAssign.run();
                }
            });
            presetSlots[idx].setOnLongClickListener(v -> {
                startAssign.run();
                return true;
            });
            presetEdits[idx].setOnClickListener(v -> startAssign.run());
        }

        slotVia.setOnClickListener(v -> {
            boolean show = edVia.getVisibility() != View.VISIBLE;
            edVia.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) edVia.requestFocus();
        });
        edVia.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshPresetUi.run();
            }
        });

        btnSwap.setOnClickListener(v -> {
            String o = edOrigin.getText().toString();
            String d = edDest.getText().toString();
            edOrigin.setText(d);
            edDest.setText(o);
            edDest.setSelection(edDest.getText().length());
        });

        lvDestSuggest.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= suggestItems.size()) return;
            RouteResolver.PlaceResult picked = suggestItems.get(position).place;
            if (!assignSlot[0].isEmpty()) {
                boolean isHome = "home".equals(assignSlot[0]);
                savePresetPlace(isHome ? KEY_SAVED_HOME_PLACE : KEY_SAVED_WORK_PLACE, picked);
                if (isHome) savedHome[0] = picked;
                else savedWork[0] = picked;
                refreshPresetUi.run();
                edDest.setText("");
                exitAssignMode.run();
                Toast.makeText(MainActivity.this,
                        "Đã lưu " + (isHome ? "Nhà riêng" : "Nơi làm việc") + ": " + picked.name,
                        Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            launchCarRouteToTarget(
                    edOrigin.getText().toString().trim(),
                    edVia.getText().toString().trim(),
                    picked.lat,
                    picked.lon,
                    picked.name,
                    picked.name);
        });

        edDest.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (pendingSuggest[0] != null) {
                    mainHandler.removeCallbacks(pendingSuggest[0]);
                }
                final String q = s.toString().trim();
                final int seq = ++suggestSeq[0];
                if (q.isEmpty()) {
                    suggestItems.clear();
                    suggestItems.addAll(initialItems);
                    suggestAdapter.notifyDataSetChanged();
                    if (assignSlot[0].isEmpty()) {
                        tvSuggestHint.setText(recentPlaces.isEmpty() ? "Gợi ý điểm đến" : "Gần đây");
                    }
                    return;
                }
                if (q.length() < 2) {
                    if (assignSlot[0].isEmpty()) {
                        tvSuggestHint.setText("Gõ thêm để hiện gợi ý không dấu...");
                    }
                    return;
                }
                if (assignSlot[0].isEmpty()) {
                    tvSuggestHint.setText("Đang tìm gợi ý cho \"" + q + "\"...");
                }
                Runnable task = () -> new Thread(() -> {
                    try {
                        final List<RouteResolver.PlaceResult> found = routeResolver.searchPlacesBlocking(
                                q, lastCarLat, lastCarLon, hasLastGpsFix);
                        mainHandler.post(() -> {
                            if (dialogClosed[0] || isFinishing() || seq != suggestSeq[0]) return;
                            suggestItems.clear();
                            if (found != null && !found.isEmpty()) {
                                for (RouteResolver.PlaceResult f : found) {
                                    suggestItems.add(new RouteSuggestItem(f, false));
                                }
                                if (assignSlot[0].isEmpty()) {
                                    tvSuggestHint.setText("Tìm thấy " + found.size() + " gợi ý (chạm để chọn):");
                                }
                            } else if (assignSlot[0].isEmpty()) {
                                tvSuggestHint.setText("Chưa thấy gợi ý — bấm \"Tìm đường ngắn nhất\" để thử trực tiếp");
                            }
                            suggestAdapter.notifyDataSetChanged();
                        });
                    } catch (Exception ignored) {
                    }
                }).start();
                pendingSuggest[0] = task;
                mainHandler.postDelayed(task, 300L);
            }
        });

        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnDismissListener(d -> {
            dialogClosed[0] = true;
            if (pendingSuggest[0] != null) {
                mainHandler.removeCallbacks(pendingSuggest[0]);
            }
            hideKeyboard();
            enableImmersiveMode();
        });
        btnBack.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        Runnable submitAction = () -> {
            final String origQ = edOrigin.getText().toString().trim();
            final String viaQ = edVia.getText().toString().trim();
            final String destQ = edDest.getText().toString().trim();
            if (destQ.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập hoặc chọn điểm đến", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            launchCarRouteToTarget(origQ, viaQ, Double.NaN, Double.NaN, "", destQ);
        };
        btnGo.setOnClickListener(v -> submitAction.run());
        edDest.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                submitAction.run();
                return true;
            }
            return false;
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private EditText makeDarkDialogInput(String hint) {
        EditText ed = new EditText(this);
        ed.setHint(hint);
        ed.setHintTextColor(0xFF8E8E93);
        ed.setTextColor(0xFFFFFFFF);
        ed.setTextSize(13f);
        ed.setSingleLine(true);
        OneSideKeyboardHelper.configureNoFullscreenIme(ed, EditorInfo.IME_ACTION_SEARCH);
        int padH = CarPlayIcons.dp(this, 10);
        int padV = CarPlayIcons.dp(this, 8);
        ed.setPadding(padH, padV, padH, padV);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(0xFF1F2536);
        ibg.setCornerRadius(CarPlayIcons.dp(this, 10));
        ibg.setStroke(CarPlayIcons.dp(this, 1), 0x33FFFFFF);
        ed.setBackgroundDrawable(ibg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = CarPlayIcons.dp(this, 6);
        ed.setLayoutParams(lp);
        return ed;
    }

    private void updateRouteProgressFromCarPosition() {
        int activeSpeed = simulatingRoute ? simSpeedKmh : latestSpeedKmh;
        RouteResolver.RouteData route = activeRoute;
        if (route == null) {
            if (hasLastGpsFix) {
                maybeRefreshRoadAndSpeedLimitAsync(lastCarLat, lastCarLon, false);
            }
            if (isRouteExpanded && bigRouteView != null) {
                bigRouteView.updateCarPosition(
                        lastCarLat, lastCarLon, lastCarBearing, 0, hasLastGpsFix, activeSpeed, -1.0, -1.0);
            }
            return;
        }

        double refLat = simulatingRoute ? simLat : (hasLastGpsFix ? lastCarLat : route.originLat);
        double refLon = simulatingRoute ? simLon : (hasLastGpsFix ? lastCarLon : route.originLon);
        float bearing = simulatingRoute ? simBearing : lastCarBearing;
        boolean hasFix = simulatingRoute || hasLastGpsFix;

        double[] lats = route.polyLats;
        double[] lons = route.polyLons;
        RouteResolver.PolylineProjection proj = RouteResolver.projectOntoPolyline(
                refLat, refLon, lats, lons, 0, lats != null ? lats.length - 1 : 0);
        int nearestPolyIdx = proj.segIndex;
        double minDistToPolyM = proj.distanceMeters;
        double projRemMeters = proj.remainingAlongRouteMeters;

        if (!simulatingRoute && hasFix) {
            if (route.hasVia && !viaStopCompleted
                    && RouteResolver.distanceMeters(refLat, refLon, route.viaLat, route.viaLon) <= 130.0) {
                viaStopCompleted = true;
            }
            if (minDistToPolyM <= 60.0) {
                hasEnteredActiveRoute = true;
            }
            if (minDistToPolyM > 40.0 && candidateRoutes != null && candidateRoutes.size() > 1) {
                for (int altIdx = 0; altIdx < candidateRoutes.size(); altIdx++) {
                    if (altIdx == selectedRouteIndex) continue;
                    RouteResolver.RouteData alt = candidateRoutes.get(altIdx);
                    if (alt == null || alt.polyLats == null || alt.polyLons == null) continue;
                    double altDist = RouteResolver.projectOntoPolyline(
                            refLat, refLon, alt.polyLats, alt.polyLons, 0, alt.polyLats.length - 1).distanceMeters;
                    if (altDist <= 28.0) {
                        applyRoutesOnMainThread(candidateRoutes, altIdx, true);
                        return;
                    }
                }
            }
            float acc = (gpsStabilizer.accuracyMeters > 0f && gpsStabilizer.accuracyMeters < 80f)
                    ? gpsStabilizer.accuracyMeters : 20f;
            double offThresholdM = mapDisplaySettings.getOffRouteThresholdMeters(acc);
            float angleDiff = Math.abs(((bearing - proj.segBearingDeg + 540f) % 360f) - 180f);
            double effectiveThresholdM = (activeSpeed >= 12 && angleDiff >= 120f)
                    ? Math.min(offThresholdM, 30.0) : offThresholdM;
            if (!hasEnteredActiveRoute && !routePreviewVisible
                    && RouteResolver.distanceMeters(refLat, refLon, route.originLat, route.originLon) > 150.0) {
                hasEnteredActiveRoute = true;
            }
            double distToDestM = RouteResolver.distanceMeters(refLat, refLon, route.destLat, route.destLon);

            if (hasEnteredActiveRoute && !routePreviewVisible && minDistToPolyM > effectiveThresholdM) {
                long now = System.currentTimeMillis();
                if (offRouteConsecutiveFixes == 0) {
                    offRouteFirstMs = now;
                    offRouteStartLat = refLat;
                    offRouteStartLon = refLon;
                }
                offRouteConsecutiveFixes++;
                boolean movedAway = RouteResolver.distanceMeters(offRouteStartLat, offRouteStartLon, refLat, refLon) >= 18.0
                        || minDistToPolyM > offThresholdM + 35.0;
                boolean sustained = (now - offRouteFirstMs) >= 2200L
                        || (activeSpeed >= 15 && offRouteConsecutiveFixes >= 2 && minDistToPolyM > offThresholdM + 20.0);
                if (movedAway && sustained && !rerouteInProgress
                        && (now - lastRerouteAtMs) >= 7000L && Math.max(projRemMeters, distToDestM) > 80.0) {
                    double rerouteBearing = activeSpeed >= 8 ? bearing : Double.NaN;
                    triggerAutoReroute(refLat, refLon, rerouteBearing, route, nearestPolyIdx, minDistToPolyM, routeSessionGen);
                }
            } else if (minDistToPolyM <= offThresholdM * 0.85) {
                offRouteConsecutiveFixes = 0;
            }
        }
        boolean onRoute = simulatingRoute || (hasFix && minDistToPolyM <= 85.0);

        if (!onRoute) {
            activeStepIndex = 0;
            hasLastTurn = false;
            if (!route.steps.isEmpty() && (!hasFix || bearing == 0f)) {
                RouteResolver.RouteStep first = route.steps.get(0);
                bearing = RouteResolver.bearingDeg(route.originLat, route.originLon, first.lat, first.lon);
            }
        } else if (!route.steps.isEmpty()) {
            int safeStep = Math.max(0, Math.min(route.steps.size() - 1, activeStepIndex));
            int nextStepIdx = RouteResolver.pickActiveStepIndex(
                    route.steps, lats, lons, proj.segIndex, proj.projLat, proj.projLon, refLat, refLon, safeStep);
            if (nextStepIdx > safeStep) {
                RouteResolver.RouteStep completed = route.steps.get(nextStepIdx - 1);
                if (!"depart".equalsIgnoreCase(completed.maneuverType)) {
                    lastTurnLat = completed.lat;
                    lastTurnLon = completed.lon;
                    hasLastTurn = true;
                }
            }
            activeStepIndex = nextStepIdx;
            if (!hasFix || bearing == 0f) {
                if (lats != null && lats.length >= 2) {
                    bearing = RouteResolver.polylineBearingAheadDeg(lats, lons, proj.segIndex, 28.0);
                } else {
                    RouteResolver.RouteStep nextSt = route.steps.get(Math.min(activeStepIndex, route.steps.size() - 1));
                    bearing = RouteResolver.bearingDeg(refLat, refLon, nextSt.lat, nextSt.lon);
                }
            }
        }

        double distSinceLastTurnM = -1.0;
        if (onRoute && hasLastTurn) {
            distSinceLastTurnM = RouteResolver.distanceMeters(refLat, refLon, lastTurnLat, lastTurnLon);
            if (distSinceLastTurnM > 75.0) {
                hasLastTurn = false;
                distSinceLastTurnM = -1.0;
            }
        }

        String arrowTxt = "↑";
        String roadName = route.destName;
        String stepDistTxt = "";
        double dToStep = -1.0;
        if (!route.steps.isEmpty()) {
            RouteResolver.RouteStep cur = route.steps.get(Math.max(0, Math.min(route.steps.size() - 1, activeStepIndex)));
            arrowTxt = RouteResolver.maneuverArrow(cur.maneuverType, cur.modifier);
            roadName = cur.instructionVi;
            dToStep = RouteResolver.distanceAlongRouteToStep(
                    cur, lats, lons, proj.segIndex, proj.projLat, proj.projLon, refLat, refLon, onRoute);
            stepDistTxt = RouteResolver.formatDistance(dToStep);
            if (onRoute && !routePreviewVisible) {
                maybeSpeakTurnPrompt(activeStepIndex, cur, dToStep);
            }
        }
        double approachDist = (onRoute && dToStep >= 0.0) ? dToStep : -1.0;
        double exitedTurnDist = (onRoute && distSinceLastTurnM >= 0.0 && distSinceLastTurnM <= 55.0) ? distSinceLastTurnM : -1.0;
        if (bigRouteView != null) {
            bigRouteView.updateCarPosition(
                    refLat, refLon, bearing, activeStepIndex, hasFix, activeSpeed, approachDist, exitedTurnDist);
        }
        String turnLine = stepDistTxt.isEmpty()
                ? (arrowTxt + " " + roadName)
                : (arrowTxt + " " + stepDistTxt + " • " + roadName);

        double remMeters = route.totalDistanceMeters;
        if (onRoute && lats != null) {
            if (simulatingRoute && lats.length > 1) {
                int remIdx = Math.max(0, Math.min(lats.length - 1, simPolyIdx));
                double acc = RouteResolver.distanceMeters(refLat, refLon, lats[remIdx], lons[remIdx]);
                for (int i = remIdx; i < lats.length - 1; i++) {
                    acc += RouteResolver.distanceMeters(lats[i], lons[i], lats[i + 1], lons[i + 1]);
                }
                remMeters = Math.min(route.totalDistanceMeters, acc);
            } else {
                remMeters = Math.min(route.totalDistanceMeters, projRemMeters);
            }
        }
        long remSec = Math.round(route.totalDurationSec);
        if (onRoute && route.totalDistanceMeters > 50.0) {
            remSec = Math.max(15L, Math.round(route.totalDurationSec * (remMeters / route.totalDistanceMeters)));
        }
        String etaClock = fmtClock.format(new Date(System.currentTimeMillis() + remSec * 1000L));
        String summaryTxt = etaClock
                + " • " + RouteResolver.formatEta(remSec)
                + " • " + RouteResolver.formatDistance(remMeters);

        if (isRouteExpanded) {
            maybeRefreshRoadAndSpeedLimitAsync(refLat, refLon, false);
        }
        if (layoutMapThenPill != null && txtMapThenText != null) {
            int nextIdx = activeStepIndex + 1;
            if (!routePreviewVisible && mapDisplaySettings.showNextTurnCallout
                    && route.steps != null && nextIdx >= 0 && nextIdx < route.steps.size()) {
                RouteResolver.RouteStep afterNext = route.steps.get(nextIdx);
                String thenArrow = RouteResolver.maneuverArrow(afterNext.maneuverType, afterNext.modifier);
                txtMapThenText.setText("Sau đó (" + RouteResolver.formatDistance(afterNext.distanceMeters) + ") " + thenArrow);
                layoutMapThenPill.setVisibility(View.VISIBLE);
            } else {
                layoutMapThenPill.setVisibility(View.GONE);
            }
        }
        if (btnMapStepsToggle != null) {
            btnMapStepsToggle.setVisibility(View.VISIBLE);
        }
        if (progressMapRouteBar != null) {
            if (mapDisplaySettings.showRouteProgressBar && route.totalDistanceMeters > 10.0) {
                int prog = (int) Math.max(0, Math.min(1000,
                        Math.round(1000.0 * (1.0 - (remMeters / route.totalDistanceMeters)))));
                progressMapRouteBar.setProgress(prog);
                progressMapRouteBar.setVisibility(View.VISIBLE);
            } else {
                progressMapRouteBar.setVisibility(View.GONE);
            }
        }

        if (txtMiniTurn != null) txtMiniTurn.setText(turnLine);
        if (txtMiniRouteSummary != null) {
            txtMiniRouteSummary.setText(RouteResolver.formatDistance(remMeters) + " • " + RouteResolver.formatEta(remSec));
        }
        if (txtBigTurnArrow != null) txtBigTurnArrow.setText(arrowTxt);
        if (txtBigTurnDist != null) {
            txtBigTurnDist.setText(stepDistTxt.isEmpty() ? "Đích đến" : stepDistTxt);
        }
        if (txtBigTurn != null) txtBigTurn.setText(roadName);
        if (txtBigRouteSummary != null) txtBigRouteSummary.setText(summaryTxt);
        if (txtBigRouteNextDist != null) {
            if (rerouteInProgress) {
                txtBigRouteNextDist.setText("Đi lệch tuyến • Đang tính lại...");
            } else if (!onRoute && hasFix) {
                txtBigRouteNextDist.setText("Cách tuyến " + RouteResolver.formatDistance(minDistToPolyM));
            } else if (mapDisplaySettings.showDestCard) {
                txtBigRouteNextDist.setText(route.destName
                        + (simulatingRoute ? " • Chạy thử" : ""));
            } else {
                txtBigRouteNextDist.setText(simulatingRoute ? "Chạy thử" : "Đang dẫn đường");
            }
        }
        updateCurrentRoadBannerUi();
        updateMapChromeButtons();
    }

    private void resetOffRouteTracking(boolean enteredRoute) {
        hasEnteredActiveRoute = enteredRoute;
        offRouteConsecutiveFixes = 0;
        offRouteFirstMs = 0L;
    }

    private void triggerAutoReroute(
            final double carLat,
            final double carLon,
            final double carBearingDeg,
            final RouteResolver.RouteData deviatedRoute,
            final int fromPolyIdx,
            final double distOffRouteM,
            final int expectedGen) {
        if (rerouteInProgress || deviatedRoute == null || routeResolver == null) return;
        rerouteInProgress = true;
        long now = System.currentTimeMillis();
        lastRerouteAtMs = now;
        offRouteConsecutiveFixes = 0;
        final boolean keepVia = deviatedRoute.hasVia && !viaStopCompleted;

        if (voiceNavEnabled && voiceNavigator != null && (now - lastRerouteVoiceMs) >= 15000L) {
            lastRerouteVoiceMs = now;
            voiceNavigator.speakImmediate("Đang tính lại đường mới.");
        }
        if (txtBigRouteNextDist != null) {
            String target = (deviatedRoute.destName != null && !deviatedRoute.destName.isEmpty())
                    ? deviatedRoute.destName : "điểm đến";
            txtBigRouteNextDist.setText("Đang điều chỉnh đường tới " + target + "...");
        }
        new Thread(() -> {
            try {
                final List<RouteResolver.RouteData> newRoutes = routeResolver.computeRerouteBlocking(
                        carLat, carLon, carBearingDeg, deviatedRoute, keepVia, fromPolyIdx, distOffRouteM);
                mainHandler.post(() -> {
                    rerouteInProgress = false;
                    if (isFinishing() || activeRoute == null || expectedGen != routeSessionGen) return;
                    if (newRoutes != null && !newRoutes.isEmpty()) {
                        candidateRoutes = newRoutes;
                        selectedRouteIndex = 0;
                        applyRoutesOnMainThread(newRoutes, 0, true);
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    rerouteInProgress = false;
                    if (isFinishing() || expectedGen != routeSessionGen) return;
                    updateRouteProgressFromCarPosition();
                });
            }
        }).start();
    }

    private void setRouteExpanded(boolean expand) {
        isRouteExpanded = expand;
        if (isShowingAppGrid && expand) {
            showAppGridPage(false);
        }
        if (expand) {
            if (playerView != null) playerView.hideController();
            if (playerViewTexture != null) playerViewTexture.hideController();
        }
        if (expand && activeRoute == null) {
            seedLastKnownLocation();
            if (bigRouteView != null) {
                bigRouteView.setRoute(null);
                bigRouteView.updateCarPosition(lastCarLat, lastCarLon, lastCarBearing, 0, hasLastGpsFix);
            }
            if (txtBigTurnArrow != null) txtBigTurnArrow.setText("↑");
            if (txtBigTurnDist != null) {
                txtBigTurnDist.setText(mapDarkStyle ? "Bản Đồ Apple (Đêm)" : "Bản Đồ Apple");
            }
            if (txtBigTurn != null) {
                txtBigTurn.setText(hasLastGpsFix ? "Đang theo vị trí GPS đầu xe" : "Kéo xem bản đồ hoặc bấm Chọn đường");
            }
            if (txtBigRouteSummary != null) {
                txtBigRouteSummary.setText(hasLastGpsFix ? "Chế độ Xem Bản đồ tự do" : "Dán link Maps từ ĐT hoặc bấm Chọn đường");
            }
            if (txtBigRouteNextDist != null) {
                txtBigRouteNextDist.setText("Kéo 1 ngón • Chụm 2 ngón phóng to");
            }
        }
        if (btnSimulateRoute != null) {
            btnSimulateRoute.setVisibility(activeRoute != null ? View.VISIBLE : View.GONE);
        }
        if (btnCancelRouteInMap != null) {
            btnCancelRouteInMap.setVisibility(activeRoute != null ? View.VISIBLE : View.GONE);
        }
        if (btnMapStepsToggle != null) {
            btnMapStepsToggle.setVisibility(activeRoute != null ? View.VISIBLE : View.GONE);
        }
        if (activeRoute == null) {
            if (layoutMapThenPill != null) layoutMapThenPill.setVisibility(View.GONE);
            if (progressMapRouteBar != null) progressMapRouteBar.setVisibility(View.GONE);
            if (layoutMapStepsSheet != null) layoutMapStepsSheet.setVisibility(View.GONE);
        }
        if (!expand && layoutMapTypePopover != null) {
            layoutMapTypePopover.setVisibility(View.GONE);
        }
        updateMapChromeButtons();
        if (expand) {
            maybeRefreshRoadAndSpeedLimitAsync(lastCarLat, lastCarLon, true);
            updateCurrentRoadBannerUi();
        }
        if (layoutRouteExpanded != null) {
            layoutRouteExpanded.setVisibility(expand ? View.VISIBLE : View.GONE);
        }
        updateMediaBackButtonUi();
        updateDockHighlights();
        if (mapSpeedSignGauge != null) {
            syncMapSpeedGaugeLayout(inAppSpeedBubbleEnabled);
            mapSpeedSignGauge.setTelemetry(getDisplaySpeedKmh(), 0, mapDarkStyle);
        }
        if (speedBubbleView != null) {
            speedBubbleView.setVisibility(View.GONE);
        }
        syncSearchBarMode(expand);
    }

    private void clearActiveRoute() {
        clearActiveRoute(false);
    }

    private void clearActiveRoute(boolean keepMapOpen) {
        routeSessionGen++;
        rerouteInProgress = false;
        viaStopCompleted = false;
        resetOffRouteTracking(false);
        stopRouteSimulation();
        candidateRoutes = Collections.emptyList();
        selectedRouteIndex = 0;
        activeRoute = null;
        activeStepIndex = 0;
        hasLastTurn = false;
        lastSpokenStepIndex = -1;
        if (btnSwitchRoute != null) btnSwitchRoute.setVisibility(View.GONE);
        if (btnMiniSwitchRoute != null) btnMiniSwitchRoute.setVisibility(View.GONE);
        if (btnSimulateRoute != null) btnSimulateRoute.setVisibility(View.GONE);
        if (btnCancelRouteInMap != null) btnCancelRouteInMap.setVisibility(View.GONE);
        showRoutePreviewPanel(false);
        if (layoutHudNavCenter != null) layoutHudNavCenter.setVisibility(View.GONE);
        if (keepMapOpen) {
            setRouteExpanded(true);
            Toast.makeText(this, "Đã huỷ lộ trình • Đã về bản đồ tự do", Toast.LENGTH_SHORT).show();
        } else {
            isRouteExpanded = false;
            if (layoutRouteExpanded != null) layoutRouteExpanded.setVisibility(View.GONE);
            syncSearchBarMode(false);
        }
        refreshRemoteSnapshot();
    }

    private void adjustVolume(int direction) {
        if (audioManager == null) return;
        try {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        } catch (Exception ignored) {
        }
    }

    private final Runnable remoteSheetRefreshTask = new Runnable() {
        @Override
        public void run() {
            if (layoutRemoteSheet != null && layoutRemoteSheet.getVisibility() == View.VISIBLE) {
                renderRemoteSheetContent(true);
                mainHandler.postDelayed(this, 2000L);
            }
        }
    };

    private String getActiveWifiSsidLabel() {
        try {
            if (wifiManager != null) {
                WifiInfo info = wifiManager.getConnectionInfo();
                if (info != null) {
                    String ssid = info.getSSID();
                    if (ssid != null) {
                        ssid = ssid.trim();
                        if (ssid.startsWith("\"") && ssid.endsWith("\"") && ssid.length() >= 2) {
                            ssid = ssid.substring(1, ssid.length() - 1);
                        }
                        if (!ssid.isEmpty() && !"<unknown ssid>".equalsIgnoreCase(ssid)
                                && !"0x".equalsIgnoreCase(ssid)) {
                            return ssid;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private void updateSheetModeTabStyles() {
        Button[] tabs = new Button[]{btnSheetModeWifi, btnSheetModeHotspot};
        for (int i = 0; i < tabs.length; i++) {
            Button b = tabs[i];
            if (b == null) continue;
            boolean sel = (i == activeRemoteMode);
            b.setBackgroundResource(sel
                    ? R.drawable.bg_carplay_btn_blue
                    : R.drawable.bg_carplay_btn_secondary);
            b.setTextColor(sel ? 0xFFFFFFFF : 0xFFD1D5DB);
        }
    }

    private void showQrInSheet(String qrPayload, String emptyMessage) {
        if (qrPayload == null || qrPayload.isEmpty()) {
            if (imgSheetQr != null) {
                imgSheetQr.setImageDrawable(null);
                imgSheetQr.setVisibility(View.GONE);
            }
            if (txtSheetQrEmpty != null) {
                txtSheetQrEmpty.setText(emptyMessage);
                txtSheetQrEmpty.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (txtSheetQrEmpty != null) txtSheetQrEmpty.setVisibility(View.GONE);
        if (imgSheetQr != null) {
            imgSheetQr.setVisibility(View.VISIBLE);
            if (!qrPayload.equals(lastRenderedQrUrl) || lastRenderedQrBitmap == null) {
                int qrPx = Math.max(360, CarPlayIcons.dp(this, 168));
                Bitmap bmp = QrCodeGenerator.createQrBitmap(qrPayload, qrPx);
                if (bmp != null) {
                    lastRenderedQrUrl = qrPayload;
                    lastRenderedQrBitmap = bmp;
                    imgSheetQr.setImageBitmap(bmp);
                }
            } else if (imgSheetQr.getDrawable() == null) {
                imgSheetQr.setImageBitmap(lastRenderedQrBitmap);
            }
        }
    }

    private void renderRemoteSheetContent(boolean forceRescan) {
        updateSheetModeTabStyles();
        List<RemoteServer.EndpointInfo> endpoints = forceRescan
                ? RemoteServer.scanEndpointsInternal()
                : RemoteServer.getCachedEndpoints();
        if (endpoints.isEmpty() && !forceRescan) {
            endpoints = RemoteServer.scanEndpointsInternal();
        }
        int port = remoteServer != null ? remoteServer.getPort() : 8080;
        Button btnOpenWifi = findViewById(R.id.btnSheetOpenWifi);
        if (btnSheetMirrorApp != null) {
            btnSheetMirrorApp.setVisibility(isAnyMirrorAppInstalled(getPackageManager()) ? View.VISIBLE : View.GONE);
        }

        if (activeRemoteMode == 1) {
            // Chế độ 1: Đầu xe tự phát Wi-Fi (0 cần mạng cho cả xe và iPhone)
            boolean apOn = carHotspotHelper != null && carHotspotHelper.isHotspotActive();
            String ssid = carHotspotHelper != null ? carHotspotHelper.getActiveSsid() : "CarPlay_Xe";
            String pass = carHotspotHelper != null ? carHotspotHelper.getActivePassword() : "";
            String wifiQr = CarHotspotHelper.buildWifiQrPayload(ssid, pass);
            String apUrl = RemoteServer.pickHotspotUrl(endpoints, port);

            if (dotSheetRemote != null) {
                dotSheetRemote.setBackgroundResource(apOn ? R.drawable.bg_dot_green : R.drawable.bg_dot_amber);
            }
            if (txtSheetNetworkStatus != null) {
                txtSheetNetworkStatus.setText(apOn
                        ? ("ĐANG PHÁT WI-FI • " + ssid)
                        : "PHÁT WI-FI TỪ XE (0 CẦN MẠNG)");
            }
            if (txtSheetUrls != null) {
                txtSheetUrls.setText(hotspotShowWebQr
                        ? apUrl
                        : ("Wi-Fi: " + ssid + (!pass.isEmpty() ? "  •  MK: " + pass : " (Không MK)")));
            }
            if (txtSheetPortHint != null) {
                txtSheetPortHint.setText(hotspotShowWebQr
                        ? ("Wi-Fi: " + ssid + " • Quét QR bên phải để mở Safari")
                        : ("Safari: " + apUrl + " • Xong Bước 1 bấm QR 2: Mở Safari"));
            }
            if (txtSheetGuide != null) {
                txtSheetGuide.setText(
                        "1. Bấm 'Bật Phát Wi-Fi Xe' (hoặc 'Hotspot HT' + 'Sửa Wi-Fi').\n"
                        + "2. Mở Camera iPhone quét QR 1/2 để tự vào Wi-Fi đầu xe.\n"
                        + "3. Bấm 'QR 2: Mở Safari >' ở trên rồi quét lại bằng Camera để mở ngay (Thêm vào Màn hình chính để lần sau 1 chạm).");
            }
            if (btnSheetSwitchIp != null) {
                btnSheetSwitchIp.setVisibility(View.VISIBLE);
                btnSheetSwitchIp.setText(hotspotShowWebQr ? "< QR 1: Vào Wi-Fi" : "QR 2: Mở Safari >");
            }
            if (btnSheetEditHotspot != null) {
                btnSheetEditHotspot.setVisibility(View.VISIBLE);
            }
            if (btnSheetModeAction != null) {
                btnSheetModeAction.setVisibility(View.VISIBLE);
                btnSheetModeAction.setText(apOn ? "Tắt Wi-Fi Xe" : "Bật Phát Wi-Fi Xe");
            }
            if (btnOpenWifi != null) btnOpenWifi.setText("Hotspot HT");
            if (txtSheetQrCaption != null) {
                txtSheetQrCaption.setText(hotspotShowWebQr
                        ? "QR 2/2: Quét mở Safari"
                        : "QR 1/2: Quét vào Wi-Fi xe");
            }
            showQrInSheet(hotspotShowWebQr ? apUrl : wifiQr,
                    "Chạm 'Bật Phát Wi-Fi Xe' hoặc 'Sửa Wi-Fi'");
            return;
        }

        // Chế độ 0: iPhone Điểm phát cá nhân / Wi-Fi LAN (Khuyên dùng)
        if (btnSheetModeAction != null) btnSheetModeAction.setVisibility(View.GONE);
        if (btnSheetEditHotspot != null) btnSheetEditHotspot.setVisibility(View.GONE);
        if (btnOpenWifi != null) btnOpenWifi.setText("Mở Wi-Fi");
        if (txtSheetQrCaption != null) txtSheetQrCaption.setText("Quét QR bằng Camera iPhone");

        String ssid = getActiveWifiSsidLabel();
        if (endpoints.isEmpty()) {
            if (dotSheetRemote != null) dotSheetRemote.setBackgroundResource(R.drawable.bg_dot_amber);
            if (txtSheetNetworkStatus != null) {
                txtSheetNetworkStatus.setText(ssid.isEmpty()
                        ? "CHƯA NỐI ĐIỂM PHÁT IPHONE / WI-FI"
                        : ("Wi-Fi: " + ssid + " (Đang lấy IP...)"));
            }
            if (txtSheetUrls != null) {
                txtSheetUrls.setText("Nối Wi-Fi xe vào Điểm phát iPhone hoặc chuyển tab bên");
            }
            if (txtSheetPortHint != null) {
                txtSheetPortHint.setText("Nếu bố không bật Hotspot trên iPhone → chọn tab 'Đầu xe tự phát Wi-Fi'");
            }
            if (txtSheetGuide != null) {
                txtSheetGuide.setText(
                        "• Cách 1 (Nghe YouTube + dẫn đường): Bật Điểm truy cập cá nhân trên iPhone → nối Wi-Fi xe vào (lần sau xe tự nhớ) rồi bấm 'Làm mới'.\n"
                        + "• Cách 2 (0 cần bật Hotspot iPhone): Chọn tab 'Đầu xe tự phát Wi-Fi' ở trên.");
            }
            if (btnSheetSwitchIp != null) btnSheetSwitchIp.setVisibility(View.GONE);
            showQrInSheet("", "Chưa kết nối Wi-Fi.\nHãy nối Điểm phát iPhone hoặc dùng tab 'Đầu xe tự phát Wi-Fi'.");
            return;
        }

        if (selectedRemoteIpIndex < 0 || selectedRemoteIpIndex >= endpoints.size()) {
            selectedRemoteIpIndex = 0;
        }
        RemoteServer.EndpointInfo ep = endpoints.get(selectedRemoteIpIndex);
        String chosenUrl = "http://" + ep.ip + ":" + port;

        if (dotSheetRemote != null) dotSheetRemote.setBackgroundResource(R.drawable.bg_dot_green);
        if (txtSheetNetworkStatus != null) {
            String netLabel = !ssid.isEmpty() ? ("Wi-Fi: " + ssid) : ep.label;
            txtSheetNetworkStatus.setText(netLabel + " • Sẵn sàng cho iPhone");
        }
        if (txtSheetUrls != null) {
            txtSheetUrls.setText(chosenUrl);
        }
        if (txtSheetPortHint != null) {
            txtSheetPortHint.setText(ep.label + " • IP: " + ep.ip + " • Cổng: " + port);
        }
        if (txtSheetGuide != null) {
            txtSheetGuide.setText(
                    "1. Mở Camera mặc định trên iPhone quét mã QR bên phải để mở Safari ngay.\n"
                    + "2. Bấm Chia sẻ → Thêm vào Màn hình chính để lần sau bố bấm 1 chạm là mở.");
        }
        if (btnSheetSwitchIp != null) {
            if (endpoints.size() > 1) {
                btnSheetSwitchIp.setVisibility(View.VISIBLE);
                btnSheetSwitchIp.setText("Đổi IP (" + (selectedRemoteIpIndex + 1) + "/" + endpoints.size() + ")");
            } else {
                btnSheetSwitchIp.setVisibility(View.GONE);
            }
        }
        showQrInSheet(chosenUrl, "Chưa có mã QR");
    }

    private void showRemoteSheet() {
        hideKeyboard();
        renderRemoteSheetContent(true);
        layoutRemoteSheet.setVisibility(View.VISIBLE);
        mainHandler.removeCallbacks(remoteSheetRefreshTask);
        mainHandler.postDelayed(remoteSheetRefreshTask, 2000L);
        updateDockHighlights();
    }

    private void hideRemoteSheet() {
        mainHandler.removeCallbacks(remoteSheetRefreshTask);
        layoutRemoteSheet.setVisibility(View.GONE);
        updateDockHighlights();
    }

    private static final String[] MIRROR_APP_PACKAGES = new String[]{
            "cn.manstep.phonemirrorBox",
            "com.zjinnova.zlink",
            "com.tlink.carplay",
            "net.easyconn",
            "com.carbit.carlink"
    };

    private boolean isAnyMirrorAppInstalled(PackageManager pm) {
        for (String pkg : MIRROR_APP_PACKAGES) {
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                return true;
            }
        }
        return false;
    }

    private void launchInstalledMirrorApp() {
        PackageManager pm = getPackageManager();
        for (String pkg : MIRROR_APP_PACKAGES) {
            Intent intent = pm.getLaunchIntentForPackage(pkg);
            if (intent != null) {
                try {
                    startActivity(intent);
                    return;
                } catch (Exception ignored) {
                }
            }
        }
        Toast.makeText(this, "Không tìm thấy AutoKit / Zlink / EasyConnection trên đầu xe", Toast.LENGTH_LONG).show();
    }

    private GestureDetector gridSwipeDetector;
    private boolean gridSwipeConsumed = false;

    private void loadCarPlayGridApps() {
        gridSwipeDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                gridSwipeConsumed = false;
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > CarPlayIcons.dp(MainActivity.this, 42)) {
                    gridSwipeConsumed = true;
                    if (dx < 0 && currentGridPage + 1 < totalGridPages) {
                        setGridPage(currentGridPage + 1, 1);
                    } else if (dx > 0 && currentGridPage > 0) {
                        setGridPage(currentGridPage - 1, -1);
                    }
                    return true;
                }
                return false;
            }
        });

        carPlayGridStage.setOnTouchListener((v, event) -> {
            gridSwipeDetector.onTouchEvent(event);
            return true;
        });

        btnPagePrev.setOnClickListener(v -> {
            if (currentGridPage > 0) setGridPage(currentGridPage - 1, -1);
        });
        btnPageNext.setOnClickListener(v -> {
            if (currentGridPage + 1 < totalGridPages) setGridPage(currentGridPage + 1, 1);
        });

        final PackageManager pm = getPackageManager();
        new Thread(() -> {
            final List<CarPlayTile> built = new ArrayList<>();
            built.add(new CarPlayTile("Lịch", CarPlayIcons.ICON_CALENDAR, null, null,
                    this::showAppleCalendarDialog));
            built.add(new CarPlayTile("Bluetooth", CarPlayIcons.ICON_BLUETOOTH, null, null,
                    this::showBluetoothManagerDialog));
            built.add(new CarPlayTile("Nhạc & Video xe", CarPlayIcons.ICON_LOCAL_MEDIA, null, null,
                    this::openLocalMediaBrowser));
            built.add(new CarPlayTile("Tốc độ nổi", CarPlayIcons.ICON_SPEED_BUBBLE, null, null,
                    this::showSpeedBubbleDialog));
            built.add(new CarPlayTile("Hình nền", CarPlayIcons.ICON_WALLPAPER, null, null,
                    () -> showWallpaperPickerPage(true, true)));
            built.add(new CarPlayTile("Cài đặt", CarPlayIcons.ICON_SETTINGS, null, null, () ->
                    openCarSettingsModal(SettingsModalHelper.TAB_WIDGETS)));
            built.add(new CarPlayTile("Thanh tác vụ", CarPlayIcons.ICON_DOCK_CUSTOM, null, null,
                    this::openDockCustomizeDialog));
            built.add(new CarPlayTile("Màn chính", CarPlayIcons.ICON_HOME, null, null,
                    this::showHomeLauncherMenu));
            if (isAnyMirrorAppInstalled(pm)) {
                built.add(new CarPlayTile("CarPlay USB", CarPlayIcons.ICON_AUTOKIT, null, null,
                        this::launchInstalledMirrorApp));
            }

            Intent query = new Intent(Intent.ACTION_MAIN, null);
            query.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);
            List<CarPlayTile> installed = new ArrayList<>();
            String myPkg = getPackageName();
            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (myPkg.equals(pkg)) continue;
                CharSequence labelCs = ri.loadLabel(pm);
                String label = labelCs != null ? labelCs.toString() : pkg;
                installed.add(new CarPlayTile(label, 0, pkg, ri, null));
            }
            Collections.sort(installed, (a, b) -> a.label.compareToIgnoreCase(b.label));
            built.addAll(installed);

            mainHandler.post(() -> {
                if (isFinishing()) return;
                gridTiles.clear();
                gridTiles.addAll(built);
                totalGridPages = Math.max(1, (gridTiles.size() + GRID_PAGE_SIZE - 1) / GRID_PAGE_SIZE);
                if (isShowingAppGrid) {
                    setGridPage(0, 0);
                } else {
                    updateGridPaginationUi();
                }
            });
        }).start();
    }

    private Drawable resolveTileIcon(CarPlayTile tile) {
        if (tile.cachedIcon != null) {
            return tile.cachedIcon;
        }
        if (tile.iconType > 0) {
            tile.cachedIcon = CarPlayIcons.createSquircleIcon(this, tile.iconType, 58);
        } else if (tile.resolveInfo != null) {
            tile.cachedIcon = CarPlayIcons.frameAndroidAppIcon(
                    this, tile.resolveInfo.loadIcon(getPackageManager()), 58);
        }
        return tile.cachedIcon;
    }

    private void setGridPage(int pageIndex, int direction) {
        currentGridPage = Math.max(0, Math.min(totalGridPages - 1, pageIndex));
        carPlayGridStage.removeAllViews();

        int startIdx = currentGridPage * GRID_PAGE_SIZE;
        int endIdx = startIdx + GRID_PAGE_SIZE;
        for (int i = 0; i < gridTiles.size(); i++) {
            if (i < startIdx || i >= endIdx) {
                gridTiles.get(i).cachedIcon = null;
            }
        }

        LinearLayout pageLayout = new LinearLayout(this);
        pageLayout.setOrientation(LinearLayout.VERTICAL);
        pageLayout.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int r = 0; r < GRID_ROWS; r++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            rowLayout.setLayoutParams(rowParams);

            for (int c = 0; c < GRID_COLS; c++) {
                int idx = startIdx + r * GRID_COLS + c;
                View cell = inflater.inflate(R.layout.item_carplay_app, rowLayout, false);
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                cell.setLayoutParams(cellParams);

                if (idx < gridTiles.size()) {
                    final CarPlayTile tile = gridTiles.get(idx);
                    ImageView icon = cell.findViewById(R.id.imgCarPlayIcon);
                    TextView label = cell.findViewById(R.id.txtCarPlayLabel);
                    icon.setImageDrawable(resolveTileIcon(tile));
                    label.setText(tile.label);

                    cell.setClickable(true);
                    cell.setFocusable(true);
                    cell.setOnTouchListener((v, ev) -> {
                        gridSwipeDetector.onTouchEvent(ev);
                        int act = ev.getActionMasked();
                        if ((act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) && gridSwipeConsumed) {
                            gridSwipeConsumed = false;
                            return true;
                        }
                        return false;
                    });
                    cell.setOnClickListener(v -> launchCarPlayTile(tile));
                    cell.setOnLongClickListener(v -> {
                        handleGridTileLongPress(tile);
                        return true;
                    });
                } else {
                    cell.setVisibility(View.INVISIBLE);
                }
                rowLayout.addView(cell);
            }
            pageLayout.addView(rowLayout);
        }

        if (direction != 0) {
            TranslateAnimation anim = new TranslateAnimation(
                    TranslateAnimation.RELATIVE_TO_SELF, direction > 0 ? 0.35f : -0.35f,
                    TranslateAnimation.RELATIVE_TO_SELF, 0f,
                    TranslateAnimation.RELATIVE_TO_SELF, 0f,
                    TranslateAnimation.RELATIVE_TO_SELF, 0f);
            anim.setDuration(180L);
            pageLayout.startAnimation(anim);
        }
        carPlayGridStage.addView(pageLayout);
        updateGridPaginationUi();
    }

    private void handleGridTileLongPress(final CarPlayTile tile) {
        if (tile == null) return;
        final String dockKey = mapTileToDockKey(tile);
        if (dockKey == null) {
            openDockCustomizeDialog();
            return;
        }
        final boolean alreadyPinned = customDockKeys.contains(dockKey);
        String toggleLabel = alreadyPinned
                ? ("Bỏ '" + tile.label + "' khỏi thanh bên trái")
                : ("Thêm '" + tile.label + "' lên thanh bên trái");
        showDarkChoiceDialog(tile.label, new String[]{
                toggleLabel,
                "Tùy chỉnh toàn bộ thanh bên trái",
                "Mở " + tile.label
        }, -1, idx -> {
            if (idx == 0) {
                if (alreadyPinned) {
                    if (customDockKeys.size() <= 1) {
                        Toast.makeText(this, "Thanh trái cần giữ ít nhất 1 biểu tượng", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int removeIdx = customDockKeys.indexOf(dockKey);
                    List<String> updated = DockCustomizer.removeDockKeyAt(customDockKeys, removeIdx);
                    customDockKeys.clear();
                    customDockKeys.addAll(updated);
                    Toast.makeText(this, "Đã bỏ khỏi thanh bên trái", Toast.LENGTH_SHORT).show();
                } else {
                    if (customDockKeys.size() >= DockCustomizer.MAX_DOCK_ITEMS) {
                        Toast.makeText(this, "Tối đa " + DockCustomizer.MAX_DOCK_ITEMS + " biểu tượng trên thanh trái", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    List<String> updated = DockCustomizer.addDockKey(customDockKeys, dockKey);
                    customDockKeys.clear();
                    customDockKeys.addAll(updated);
                    Toast.makeText(this, "Đã ghim lên thanh bên trái", Toast.LENGTH_SHORT).show();
                }
                DockCustomizer.saveDockKeys(getSharedPreferences(PREFS_NAME, MODE_PRIVATE), customDockKeys);
                rebuildDockItems();
            } else if (idx == 1) {
                openDockCustomizeDialog();
            } else if (idx == 2) {
                launchCarPlayTile(tile);
            }
        });
    }

    private static String mapTileToDockKey(CarPlayTile tile) {
        if (tile.packageName != null && !tile.packageName.isEmpty()) {
            return DockCustomizer.PKG_PREFIX + tile.packageName;
        }
        if (tile.iconType == CarPlayIcons.ICON_CALENDAR) return DockCustomizer.KEY_CALENDAR;
        if (tile.iconType == CarPlayIcons.ICON_BLUETOOTH) return DockCustomizer.KEY_BLUETOOTH;
        if (tile.iconType == CarPlayIcons.ICON_LOCAL_MEDIA) return DockCustomizer.KEY_LOCAL;
        if (tile.iconType == CarPlayIcons.ICON_SPEED_BUBBLE) return DockCustomizer.KEY_SPEED;
        if (tile.iconType == CarPlayIcons.ICON_WALLPAPER) return DockCustomizer.KEY_WALLPAPER;
        if (tile.iconType == CarPlayIcons.ICON_SETTINGS) return DockCustomizer.KEY_SETTINGS;
        if (tile.iconType == CarPlayIcons.ICON_HOME) return DockCustomizer.KEY_HOME;
        return null;
    }

    private void launchCarPlayTile(CarPlayTile tile) {
        if (tile.action != null) {
            tile.action.run();
        } else if (tile.packageName != null) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(tile.packageName);
            if (launch != null) {
                try {
                    startActivity(launch);
                } catch (Exception e) {
                    Toast.makeText(this, "Không mở được " + tile.label, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void updateGridPaginationUi() {
        btnPagePrev.setAlpha(currentGridPage > 0 ? 1.0f : 0.35f);
        btnPageNext.setAlpha(currentGridPage + 1 < totalGridPages ? 1.0f : 0.35f);

        layoutPageDots.removeAllViews();
        int dotSize = CarPlayIcons.dp(this, 7);
        int dotGap = CarPlayIcons.dp(this, 6);
        for (int i = 0; i < totalGridPages; i++) {
            final int target = i;
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dotSize, dotSize);
            lp.leftMargin = dotGap;
            lp.rightMargin = dotGap;
            dot.setLayoutParams(lp);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(i == currentGridPage ? 0xFFFFFFFF : 0x55FFFFFF);
            dot.setBackgroundDrawable(circle);
            dot.setOnClickListener(v -> {
                if (target != currentGridPage) {
                    setGridPage(target, target > currentGridPage ? 1 : -1);
                }
            });
            layoutPageDots.addView(dot);
        }
    }

    private void openSettings(String action, String label) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
                Toast.makeText(this, "Không mở được cài đặt " + label, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean hasBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void showBluetoothManagerDialog() {
        if (!isAnyPlaying()) {
            releaseAudioFocusOnly();
        }
        if (Build.VERSION.SDK_INT >= 31 && !hasBluetoothPermissions()) {
            requestPermissions(new String[]{
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE
            }, REQ_BT_PERM);
            return;
        }
        BluetoothAdapter bt = null;
        try {
            bt = BluetoothAdapter.getDefaultAdapter();
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }
        final BluetoothAdapter adapter = bt;
        boolean enabled = false;
        String devName = "CarKitKat";
        int scanMode = BluetoothAdapter.SCAN_MODE_NONE;
        int bondedCount = 0;
        if (adapter != null) {
            try {
                enabled = adapter.isEnabled();
                String rawName = adapter.getName();
                if (rawName != null && !rawName.isEmpty()) {
                    devName = rawName;
                }
                scanMode = adapter.getScanMode();
                Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded != null) {
                    bondedCount = bonded.size();
                }
            } catch (SecurityException ignored) {
            } catch (Exception ignored) {
            }
        }

        String statusTitle;
        if (adapter == null) {
            statusTitle = "Bluetooth • Dùng App BT gốc đầu xe";
        } else if (!enabled) {
            statusTitle = "Bluetooth đang TẮT (" + devName + ")";
        } else if (scanMode == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE) {
            statusTitle = "Bluetooth BẬT • Đang cho ĐT dò tìm (" + devName + ")";
        } else {
            statusTitle = "Bluetooth BẬT • " + devName + " (" + bondedCount + " đã lưu)";
        }

        String[] opts = new String[]{
                btParallelAudioEnabled
                        ? "Song song Bluetooth + Nhạc: ĐANG BẬT (Chạm để tắt)"
                        : "Song song Bluetooth + Nhạc: ĐANG TẮT (Chạm để bật)",
                "Hướng dẫn nghe song song Cảnh báo biển báo ĐT",
                enabled ? "Tắt Bluetooth Android" : "Bật Bluetooth Android ngay",
                "Cho điện thoại dò tìm thấy đầu xe (300 giây)",
                "Thiết bị đã lưu & Quét kết nối (" + bondedCount + ")",
                "Mở App Bluetooth gốc của đầu xe",
                "Mở Cài đặt Bluetooth Android (Hệ thống)"
        };
        showDarkChoiceDialog(statusTitle, opts, -1, idx -> {
            if (idx == 0) {
                toggleBtParallelAudio();
            } else if (idx == 1) {
                BluetoothAudioMixHelper.showTrafficAlertBtGuideDialog(this);
            } else if (idx == 2) {
                if (adapter == null) {
                    launchOemBluetoothApp();
                    return;
                }
                try {
                    if (adapter.isEnabled()) {
                        adapter.disable();
                        Toast.makeText(this, "Đang tắt Bluetooth...", Toast.LENGTH_SHORT).show();
                    } else {
                        adapter.enable();
                        Toast.makeText(this, "Đang bật Bluetooth...", Toast.LENGTH_SHORT).show();
                    }
                    mainHandler.postDelayed(() -> {
                        if (!isFinishing()) showBluetoothManagerDialog();
                    }, 900L);
                } catch (SecurityException e) {
                    openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                } catch (Exception e) {
                    openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                }
            } else if (idx == 3) {
                if (adapter == null) {
                    launchOemBluetoothApp();
                    return;
                }
                try {
                    if (!adapter.isEnabled()) {
                        adapter.enable();
                    }
                    Intent discover = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
                    discover.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
                    startActivity(discover);
                } catch (SecurityException e) {
                    openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                } catch (Exception e) {
                    openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                }
            } else if (idx == 4) {
                if (adapter == null) {
                    Toast.makeText(this, "Chip BT do đầu xe quản lý — mở App BT gốc", Toast.LENGTH_SHORT).show();
                    launchOemBluetoothApp();
                } else {
                    showBluetoothDevicesDialog(adapter);
                }
            } else if (idx == 5) {
                launchOemBluetoothApp();
            } else if (idx == 6) {
                openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
            }
        });
    }

    private void showBluetoothDevicesDialog(final BluetoothAdapter adapter) {
        if (isFinishing()) return;
        try {
            if (!adapter.isEnabled()) {
                adapter.enable();
            }
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }

        final List<BluetoothDevice> devices = new ArrayList<>();
        final List<String> rows = new ArrayList<>();
        try {
            Set<BluetoothDevice> bonded = adapter.getBondedDevices();
            if (bonded != null) {
                for (BluetoothDevice d : bonded) {
                    if (d == null) continue;
                    String rawName = d.getName();
                    String n = rawName != null && !rawName.isEmpty() ? rawName : "Thiết bị Bluetooth";
                    devices.add(d);
                    rows.add("[Đã lưu] " + n + " (" + d.getAddress() + ")");
                }
            }
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }
        if (rows.isEmpty()) {
            rows.add("Đang quét thiết bị Bluetooth xung quanh...");
        }

        final ArrayAdapter<String> listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows);
        ListView lv = new ListView(this);
        lv.setAdapter(listAdapter);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Chọn thiết bị Bluetooth để ghép / kết nối")
                .setView(lv)
                .setPositiveButton("Mở Cài đặt BT", (d, w) -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth"))
                .setNegativeButton("Đóng", null);
        final AlertDialog dialog = builder.create();

        final BroadcastReceiver scanReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                String action = intent.getAction();
                if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                    BluetoothDevice dev = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (dev == null) return;
                    for (BluetoothDevice existing : devices) {
                        if (dev.getAddress().equals(existing.getAddress())) return;
                    }
                    String n = null;
                    try {
                        n = dev.getName();
                    } catch (SecurityException ignored) {
                    } catch (Exception ignored) {
                    }
                    if (n == null || n.isEmpty()) n = "Thiết bị mới";
                    if (devices.isEmpty() && rows.size() == 1 && rows.get(0).startsWith("Đang quét")) {
                        rows.clear();
                    }
                    devices.add(dev);
                    rows.add("[Mới tìm] " + n + " (" + dev.getAddress() + ")");
                    listAdapter.notifyDataSetChanged();
                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                    if (devices.isEmpty()) {
                        rows.clear();
                        rows.add("Không thấy thiết bị mới — thử mở Cho ĐT dò tìm xe");
                        listAdapter.notifyDataSetChanged();
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        try {
            registerReceiver(scanReceiver, filter);
            if (adapter.isDiscovering()) adapter.cancelDiscovery();
            adapter.startDiscovery();
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }

        lv.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < 0 || pos >= devices.size()) return;
            BluetoothDevice chosen = devices.get(pos);
            try {
                adapter.cancelDiscovery();
            } catch (SecurityException ignored) {
            } catch (Exception ignored) {
            }
            dialog.dismiss();
            try {
                if (chosen.getBondState() == BluetoothDevice.BOND_BONDED) {
                    connectBluetoothProfiles(adapter, chosen);
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    boolean started = chosen.createBond();
                    String name = chosen.getName() != null ? chosen.getName() : chosen.getAddress();
                    Toast.makeText(this,
                            started ? ("Đang ghép đôi với " + name + "...") : "Mở Cài đặt BT để ghép đôi",
                            Toast.LENGTH_SHORT).show();
                    if (!started) openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                } else {
                    openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
                }
            } catch (SecurityException e) {
                openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
            } catch (Exception e) {
                openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
            }
        });

        dialog.setOnDismissListener(d -> {
            try {
                adapter.cancelDiscovery();
            } catch (SecurityException ignored) {
            } catch (Exception ignored) {
            }
            try {
                unregisterReceiver(scanReceiver);
            } catch (Exception ignored) {
            }
        });
        dialog.show();
    }

    private void connectBluetoothProfiles(final BluetoothAdapter adapter, final BluetoothDevice device) {
        String name = device.getAddress();
        try {
            String rawName = device.getName();
            if (rawName != null && !rawName.isEmpty()) {
                name = rawName;
            }
        } catch (SecurityException ignored) {
        } catch (Exception ignored) {
        }
        Toast.makeText(this, "Đang kết nối âm thanh A2DP/HFP & mạng BT tới " + name + "...", Toast.LENGTH_SHORT).show();
        final String devName = name;
        BluetoothAudioMixHelper.connectHeadUnitBluetoothProfiles(this, adapter, device, () -> {
            Toast.makeText(this, "Mở Cài đặt BT để chọn " + devName, Toast.LENGTH_SHORT).show();
            openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
        });
    }

    private void launchOemBluetoothApp() {
        if (btParallelAudioEnabled) {
            releaseAudioFocusOnly();
            if (isAnyPlaying()) {
                syncBackgroundAudioService(true);
                Toast.makeText(this, "Đang mở Bluetooth — nhạc app vẫn giữ phát song song", Toast.LENGTH_SHORT).show();
            }
        } else if (isAnyPlaying()) {
            pauseActivePlayback();
        } else {
            releaseAudioFocusOnly();
        }
        PackageManager pm = getPackageManager();
        String[] knownBtPkgs = new String[]{
                "com.xyauto.bt", "com.syu.bt", "com.ts.bt", "com.tw.bt",
                "com.forfan.bt", "com.nwd.bt", "com.goodocom.gocsdk",
                "com.qf.bt", "com.car.bt", "com.autochips.bluetooth", "com.mediatek.bluetooth"
        };
        for (String pkg : knownBtPkgs) {
            try {
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i != null) {
                    startActivity(i);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        try {
            Intent query = new Intent(Intent.ACTION_MAIN, null);
            query.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);
            String myPkg = getPackageName();
            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (myPkg.equals(pkg) || "com.android.settings".equals(pkg)) continue;
                String pkgLower = pkg.toLowerCase(Locale.ROOT);
                CharSequence lblCs = ri.loadLabel(pm);
                String lblLower = lblCs != null ? lblCs.toString().toLowerCase(Locale.ROOT) : "";
                if (pkgLower.contains(".bt") || pkgLower.contains("bluetooth") || pkgLower.contains("goc")
                        || lblLower.contains("bluetooth") || lblLower.contains("bt music") || lblLower.contains("bt phone")) {
                    Intent launch = pm.getLaunchIntentForPackage(pkg);
                    if (launch != null) {
                        startActivity(launch);
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth");
    }

    private ResolveInfo resolveDefaultHomeInfo() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        try {
            return getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isDefaultHomeLauncher() {
        ResolveInfo res = resolveDefaultHomeInfo();
        return res != null && res.activityInfo != null
                && getPackageName().equals(res.activityInfo.packageName);
    }

    private void showHomeLauncherMenu() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean autoBoot = prefs.getBoolean(KEY_AUTO_START_BOOT, true);
        ResolveInfo currentHome = resolveDefaultHomeInfo();
        final String curPkg = (currentHome != null && currentHome.activityInfo != null)
                ? currentHome.activityInfo.packageName
                : null;
        final boolean isMine = curPkg != null && getPackageName().equals(curPkg);
        final boolean hasLockedOldHome = curPkg != null && !isMine && !"android".equals(curPkg);

        String title;
        if (isMine) {
            title = "Màn hình chính: Đang dùng Car Launcher";
        } else if (hasLockedOldHome) {
            CharSequence lbl = currentHome.loadLabel(getPackageManager());
            title = "Màn chính hiện tại: " + (lbl != null ? lbl : curPkg);
        } else {
            title = "Đặt làm Màn hình chính (Home)";
        }

        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            labels.add(isMine ? "Đổi lại Launcher mặc định khác" : "Chọn Car Launcher làm Màn hình chính");
            actions.add(() -> {
                try {
                    startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                } catch (Exception e) {
                    launchSystemHomePicker();
                }
            });
        } else {
            if (isMine) {
                labels.add("Đổi về màn hình gốc (Xóa mặc định Car Launcher)");
                actions.add(() -> openAppDetailsForPackage(getPackageName()));
            } else if (hasLockedOldHome) {
                CharSequence lbl = currentHome.loadLabel(getPackageManager());
                labels.add("Bước 1: Xóa mặc định (" + (lbl != null ? lbl : curPkg) + ")");
                actions.add(() -> openAppDetailsForPackage(curPkg));
                labels.add("Bước 2: Chọn Car Launcher -> Luôn chọn");
                actions.add(this::launchSystemHomePicker);
            } else {
                labels.add("Đặt làm Màn chính (Chọn Car Launcher -> Luôn chọn)");
                actions.add(this::launchSystemHomePicker);
            }
        }

        labels.add("Tự mở khi bật khóa xe: " + (autoBoot ? "Đang BẬT" : "Đang TẮT"));
        actions.add(() -> {
            boolean next = !prefs.getBoolean(KEY_AUTO_START_BOOT, true);
            prefs.edit().putBoolean(KEY_AUTO_START_BOOT, next).apply();
            Toast.makeText(this, next
                    ? "Đã BẬT tự mở Car Launcher khi khởi động đầu xe"
                    : "Đã TẮT tự mở khi khởi động đầu xe", Toast.LENGTH_SHORT).show();
        });

        showDarkChoiceDialog(title, labels.toArray(new String[0]), -1, idx -> {
            if (idx >= 0 && idx < actions.size()) {
                actions.get(idx).run();
            }
        });
    }

    private void openAppDetailsForPackage(String pkg) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            startActivity(i);
            Toast.makeText(this, "Kéo xuống bấm 'Xóa mặc định' (Clear defaults), rồi bấm nút Home", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            openSettings(Settings.ACTION_SETTINGS, "Ứng dụng");
        }
    }

    private void launchSystemHomePicker() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
        } catch (Exception e) {
            Toast.makeText(this, "Hãy bấm nút Home vật lý trên đầu xe rồi chọn Car Launcher -> Luôn chọn", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (webCustomView != null && youtubeWebView != null && webCustomCallback != null) {
            webFullscreenContainer.removeView(webCustomView);
            webFullscreenContainer.setVisibility(View.GONE);
            webCustomView = null;
            webCustomCallback.onCustomViewHidden();
            webCustomCallback = null;
        }
        if (layoutRemoteSheet != null) layoutRemoteSheet.setVisibility(View.GONE);
        if (layoutSearchResults != null) layoutSearchResults.setVisibility(View.GONE);
        if (isRouteExpanded) setRouteExpanded(false);
        if (isFullscreen) setFullscreen(false);
        if (isShowingWallpaperPicker) hideWallpaperPickerLayoutOnly();
        boolean openGrid = intent != null && intent.getBooleanExtra(EXTRA_OPEN_APP_GRID, false);
        if (isShowingAppGrid != openGrid) {
            showAppGridPage(openGrid);
        }
        enableImmersiveMode();
    }

    @Override
    public void onBackPressed() {
        if (webCustomView != null && youtubeWebView != null && webCustomCallback != null) {
            webFullscreenContainer.removeView(webCustomView);
            webFullscreenContainer.setVisibility(View.GONE);
            webCustomView = null;
            webCustomCallback.onCustomViewHidden();
            webCustomCallback = null;
            enableImmersiveMode();
            return;
        }
        if (layoutRemoteSheet.getVisibility() == View.VISIBLE) {
            hideRemoteSheet();
            return;
        }
        if (sideKeyboardVisible) {
            hideOneSideKeyboard();
            return;
        }
        hideYtSuggestPanel();
        if (layoutSearchResults.getVisibility() == View.VISIBLE) {
            layoutSearchResults.setVisibility(View.GONE);
            return;
        }
        if (layoutMapTypePopover != null && layoutMapTypePopover.getVisibility() == View.VISIBLE) {
            layoutMapTypePopover.setVisibility(View.GONE);
            return;
        }
        if (layoutMapStepsSheet != null && layoutMapStepsSheet.getVisibility() == View.VISIBLE) {
            layoutMapStepsSheet.setVisibility(View.GONE);
            return;
        }
        if (isRouteExpanded) {
            setRouteExpanded(false);
            return;
        }
        if (isShowingWallpaperPicker) {
            showWallpaperPickerPage(false, false);
            return;
        }
        if (isShowingAppGrid) {
            showAppGridPage(false);
            return;
        }
        if (isFullscreen) {
            setFullscreen(false);
            return;
        }
        if (isDefaultHomeLauncher()) {
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_OVERLAY_PERM) {
            if (SpeedBubbleService.canDrawSystemOverlay(this)) {
                setSystemSpeedBubbleEnabled(true);
                Toast.makeText(this, "Đã bật bong bóng tốc độ nổi trên mọi app!", Toast.LENGTH_SHORT).show();
            } else {
                setSystemSpeedBubbleEnabled(false);
                Toast.makeText(this, "Chưa cấp quyền Vẽ trên ứng dụng khác", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_OVERLAY_PERM_VIRTUAL_NAV) {
            if (SpeedBubbleService.canDrawSystemOverlay(this)) {
                applyVirtualNavEnabled(true);
                Toast.makeText(this, "Đã bật phím ảo bên trái màn hình!", Toast.LENGTH_SHORT).show();
            } else {
                applyVirtualNavEnabled(false);
                Toast.makeText(this, "Chưa cấp quyền Vẽ trên ứng dụng khác", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        launcherVisible = true;
        enableImmersiveMode();
        if (bluetoothAudioMixHelper != null) {
            bluetoothAudioMixHelper.start();
        }
        registerNetworkStatusMonitor();
        updateSignalAndRemoteStatus();
        initSteeringWheelSessionOnly();
        if (isAnyPlaying()) {
            claimSteeringWheelMediaFocus();
            applyCurrentMixedVolumeToPlayer();
        }
        if (youtubeWebView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB && webEngineActive) {
            youtubeWebView.onResume();
        }
        mainHandler.removeCallbacks(clockTick);
        mainHandler.post(clockTick);
        startGpsUpdates();
        updateSpeedUi(latestSpeedKmh);
        if (speedBubbleView != null && inAppSpeedBubbleEnabled) {
            speedBubbleView.setVisibility(View.VISIBLE);
            speedBubbleView.invalidate();
        }
        if (sysSpeedBubbleEnabled) {
            SpeedBubbleService.syncOverlay(this, false, getDisplaySpeedKmh());
        }
        if (virtualNavEnabled) {
            VirtualNavService.syncOverlay(this, true);
        }
        SettingsModalHelper.refreshActiveIfOpen();
        refreshUsbStorageAndMediaAsync(false);
    }

    @Override
    protected void onPause() {
        launcherVisible = false;
        super.onPause();
        mainHandler.removeCallbacks(clockTick);
        stopGpsUpdates();
        if (telemetryDirty) {
            tripTracker.saveToPrefs(getSharedPreferences(PREFS_NAME, MODE_PRIVATE));
            telemetryDirty = false;
        }
        if (oneSideKeyboard != null) {
            oneSideKeyboard.stopRepeatDelete();
        }
        if (sysSpeedBubbleEnabled) {
            SpeedBubbleService.syncOverlay(this, true, getDisplaySpeedKmh());
        }
        if (!backgroundAudioEnabled && player != null) {
            player.pause();
        }
        if (youtubeWebView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB && webEngineActive) {
            if (!backgroundAudioEnabled) {
                evalWebJs(webFallbackMobileMode
                        ? "var v=document.querySelector('video');if(v){window.__carUserPaused=true;v.pause();}"
                        : "ytPause();");
                youtubeWebView.onPause();
            }
        }
        syncBackgroundAudioService(isAnyPlaying());
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW || level >= TRIM_MEMORY_UI_HIDDEN) {
            if (!isShowingAppGrid) {
                clearHiddenGridMemory();
            }
            CarPlayRouteView.clearSharedTileCache();
            if (wallpaperView != null && level >= TRIM_MEMORY_UI_HIDDEN) {
                wallpaperView.releaseCache();
            }
        }
    }

    @Override
    protected void onDestroy() {
        launcherRunning = false;
        launcherVisible = false;
        if (activeInstance == this) {
            activeInstance = null;
        }
        super.onDestroy();
        mainHandler.removeCallbacks(clockTick);
        mainHandler.removeCallbacks(hideSeekBadgeTask);
        mainHandler.removeCallbacks(remoteSheetRefreshTask);
        stopRouteSimulation();
        MediaButtonReceiver.setActiveHandler(null);
        releaseSteeringWheelMediaFocus();
        unregisterNetworkStatusMonitor();
        unregisterUsbStorageMonitor();
        BackgroundAudioService.stopService(this);
        if (bluetoothAudioMixHelper != null) {
            bluetoothAudioMixHelper.stop();
            bluetoothAudioMixHelper = null;
        }
        if (voiceNavigator != null) {
            voiceNavigator.shutdown();
            voiceNavigator = null;
        }
        CarPlayRouteView.clearSharedTileCache();
        unregisterCarPlayNsdService();
        if (remoteServer != null) remoteServer.stop();
        if (carHotspotHelper != null) carHotspotHelper.stopHotspot();
        if (offlineVectorTileProvider != null) offlineVectorTileProvider.close();
        if (offlinePlaceIndex != null) offlinePlaceIndex.close();
        if (trafficAlertStore != null) trafficAlertStore.close();
        if (player != null) player.release();
        if (youtubeWebView != null) {
            youtubeWebView.loadUrl("about:blank");
            youtubeWebView.destroy();
        }
        if (ytResolver != null) ytResolver.shutdown();
        thumbExecutor.shutdownNow();
        ytThumbCache.evictAll();
    }

    private static final class CarPlayTile {
        final String label;
        final int iconType;
        final String packageName;
        final ResolveInfo resolveInfo;
        final Runnable action;
        Drawable cachedIcon;

        CarPlayTile(String label, int iconType, String packageName, ResolveInfo resolveInfo, Runnable action) {
            this.label = label;
            this.iconType = iconType;
            this.packageName = packageName;
            this.resolveInfo = resolveInfo;
            this.action = action;
        }
    }
}
