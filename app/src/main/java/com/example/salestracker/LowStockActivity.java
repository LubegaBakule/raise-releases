package com.example.salestracker;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.Locale;

public class LowStockActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout list;
    private int threshold;
    private TextView title;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7"));
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        SharedPreferences prefs = getSharedPreferences("RaisePrefs", MODE_PRIVATE);
        threshold = prefs.getInt("lowStockThreshold", 3);

        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(60), dp(20), dp(30)); root.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dp(18));
        TextView back = new TextView(this); back.setText("←"); back.setTextSize(24); back.setTextColor(Color.parseColor("#333333")); back.setGravity(Gravity.CENTER);
        GradientDrawable bs = new GradientDrawable(); bs.setShape(GradientDrawable.OVAL); bs.setColor(Color.parseColor("#E5E5EA")); back.setBackground(bs);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46))); back.setOnClickListener(v -> finish()); header.addView(back);
        title = new TextView(this); title.setText("Low Stock (< " + threshold + ")"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dp(16), 0, 0, 0); header.addView(title);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list); root.addView(scroll);
        setContentView(root);
        reload();
    }

    private void reload() {
        list.removeAllViews();
        Cursor c = db.rawQuery("SELECT item, model, qty FROM inventory WHERE qty < ? ORDER BY qty ASC", new String[]{String.valueOf(threshold)});
        if (c.moveToFirst()) {
            do {
                final String item = c.getString(0);
                String model = c.isNull(1) ? "" : c.getString(1);
                final double qty = c.getDouble(2);
                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(16), dp(14), dp(16), dp(14));
                GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dp(16)); shape.setColor(Color.WHITE); card.setBackground(shape);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dp(10)); card.setLayoutParams(lp);

                TextView t1 = new TextView(this); t1.setText(item + (model.isEmpty() ? "" : " (" + model + ")"));
                t1.setTextSize(16); t1.setTypeface(null, Typeface.BOLD); t1.setTextColor(Color.parseColor("#1C1C1E")); card.addView(t1);
                TextView t2 = new TextView(this); t2.setText("Remaining: " + String.format(Locale.US, "%.0f", qty) + "   •   Tap to restock");
                t2.setTextSize(13); t2.setTextColor(Color.parseColor("#D32F2F")); card.addView(t2);

                card.setOnClickListener(v -> restockDialog(item, qty));
                list.addView(card);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("All stock levels are healthy ✓");
            empty.setPadding(dp(16), dp(24), dp(16), dp(24)); empty.setGravity(Gravity.CENTER);
            empty.setTextColor(Color.parseColor("#388E3C")); empty.setTextSize(15); list.addView(empty);
        }
        c.close();
    }

    private void restockDialog(String item, double currentQty) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        TextView info = new TextView(this); info.setText(item + "\nCurrent: " + String.format(Locale.US, "%.0f", currentQty));
        info.setTextSize(13); info.setTextColor(Color.parseColor("#6E6E73")); info.setPadding(0, 0, 0, dp(10)); ll.addView(info);
        final EditText add = new EditText(this); add.setHint("Quantity to add"); add.setTextSize(16);
        add.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add.setBackground(ModernDialog.roundedInput(this)); add.setPadding(dp(14), dp(12), dp(14), dp(12)); ll.addView(add);
        ModernDialog.create(this, "Restock", ll, "Add Stock", "Cancel", (d) -> {
            try {
                double q = Double.parseDouble(add.getText().toString().trim());
                if (q <= 0) { Toast.makeText(this, "Enter positive number", Toast.LENGTH_SHORT).show(); return; }
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{q, item});
                CloudSync.upload(this);
                Toast.makeText(this, "Restocked +" + String.format(Locale.US, "%.0f", q), Toast.LENGTH_SHORT).show();
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
