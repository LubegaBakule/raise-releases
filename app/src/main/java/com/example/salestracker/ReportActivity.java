package com.example.salestracker;

import android.app.Activity;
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
import java.util.*;

public class ReportActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout tableContainer;
    private TextView tabApp, tabImported;
    private boolean showingApp = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);

        LinearLayout mainLayout = new LinearLayout(this); mainLayout.setOrientation(LinearLayout.VERTICAL); mainLayout.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(20)); mainLayout.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, dpToPx(20));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Daily Sales Report"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        mainLayout.addView(headerLayout);

        // Best Day + Top Time stats
        TextView stats = new TextView(this); stats.setTextSize(13); stats.setTextColor(Color.parseColor("#1C1C1E"));
        stats.setPadding(0, 0, 0, dpToPx(16));
        Cursor cBest = db.rawQuery("SELECT date, SUM(sell) s FROM sales WHERE type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' GROUP BY date ORDER BY s DESC LIMIT 1", null);
        String bestDay = "—"; double bestAmt = 0;
        if (cBest.moveToFirst()) { bestDay = cBest.getString(0); bestAmt = cBest.getDouble(1); }
        cBest.close();
        Cursor cTime = db.rawQuery("SELECT substr(time,1,2) h, SUM(sell) s FROM sales WHERE time IS NOT NULL AND time != '' AND type IN ('SALE','BACKORDER','DEBTOR') GROUP BY h ORDER BY s DESC LIMIT 1", null);
        String bestHour = "—";
        if (cTime.moveToFirst()) { bestHour = cTime.getString(0) + ":00"; }
        cTime.close();
        stats.setText("Best Day: " + bestDay + " (" + String.format(Locale.US, "%,.0f", bestAmt) + ")\nPeak Hour: " + bestHour);
        mainLayout.addView(stats);

        // 2-tab switch
        LinearLayout tabs = new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL); tabs.setPadding(0, 0, 0, dpToPx(16));
        tabApp = createTab("App Sales");
        tabImported = createTab("Imported Sales");
        tabs.addView(tabApp); tabs.addView(tabImported);
        mainLayout.addView(tabs);

        tabApp.setOnClickListener(v -> { showingApp = true; updateTabs(); loadReport(); });
        tabImported.setOnClickListener(v -> { showingApp = false; updateTabs(); loadReport(); });

        // Export button
        Button exportBtn = new Button(this); exportBtn.setText("Export CSV"); exportBtn.setTextColor(Color.WHITE); exportBtn.setAllCaps(false); exportBtn.setTypeface(null, Typeface.BOLD);
        exportBtn.setStateListAnimator(null); exportBtn.setElevation(0f);
        GradientDrawable expShape = new GradientDrawable(); expShape.setCornerRadius(dpToPx(22)); expShape.setColor(Color.parseColor("#1976D2")); exportBtn.setBackground(expShape);
        LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(46)); expLp.setMargins(0, 0, 0, dpToPx(16)); exportBtn.setLayoutParams(expLp);
        exportBtn.setOnClickListener(v -> exportCurrentReport());
        mainLayout.addView(exportBtn);

        Button zBtn = new Button(this); zBtn.setText("Z-Report / Close Day"); zBtn.setTextColor(Color.WHITE); zBtn.setAllCaps(false); zBtn.setTypeface(null, Typeface.BOLD);
        zBtn.setStateListAnimator(null); zBtn.setElevation(0f);
        GradientDrawable zShape = new GradientDrawable(); zShape.setCornerRadius(dpToPx(22)); zShape.setColor(Color.parseColor("#FF9800")); zBtn.setBackground(zShape);
        LinearLayout.LayoutParams zLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(46)); zLp.setMargins(0, 0, 0, dpToPx(16)); zBtn.setLayoutParams(zLp);
        zBtn.setOnClickListener(v -> startActivity(new android.content.Intent(this, ZReportActivity.class)));
        mainLayout.addView(zBtn);

        ScrollView scroll = new ScrollView(this);
        tableContainer = new LinearLayout(this); tableContainer.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable card = new GradientDrawable(); card.setCornerRadius(dpToPx(20)); card.setColor(Color.WHITE); tableContainer.setBackground(card);
        tableContainer.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        scroll.addView(tableContainer);
        mainLayout.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(mainLayout);
        updateTabs();
        loadReport();
    }

    private TextView createTab(String text) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(14); tv.setTypeface(null, Typeface.BOLD); tv.setGravity(Gravity.CENTER);
        tv.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); lp.setMargins(dpToPx(4), 0, dpToPx(4), 0); tv.setLayoutParams(lp);
        return tv;
    }

    private void updateTabs() {
        if (showingApp) {
            tabApp.setTextColor(Color.WHITE); GradientDrawable a = new GradientDrawable(); a.setCornerRadius(dpToPx(16)); a.setColor(Color.parseColor("#1976D2")); tabApp.setBackground(a);
            tabImported.setTextColor(Color.parseColor("#1C1C1E")); GradientDrawable b = new GradientDrawable(); b.setCornerRadius(dpToPx(16)); b.setColor(Color.parseColor("#E5E5EA")); tabImported.setBackground(b);
        } else {
            tabImported.setTextColor(Color.WHITE); GradientDrawable a = new GradientDrawable(); a.setCornerRadius(dpToPx(16)); a.setColor(Color.parseColor("#7B1FA2")); tabImported.setBackground(a);
            tabApp.setTextColor(Color.parseColor("#1C1C1E")); GradientDrawable b = new GradientDrawable(); b.setCornerRadius(dpToPx(16)); b.setColor(Color.parseColor("#E5E5EA")); tabApp.setBackground(b);
        }
    }

    private void loadReport() {
        tableContainer.removeAllViews();
        String filter = showingApp ? "type IN ('SALE','BACKORDER')" : "type = 'IMPORT' OR receipt_no LIKE 'IMP-%'";
        String query = "SELECT date, SUM(sell) as total FROM sales WHERE " + filter + " AND receipt_no NOT LIKE 'IMP-%' " +
                       "GROUP BY date ORDER BY date DESC";
        if (!showingApp) {
            query = "SELECT date, SUM(sell) as total FROM sales WHERE (type = 'IMPORT' OR receipt_no LIKE 'IMP-%') GROUP BY date ORDER BY date DESC";
        }

        Cursor c = db.rawQuery(query, null);
        double grandTotal = 0;
        if (c.moveToFirst()) {
            do {
                String date = c.getString(0); double total = c.getDouble(1);
                grandTotal += total;
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dpToPx(10), 0, dpToPx(10));
                TextView d = new TextView(this); d.setText(date); d.setTextSize(14); d.setTextColor(Color.parseColor("#1C1C1E")); d.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView t = new TextView(this); t.setText(String.format(Locale.US, "%,.0f", total)); t.setTextSize(14); t.setTextColor(showingApp ? Color.parseColor("#1976D2") : Color.parseColor("#7B1FA2")); t.setTypeface(null, Typeface.BOLD); t.setGravity(Gravity.END); t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f));
                row.addView(d); row.addView(t);
                tableContainer.addView(row);
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE")); tableContainer.addView(line);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No " + (showingApp ? "app" : "imported") + " sales found."); empty.setPadding(0, dpToPx(14), 0, dpToPx(14)); empty.setTextColor(Color.parseColor("#8E8E93")); tableContainer.addView(empty);
        }
        c.close();

        // Grand total banner
        LinearLayout totalBanner = new LinearLayout(this); totalBanner.setOrientation(LinearLayout.HORIZONTAL); totalBanner.setPadding(dpToPx(10), dpToPx(14), dpToPx(10), dpToPx(14));
        GradientDrawable tb = new GradientDrawable(); tb.setCornerRadius(dpToPx(14)); tb.setColor(showingApp ? Color.parseColor("#E3F2FD") : Color.parseColor("#F3E5F5")); totalBanner.setBackground(tb);
        TextView tl = new TextView(this); tl.setText((showingApp ? "App" : "Imported") + " Total"); tl.setTextSize(15); tl.setTypeface(null, Typeface.BOLD); tl.setTextColor(showingApp ? Color.parseColor("#1976D2") : Color.parseColor("#7B1FA2")); tl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tv = new TextView(this); tv.setText("UGX " + String.format(Locale.US, "%,.0f", grandTotal)); tv.setTextSize(16); tv.setTypeface(null, Typeface.BOLD); tv.setTextColor(showingApp ? Color.parseColor("#1976D2") : Color.parseColor("#7B1FA2")); tv.setGravity(Gravity.END); tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f));
        totalBanner.addView(tl); totalBanner.addView(tv);
        tableContainer.addView(totalBanner);
    }

    private void exportCurrentReport() {
        try {
            StringBuilder sb = new StringBuilder();
            String filter = showingApp ? "type IN ('SALE','BACKORDER')" : "(type = 'IMPORT' OR receipt_no LIKE 'IMP-%')";
            sb.append("Date,Total\n");
            Cursor c = db.rawQuery("SELECT date, SUM(sell) FROM sales WHERE " + filter + " GROUP BY date ORDER BY date DESC", null);
            while (c.moveToNext()) sb.append(c.getString(0)).append(",").append(c.getDouble(1)).append("\n");
            c.close();

            java.io.File dir = new java.io.File(getCacheDir(), "exports"); if (!dir.exists()) dir.mkdirs();
            java.io.File file = new java.io.File(dir, "report_" + (showingApp ? "app" : "imported") + "_" + System.currentTimeMillis() + ".csv");
            java.io.FileWriter fw = new java.io.FileWriter(file); fw.write(sb.toString()); fw.close();
            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/csv"); share.putExtra(android.content.Intent.EXTRA_STREAM, uri);
            share.setClipData(android.content.ClipData.newRawUri("csv", uri));
            share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(android.content.Intent.createChooser(share, "Share Report CSV via..."));
        } catch (Exception e) { Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
