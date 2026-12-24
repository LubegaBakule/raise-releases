package com.example.salestracker;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class ModernDialog {
    public interface OnConfirm { void run(Dialog d); }

    public static Dialog create(Context ctx, String title, View content, String confirmLabel, String cancelLabel, OnConfirm onConfirm, Runnable onCancel) {
        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(ctx, 20), dp(ctx, 22), dp(ctx, 20), dp(ctx, 16));

        GradientDrawable glass = new GradientDrawable();
        glass.setCornerRadius(dp(ctx, 28));
        glass.setColor(Color.WHITE);
        root.setBackground(glass);
        root.setElevation(dp(ctx, 8));

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(19);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setTextColor(Color.parseColor("#1C1C1E"));
        titleTv.setPadding(0, 0, 0, dp(ctx, 14));
        root.addView(titleTv);

        if (content != null) root.addView(content);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(ctx, 14), 0, 0);

        TextView cancelTv = new TextView(ctx);
        cancelTv.setText(cancelLabel);
        cancelTv.setTextSize(14);
        cancelTv.setTypeface(null, Typeface.BOLD);
        cancelTv.setTextColor(Color.parseColor("#6E6E73"));
        cancelTv.setGravity(Gravity.CENTER);
        GradientDrawable cancelBg = new GradientDrawable();
        cancelBg.setCornerRadius(dp(ctx, 22));
        cancelBg.setColor(Color.parseColor("#F2F2F7"));
        cancelTv.setBackground(cancelBg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(ctx, 46), 1f);
        clp.setMargins(0, 0, dp(ctx, 8), 0);
        cancelTv.setLayoutParams(clp);
        cancelTv.setOnClickListener(v -> { if (onCancel != null) onCancel.run(); dialog.dismiss(); });
        btnRow.addView(cancelTv);

        TextView confirmTv = new TextView(ctx);
        confirmTv.setText(confirmLabel);
        confirmTv.setTextSize(14);
        confirmTv.setTypeface(null, Typeface.BOLD);
        confirmTv.setTextColor(Color.WHITE);
        confirmTv.setGravity(Gravity.CENTER);
        GradientDrawable confirmBg = new GradientDrawable();
        confirmBg.setCornerRadius(dp(ctx, 22));
        confirmBg.setColor(Color.parseColor("#1976D2"));
        confirmTv.setBackground(confirmBg);
        confirmTv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 46), 1f));
        confirmTv.setOnClickListener(v -> { if (onConfirm != null) onConfirm.run(dialog); dialog.dismiss(); });
        btnRow.addView(confirmTv);

        root.addView(btnRow);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setDimAmount(0.5f);
        }
        return dialog;
    }

    public static LinearLayout.LayoutParams btnLp(Context ctx) {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static GradientDrawable roundedInput(Context ctx) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(ctx, 14));
        g.setColor(Color.parseColor("#F5F5F7"));
        g.setStroke(dp(ctx, 1), Color.parseColor("#E5E5EA"));
        return g;
    }

    private static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
}
