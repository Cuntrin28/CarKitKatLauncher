package com.car.kitkatlauncher;

import android.app.AlertDialog;
import android.content.Context;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Helper dialog for configuring Car Wi-Fi Hotspot SSID/Password for iPhone Camera QR join.
 */
public final class RemoteSheetHelper {

    private RemoteSheetHelper() {
    }

    public static void showHotspotConfigDialog(
            final Context ctx, final CarHotspotHelper helper, final Runnable onSaved) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 16);
        box.setPadding(p, dp(ctx, 8), p, dp(ctx, 4));

        TextView note = new TextView(ctx);
        note.setText("Nhập Tên & Mật khẩu Điểm phát Wi-Fi của đầu xe để tạo mã QR cho iPhone quét vào nhanh:");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        box.addView(note);

        final EditText edtSsid = new EditText(ctx);
        edtSsid.setHint("Tên Wi-Fi đầu xe (VD: CarPlay_Xe)");
        edtSsid.setSingleLine(true);
        OneSideKeyboardHelper.configureNoFullscreenIme(edtSsid, android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
        edtSsid.setText(helper.getActiveSsid());
        box.addView(edtSsid);

        final EditText edtPass = new EditText(ctx);
        edtPass.setHint("Mật khẩu Wi-Fi (>= 8 ký tự, để trống nếu không khóa)");
        edtPass.setSingleLine(true);
        OneSideKeyboardHelper.configureNoFullscreenIme(edtPass, android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        edtPass.setText(helper.getActivePassword());
        box.addView(edtPass);

        new AlertDialog.Builder(ctx)
                .setTitle("Cài đặt Wi-Fi Xe (Quét QR iPhone)")
                .setView(box)
                .setPositiveButton("Lưu mã QR", (d, w) -> {
                    helper.saveManualHotspotConfig(
                            edtSsid.getText().toString(),
                            edtPass.getText().toString());
                    if (onSaved != null) onSaved.run();
                })
                .setNeutralButton("Mở Hotspot hệ thống", (d, w) -> CarHotspotHelper.openSystemTetherSettings(ctx))
                .setNegativeButton("Đóng", null)
                .show();
    }

    private static int dp(Context ctx, int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
    }
}
