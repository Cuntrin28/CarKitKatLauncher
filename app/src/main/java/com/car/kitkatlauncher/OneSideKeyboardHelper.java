package com.car.kitkatlauncher;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Compact Apple CarPlay-style one-side QWERTY keyboard rendered inside only the Left or Right
 * split pane so Android's fullscreen landscape IME never blocks YouTube or Maps on car head units.
 */
public final class OneSideKeyboardHelper {

    public static final String KEY_SIDE_KB_MODE = "one_side_keyboard_mode_v1";
    public static final int MODE_RIGHT = 0;
    public static final int MODE_LEFT = 1;
    public static final int MODE_SYSTEM = 2;

    public interface HostCallback {
        void onSubmitSearch();
        void onCloseRequested();
        void onSwitchSide(int nextMode);
        void onUseSystemKeyboard();
    }

    private static final String[] ROW_NUMS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
    private static final String[] ROW_Q = {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"};
    private static final String[] ROW_A = {"a", "s", "d", "f", "g", "h", "j", "k", "l"};
    private static final String[] ROW_Z = {"z", "x", "c", "v", "b", "n", "m"};

    private static final String[] SYM_ROW2 = {"-", "/", ":", ";", "(", ")", "$", "&", "@", "\""};
    private static final String[] SYM_ROW3 = {".", ",", "?", "!", "'", "+", "=", "_", "%"};
    private static final String[] SYM_TOKENS = {"https://", "youtu.be/", ".com"};

    private final Context context;
    private final HostCallback callback;
    private final Handler repeatHandler = new Handler(Looper.getMainLooper());
    private EditText targetInput;
    private TextView previewText;
    private Button switchSideBtn;
    private Button submitKeyBtn;
    private View keysLettersBox;
    private View keysSymbolsBox;
    private Button shiftKeyBtn;
    private final java.util.List<Button> letterButtons = new java.util.ArrayList<>();

    private boolean shiftUpper = false;
    private boolean symbolPage = false;
    private boolean mapThemeMode = false;
    private int currentSideMode = MODE_RIGHT;
    private Runnable activeRepeatRunnable;

    public OneSideKeyboardHelper(Context context, HostCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    public static int normalizeMode(int mode) {
        if (mode == MODE_LEFT) return MODE_LEFT;
        if (mode == MODE_SYSTEM) return MODE_SYSTEM;
        return MODE_RIGHT;
    }

    public static void configureNoFullscreenIme(EditText editText, int baseImeAction) {
        if (editText == null) return;
        editText.setImeOptions(baseImeAction
                | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | EditorInfo.IME_FLAG_NO_FULLSCREEN);
    }

    public static int[] computeReplaceBounds(int length, int start, int end) {
        int safeLen = Math.max(0, length);
        if (start < 0 || end < 0) {
            return new int[]{safeLen, safeLen};
        }
        int lo = Math.max(0, Math.min(safeLen, Math.min(start, end)));
        int hi = Math.max(0, Math.min(safeLen, Math.max(start, end)));
        return new int[]{lo, hi};
    }

    public static int[] computeDeleteRange(int length, int start, int end) {
        int safeLen = Math.max(0, length);
        if (safeLen == 0) return new int[]{0, 0};
        if (start < 0 || end < 0) {
            return new int[]{safeLen - 1, safeLen};
        }
        int lo = Math.max(0, Math.min(safeLen, Math.min(start, end)));
        int hi = Math.max(0, Math.min(safeLen, Math.max(start, end)));
        if (lo != hi) {
            return new int[]{lo, hi};
        }
        if (lo > 0) {
            return new int[]{lo - 1, lo};
        }
        return new int[]{0, 0};
    }

    public static void insertTextAtSelection(Editable editable, String text) {
        if (editable == null || text == null || text.isEmpty()) return;
        int start = android.text.Selection.getSelectionStart(editable);
        int end = android.text.Selection.getSelectionEnd(editable);
        int[] b = computeReplaceBounds(editable.length(), start, end);
        editable.replace(b[0], b[1], text);
    }

    public static void deleteBeforeSelection(Editable editable) {
        if (editable == null || editable.length() == 0) return;
        int start = android.text.Selection.getSelectionStart(editable);
        int end = android.text.Selection.getSelectionEnd(editable);
        int[] r = computeDeleteRange(editable.length(), start, end);
        if (r[1] > r[0]) {
            editable.delete(r[0], r[1]);
        }
    }

    public void attachAndRender(LinearLayout host, EditText input, int sideMode, boolean mapMode) {
        if (host == null) return;
        this.targetInput = input;
        this.currentSideMode = (sideMode == MODE_LEFT) ? MODE_LEFT : MODE_RIGHT;
        this.mapThemeMode = mapMode;
        host.removeAllViews();
        letterButtons.clear();

        int padH = dp(4);
        int padV = dp(6);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padH, padV, padH, padV);
        host.addView(root, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1. Header controls: title + flip Left/Right + System IME fallback + Close
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        hLp.bottomMargin = dp(5);
        header.setLayoutParams(hLp);

        TextView title = new TextView(context);
        title.setText("Bàn phím 1 bên");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(12f);
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        switchSideBtn = buildHeaderPill(currentSideMode == MODE_RIGHT ? "⇄ Trái" : "⇄ Phải", 0xFF64D2FF, 0x260A84FF);
        switchSideBtn.setOnClickListener(v -> {
            int next = (currentSideMode == MODE_RIGHT) ? MODE_LEFT : MODE_RIGHT;
            if (callback != null) callback.onSwitchSide(next);
        });
        header.addView(switchSideBtn);

        Button sysBtn = buildHeaderPill("⌨ Xe", 0xFFE5E5EA, 0x1FFFFFFF);
        LinearLayout.LayoutParams sysLp = (LinearLayout.LayoutParams) sysBtn.getLayoutParams();
        sysLp.leftMargin = dp(4);
        sysBtn.setOnClickListener(v -> {
            if (callback != null) callback.onUseSystemKeyboard();
        });
        header.addView(sysBtn);

        Button closeBtn = buildHeaderPill("✕", 0xFFFF6B81, 0x26FF453A);
        LinearLayout.LayoutParams clsLp = (LinearLayout.LayoutParams) closeBtn.getLayoutParams();
        clsLp.leftMargin = dp(4);
        closeBtn.setOnClickListener(v -> {
            if (callback != null) callback.onCloseRequested();
        });
        header.addView(closeBtn);
        root.addView(header);

        // 2. Live echo strip showing current typed text + quick Clear
        LinearLayout echoBar = new LinearLayout(context);
        echoBar.setOrientation(LinearLayout.HORIZONTAL);
        echoBar.setGravity(Gravity.CENTER_VERTICAL);
        echoBar.setPadding(dp(10), 0, dp(6), 0);
        GradientDrawable echoBg = new GradientDrawable();
        echoBg.setColor(0xFF0D111C);
        echoBg.setCornerRadius(dp(9));
        echoBg.setStroke(dp(1), 0x24FFFFFF);
        echoBar.setBackgroundDrawable(echoBg);
        LinearLayout.LayoutParams echoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36));
        echoLp.bottomMargin = dp(6);
        echoBar.setLayoutParams(echoLp);

        previewText = new TextView(context);
        previewText.setSingleLine(true);
        previewText.setEllipsize(TextUtils.TruncateAt.START);
        previewText.setTextSize(13.5f);
        echoBar.addView(previewText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button clearBtn = buildHeaderPill("Xóa", 0xFFAEAEB2, 0x1AFFFFFF);
        clearBtn.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            if (targetInput != null && targetInput.getText() != null) {
                targetInput.getText().clear();
                syncPreview();
            }
        });
        echoBar.addView(clearBtn);
        root.addView(echoBar);

        // 3. Full-height spacious keyboard matrix so keys are large and comfortable while driving
        LinearLayout matrixWrap = new LinearLayout(context);
        matrixWrap.setOrientation(LinearLayout.VERTICAL);
        root.addView(matrixWrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        keysLettersBox = buildLetterPages();
        keysSymbolsBox = buildSymbolPages();
        keysSymbolsBox.setVisibility(symbolPage ? View.VISIBLE : View.GONE);
        keysLettersBox.setVisibility(symbolPage ? View.GONE : View.VISIBLE);

        matrixWrap.addView(keysLettersBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 4f));
        matrixWrap.addView(keysSymbolsBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 4f));
        matrixWrap.addView(buildBottomRow(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        syncPreview();
        updateSubmitButtonAppearance();
    }

    public void syncPreview() {
        if (previewText == null) return;
        String txt = (targetInput != null && targetInput.getText() != null)
                ? targetInput.getText().toString() : "";
        if (txt.isEmpty()) {
            previewText.setText(mapThemeMode ? "Nhập điểm đến..." : "Nhập tên bài hát, ca sĩ...");
            previewText.setTextColor(0xFF7D8590);
        } else {
            previewText.setText(txt + "|");
            previewText.setTextColor(0xFFFFFFFF);
        }
    }

    public void updateMapMode(boolean mapMode) {
        this.mapThemeMode = mapMode;
        syncPreview();
        updateSubmitButtonAppearance();
    }

    private void updateSubmitButtonAppearance() {
        if (submitKeyBtn == null) return;
        submitKeyBtn.setText(mapThemeMode ? "Đường" : "Tìm");
        submitKeyBtn.setBackgroundDrawable(makeKeyBackground(
                mapThemeMode ? 0xFF0A84FF : 0xFFFA2D48,
                mapThemeMode ? 0xFF0060CC : 0xFFC81B33,
                0x40FFFFFF));
    }

    private LinearLayout buildLetterPages() {
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);

        page.addView(buildUniformCharRow(ROW_NUMS, false, false), rowParams());
        page.addView(buildUniformCharRow(ROW_Q, true, false), rowParams());
        page.addView(buildUniformCharRow(ROW_A, true, true), rowParams());

        LinearLayout rowZ = new LinearLayout(context);
        rowZ.setOrientation(LinearLayout.HORIZONTAL);
        rowZ.setGravity(Gravity.CENTER_VERTICAL);
        shiftKeyBtn = buildActionKey("⇧", 1.25f, 0xFF232836, 0xFF394156);
        shiftKeyBtn.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            shiftUpper = !shiftUpper;
            refreshLetterCase();
        });
        rowZ.addView(shiftKeyBtn);
        for (String ch : ROW_Z) {
            Button b = buildCharKey(ch, true);
            letterButtons.add(b);
            rowZ.addView(b);
        }
        Button delBtn = buildBackspaceKey(1.30f);
        rowZ.addView(delBtn);
        page.addView(rowZ, rowParams());
        return page;
    }

    private LinearLayout buildSymbolPages() {
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);

        page.addView(buildUniformCharRow(ROW_NUMS, false, false), rowParams());
        page.addView(buildUniformCharRow(SYM_ROW2, false, false), rowParams());
        page.addView(buildUniformCharRow(SYM_ROW3, false, true), rowParams());

        LinearLayout row4 = new LinearLayout(context);
        row4.setOrientation(LinearLayout.HORIZONTAL);
        row4.setGravity(Gravity.CENTER_VERTICAL);
        for (final String token : SYM_TOKENS) {
            Button tokBtn = buildActionKey(token, 2.2f, 0xFF252B3B, 0xFF3B455E);
            tokBtn.setTextSize(11.5f);
            tokBtn.setOnClickListener(v -> {
                v.playSoundEffect(SoundEffectConstants.CLICK);
                insertIntoTarget(token);
            });
            row4.addView(tokBtn);
        }
        row4.addView(buildBackspaceKey(1.5f));
        page.addView(row4, rowParams());
        return page;
    }

    private LinearLayout buildBottomRow() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final Button symToggle = buildActionKey(symbolPage ? "ABC" : "@#", 1.5f, 0xFF232836, 0xFF394156);
        symToggle.setTextSize(16f);
        symToggle.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            symbolPage = !symbolPage;
            symToggle.setText(symbolPage ? "ABC" : "@#");
            if (keysLettersBox != null) keysLettersBox.setVisibility(symbolPage ? View.GONE : View.VISIBLE);
            if (keysSymbolsBox != null) keysSymbolsBox.setVisibility(symbolPage ? View.VISIBLE : View.GONE);
        });
        row.addView(symToggle);

        Button space = buildActionKey("Khoảng trắng", 4.5f, 0xFF2D3344, 0xFF454E68);
        space.setTextSize(16f);
        space.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            insertIntoTarget(" ");
        });
        row.addView(space);

        submitKeyBtn = buildActionKey(mapThemeMode ? "Đường" : "Tìm", 2.4f, 0xFFFA2D48, 0xFFC81B33);
        submitKeyBtn.setTextSize(17f);
        submitKeyBtn.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            if (callback != null) callback.onSubmitSearch();
        });
        row.addView(submitKeyBtn);
        return row;
    }

    private LinearLayout buildUniformCharRow(String[] chars, boolean isLetters, boolean staggered) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (staggered) {
            row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 0.16f));
        }
        for (String ch : chars) {
            Button b = buildCharKey(ch, isLetters);
            if (isLetters) letterButtons.add(b);
            row.addView(b);
        }
        if (staggered) {
            row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 0.16f));
        }
        return row;
    }

    private LinearLayout.LayoutParams rowParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = dp(4);
        return lp;
    }

    private Button buildCharKey(final String baseChar, final boolean letter) {
        Button b = new Button(context);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setPadding(0, 0, 0, 0);
        b.setText(letter && shiftUpper ? baseChar.toUpperCase(java.util.Locale.ROOT) : baseChar);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(20f);
        b.setTypeface(b.getTypeface(), Typeface.BOLD);
        b.setTag(baseChar);
        b.setBackgroundDrawable(makeKeyBackground(0xFF2B3142, 0xFF4B5570, 0x22FFFFFF));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        int gap = dp(1);
        lp.leftMargin = gap;
        lp.rightMargin = gap;
        b.setLayoutParams(lp);

        b.setOnClickListener(v -> {
            v.playSoundEffect(SoundEffectConstants.CLICK);
            String val = (letter && shiftUpper) ? baseChar.toUpperCase(java.util.Locale.ROOT) : baseChar;
            insertIntoTarget(val);
            if (letter && shiftUpper) {
                shiftUpper = false;
                refreshLetterCase();
            }
        });
        return b;
    }

    private Button buildActionKey(String label, float weight, int normalColor, int pressedColor) {
        Button b = new Button(context);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setIncludeFontPadding(false);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(17.5f);
        b.setTypeface(b.getTypeface(), Typeface.BOLD);
        b.setBackgroundDrawable(makeKeyBackground(normalColor, pressedColor, 0x26FFFFFF));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, weight);
        int gap = dp(1);
        lp.leftMargin = gap;
        lp.rightMargin = gap;
        b.setLayoutParams(lp);
        return b;
    }

    private Button buildBackspaceKey(float weight) {
        Button del = buildActionKey("⌫", weight, 0xFF232836, 0xFF474E63);
        del.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    v.playSoundEffect(SoundEffectConstants.CLICK);
                    deleteOneChar();
                    stopRepeatDelete();
                    activeRepeatRunnable = new Runnable() {
                        @Override
                        public void run() {
                            deleteOneChar();
                            repeatHandler.postDelayed(this, 65L);
                        }
                    };
                    repeatHandler.postDelayed(activeRepeatRunnable, 340L);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    stopRepeatDelete();
                    return true;
                default:
                    return false;
            }
        });
        return del;
    }

    public void stopRepeatDelete() {
        if (activeRepeatRunnable != null) {
            repeatHandler.removeCallbacks(activeRepeatRunnable);
            activeRepeatRunnable = null;
        }
    }

    private void insertIntoTarget(String ch) {
        if (targetInput == null || targetInput.getText() == null) return;
        insertTextAtSelection(targetInput.getText(), ch);
        syncPreview();
    }

    private void deleteOneChar() {
        if (targetInput == null || targetInput.getText() == null) return;
        deleteBeforeSelection(targetInput.getText());
        syncPreview();
    }

    private void refreshLetterCase() {
        for (Button b : letterButtons) {
            Object tag = b.getTag();
            if (tag instanceof String) {
                String s = (String) tag;
                b.setText(shiftUpper ? s.toUpperCase(java.util.Locale.ROOT) : s);
            }
        }
        if (shiftKeyBtn != null) {
            shiftKeyBtn.setBackgroundDrawable(makeKeyBackground(
                    shiftUpper ? 0xFF0A84FF : 0xFF232836,
                    0xFF394156,
                    0x26FFFFFF));
        }
    }

    private Button buildHeaderPill(String label, int textColor, int bgColor) {
        Button btn = new Button(context);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setMinWidth(0);
        btn.setMinHeight(0);
        btn.setPadding(dp(9), 0, dp(9), 0);
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(10.5f);
        btn.setTypeface(btn.getTypeface(), Typeface.BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(12));
        btn.setBackgroundDrawable(bg);
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(24)));
        return btn;
    }

    private StateListDrawable makeKeyBackground(int normal, int pressed, int stroke) {
        GradientDrawable def = new GradientDrawable();
        def.setColor(normal);
        def.setCornerRadius(dp(8));
        def.setStroke(dp(1), stroke);

        GradientDrawable prs = new GradientDrawable();
        prs.setColor(pressed);
        prs.setCornerRadius(dp(8));
        prs.setStroke(dp(1), 0x55FFFFFF);

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_pressed}, prs);
        sld.addState(new int[]{}, def);
        return sld;
    }

    private int dp(int v) {
        return CarPlayIcons.dp(context, v);
    }
}
