package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SalesListActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout dataContainer;
    private EditText searchInput;
    private String today;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        db = DatabaseHelper.get(this);
        today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL); main.setBackgroundColor(Color.parseColor("#F5F5F7")); main.setPadding(dpToPx(16), dpToPx(60), dpToPx(16), dpToPx(20));

        // Header
        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dpToPx(18));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        header.addView(backBtn);
        TextView title = new TextView(this); title.setText("Today's Sales"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        // Search
        searchInput = new EditText(this); searchInput.setHint("Search items..."); searchInput.setTextSize(14);
        GradientDrawable searchShape = new GradientDrawable(); searchShape.setCornerRadius(dpToPx(22)); searchShape.setColor(Color.WHITE); searchInput.setBackground(searchShape);
        searchInput.setPadding(dpToPx(18), dpToPx(14), dpToPx(18), dpToPx(14));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); sLp.setMargins(0, 0, 0, dpToPx(16)); searchInput.setLayoutParams(sLp);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadTable(s.toString().trim()); }
        });
        main.addView(searchInput);

        // Table wrapper
        ScrollView scroll = new ScrollView(this);
        LinearLayout tableWrapper = new LinearLayout(this); tableWrapper.setOrientation(LinearLayout.VERTICAL); tableWrapper.setBackgroundColor(Color.WHITE);
        GradientDrawable wrapperShape = new GradientDrawable(); wrapperShape.setCornerRadius(dpToPx(20)); tableWrapper.setBackground(wrapperShape); tableWrapper.setClipToOutline(true);

        // Table header
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL); head.setBackgroundColor(Color.parseColor("#F2F2F7")); head.setPadding(dpToPx(8), dpToPx(12), dpToPx(8), dpToPx(12));
        head.addView(hCell("Item", 1.5f, Gravity.LEFT));
        head.addView(hCell("Qty", 0.45f, Gravity.CENTER));
        head.addView(hCell("Buy", 0.8f, Gravity.RIGHT));
        head.addView(hCell("Sold", 0.8f, Gravity.RIGHT));
        head.addView(hCell("Profit", 0.8f, Gravity.RIGHT));
        tableWrapper.addView(head);

        dataContainer = new LinearLayout(this); dataContainer.setOrientation(LinearLayout.VERTICAL);
        tableWrapper.addView(dataContainer);
        scroll.addView(tableWrapper);
        main.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(main);
        loadTable("");
    }

    private void loadTable(String query) {
        dataContainer.removeAllViews();
        String sql = "SELECT id, item, model, qty, buy, sell, profit, type, balance FROM sales " +
                     "WHERE date = ? AND receipt_no NOT LIKE 'IMP-%' AND type IN ('SALE','BACKORDER','DEBTOR')";
        String[] args;
        if (!query.isEmpty()) { sql += " AND (item LIKE ? OR model LIKE ?)"; args = new String[]{today, "%" + query + "%", "%" + query + "%"}; }
        else { args = new String[]{today}; }
        sql += " ORDER BY id DESC";

        Cursor c = db.rawQuery(sql, args);
        if (c.moveToFirst()) {
            do {
                final int id = c.getInt(0);
                final String item = c.getString(1);
                final String model = c.getString(2) == null ? "" : c.getString(2);
                final double qty = c.getDouble(3);
                final double buy = c.getDouble(4);
                final double sell = c.getDouble(5);
                final double profit = c.getDouble(6);
                final String type = c.getString(7) == null ? "SALE" : c.getString(7);
                final double bal = c.getDouble(8);

                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(dpToPx(8), dpToPx(12), dpToPx(8), dpToPx(12));
                row.addView(bCell(item + (model.isEmpty() ? "" : " (" + model + ")"), 1.5f, Gravity.LEFT, Color.parseColor("#1C1C1E")));
                row.addView(bCell(String.format(Locale.US, "%.0f", qty), 0.45f, Gravity.CENTER, Color.parseColor("#1C1C1E")));
                row.addView(bCell(String.format(Locale.US, "%,.0f", buy), 0.8f, Gravity.RIGHT, Color.parseColor("#8E8E93")));
                row.addView(bCell(String.format(Locale.US, "%,.0f", sell), 0.8f, Gravity.RIGHT, Color.parseColor("#1C1C1E")));
                if (Math.abs(profit - sell) < 0.01) {
                    row.addView(bCell("Pending", 0.8f, Gravity.RIGHT, Color.parseColor("#D32F2F")));
                } else {
                    row.addView(bCell(String.format(Locale.US, "%,.0f", profit), 0.8f, Gravity.RIGHT, profit >= 0 ? Color.parseColor("#388E3C") : Color.RED));
                }


                dataContainer.addView(row);

                // Debtor note line
                if (bal > 0 || "DEBTOR".equalsIgnoreCase(type)) {
                    TextView note = new TextView(this);
                    note.setText("   Debtor — Balance: UGX " + String.format(Locale.US, "%,.0f", bal));
                    note.setTextSize(12); note.setTextColor(Color.parseColor("#D32F2F")); note.setPadding(dpToPx(8), 0, dpToPx(8), dpToPx(8));
                    dataContainer.addView(note);
                }

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE"));
                dataContainer.addView(line);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No sales recorded today yet."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(dpToPx(16), dpToPx(24), dpToPx(16), dpToPx(24)); empty.setGravity(Gravity.CENTER); dataContainer.addView(empty);
        }
        c.close();
    }

    private void showActions(long id, String item, double qty, double sell) {
        // Read-only: actions disabled
        Toast.makeText(this, "Read-only view — edit from Summary or Daily Sales", Toast.LENGTH_SHORT).show();
    }


    private void dismissDialog(android.view.View v) {
        android.view.ViewParent p = v.getParent();
        while (p != null) {
            if (p instanceof android.app.Dialog) { ((android.app.Dialog) p).dismiss(); return; }
            if (p instanceof android.view.View) {
                android.view.ViewParent gp = ((android.view.View) p).getParent();
                if (gp instanceof android.app.Dialog) { ((android.app.Dialog) gp).dismiss(); return; }
                p = gp;
            } else break;
        }
    }

    private TextView makeActionBtn(String text, String bgHex, String textHex) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(15); t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(Color.parseColor(textHex)); t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dpToPx(22)); g.setColor(Color.parseColor(bgHex));
        t.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        lp.setMargins(0, 0, 0, dpToPx(10)); t.setLayoutParams(lp);
        return t;
    }

    private void editSale(long id, String item, double qty, double sell) {
        if (!true) { Toast.makeText(this, "Read-only. Tap Unlock to edit.", Toast.LENGTH_SHORT).show(); return; }
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText qtyIn = new EditText(this); qtyIn.setHint("Qty"); qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setText(String.format(Locale.US, "%.0f", qty)); qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMargins(0,0,0,dpToPx(10)); qtyIn.setLayoutParams(lp);
        final EditText sellIn = new EditText(this); sellIn.setHint("Sell Price"); sellIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sellIn.setText(String.format(Locale.US, "%.0f", sell)); sellIn.setBackground(ModernDialog.roundedInput(this)); sellIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        final EditText buyIn = new EditText(this); buyIn.setHint("Buying Price"); buyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        Cursor cb = db.rawQuery("SELECT buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
        double curBuy = 0; if (cb.moveToFirst()) curBuy = cb.getDouble(0); cb.close();
        if (curBuy <= 0) {
            Cursor ci = db.rawQuery("SELECT buy_pcs FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
            if (ci.moveToFirst()) curBuy = ci.getDouble(0);
            ci.close();
        }
        buyIn.setText(String.format(Locale.US, "%.0f", curBuy)); buyIn.setBackground(ModernDialog.roundedInput(this)); buyIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        ll.addView(qtyIn); ll.addView(sellIn); ll.addView(buyIn);

        ModernDialog.create(this, "Edit " + item, ll, "Save", "Cancel",
            (d) -> {
                try {
                    double nq = Double.parseDouble(qtyIn.getText().toString().trim());
                    double ns = Double.parseDouble(sellIn.getText().toString().trim());
                    double nb = Double.parseDouble(buyIn.getText().toString().trim());
                    db.execSQL("UPDATE sales SET qty=?, sell=?, buy=?, profit=? WHERE id=?", new Object[]{nq, ns, nb, ns - nb, id});
                    Cursor v = db.rawQuery("SELECT changes()", null);
                    int ch = 0; if (v.moveToFirst()) ch = v.getInt(0); v.close();
                    if (ch == 0) Toast.makeText(this, "Update failed — id not found (" + id + ")", Toast.LENGTH_LONG).show();
                    loadTable(searchInput.getText().toString().trim());
                } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
            }, null
        ).show();
    }

    private void confirmDelete(long id, String item, double qty) {
        if (!true) { Toast.makeText(this, "Read-only. Tap Unlock to edit.", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Delete sale?").setMessage("Remove " + String.format(Locale.US, "%.0f", qty) + " x " + item + " and restock?")
            .setPositiveButton("Delete & Restock", (d, w) -> {
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{qty, item});
                db.execSQL("DELETE FROM sales WHERE id = ?", new Object[]{id});
                loadTable(searchInput.getText().toString().trim());
                Toast.makeText(this, "Deleted & restocked", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private TextView hCell(String text, float weight, int gravity) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(12); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(gravity);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)); return tv;
    }

    private TextView bCell(String text, float weight, int gravity, int color) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(12); tv.setTextColor(color); tv.setGravity(gravity);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)); return tv;
    }




    private void recordReturn(long id, String item, double qty, double sell) {
        if (!true) { Toast.makeText(this, "Read-only. Tap Unlock to edit.", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Return item?")
            .setMessage("Restocks " + String.format(Locale.US, "%.0f", qty) + " x " + item + " and marks as RETURN.")
            .setPositiveButton("Return", (d, w) -> {
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{qty, item});
                db.execSQL("UPDATE sales SET type = 'RETURN', sell = -sell, profit = -profit WHERE id = ?", new Object[]{id});
                loadTable(searchInput.getText().toString().trim());
                Toast.makeText(this, "Return recorded & restocked", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
