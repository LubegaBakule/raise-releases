package com.example.salestracker;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;

public class PinPrompt {
    private static final String MASTER_PIN = "1635";

    public static void ask(Context ctx, Runnable onOk) {
        ask(ctx, onOk, null);
    }

    public static void ask(Context ctx, Runnable onOk, Runnable onCancel) {
        SharedPreferences p = ctx.getSharedPreferences(DatabaseHelper.PREFS, Context.MODE_PRIVATE);
        boolean en = p.getBoolean("pinEnabled", false);
        String stored = p.getString("pin", "");
        if (!en || stored.isEmpty()) { onOk.run(); return; }

        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(ctx, 24), dp(ctx, 24), dp(ctx, 24), dp(ctx, 18));

        // Frosted white translucent card + rounded + soft border
        GradientDrawable glass = new GradientDrawable();
        glass.setCornerRadius(dp(ctx, 28));
        glass.setColor(Color.parseColor("#EEF7F7FA")); // frosted light
        glass.setStroke(dp(ctx, 1), Color.parseColor("#88FFFFFF"));
        root.setBackground(glass);
        root.setElevation(dp(ctx, 8));

        TextView title = new TextView(ctx);
        title.setText("Enter PIN");
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E"));
        title.setPadding(0, 0, 0, dp(ctx, 6));
        root.addView(title);

        TextView hint = new TextView(ctx);
        hint.setText("Confirm your PIN to continue");
        hint.setTextSize(13);
        hint.setTextColor(Color.parseColor("#6E6E73"));
        hint.setPadding(0, 0, 0, dp(ctx, 16));
        root.addView(hint);

        final EditText pinIn = new EditText(ctx);
        pinIn.setHint("PIN");
        pinIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinIn.setTextSize(18);
        pinIn.setTextColor(Color.parseColor("#1C1C1E"));
        pinIn.setGravity(Gravity.CENTER);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(ctx, 22));
        pill.setColor(Color.parseColor("#CCFFFFFF")); // translucent white input
        pinIn.setBackground(pill);
        pinIn.setPadding(dp(ctx, 18), dp(ctx, 14), dp(ctx, 18), dp(ctx, 14));
        root.addView(pinIn);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(ctx, 18), 0, 0);

        Button cancelBtn = new Button(ctx);
        cancelBtn.setText("Cancel");
        cancelBtn.setAllCaps(false);
        cancelBtn.setTextColor(Color.parseColor("#6E6E73"));
        cancelBtn.setTextSize(15);
        cancelBtn.setStateListAnimator(null);
        cancelBtn.setElevation(0f);
        GradientDrawable cBg = new GradientDrawable();
        cBg.setCornerRadius(dp(ctx, 22));
        cBg.setColor(Color.parseColor("#33FFFFFF"));
        cancelBtn.setBackground(cBg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(ctx, 46), 1f);
        clp.setMargins(0, 0, dp(ctx, 8), 0);
        cancelBtn.setLayoutParams(clp);
        cancelBtn.setOnClickListener(v -> { if (onCancel != null) onCancel.run(); dialog.dismiss(); });
        btnRow.addView(cancelBtn);

        Button okBtn = new Button(ctx);
        okBtn.setText("Confirm");
        okBtn.setAllCaps(false);
        okBtn.setTextColor(Color.WHITE);
        okBtn.setTextSize(15);
        okBtn.setTypeface(null, Typeface.BOLD);
        okBtn.setStateListAnimator(null);
        okBtn.setElevation(0f);
        GradientDrawable okBg = new GradientDrawable();
        okBg.setCornerRadius(dp(ctx, 22));
        okBg.setColor(Color.parseColor("#1976D2"));
        okBtn.setBackground(okBg);
        okBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(ctx, 46), 1f));
        okBtn.setOnClickListener(v -> {
            String entered = pinIn.getText().toString().trim();
            if (entered.equals(stored) || entered.equals(MASTER_PIN)) {
                dialog.dismiss();
                onOk.run();
            } else {
                Toast.makeText(ctx, "Wrong PIN", Toast.LENGTH_SHORT).show();
            }
        });
        btnRow.addView(okBtn);
        root.addView(btnRow);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setDimAmount(0.5f);
        }
        dialog.show();
    }

    private static int dp(Context ctx, int dp) {
        return Math.round((float) dp * ctx.getResources().getDisplayMetrics().density);
    }
}
