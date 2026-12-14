package com.car.kitkatlauncher;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.ref.WeakReference;

/**
 * Clean two-pane CarPlay Settings modal (left category sidebar + right detail cards),
 * modeled directly on modern automotive launchers and compatible down to Android 4.1 (API 16).
 */
public final class SettingsModalHelper {

    public static final int TAB_WIDGETS = 0;
    public static final int TAB_APPEARANCE = 1;
    public static final int TAB_MAP = 2;
    public static final int TAB_NAVIGATION = 3;
    public static final int TAB_AUDIO = 4;
    public static final int TAB_DOCK = 5;
    public static final int TAB_SYSTEM = 6;

    private static WeakReference<Dialog> activeDialogRef;
    private static WeakReference<Runnable> activeRefreshRef;

    public interface HostBridge {
        boolean isSpeedGaugeShown();
        void setSpeedGaugeShown(boolean shown);

        boolean isTripStatsShown();
        void setTripStatsShown(boolean shown);

        int getGpsSpeedOffsetKmh();
        void setGpsSpeedOffsetKmh(int offsetKmh);

        int getRawGpsSpeedKmh();
        int getDisplaySpeedKmh();

        boolean isInAppBubbleEnabled();
        void setInAppBubbleEnabled(boolean enabled);

        boolean isSysBubbleEnabled();
        void toggleSysBubble();

        void resetBubblePosition();

        boolean isRightPanelVisible();
        void setRightPanelVisible(boolean visible);

        void openWallpaperPicker();
        void resetSplitLayoutDefaults();

        boolean isMapDarkStyle();
        void setMapDarkStyle(boolean dark);

        boolean isMap3DEnabled();
        void setMap3DEnabled(boolean enabled3D);

        boolean isMapHeadingUp();
        void setMapHeadingUp(boolean headingUp);

        boolean isVoiceNavEnabled();
        void setVoiceNavEnabled(boolean enabled);

        MapDisplaySettings getMapDisplaySettings();
        void applyAndSaveMapDisplaySettings();

        boolean isVirtualNavEnabled();
        void setVirtualNavEnabled(boolean enabled);
        boolean isAccessibilityBackReady();
        void openAccessibilitySettings();

        boolean isBackgroundAudioEnabled();
        void setBackgroundAudioEnabled(boolean enabled);

        boolean isBtParallelAudioEnabled();
        void setBtParallelAudioEnabled(boolean enabled);

        boolean isRandomNextEnabled();
        void setRandomNextEnabled(boolean enabled);

        void openBluetoothManager();

        int getDockWidthDp();
        int getDockItemCount();
        void openDockCustomizeDialog();

        int getSideKeyboardMode();
        void setSideKeyboardMode(int mode);

        void openRemoteQrSheet();
        void openDefaultHomePicker();
        void openAndroidSystemSettings();
        String getAppVersionLabel();
        void onModalDismissed();
    }

    private static final String[] TAB_TITLES = {
            "Tiện ích màn hình",
            "Giao diện",
            "Cài đặt bản đồ",
            "Cài đặt dẫn đường",
            "Âm thanh & Bluetooth",
            "Nút Home & phím",
            "Tác giả & Hệ thống"
    };

    private static final int[] TAB_COLORS = {
            0xFFFF9F0A, // Amber widgets/GPS
            0xFFFF453A, // Coral appearance
            0xFF00B4D8, // Teal map/offline
            0xFF2563EB, // Royal Blue navigation
            0xFFBF5AF2, // Purple audio/BT
            0xFF0A84FF, // Blue home/virtual nav/keys
            0xFFEAB308  // Gold verified author & system
    };

    private SettingsModalHelper() {
    }

    public static boolean dismissActiveIfShowing() {
        Dialog dlg = activeDialogRef != null ? activeDialogRef.get() : null;
        if (dlg != null && dlg.isShowing()) {
            dlg.dismiss();
            return true;
        }
        return false;
    }

    public static void refreshActiveIfOpen() {
        Dialog dlg = activeDialogRef != null ? activeDialogRef.get() : null;
        Runnable r = activeRefreshRef != null ? activeRefreshRef.get() : null;
        if (dlg != null && dlg.isShowing() && r != null) {
            r.run();
        }
    }

    public static void show(final Activity activity, final int initialTab, final HostBridge host) {
        if (activity == null || activity.isFinishing() || host == null) return;

        final Handler handler = new Handler(Looper.getMainLooper());
        final int[] activeTab = {Math.max(0, Math.min(TAB_TITLES.length - 1, initialTab))};
        final boolean[] closed = {false};

        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int modalW = Math.min(CarPlayIcons.dp(activity, 720), Math.round(dm.widthPixels * 0.90f));
        int modalH = Math.min(CarPlayIcons.dp(activity, 490), Math.round(dm.heightPixels * 0.89f));

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity, 16), dp(activity, 12), dp(activity, 16), dp(activity, 14));
        root.setBackgroundDrawable(makePanelBg(activity, 0xF50B1324, 0x36FFFFFF, 22));

        // Header
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(activity, 10));

        ImageView gearIv = new ImageView(activity);
        gearIv.setImageDrawable(buildCategoryBadge(activity, TAB_COLORS[4], TAB_SYSTEM, 28, true));
        LinearLayout.LayoutParams gearLp = new LinearLayout.LayoutParams(dp(activity, 28), dp(activity, 28));
        header.addView(gearIv, gearLp);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("Cài đặt");
        tvTitle.setTextColor(0xFFFFFFFF);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = dp(activity, 10);
        header.addView(tvTitle, titleLp);

        TextView btnClose = new TextView(activity);
        btnClose.setText("✕");
        btnClose.setTextColor(0xFFE5E7EB);
        btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setBackgroundDrawable(makeCircleBg(activity, 0xFF1A243B, 0x28FFFFFF));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 32));
        header.addView(btnClose, closeLp);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Body split: Left sidebar + Right content container
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(body, bodyLp);

        ScrollView sideScroll = new ScrollView(activity);
        sideScroll.setVerticalScrollBarEnabled(false);
        LinearLayout sideCol = new LinearLayout(activity);
        sideCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout sideList = new LinearLayout(activity);
        sideList.setOrientation(LinearLayout.VERTICAL);
        sideScroll.addView(sideList);
        LinearLayout.LayoutParams sideScrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sideCol.addView(sideScroll, sideScrollLp);

        LinearLayout authorFooter = new LinearLayout(activity);
        authorFooter.setOrientation(LinearLayout.HORIZONTAL);
        authorFooter.setGravity(Gravity.CENTER_VERTICAL);
        authorFooter.setPadding(dp(activity, 9), dp(activity, 6), dp(activity, 9), dp(activity, 6));
        authorFooter.setBackgroundDrawable(makePanelBg(activity, 0xFF101C33, 0x30EAB308, 11));
        ImageView footerSeal = new ImageView(activity);
        footerSeal.setImageDrawable(buildCertificateEmblem(activity, 1, 18));
        authorFooter.addView(footerSeal, new LinearLayout.LayoutParams(dp(activity, 18), dp(activity, 18)));
        TextView footerTxt = new TextView(activity);
        footerTxt.setText("Cường Trịnh ✓");
        footerTxt.setTextColor(0xFFFDE68A);
        footerTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        footerTxt.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams ftLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ftLp.leftMargin = dp(activity, 6);
        authorFooter.addView(footerTxt, ftLp);
        LinearLayout.LayoutParams afLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        afLp.topMargin = dp(activity, 6);
        sideCol.addView(authorFooter, afLp);

        LinearLayout.LayoutParams sideLp = new LinearLayout.LayoutParams(
                dp(activity, 194), ViewGroup.LayoutParams.MATCH_PARENT);
        sideLp.rightMargin = dp(activity, 12);
        body.addView(sideCol, sideLp);

        ScrollView detailScroll = new ScrollView(activity);
        detailScroll.setBackgroundDrawable(makePanelBg(activity, 0xFF0E172C, 0x22FFFFFF, 16));
        detailScroll.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        final LinearLayout detailPane = new LinearLayout(activity);
        detailPane.setOrientation(LinearLayout.VERTICAL);
        detailScroll.addView(detailPane, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        body.addView(detailScroll, detailLp);

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(root, new ViewGroup.LayoutParams(modalW, modalH));
        dialog.setCanceledOnTouchOutside(true);

        final LinearLayout[] sideItems = new LinearLayout[TAB_TITLES.length];
        final TextView[] liveGpsTextHolder = new TextView[1];

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            if (closed[0]) return;
            for (int i = 0; i < sideItems.length; i++) {
                boolean selected = (i == activeTab[0]);
                sideItems[i].setBackgroundDrawable(makePanelBg(
                        activity,
                        selected ? 0xFF102442 : 0xFF121C33,
                        selected ? 0xFF06C4FF : 0x1AFFFFFF,
                        13,
                        selected ? 1.6f : 1.0f));
            }
            detailPane.removeAllViews();
            liveGpsTextHolder[0] = null;
            detailScroll.scrollTo(0, 0);

            switch (activeTab[0]) {
                case TAB_WIDGETS:
                    renderWidgetsTab(activity, detailPane, host, dialog, renderRef[0], liveGpsTextHolder);
                    break;
                case TAB_APPEARANCE:
                    renderAppearanceTab(activity, detailPane, host, dialog, renderRef[0]);
                    break;
                case TAB_MAP:
                    renderMapTab(activity, detailPane, host, dialog, renderRef[0]);
                    break;
                case TAB_NAVIGATION:
                    renderNavigationTab(activity, detailPane, host, renderRef[0]);
                    break;
                case TAB_AUDIO:
                    renderAudioTab(activity, detailPane, host, dialog, renderRef[0]);
                    break;
                case TAB_DOCK:
                    renderDockTab(activity, detailPane, host, dialog, renderRef[0]);
                    break;
                case TAB_SYSTEM:
                    renderSystemTab(activity, detailPane, host, dialog);
                    break;
            }
        };

        for (int i = 0; i < TAB_TITLES.length; i++) {
            final int tabIdx = i;
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(activity, 9), dp(activity, 7), dp(activity, 9), dp(activity, 7));

            ImageView iv = new ImageView(activity);
            iv.setImageDrawable(buildCategoryBadge(activity, TAB_COLORS[i], i, 24, false));
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(activity, 24), dp(activity, 24));
            item.addView(iv, ivLp);

            TextView tv = new TextView(activity);
            tv.setText(TAB_TITLES[i]);
            tv.setTextColor(0xFFFFFFFF);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
            tv.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvLp.leftMargin = dp(activity, 8);
            item.addView(tv, tvLp);

            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) itemLp.topMargin = dp(activity, 5);
            item.setOnClickListener(v -> {
                if (activeTab[0] != tabIdx) {
                    activeTab[0] = tabIdx;
                    renderRef[0].run();
                }
            });
            sideItems[i] = item;
            sideList.addView(item, itemLp);
        }
        authorFooter.setOnClickListener(v -> {
            if (activeTab[0] != TAB_SYSTEM) {
                activeTab[0] = TAB_SYSTEM;
                renderRef[0].run();
            }
        });

        renderRef[0].run();
        activeDialogRef = new WeakReference<>(dialog);
        activeRefreshRef = new WeakReference<>(renderRef[0]);

        final Runnable liveTicker = new Runnable() {
            @Override
            public void run() {
                if (closed[0]) return;
                if (activeTab[0] == TAB_WIDGETS && liveGpsTextHolder[0] != null) {
                    liveGpsTextHolder[0].setText("GPS " + host.getRawGpsSpeedKmh()
                            + " • Hiển thị " + host.getDisplaySpeedKmh() + " km/h");
                }
                handler.postDelayed(this, 500L);
            }
        };
        handler.postDelayed(liveTicker, 500L);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.setOnDismissListener(d -> {
            closed[0] = true;
            if (activeDialogRef != null && activeDialogRef.get() == dialog) {
                activeDialogRef = null;
                activeRefreshRef = null;
            }
            handler.removeCallbacksAndMessages(null);
            host.onModalDismissed();
        });

        dialog.show();
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setLayout(modalW, modalH);
            win.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        }
    }

    private static void renderWidgetsTab(
            final Activity act, LinearLayout pane, final HostBridge host,
            final Dialog dialog, final Runnable rerender, final TextView[] liveGpsOut) {
        // 1. Đồng hồ tốc độ Bật / Tắt
        boolean gaugeOn = host.isSpeedGaugeShown();
        addSectionHeaderWithBadge(act, pane, "Đồng hồ tốc độ",
                gaugeOn ? "Đang bật" : "Đang tắt", gaugeOn);
        addDescription(act, pane,
                "Hiện tốc độ xe (GPS) bằng đồng hồ trên màn hình chính. Tắt đi thì thẻ chỉ giữ thông tin GPS.");
        addTwoButtonToggle(act, pane, "Bật", "Tắt", gaugeOn, enabled -> {
            host.setSpeedGaugeShown(enabled);
            rerender.run();
        });

        addSectionGap(act, pane);

        // 2. Quãng đường & thời gian lái Bật / Tắt
        boolean statsOn = host.isTripStatsShown();
        addSectionTitle(act, pane, "Quãng đường & thời gian lái");
        addDescription(act, pane,
                "Chuyến đi, hôm nay, lái xe, tốc độ trung bình hai bên đồng hồ. Ẩn đi thì đồng hồ to hơn.");
        addTwoButtonToggle(act, pane, "Bật", "Tắt", statsOn, enabled -> {
            host.setTripStatsShown(enabled);
            rerender.run();
        });

        addSectionGap(act, pane);

        // 3. Chỉnh số trên đồng hồ GPS (- / 0 km/h / + / Về 0)
        addSectionTitle(act, pane, "Chỉnh số trên đồng hồ GPS");
        LinearLayout calRow = new LinearLayout(act);
        calRow.setOrientation(LinearLayout.HORIZONTAL);
        calRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams calLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        calLp.topMargin = dp(act, 8);

        TextView btnMinus = makeActionPill(act, "−", 0xFF0E1D34, 0xFF06C4FF, 0xFFFFFFFF);
        btnMinus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        calRow.addView(btnMinus, new LinearLayout.LayoutParams(dp(act, 48), dp(act, 42)));

        final TextView tvOffset = new TextView(act);
        tvOffset.setText(TripTelemetryTracker.formatSpeedOffset(host.getGpsSpeedOffsetKmh()));
        tvOffset.setTextColor(0xFF06C4FF);
        tvOffset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvOffset.setTypeface(null, Typeface.BOLD);
        tvOffset.setGravity(Gravity.CENTER);
        calRow.addView(tvOffset, new LinearLayout.LayoutParams(0, dp(act, 42), 1f));

        TextView btnPlus = makeActionPill(act, "+", 0xFF0E1D34, 0xFF06C4FF, 0xFFFFFFFF);
        btnPlus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        calRow.addView(btnPlus, new LinearLayout.LayoutParams(dp(act, 48), dp(act, 42)));

        TextView btnResetZero = makeActionPill(act, "Về 0", 0xFF141E33, 0x30FFFFFF, 0xFFE5E7EB);
        LinearLayout.LayoutParams zeroLp = new LinearLayout.LayoutParams(dp(act, 62), dp(act, 42));
        zeroLp.leftMargin = dp(act, 8);
        calRow.addView(btnResetZero, zeroLp);

        pane.addView(calRow, calLp);

        final TextView tvLiveGps = new TextView(act);
        tvLiveGps.setTextColor(0xFF7D91B0);
        tvLiveGps.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvLiveGps.setText("GPS " + host.getRawGpsSpeedKmh()
                + " • Hiển thị " + host.getDisplaySpeedKmh() + " km/h");
        liveGpsOut[0] = tvLiveGps;

        View.OnClickListener applyOffsetRefresh = v -> {
            tvOffset.setText(TripTelemetryTracker.formatSpeedOffset(host.getGpsSpeedOffsetKmh()));
            tvLiveGps.setText("GPS " + host.getRawGpsSpeedKmh()
                    + " • Hiển thị " + host.getDisplaySpeedKmh() + " km/h");
        };
        btnMinus.setOnClickListener(v -> {
            host.setGpsSpeedOffsetKmh(host.getGpsSpeedOffsetKmh() - 1);
            applyOffsetRefresh.onClick(v);
        });
        btnPlus.setOnClickListener(v -> {
            host.setGpsSpeedOffsetKmh(host.getGpsSpeedOffsetKmh() + 1);
            applyOffsetRefresh.onClick(v);
        });
        btnResetZero.setOnClickListener(v -> {
            host.setGpsSpeedOffsetKmh(0);
            applyOffsetRefresh.onClick(v);
        });

        addHintBullet(act, pane, "• GPS chạy NHANH hơn đồng hồ xe → bấm −");
        addHintBullet(act, pane, "• GPS chạy CHẬM hơn đồng hồ xe → bấm +");
        LinearLayout.LayoutParams liveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        liveLp.topMargin = dp(act, 5);
        pane.addView(tvLiveGps, liveLp);

        addSectionGap(act, pane);

        // 4. Bong bóng tốc độ (chỉ xem tốc độ, bỏ toàn bộ giới hạn)
        addSectionTitle(act, pane, "Bong bóng tốc độ (chỉ xem tốc độ)");
        addDescription(act, pane,
                "Hiển thị tối giản tốc độ thực tế trên bản đồ hoặc nổi trên các ứng dụng khác.");
        addTwoButtonToggle(act, pane, "Hiện trên Bản đồ", "Ẩn trên Bản đồ", host.isInAppBubbleEnabled(),
                enabled -> {
                    host.setInAppBubbleEnabled(enabled);
                    rerender.run();
                });

        LinearLayout sysRow = new LinearLayout(act);
        sysRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sysLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sysLp.topMargin = dp(act, 8);

        boolean sysOn = host.isSysBubbleEnabled();
        TextView btnSys = makeActionPill(act,
                sysOn ? "Nổi trên mọi app: ĐANG BẬT" : "Nổi trên mọi app: ĐANG TẮT",
                sysOn ? 0x1A06C4FF : 0xFF141E33,
                sysOn ? 0xFF06C4FF : 0x2AFFFFFF,
                sysOn ? 0xFF06C4FF : 0xFFE5E7EB);
        btnSys.setOnClickListener(v -> {
            host.toggleSysBubble();
            rerender.run();
        });
        sysRow.addView(btnSys, new LinearLayout.LayoutParams(0, dp(act, 38), 1.3f));

        TextView btnResetPos = makeActionPill(act, "Về góc mặc định", 0xFF141E33, 0x2AFFFFFF, 0xFFE5E7EB);
        btnResetPos.setOnClickListener(v -> {
            host.resetBubblePosition();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(0, dp(act, 38), 1f);
        rpLp.leftMargin = dp(act, 8);
        sysRow.addView(btnResetPos, rpLp);

        pane.addView(sysRow, sysLp);
    }

    private static void renderAppearanceTab(
            final Activity act, LinearLayout pane, final HostBridge host,
            final Dialog dialog, final Runnable rerender) {
        addSectionTitle(act, pane, "Hình nền CarPlay");
        addDescription(act, pane,
                "Chọn hình nền động Apple CarPlay hoặc ảnh nền riêng phù hợp nội thất xe.");
        addFullButton(act, pane, "Mở bộ chọn Hình nền", true, () -> {
            dialog.dismiss();
            host.openWallpaperPicker();
        });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Cột công cụ & Đang phát (bên phải)");
        addDescription(act, pane,
                "Ẩn cột bên phải khi muốn khung YouTube hoặc Bản đồ mở rộng tối đa.");
        addTwoButtonToggle(act, pane, "Hiện cột phải", "Ẩn cột phải", host.isRightPanelVisible(),
                enabled -> {
                    host.setRightPanelVisible(enabled);
                    rerender.run();
                });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Tỷ lệ chia khung màn hình");
        addDescription(act, pane,
                "Đặt lại kích thước thanh trái và tỷ lệ chia khung trái / phải về mức chuẩn.");
        addFullButton(act, pane, "Khôi phục bố cục mặc định", false, () -> {
            host.resetSplitLayoutDefaults();
            rerender.run();
        });
    }

    private static void renderMapTab(
            final Activity act, LinearLayout pane, final HostBridge host,
            final Dialog dialog, final Runnable rerender) {
        final MapDisplaySettings ms = host.getMapDisplaySettings();

        // 1. Loại bản đồ (Chuẩn / Đêm / Vệ tinh / Giao thông)
        addSectionTitle(act, pane, "Loại bản đồ");
        LinearLayout typeRow = new LinearLayout(act);
        typeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(act, 8);
        String[] typeLabels = {"Chuẩn (Sáng)", "Đêm (Tối)", "Vệ tinh", "Giao thông"};
        for (int i = 0; i < 4; i++) {
            final int typeVal = i;
            boolean active = ms.mapType == typeVal;
            TextView pill = makeActionPill(act, typeLabels[i],
                    active ? 0x1A06C4FF : 0xFF131D33,
                    active ? 0xFF06C4FF : 0x26FFFFFF,
                    active ? 0xFF06C4FF : 0xFFE5E7EB);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
            pill.setOnClickListener(v -> {
                ms.mapType = typeVal;
                host.setMapDarkStyle(typeVal == MapDisplaySettings.MAP_TYPE_DARK);
                host.applyAndSaveMapDisplaySettings();
                rerender.run();
            });
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(act, 36), 1f);
            if (i > 0) pLp.leftMargin = dp(act, 6);
            typeRow.addView(pill, pLp);
        }
        pane.addView(typeRow, trLp);

        addSectionGap(act, pane);

        // 2. Chế độ xem 2D/3D & Xoay hướng xe
        addSectionTitle(act, pane, "Chế độ xem bản đồ & Hướng xe");
        addTwoButtonToggle(act, pane, "Chế độ 3D", "Chế độ 2D", host.isMap3DEnabled(),
                is3D -> {
                    host.setMap3DEnabled(is3D);
                    rerender.run();
                });
        addTwoButtonToggle(act, pane, "Xoay theo đầu xe", "Khóa hướng Bắc", host.isMapHeadingUp(),
                hUp -> {
                    host.setMapHeadingUp(hUp);
                    rerender.run();
                });

        addSectionGap(act, pane);

        // 3. Tự động thu phóng thông minh (Image 6)
        addSectionTitle(act, pane, "Tự động thu phóng thông minh");
        addDescription(act, pane, "Tự động phóng gần tại ngã rẽ và thu thoáng trên đường trường.");
        addTwoButtonToggle(act, pane, "Khi dẫn đường: Bật", "Khi dẫn đường: Tắt", ms.autoZoomNav,
                en -> {
                    ms.autoZoomNav = en;
                    host.applyAndSaveMapDisplaySettings();
                    rerender.run();
                });
        addTwoButtonToggle(act, pane, "Khi tự do: Bật", "Khi tự do: Tắt", ms.autoZoomFree,
                en -> {
                    ms.autoZoomFree = en;
                    host.applyAndSaveMapDisplaySettings();
                    rerender.run();
                });
    }

    private interface IndexClick {
        void onIndex(int idx);
    }

    private static void addPoiToggleRow(
            Activity act, LinearLayout pane, String[] labels, boolean[] states, final IndexClick click) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(act, 7);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean on = states[i];
            TextView pill = makeActionPill(act, labels[i],
                    on ? 0x1A30D158 : 0xFF131D33,
                    on ? 0xFF30D158 : 0x26FFFFFF,
                    on ? 0xFF6EE7B7 : 0xFF94A3B8);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.0f);
            pill.setOnClickListener(v -> click.onIndex(idx));
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(act, 35), 1f);
            if (i > 0) pLp.leftMargin = dp(act, 6);
            row.addView(pill, pLp);
        }
        pane.addView(row, rLp);
    }

    private static void renderNavigationTab(
            final Activity act, LinearLayout pane, final HostBridge host, final Runnable rerender) {
        final MapDisplaySettings ms = host.getMapDisplaySettings();

        // 1. Khoảng cách đọc ngã rẽ tiếp theo (Image 2)
        addSectionTitle(act, pane, "Khoảng cách đọc ngã rẽ tiếp theo");
        addTwoButtonToggle(act, pane, "20m (Sát ngã rẽ)", "50m (Khuyên dùng)",
                ms.turnAlertDistMeters <= 25,
                is20 -> {
                    ms.turnAlertDistMeters = is20 ? 20 : 50;
                    host.applyAndSaveMapDisplaySettings();
                    rerender.run();
                });

        addSectionGap(act, pane);

        // 2. Độ nhạy tính toán lại tuyến đường (Image 2)
        addSectionTitle(act, pane, "Độ nhạy tính toán lại tuyến đường");
        addDescription(act, pane, "Tự đổi lộ trình mới khi đi lệch đường (Cao = đổi hướng nhanh nhất).");
        LinearLayout sensRow = new LinearLayout(act);
        sensRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(act, 8);
        String[] sensLabels = {"Thấp", "Trung bình", "Cao"};
        for (int i = 0; i < 3; i++) {
            final int sVal = i;
            boolean active = ms.rerouteSensitivity == sVal;
            TextView pill = makeActionPill(act, sensLabels[i],
                    active ? 0x1A06C4FF : 0xFF131D33,
                    active ? 0xFF06C4FF : 0x26FFFFFF,
                    active ? 0xFF06C4FF : 0xFFE5E7EB);
            pill.setOnClickListener(v -> {
                ms.rerouteSensitivity = sVal;
                host.applyAndSaveMapDisplaySettings();
                rerender.run();
            });
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(act, 36), 1f);
            if (i > 0) pLp.leftMargin = dp(act, 7);
            sensRow.addView(pill, pLp);
        }
        pane.addView(sensRow, srLp);

        addSectionGap(act, pane);

        // 3. Giọng nói & Trạm thu phí / Trạm dừng nghỉ (Image 2 & 5)
        addSectionTitle(act, pane, "Giọng nói dẫn đường thông minh");
        addTwoButtonToggle(act, pane, "Bật đọc chỉ đường", "Tắt giọng nói", host.isVoiceNavEnabled(),
                en -> {
                    host.setVoiceNavEnabled(en);
                    rerender.run();
                });

        addSectionGap(act, pane);

        // 4. Màu đường line dẫn đường (Image 5)
        addSectionTitle(act, pane, "Màu đường line dẫn đường");
        LinearLayout colRow = new LinearLayout(act);
        colRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(act, 8);
        for (int i = 0; i < MapDisplaySettings.ROUTE_CORE_COLORS.length; i++) {
            final int cIdx = i;
            boolean sel = ms.routeColorIdx == cIdx;
            int col = MapDisplaySettings.ROUTE_CORE_COLORS[i];
            TextView bar = makeActionPill(act, "›  ›  ›",
                    col,
                    sel ? 0xFFFFFFFF : 0x44FFFFFF,
                    0xFFFFFFFF);
            bar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            bar.setBackgroundDrawable(makePanelBg(act, col, sel ? 0xFF38BDF8 : 0x33FFFFFF, 10, sel ? 2.2f : 1.0f));
            bar.setOnClickListener(v -> {
                ms.routeColorIdx = cIdx;
                host.applyAndSaveMapDisplaySettings();
                rerender.run();
            });
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, dp(act, 36), 1f);
            if (i > 0) bLp.leftMargin = dp(act, 6);
            colRow.addView(bar, bLp);
        }
        pane.addView(colRow, crLp);

        addSectionGap(act, pane);

        // 5. Thông tin hiển thị dẫn đường (Image 7)
        addSectionTitle(act, pane, "Thông tin hiển thị dẫn đường");
        addPoiToggleRow(act, pane,
                new String[]{"Trạng thái GPS", "Hiệu ứng lộ trình", "Ngã rẽ tiếp theo"},
                new boolean[]{ms.showGpsHalo, ms.showRouteShimmer, ms.showNextTurnCallout},
                idx -> {
                    if (idx == 0) ms.showGpsHalo = !ms.showGpsHalo;
                    else if (idx == 1) ms.showRouteShimmer = !ms.showRouteShimmer;
                    else ms.showNextTurnCallout = !ms.showNextTurnCallout;
                    host.applyAndSaveMapDisplaySettings();
                    rerender.run();
                });
        addTwoButtonToggle(act, pane,
                "Thanh lộ trình: " + (ms.showRouteProgressBar ? "Bật" : "Tắt"),
                "Thẻ điểm đến: " + (ms.showDestCard ? "Bật" : "Tắt"),
                true,
                isLeft -> {
                    if (isLeft) ms.showRouteProgressBar = !ms.showRouteProgressBar;
                    else ms.showDestCard = !ms.showDestCard;
                    host.applyAndSaveMapDisplaySettings();
                    rerender.run();
                });
    }

    private static void renderAudioTab(
            final Activity act, LinearLayout pane, final HostBridge host,
            final Dialog dialog, final Runnable rerender) {
        addSectionTitle(act, pane, "Phát nhạc nền khi chuyển sang app khác");
        addDescription(act, pane,
                "Giữ tiếng nhạc/YouTube tiếp tục phát khi mở VietMap, Navitel hoặc màn hình khác.");
        addTwoButtonToggle(act, pane, "Bật nhạc nền", "Tắt khi rời app", host.isBackgroundAudioEnabled(),
                en -> {
                    host.setBackgroundAudioEnabled(en);
                    rerender.run();
                });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Trộn âm Bluetooth song song");
        addDescription(act, pane,
                "Khi điện thoại qua Bluetooth đọc cảnh báo biển báo/dẫn đường, nhạc chỉ tự nhỏ dịu xuống rồi to lại chứ không bị ngắt.");
        addTwoButtonToggle(act, pane, "Bật trộn song song", "Tắt", host.isBtParallelAudioEnabled(),
                en -> {
                    host.setBtParallelAudioEnabled(en);
                    rerender.run();
                });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Hết bài trên YouTube");
        addTwoButtonToggle(act, pane, "Tự chọn bài liên quan", "Phát kế tiếp danh sách", host.isRandomNextEnabled(),
                en -> {
                    host.setRandomNextEnabled(en);
                    rerender.run();
                });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Kết nối loa xe & Bluetooth điện thoại");
        addFullButton(act, pane, "Mở quản lý & ghép đôi Bluetooth", true, () -> {
            dialog.dismiss();
            host.openBluetoothManager();
        });
    }

    private static void renderDockTab(
            final Activity act, LinearLayout pane, final HostBridge host,
            final Dialog dialog, final Runnable rerender) {
        boolean vnavOn = host.isVirtualNavEnabled();
        addSectionHeaderWithBadge(act, pane, "Phím ảo bên trái màn hình",
                vnavOn ? "Đang bật" : "Đang tắt", vnavOn);
        addDescription(act, pane,
                "Cho màn hình không có phím cứng: chạm hoặc vuốt vạch nhỏ ở mép trái để mở các phím Quay lại, Màn hình chính, Ứng dụng đang chạy, Tăng / Giảm âm lượng. Hiện trên mọi ứng dụng.");
        addTwoButtonToggle(act, pane, "Bật", "Tắt", vnavOn, enabled -> {
            host.setVirtualNavEnabled(enabled);
            rerender.run();
        });

        boolean a11yReady = host.isAccessibilityBackReady();
        addDescription(act, pane, a11yReady
                ? "✓ Trợ năng hệ thống đã kích hoạt: Quay lại & Đa nhiệm hoạt động trên mọi ứng dụng."
                : "• Âm lượng & Trang chủ chạy ngay; muốn nút Quay lại chạy trên cả app khác hãy bật Trợ năng:");
        if (!a11yReady) {
            addFullButton(act, pane, "Kích hoạt Trợ năng (cho nút Quay lại ngoài app)", false, () -> {
                dialog.dismiss();
                host.openAccessibilitySettings();
            });
        }

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Thanh công cụ cố định bên trái (Dock)");
        addDescription(act, pane,
                "Đang ghim " + host.getDockItemCount() + " biểu tượng • Độ rộng hiện tại: "
                        + host.getDockWidthDp() + " dp (kéo trực tiếp viền thanh trái để co dãn).");
        addFullButton(act, pane, "Thêm / Bớt app & Sắp xếp thanh trái", true, () -> {
            dialog.dismiss();
            host.openDockCustomizeDialog();
        });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Bàn phím tìm kiếm 1 bên");
        addDescription(act, pane,
                "Tránh bàn phím Android che kín màn hình khi đang lái xe.");
        int kbMode = host.getSideKeyboardMode();
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(act, 8);

        String[] labels = {"Bên phải", "Bên trái", "Hệ thống"};
        int[] modes = {OneSideKeyboardHelper.MODE_RIGHT, OneSideKeyboardHelper.MODE_LEFT, OneSideKeyboardHelper.MODE_SYSTEM};
        for (int i = 0; i < 3; i++) {
            final int modeVal = modes[i];
            boolean active = (kbMode == modeVal);
            TextView pill = makeActionPill(act, labels[i],
                    active ? 0x1A06C4FF : 0xFF141E33,
                    active ? 0xFF06C4FF : 0x28FFFFFF,
                    active ? 0xFF06C4FF : 0xFFE5E7EB);
            pill.setOnClickListener(v -> {
                host.setSideKeyboardMode(modeVal);
                rerender.run();
            });
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(0, dp(act, 38), 1f);
            if (i > 0) pLp.leftMargin = dp(act, 7);
            row.addView(pill, pLp);
        }
        pane.addView(row, rLp);
    }

    private static void renderSystemTab(
            final Activity act, LinearLayout pane, final HostBridge host, final Dialog dialog) {
        // Thẻ Tác giả & Chứng chỉ uy tín
        LinearLayout authorCard = new LinearLayout(act);
        authorCard.setOrientation(LinearLayout.VERTICAL);
        authorCard.setPadding(dp(act, 12), dp(act, 11), dp(act, 12), dp(act, 11));
        authorCard.setBackgroundDrawable(makePanelBg(act, 0xFF10203C, 0x6606C4FF, 14, 1.3f));

        LinearLayout authorTop = new LinearLayout(act);
        authorTop.setOrientation(LinearLayout.HORIZONTAL);
        authorTop.setGravity(Gravity.CENTER_VERTICAL);

        ImageView mainSeal = new ImageView(act);
        mainSeal.setImageDrawable(buildCertificateEmblem(act, 1, 44));
        authorTop.addView(mainSeal, new LinearLayout.LayoutParams(dp(act, 44), dp(act, 44)));

        LinearLayout authorMeta = new LinearLayout(act);
        authorMeta.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams amLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        amLp.leftMargin = dp(act, 11);

        LinearLayout nameRow = new LinearLayout(act);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvAuthorName = new TextView(act);
        tvAuthorName.setText("Tác giả: Cường Trịnh");
        tvAuthorName.setTextColor(0xFFFFFFFF);
        tvAuthorName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvAuthorName.setTypeface(null, Typeface.BOLD);
        nameRow.addView(tvAuthorName);

        TextView verifiedBadge = new TextView(act);
        verifiedBadge.setText("✓ Chính chủ");
        verifiedBadge.setTextColor(0xFF06C4FF);
        verifiedBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        verifiedBadge.setTypeface(null, Typeface.BOLD);
        verifiedBadge.setPadding(dp(act, 8), dp(act, 2), dp(act, 8), dp(act, 2));
        verifiedBadge.setBackgroundDrawable(makePanelBg(act, 0x1E06C4FF, 0x9906C4FF, 10));
        LinearLayout.LayoutParams vbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vbLp.leftMargin = dp(act, 8);
        nameRow.addView(verifiedBadge, vbLp);
        authorMeta.addView(nameRow);

        TextView tvAuthorSub = new TextView(act);
        tvAuthorSub.setText("Phát triển CarPlay Launcher & Dẫn đường Ô tô • " + host.getAppVersionLabel());
        tvAuthorSub.setTextColor(0xFFA7B8D4);
        tvAuthorSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(act, 3);
        authorMeta.addView(tvAuthorSub, subLp);

        authorTop.addView(authorMeta, amLp);
        authorCard.addView(authorTop);

        // 2x2 Grid Chứng chỉ uy tín
        String[] certTitles = {
                "An toàn & Bảo mật",
                "Bản quyền Cường Trịnh",
                "Chuẩn Đầu xe Android",
                "Tự động Online/Offline"
        };
        String[] certSubs = {
                "Không thu thập dữ liệu",
                "Ký số APK xác thực",
                "Tương thích API 16 – 37",
                "Hỗ trợ USB & Dẫn đường"
        };
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout certRow = new LinearLayout(act);
            certRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            crLp.topMargin = dp(act, rowIdx == 0 ? 10 : 7);

            for (int colIdx = 0; colIdx < 2; colIdx++) {
                int idx = rowIdx * 2 + colIdx;
                LinearLayout badgeCard = new LinearLayout(act);
                badgeCard.setOrientation(LinearLayout.HORIZONTAL);
                badgeCard.setGravity(Gravity.CENTER_VERTICAL);
                badgeCard.setPadding(dp(act, 9), dp(act, 7), dp(act, 9), dp(act, 7));
                badgeCard.setBackgroundDrawable(makePanelBg(act, 0xFF0B1528, 0x26FFFFFF, 10));

                ImageView certIv = new ImageView(act);
                certIv.setImageDrawable(buildCertificateEmblem(act, idx, 26));
                badgeCard.addView(certIv, new LinearLayout.LayoutParams(dp(act, 26), dp(act, 26)));

                LinearLayout certTexts = new LinearLayout(act);
                certTexts.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams ctLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                ctLp.leftMargin = dp(act, 8);

                TextView cTitle = new TextView(act);
                cTitle.setText(certTitles[idx]);
                cTitle.setTextColor(0xFFFFFFFF);
                cTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
                cTitle.setTypeface(null, Typeface.BOLD);
                certTexts.addView(cTitle);

                TextView cSub = new TextView(act);
                cSub.setText(certSubs[idx]);
                cSub.setTextColor(0xFF8FA2C2);
                cSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                certTexts.addView(cSub);

                badgeCard.addView(certTexts, ctLp);
                LinearLayout.LayoutParams bcLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (colIdx > 0) bcLp.leftMargin = dp(act, 7);
                certRow.addView(badgeCard, bcLp);
            }
            authorCard.addView(certRow, crLp);
        }
        pane.addView(authorCard);

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Điều khiển & Tìm đường từ iPhone");
        addDescription(act, pane,
                "Quét mã QR bằng Camera iPhone (qua Điểm phát cá nhân iPhone hoặc Wi-Fi đầu xe) để gửi điểm đến và chọn nhạc.");
        addFullButton(act, pane, "Mở bảng mã QR kết nối iPhone", true, () -> {
            dialog.dismiss();
            host.openRemoteQrSheet();
        });

        addSectionGap(act, pane);

        addSectionTitle(act, pane, "Hệ thống Android & Màn hình chính");
        addFullButton(act, pane, "Đặt làm Màn hình chính mặc định (Home)", false, () -> {
            dialog.dismiss();
            host.openDefaultHomePicker();
        });
        addFullButton(act, pane, "Mở Cài đặt Hệ thống Android (Wi-Fi, Mạng, Giờ...)", false, () -> {
            dialog.dismiss();
            host.openAndroidSystemSettings();
        });
    }

    private static void addSectionHeaderWithBadge(
            Activity act, LinearLayout pane, String title, String badgeText, boolean activeBadge) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView tv = new TextView(act);
        tv.setText(title);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTypeface(null, Typeface.BOLD);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(act);
        badge.setText(badgeText);
        badge.setTextColor(activeBadge ? 0xFF30D158 : 0xFF9CA3AF);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setPadding(dp(act, 10), dp(act, 4), dp(act, 10), dp(act, 4));
        badge.setBackgroundDrawable(makePanelBg(
                act,
                activeBadge ? 0x2230D158 : 0x1AFFFFFF,
                activeBadge ? 0x8830D158 : 0x33FFFFFF,
                12));
        row.addView(badge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pane.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static void addSectionTitle(Activity act, LinearLayout pane, String title) {
        TextView tv = new TextView(act);
        tv.setText(title);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTypeface(null, Typeface.BOLD);
        pane.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static void addDescription(Activity act, LinearLayout pane, String text) {
        TextView tv = new TextView(act);
        tv.setText(text);
        tv.setTextColor(0xFF98A6BE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        tv.setLineSpacing(dp(act, 2), 1.0f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(act, 4);
        pane.addView(tv, lp);
    }

    private static void addHintBullet(Activity act, LinearLayout pane, String text) {
        TextView tv = new TextView(act);
        tv.setText(text);
        tv.setTextColor(0xFFD1D5DB);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(act, 5);
        pane.addView(tv, lp);
    }

    private interface ToggleChoice {
        void onSelected(boolean firstSelected);
    }

    private static void addTwoButtonToggle(
            Activity act, LinearLayout pane, String firstLabel, String secondLabel,
            boolean firstActive, final ToggleChoice listener) {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(act, 8);

        TextView btnFirst = makeActionPill(act, firstLabel,
                firstActive ? 0x1806C4FF : 0xFF131D33,
                firstActive ? 0xFF06C4FF : 0x26FFFFFF,
                firstActive ? 0xFF06C4FF : 0xFFE5E7EB);
        btnFirst.setOnClickListener(v -> listener.onSelected(true));

        TextView btnSecond = makeActionPill(act, secondLabel,
                !firstActive ? 0x1806C4FF : 0xFF131D33,
                !firstActive ? 0xFF06C4FF : 0x26FFFFFF,
                !firstActive ? 0xFF06C4FF : 0xFFE5E7EB);
        btnSecond.setOnClickListener(v -> listener.onSelected(false));

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(act, 36), 1f);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(act, 36), 1f);
        lp2.leftMargin = dp(act, 8);
        row.addView(btnFirst, lp1);
        row.addView(btnSecond, lp2);
        pane.addView(row, rLp);
    }

    private static void addFullButton(
            Activity act, LinearLayout pane, String label, boolean primaryCyan, final Runnable action) {
        TextView btn = makeActionPill(act, label,
                primaryCyan ? 0xFF0A84FF : 0xFF141E33,
                primaryCyan ? 0xFF38BDF8 : 0x2CFFFFFF,
                0xFFFFFFFF);
        btn.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 38));
        lp.topMargin = dp(act, 7);
        pane.addView(btn, lp);
    }

    private static void addSectionGap(Activity act, LinearLayout pane) {
        View divider = new View(act);
        divider.setBackgroundColor(0x16FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(act, 1));
        lp.topMargin = dp(act, 10);
        lp.bottomMargin = dp(act, 9);
        pane.addView(divider, lp);
    }

    private static TextView makeActionPill(
            Activity act, String label, int bgColor, int strokeColor, int textColor) {
        TextView tv = new TextView(act);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setPadding(dp(act, 10), 0, dp(act, 10), 0);
        tv.setBackgroundDrawable(makePanelBg(act, bgColor, strokeColor, 11, 1.3f));
        return tv;
    }

    private static Drawable makePanelBg(Activity act, int fill, int stroke, float radiusDp) {
        return makePanelBg(act, fill, stroke, radiusDp, 1.0f);
    }

    private static Drawable makePanelBg(Activity act, int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(act, radiusDp));
        gd.setStroke(Math.max(1, dp(act, strokeDp)), stroke);
        return gd;
    }

    private static Drawable makeCircleBg(Activity act, int fill, int stroke) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fill);
        gd.setStroke(Math.max(1, dp(act, 1)), stroke);
        return gd;
    }

    private static Drawable buildCategoryBadge(
            Activity act, int bgColor, int type, int sizeDp, boolean asHeaderGear) {
        int px = dp(act, sizeDp);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(asHeaderGear ? 0x00000000 : bgColor);
        if (!asHeaderGear) {
            RectF r = new RectF(0f, 0f, px, px);
            c.drawRoundRect(r, px * 0.28f, px * 0.28f, bgPaint);
        }

        Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
        fg.setColor(0xFFFFFFFF);
        fg.setStrokeCap(Paint.Cap.ROUND);
        fg.setStrokeJoin(Paint.Join.ROUND);

        float cx = px * 0.5f;
        float cy = px * 0.5f;

        if (asHeaderGear) {
            fg.setStyle(Paint.Style.STROKE);
            fg.setStrokeWidth(px * 0.11f);
            float gearR = px * 0.30f;
            c.drawCircle(cx, cy, gearR * 0.52f, fg);
            for (int k = 0; k < 8; k++) {
                double a = Math.toRadians(k * 45.0);
                c.drawLine(
                        cx + (float) Math.cos(a) * gearR * 0.72f,
                        cy + (float) Math.sin(a) * gearR * 0.72f,
                        cx + (float) Math.cos(a) * gearR * 1.15f,
                        cy + (float) Math.sin(a) * gearR * 1.15f, fg);
            }
            return new BitmapDrawable(act.getResources(), bmp);
        }

        switch (type) {
            case TAB_WIDGETS: { // 2x2 grid tiles
                fg.setStyle(Paint.Style.FILL);
                float g = px * 0.08f;
                float b = px * 0.21f;
                c.drawRoundRect(new RectF(cx - g - b, cy - g - b, cx - g, cy - g), 2f, 2f, fg);
                c.drawRoundRect(new RectF(cx + g, cy - g - b, cx + g + b, cy - g), 2f, 2f, fg);
                c.drawRoundRect(new RectF(cx - g - b, cy + g, cx - g, cy + g + b), 2f, 2f, fg);
                c.drawRoundRect(new RectF(cx + g, cy + g, cx + g + b, cy + g + b), 2f, 2f, fg);
                break;
            }
            case TAB_APPEARANCE: { // Paintbrush / theme ring
                fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(px * 0.09f);
                c.drawCircle(cx, cy, px * 0.25f, fg);
                fg.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - px * 0.07f, cy - px * 0.07f, px * 0.06f, fg);
                c.drawCircle(cx + px * 0.09f, cy - px * 0.04f, px * 0.055f, fg);
                c.drawCircle(cx - px * 0.02f, cy + px * 0.09f, px * 0.06f, fg);
                break;
            }
            case TAB_MAP: { // Map pin
                fg.setStyle(Paint.Style.FILL);
                Path pin = new Path();
                pin.addCircle(cx, cy - px * 0.06f, px * 0.18f, Path.Direction.CW);
                c.drawPath(pin, fg);
                Path tip = new Path();
                tip.moveTo(cx - px * 0.14f, cy + px * 0.02f);
                tip.lineTo(cx, cy + px * 0.28f);
                tip.lineTo(cx + px * 0.14f, cy + px * 0.02f);
                tip.close();
                c.drawPath(tip, fg);
                bgPaint.setColor(bgColor);
                c.drawCircle(cx, cy - px * 0.06f, px * 0.07f, bgPaint);
                break;
            }
            case TAB_NAVIGATION: { // Curved route arrow
                fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(px * 0.10f);
                Path rt = new Path();
                rt.moveTo(cx - px * 0.18f, cy + px * 0.22f);
                rt.lineTo(cx - px * 0.18f, cy - px * 0.08f);
                rt.lineTo(cx + px * 0.14f, cy - px * 0.08f);
                c.drawPath(rt, fg);
                Path ah = new Path();
                ah.moveTo(cx + px * 0.05f, cy - px * 0.18f);
                ah.lineTo(cx + px * 0.18f, cy - px * 0.08f);
                ah.lineTo(cx + px * 0.05f, cy + px * 0.02f);
                c.drawPath(ah, fg);
                break;
            }
            case TAB_AUDIO: { // Music note
                fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(px * 0.095f);
                c.drawLine(cx + px * 0.04f, cy - px * 0.22f, cx + px * 0.04f, cy + px * 0.14f, fg);
                c.drawLine(cx + px * 0.04f, cy - px * 0.22f, cx + px * 0.20f, cy - px * 0.14f, fg);
                fg.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - px * 0.06f, cy + px * 0.16f, px * 0.11f, fg);
                break;
            }
            case TAB_DOCK: { // Dock bar + stage
                fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(px * 0.085f);
                c.drawRoundRect(new RectF(px * 0.24f, px * 0.26f, px * 0.76f, px * 0.74f), 4f, 4f, fg);
                c.drawLine(px * 0.40f, px * 0.26f, px * 0.40f, px * 0.74f, fg);
                break;
            }
            default: { // Gold verified rosette badge for Tác giả & Hệ thống
                fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(px * 0.08f);
                c.drawCircle(cx, cy, px * 0.25f, fg);
                Path check = new Path();
                check.moveTo(cx - px * 0.12f, cy + px * 0.01f);
                check.lineTo(cx - px * 0.03f, cy + px * 0.11f);
                check.lineTo(cx + px * 0.13f, cy - px * 0.09f);
                c.drawPath(check, fg);
                break;
            }
        }
        return new BitmapDrawable(act.getResources(), bmp);
    }

    /**
     * Draws high-craft vector certificate/trust seals (shield, gold rosette star, certified check, diploma).
     */
    private static Drawable buildCertificateEmblem(Activity act, int type, int sizeDp) {
        int px = dp(act, sizeDp);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float cx = px * 0.5f;
        float cy = px * 0.5f;

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);

        int[] palette = {
                0xFF22C55E, // 0: Emerald Shield
                0xFFF59E0B, // 1: Gold Ribbon Seal
                0xFF06B6D4, // 2: Cyan Verified Stamp
                0xFF6366F1  // 3: Indigo Certificate Diploma
        };
        int accent = palette[Math.abs(type) % palette.length];
        fill.setColor((accent & 0x00FFFFFF) | 0x26000000);
        c.drawCircle(cx, cy, px * 0.46f, fill);

        stroke.setColor(accent);
        stroke.setStrokeWidth(Math.max(1.2f, px * 0.06f));
        c.drawCircle(cx, cy, px * 0.43f, stroke);

        stroke.setColor(0xFFFFFFFF);
        stroke.setStrokeWidth(Math.max(1.4f, px * 0.08f));

        switch (type) {
            case 0: { // Shield + checkmark
                Path shield = new Path();
                shield.moveTo(cx, cy - px * 0.25f);
                shield.lineTo(cx + px * 0.20f, cy - px * 0.16f);
                shield.lineTo(cx + px * 0.18f, cy + px * 0.07f);
                shield.quadTo(cx + px * 0.14f, cy + px * 0.22f, cx, cy + px * 0.28f);
                shield.quadTo(cx - px * 0.14f, cy + px * 0.22f, cx - px * 0.18f, cy + px * 0.07f);
                shield.lineTo(cx - px * 0.20f, cy - px * 0.16f);
                shield.close();
                fill.setColor(accent);
                c.drawPath(shield, fill);
                Path ck = new Path();
                ck.moveTo(cx - px * 0.09f, cy + px * 0.01f);
                ck.lineTo(cx - px * 0.02f, cy + px * 0.09f);
                ck.lineTo(cx + px * 0.11f, cy - px * 0.06f);
                c.drawPath(ck, stroke);
                break;
            }
            case 1: { // Rosette ribbon + verified star
                fill.setColor(accent);
                Path ribbon = new Path();
                ribbon.moveTo(cx - px * 0.12f, cy + px * 0.10f);
                ribbon.lineTo(cx - px * 0.19f, cy + px * 0.36f);
                ribbon.lineTo(cx - px * 0.05f, cy + px * 0.28f);
                ribbon.lineTo(cx + px * 0.05f, cy + px * 0.36f);
                ribbon.lineTo(cx + px * 0.12f, cy + px * 0.10f);
                c.drawPath(ribbon, fill);

                c.drawCircle(cx, cy - px * 0.05f, px * 0.22f, fill);
                stroke.setColor(0xFFFFFFFF);
                Path star = new Path();
                star.moveTo(cx - px * 0.09f, cy - px * 0.05f);
                star.lineTo(cx - px * 0.02f, cy + px * 0.03f);
                star.lineTo(cx + px * 0.10f, cy - px * 0.11f);
                c.drawPath(star, stroke);
                break;
            }
            case 2: { // Verified stamp polygon + check
                Path hex = new Path();
                for (int k = 0; k < 8; k++) {
                    double a = Math.toRadians(k * 45.0);
                    float r = (k % 2 == 0) ? px * 0.26f : px * 0.20f;
                    float x = cx + (float) Math.cos(a) * r;
                    float y = cy + (float) Math.sin(a) * r;
                    if (k == 0) hex.moveTo(x, y);
                    else hex.lineTo(x, y);
                }
                hex.close();
                fill.setColor(accent);
                c.drawPath(hex, fill);
                Path ck = new Path();
                ck.moveTo(cx - px * 0.09f, cy);
                ck.lineTo(cx - px * 0.02f, cy + px * 0.08f);
                ck.lineTo(cx + px * 0.11f, cy - px * 0.07f);
                c.drawPath(ck, stroke);
                break;
            }
            default: { // Certificate card + ribbon seal
                RectF card = new RectF(cx - px * 0.22f, cy - px * 0.18f, cx + px * 0.22f, cy + px * 0.16f);
                stroke.setColor(0xFFFFFFFF);
                stroke.setStrokeWidth(Math.max(1.2f, px * 0.065f));
                c.drawRoundRect(card, px * 0.06f, px * 0.06f, stroke);
                c.drawLine(cx - px * 0.13f, cy - px * 0.06f, cx + px * 0.05f, cy - px * 0.06f, stroke);
                c.drawLine(cx - px * 0.13f, cy + px * 0.04f, cx + px * 0.02f, cy + px * 0.04f, stroke);
                fill.setColor(accent);
                c.drawCircle(cx + px * 0.12f, cy + px * 0.10f, px * 0.10f, fill);
                break;
            }
        }
        return new BitmapDrawable(act.getResources(), bmp);
    }

    private static int dp(Activity act, float dp) {
        return CarPlayIcons.dp(act, dp);
    }
}
