package com.example.salestracker;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        SharedPreferences prefs = getSharedPreferences("RaisePrefs", MODE_PRIVATE);
        int threshold = prefs.getInt("lowStockThreshold", 3);

        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(30, 60, 30, 30); layout.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, 20);
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER); backBtn.setWidth(dpToPx(50)); backBtn.setHeight(dpToPx(50));
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish()); headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Low Stock (< " + threshold + ")"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(20), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); scroll.addView(list); layout.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        Cursor c = db.rawQuery("SELECT item, model, qty FROM inventory WHERE qty < ? ORDER BY qty ASC", new String[]{String.valueOf(threshold)});
        if (c.moveToFirst()) {
            do {
                String item = c.getString(0); String model = c.getString(1); double qty = c.getDouble(2);
                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(25, 25, 25, 25);
                GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(15); shape.setColor(Color.WHITE); card.setBackground(shape);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); params.setMargins(0, 0, 0, 15); card.setLayoutParams(params);
                TextView tv1 = new TextView(this); tv1.setText(item + " (" + (model == null || model.isEmpty() ? "-" : model) + ")"); tv1.setTextSize(17); tv1.setTypeface(null, Typeface.BOLD); tv1.setTextColor(Color.parseColor("#1C1C1E"));
                TextView tv2 = new TextView(this); tv2.setText("Remaining: " + String.format(Locale.US, "%.0f", qty)); tv2.setTextSize(15); tv2.setTextColor(Color.parseColor("#D32F2F"));
                card.addView(tv1); card.addView(tv2);
                list.addView(card);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("All stock levels are healthy ✓"); empty.setPadding(20, 20, 20, 20); empty.setTextColor(Color.parseColor("#388E3C")); empty.setTextSize(16); list.addView(empty);
        }
        c.close();
        setContentView(layout);
    }
    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
