package com.example.salestracker;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;

public class MenuActivity extends Activity {
    private TextView netStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(40));
        scroll.addView(layout);

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, dpToPx(24));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Menu"); title.setTextSize(26); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        // Network status
        netStatus = new TextView(this); netStatus.setTextSize(13); netStatus.setGravity(Gravity.CENTER);
        layout.addView(netStatus);

        // Top grid — Stock, Clients, Debtors, Expenses
        String stockLabel = "Stock";
        int lowCount = DatabaseHelper.getLowStockCount(this);
        if (lowCount > 0) stockLabel = "Stock  ⚠ low/no stock";
        layout.addView(makeRow(
            makeTile("▦", "#E0F7FA", stockLabel, () -> startActivity(new Intent(this, InventoryActivity.class))),
            makeTile("◉", "#E3F2FD", "Clients", () -> startActivity(new Intent(this, ClientsActivity.class)))
        ));
        layout.addView(makeRow(
            makeTile("💳", "#FFEBEE", "Debtors", () -> startActivity(new Intent(this, DebtorsActivity.class))),
            makeTile("◈", "#FFF3E0", "Expenses", () -> startActivity(new Intent(this, ExpensesActivity.class)))
        ));

        String rbSub = "Borrowed money & taken items";
        {
            SQLiteDatabase rbdb = DatabaseHelper.get(this);
            double owe = 0, owed = 0; int itemsOut = 0, itemsFrom = 0;
            Cursor c1 = rbdb.rawQuery("SELECT amount, paid FROM record_money", null);
            if (c1.moveToFirst()) do { double b = c1.getDouble(0) - c1.getDouble(1); if (b > 0.01) owed += b; } while (c1.moveToNext());
            c1.close();
            Cursor c2 = rbdb.rawQuery("SELECT amount, returned FROM taken_from_money", null);
            if (c2.moveToFirst()) do { double b = c2.getDouble(0) - c2.getDouble(1); if (b > 0.01) owe += b; } while (c2.moveToNext());
            c2.close();
            Cursor c3 = rbdb.rawQuery("SELECT COUNT(*) FROM record_items WHERE status != 'RETURNED' AND returned_qty < qty - 0.01", null);
            if (c3.moveToFirst()) itemsOut = c3.getInt(0); c3.close();
            Cursor c4 = rbdb.rawQuery("SELECT COUNT(*) FROM taken_from_items WHERE status != 'RETURNED' AND returned_qty < qty - 0.01", null);
            if (c4.moveToFirst()) itemsFrom = c4.getInt(0); c4.close();
            StringBuilder sb = new StringBuilder();
            if (owe > 0.01) sb.append(String.format(java.util.Locale.US, "Owe UGX %,.0f", owe));
            if (owed > 0.01) { if (sb.length() > 0) sb.append("  •  "); sb.append(String.format(java.util.Locale.US, "Owed UGX %,.0f", owed)); }
            int totItems = itemsOut + itemsFrom;
            if (totItems > 0) { if (sb.length() > 0) sb.append("  •  "); sb.append(totItems + " item" + (totItems > 1 ? "s" : "") + " out"); }
            if (sb.length() > 0) rbSub = sb.toString();
        }
        layout.addView(makeCard("📒", "#FFF8E1", "Record Book", rbSub, () -> startActivity(new Intent(this, RecordBookActivity.class))));
        layout.addView(makeCard("💀", "#F3E5F5", "Dead Stock", "Items you marked as dead", () -> startActivity(new Intent(this, DeadStockActivity.class))));
        // layout.addView(makeCard("📒", "#FFF8E1", "Record Book", ...));
        layout.addView(makeCard("↩", "#FFEBEE", "Returns", "View all returned items", () -> startActivity(new Intent(this, ReturnsActivity.class))));
        layout.addView(makeCard("▤", "#F5F5F5", "Receipts", "View, print & share past receipts", () -> startActivity(new Intent(this, ReceiptsActivity.class))));
        layout.addView(makeCard("◭", "#E8F5E9", "View Report", "Daily reports", () -> startActivity(new Intent(this, ReportActivity.class))));
        layout.addView(makeCard("▣", "#E3F2FD", "Sales Summary", "Totals, profits & calendar", () -> startActivity(new Intent(this, SummaryActivity.class))));
        layout.addView(makeCard("☰", "#FFF3E0", "Today's Sales", "Check and edit today's list", () -> startActivity(new Intent(this, SalesListActivity.class))));
        layout.addView(makeCard("⇅", "#F3E5F5", "Manage Imports", "Import or export data", () -> startActivity(new Intent(this, ManageImportsActivity.class))));
        layout.addView(makeCard("⚙", "#FFEBEE", "PIN & Settings", "PIN, business info, printer, sync", () -> startActivity(new Intent(this, PinActivity.class))));

        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); updateNetStatus(); }

    private void updateNetStatus() {
        String s = "No internet";
        int color = Color.parseColor("#D32F2F");
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) { s = "Connected"; color = Color.parseColor("#388E3C"); }
                else { s = "Connected, no internet access"; color = Color.parseColor("#FF9800"); }
            }
        } catch (Exception ignored) {}
        netStatus.setText("● " + s);
        netStatus.setTextColor(color);
    }

    private LinearLayout makeRow(LinearLayout a, LinearLayout b) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMargins(0, 0, 0, dpToPx(14)); row.setLayoutParams(lp);
        row.addView(a); row.addView(b); return row;
    }

    private LinearLayout makeTile(String glyph, String bgHex, String label, Runnable click) {
        LinearLayout tile = new LinearLayout(this); tile.setOrientation(LinearLayout.VERTICAL); tile.setGravity(Gravity.CENTER); tile.setPadding(dpToPx(12), dpToPx(20), dpToPx(12), dpToPx(20));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(22)); bg.setColor(Color.WHITE); tile.setBackground(bg); tile.setElevation(dpToPx(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); lp.setMargins(0, 0, dpToPx(10), 0); tile.setLayoutParams(lp);

        TextView ic = new TextView(this); ic.setText(glyph); ic.setTextSize(24); ic.setGravity(Gravity.CENTER);
        GradientDrawable icBg = new GradientDrawable(); icBg.setShape(GradientDrawable.OVAL); icBg.setColor(Color.parseColor(bgHex)); ic.setBackground(icBg);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(52), dpToPx(52))); tile.addView(ic);

        TextView lbl = new TextView(this); lbl.setText(label); lbl.setTextSize(13); lbl.setTypeface(null, Typeface.BOLD); lbl.setTextColor(Color.parseColor("#1C1C1E")); lbl.setPadding(0, dpToPx(10), 0, 0); lbl.setGravity(Gravity.CENTER); tile.addView(lbl);
        tile.setOnClickListener(v -> click.run()); return tile;
    }

    private LinearLayout makeCard(String glyph, String bgHex, String titleText, String subtitle, Runnable click) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL); card.setPadding(dpToPx(18), dpToPx(16), dpToPx(18), dpToPx(16));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(20)); bg.setColor(Color.WHITE); card.setBackground(bg); card.setElevation(dpToPx(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMargins(0, 0, 0, dpToPx(12)); card.setLayoutParams(lp);

        TextView ic = new TextView(this); ic.setText(glyph); ic.setTextSize(20); ic.setGravity(Gravity.CENTER);
        GradientDrawable icBg = new GradientDrawable(); icBg.setShape(GradientDrawable.OVAL); icBg.setColor(Color.parseColor(bgHex)); ic.setBackground(icBg);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44))); card.addView(ic);

        LinearLayout tb = new LinearLayout(this); tb.setOrientation(LinearLayout.VERTICAL); tb.setPadding(dpToPx(14), 0, 0, 0);
        TextView t = new TextView(this); t.setText(titleText); t.setTextSize(16); t.setTypeface(null, Typeface.BOLD); t.setTextColor(Color.parseColor("#1C1C1E")); tb.addView(t);
        TextView s = new TextView(this); s.setText(subtitle); s.setTextSize(12); s.setTextColor(Color.parseColor("#8E8E93")); s.setPadding(0, dpToPx(2), 0, 0); tb.addView(s);
        card.addView(tb); card.setOnClickListener(v -> click.run()); return card;
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
