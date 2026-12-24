package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class ReturnsActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout box;
    private TextView countTv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow(); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.parseColor("#F5F5F7")); w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);

        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(20), dp(60), dp(20), dp(30)); main.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dp(16));
        TextView back = new TextView(this); back.setText("←"); back.setTextSize(24); back.setTextColor(Color.parseColor("#333333")); back.setGravity(Gravity.CENTER);
        GradientDrawable bs = new GradientDrawable(); bs.setShape(GradientDrawable.OVAL); bs.setColor(Color.parseColor("#E5E5EA")); back.setBackground(bs);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46))); back.setOnClickListener(v -> finish());
        header.addView(back);
        TextView title = new TextView(this); title.setText("Returns"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dp(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        countTv = new TextView(this); countTv.setTextSize(13); countTv.setTextColor(Color.parseColor("#8E8E93"));
        countTv.setPadding(0, 0, 0, dp(12)); main.addView(countTv);

        Button pickBtn = new Button(this); pickBtn.setText("+ Select Sale to Return");
        pickBtn.setTextColor(Color.WHITE); pickBtn.setAllCaps(false); pickBtn.setTypeface(null, Typeface.BOLD); pickBtn.setTextSize(14);
        pickBtn.setStateListAnimator(null); pickBtn.setElevation(0f);
        GradientDrawable pbg = new GradientDrawable(); pbg.setCornerRadius(dp(24)); pbg.setColor(Color.parseColor("#1976D2")); pickBtn.setBackground(pbg);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        plp.setMargins(0, 0, 0, dp(14)); pickBtn.setLayoutParams(plp);
        pickBtn.setOnClickListener(v -> pickSaleDialog());
        main.addView(pickBtn);

        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable(); cardBg.setCornerRadius(dp(20)); cardBg.setColor(Color.WHITE);
        box.setBackground(cardBg); box.setPadding(dp(12), dp(12), dp(12), dp(12));
        scroll.addView(box); main.addView(scroll);

        setContentView(main);
        reload();
    }

    private void reload() {
        box.removeAllViews();
        Cursor c = db.rawQuery("SELECT date, item, model, qty, sell, profit FROM sales WHERE type = 'RETURN' ORDER BY id DESC", null);
        int count = 0;
        if (c.moveToFirst()) {
            do {
                count++;
                LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(0, dp(10), 0, dp(10));
                TextView l = new TextView(this); l.setText(c.getString(0) + " • " + c.getString(1) + " (" + c.getDouble(3) + ")"); l.setTextColor(Color.parseColor("#1C1C1E")); l.setTextSize(14);
                l.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
                TextView amt = new TextView(this); amt.setText(String.format(Locale.US, "%,.0f", c.getDouble(4))); amt.setTextColor(Color.parseColor("#D32F2F")); amt.setTypeface(null, Typeface.BOLD);
                amt.setGravity(Gravity.END); amt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f));
                r.addView(l); r.addView(amt); box.addView(r);
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); box.addView(line);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No returns yet.\nTap '+ Select Sale to Return' to pick a sale to return.");
            empty.setTextColor(Color.parseColor("#8E8E93")); empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(10), dp(24), dp(10), dp(24)); box.addView(empty);
        }
        c.close();
        countTv.setText(count + " returned item(s)");
    }

    private void pickSaleDialog() {
        Cursor c = db.rawQuery("SELECT id, date, item, model, qty, sell, profit, client, unit FROM sales WHERE type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' ORDER BY id DESC LIMIT 50", null);
        if (!c.moveToFirst()) { c.close(); Toast.makeText(this, "No sales to return", Toast.LENGTH_SHORT).show(); return; }
        final int n = c.getCount();
        final String[] labels = new String[n];
        final long[] ids = new long[n];
        final String[] items = new String[n];
        final double[] qtys = new double[n];
        final double[] sells = new double[n];
        final String[] units = new String[n];
        int i = 0;
        do {
            ids[i] = c.getLong(0);
            String date = c.getString(1);
            String item = c.getString(2);
            String model = c.isNull(3) ? "" : c.getString(3);
            double qty = c.getDouble(4);
            double sell = c.getDouble(5);
            String unit = c.isNull(8) || c.getString(8).isEmpty() ? "pcs" : c.getString(8);
            labels[i] = date + "  " + String.format(Locale.US, "%.0f %s", qty, unit) + "  " + item + (model.isEmpty() ? "" : " (" + model + ")") + "  —  " + String.format(Locale.US, "%,.0f", sell);
            items[i] = item;
            qtys[i] = qty;
            sells[i] = sell;
            units[i] = unit;
            i++;
        } while (c.moveToNext());
        c.close();

        new AlertDialog.Builder(this)
            .setTitle("Select Sale to Return")
            .setItems(labels, (d, w) -> confirmReturn(ids[w], items[w], qtys[w], sells[w], units[w]))
            .setNegativeButton("Cancel", null).show();
    }

    private void confirmReturn(long id, String item, double qty, double sell, String unit) {
        new AlertDialog.Builder(this)
            .setTitle("Return this sale?")
            .setMessage("Return " + String.format(Locale.US, "%.0f %s", qty, unit) + " x " + item + "\nRefund: " + String.format(Locale.US, "%,.0f", sell) + "\n\nWill restock and mark as RETURN.")
            .setPositiveButton("Return", (d, w) -> {
                // Restock based on unit
                double mult = 1;
                if ("dozen".equalsIgnoreCase(unit)) mult = 12;
                else if ("carton".equalsIgnoreCase(unit)) {
                    Cursor pp = db.rawQuery("SELECT pieces_per_carton FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
                    double ppc = 12; if (pp.moveToFirst()) ppc = pp.getDouble(0); pp.close();
                    if (ppc <= 0) ppc = 12; mult = ppc;
                }
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{qty * mult, item});
                // Mark sale as RETURN
                db.execSQL("UPDATE sales SET type = 'RETURN', sell = -sell, profit = -profit WHERE id = ?", new Object[]{id});
                CloudSync.upload(ReturnsActivity.this);
                reload();
                Toast.makeText(this, "Returned & restocked", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private int dp(int v){ return Math.round(v * getResources().getDisplayMetrics().density); }
}
