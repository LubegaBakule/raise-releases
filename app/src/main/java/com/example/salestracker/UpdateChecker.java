package com.example.salestracker;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateChecker {
    private static final String VERSION_URL = "https://raisesales-tracker.web.app/version.json";
    private static final String APK_URL_FALLBACK = "https://github.com/LubegaBakule/raise-releases/releases/download/v1.0.20/Raise.apk";

    public static void check(final Activity act) {
        new Thread(() -> {
            try {
                URL url = new URL(VERSION_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject json = new JSONObject(sb.toString());
                final int latestCode = json.getInt("versionCode");
                final String latestName = json.optString("versionName", "");
                final String apkUrl = json.optString("apkUrl", APK_URL_FALLBACK);

                int currentCode = 0;
                try {
                    PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    currentCode = pi.versionCode;
                } catch (PackageManager.NameNotFoundException ignored) {}

                if (latestCode > currentCode) {
                    final int fLatest = latestCode;
                    final String fName = latestName;
                    final String fUrl = apkUrl;
                    final int fCurrent = currentCode;
                    new Handler(Looper.getMainLooper()).post(() -> showModernDialog(act, fCurrent, fLatest, fName, fUrl));
                }
            } catch (Exception e) {
                Log.e("UpdateChecker", "Check failed", e);
            }
        }).start();
    }

    private static void showModernDialog(Activity act, int currentCode, int latestCode, String latestName, String apkUrl) {
        final Dialog dialog = new Dialog(act);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(act, 24), dp(act, 26), dp(act, 24), dp(act, 20));

        GradientDrawable glass = new GradientDrawable();
        glass.setCornerRadius(dp(act, 30));
        glass.setColor(Color.WHITE);
        root.setBackground(glass);
        root.setElevation(dp(act, 12));

        TextView title = new TextView(act);
        title.setText("Update Required");
        title.setTextSize(21);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E"));
        title.setPadding(0, 0, 0, dp(act, 6));
        root.addView(title);

        TextView sub = new TextView(act);
        sub.setText("A newer version of Raise is available.");
        sub.setTextSize(14);
        sub.setTextColor(Color.parseColor("#8E8E93"));
        sub.setPadding(0, 0, 0, dp(act, 18));
        root.addView(sub);

        LinearLayout chipRow = new LinearLayout(act);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, 0, 0, dp(act, 18));

        chipRow.addView(makeChip(act, "Installed " + currentCode, "#F2F2F7", "#1C1C1E"));

        TextView arrow = new TextView(act);
        arrow.setText("→");
        arrow.setTextSize(16);
        arrow.setTextColor(Color.parseColor("#C7C7CC"));
        arrow.setPadding(dp(act, 8), 0, dp(act, 8), 0);
        arrow.setGravity(Gravity.CENTER_VERTICAL);
        chipRow.addView(arrow);

        String latestLabel = "Latest " + latestCode + (latestName.isEmpty() ? "" : " · " + latestName);
        chipRow.addView(makeChip(act, latestLabel, "#E3F2FD", "#1976D2"));
        root.addView(chipRow);

        TextView note = new TextView(act);
        note.setText("You must update to continue using the app.");
        note.setTextSize(13);
        note.setTextColor(Color.parseColor("#6E6E73"));
        note.setPadding(0, 0, 0, dp(act, 22));
        root.addView(note);

        TextView updateBtn = new TextView(act);
        updateBtn.setText("UPDATE NOW");
        updateBtn.setTextSize(15);
        updateBtn.setTypeface(null, Typeface.BOLD);
        updateBtn.setTextColor(Color.WHITE);
        updateBtn.setGravity(Gravity.CENTER);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(dp(act, 28));
        btnBg.setColor(Color.parseColor("#1976D2"));
        updateBtn.setBackground(btnBg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(act, 52));
        updateBtn.setLayoutParams(blp);
        updateBtn.setOnClickListener(v -> {
            dialog.dismiss();
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
            act.finish();
        });
        root.addView(updateBtn);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setDimAmount(0.5f);
        }

        dialog.setOnKeyListener((d, keyCode, event) -> keyCode == KeyEvent.KEYCODE_BACK);
        dialog.show();
    }

    private static TextView makeChip(Context ctx, String text, String bgHex, String textHex) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor(textHex));
        tv.setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(ctx, 20));
        bg.setColor(Color.parseColor(bgHex));
        tv.setBackground(bg);
        return tv;
    }

    private static int dp(Context ctx, int v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }
}
