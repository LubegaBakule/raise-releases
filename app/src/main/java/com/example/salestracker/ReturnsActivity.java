package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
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
        PinPrompt.ask(this, () -> realOnCreate(b), () -> finish());
    }

    private void realOnCreate(Bundle b) {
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
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dp(22)); bg.setColor(Color.WHITE);
        root.setBackground(bg);

        TextView title = new TextView(this); title.setText("Select Sale to Return"); title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E"));
        title.setPadding(0, 0, 0, dp(10)); root.addView(title);

        EditText searchIn = new EditText(this); searchIn.setHint("🔍 Search item or date...");
        searchIn.setTextSize(14); searchIn.setSingleLine(true);
        GradientDrawable sBg = new GradientDrawable(); sBg.setCornerRadius(dp(20)); sBg.setColor(Color.parseColor("#F5F5F7"));
        searchIn.setBackground(sBg); searchIn.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(10)); searchIn.setLayoutParams(slp);
        root.addView(searchIn);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360));
        root.addView(sv, svlp);

        final Runnable[] loadRef = new Runnable[1];
        loadRef[0] = () -> {
            list.removeAllViews();
            String q = searchIn.getText().toString().trim().toLowerCase();
            Cursor c = db.rawQuery("SELECT id, date, item, model, qty, sell, unit FROM sales WHERE type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' ORDER BY id DESC LIMIT 100", null);
            int shown = 0;
            if (c.moveToFirst()) {
                do {
                    final long id = c.getLong(0);
                    String date = c.getString(1);
                    String item = c.getString(2);
                    String model = c.isNull(3) ? "" : c.getString(3);
                    double qty = c.getDouble(4);
                    double sell = c.getDouble(5);
                    String unit = c.isNull(6) || c.getString(6).isEmpty() ? "pcs" : c.getString(6);
                    if (!q.isEmpty() && !(item.toLowerCase().contains(q) || model.toLowerCase().contains(q) || date.toLowerCase().contains(q))) continue;
                    shown++;

                    LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(dp(12), dp(10), dp(12), dp(10));
                    GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dp(14)); rbg.setColor(Color.parseColor("#F7F7FA"));
                    row.setBackground(rbg);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    rlp.setMargins(0, 0, 0, dp(8)); row.setLayoutParams(rlp);

                    TextView l1 = new TextView(this);
                    l1.setText(String.format(Locale.US, "%.0f %s × %s%s", qty, unit, item, model.isEmpty() ? "" : " (" + model + ")"));
                    l1.setTextSize(14); l1.setTypeface(null, Typeface.BOLD); l1.setTextColor(Color.parseColor("#1C1C1E"));
                    row.addView(l1);

                    TextView l2 = new TextView(this);
                    l2.setText(date + "   •   " + String.format(Locale.US, "UGX %,.0f", sell));
                    l2.setTextSize(12); l2.setTextColor(Color.parseColor("#8E8E93"));
                    row.addView(l2);

                    final String fItem = item, fUnit = unit;
                    final double fQty = qty, fSell = sell;
                    row.setOnClickListener(v -> { dialog.dismiss(); confirmReturn(id, fItem, fQty, fSell, fUnit); });

                    list.addView(row);
                } while (c.moveToNext());
            }
            c.close();
            if (shown == 0) {
                TextView empty = new TextView(this); empty.setText("No matching sales.");
                empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(dp(8), dp(20), dp(8), dp(20));
                list.addView(empty);
            }
        };

        searchIn.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadRef[0].run(); }
        });

        loadRef[0].run();

        Button cancel = new Button(this); cancel.setText("Cancel"); cancel.setAllCaps(false); cancel.setTextColor(Color.parseColor("#6E6E73"));
        cancel.setStateListAnimator(null); cancel.setElevation(0f);
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dp(20)); cbg.setColor(Color.parseColor("#F5F5F7")); cancel.setBackground(cbg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        clp.setMargins(0, dp(10), 0, 0); cancel.setLayoutParams(clp);
        cancel.setOnClickListener(v -> dialog.dismiss());
        root.addView(cancel);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void confirmReturn(long id, String item, double qty, double sell, String unit) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(22), dp(22), dp(16));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dp(22)); bg.setColor(Color.WHITE); root.setBackground(bg);

        TextView title = new TextView(this); title.setText("Return Sale"); title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);

        TextView info = new TextView(this);
        info.setText(item + "\nSold: " + String.format(Locale.US, "%.0f %s", qty, unit) + "  •  Refund: UGX " + String.format(Locale.US, "%,.0f", sell));
        info.setTextSize(13); info.setTextColor(Color.parseColor("#6E6E73")); info.setPadding(0, dp(6), 0, dp(12)); root.addView(info);

        TextView label = new TextView(this); label.setText("How many returning?");
        label.setTextSize(12); label.setTextColor(Color.parseColor("#6E6E73")); label.setPadding(0, 0, 0, dp(4)); root.addView(label);

        final EditText qtyIn = new EditText(this);
        qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setText(String.format(Locale.US, "%.0f", qty));
        qtyIn.setBackground(ModernDialog.roundedInput(this));
        qtyIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qlp.setMargins(0, 0, 0, dp(12)); qtyIn.setLayoutParams(qlp);
        root.addView(qtyIn);

        Button confirm = new Button(this); confirm.setText("Return & Restock"); confirm.setAllCaps(false);
        confirm.setTextColor(Color.WHITE); confirm.setTypeface(null, Typeface.BOLD); confirm.setStateListAnimator(null); confirm.setElevation(0f);
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dp(22)); cbg.setColor(Color.parseColor("#388E3C")); confirm.setBackground(cbg);
        confirm.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        root.addView(confirm);

        Button cancel = new Button(this); cancel.setText("Cancel"); cancel.setAllCaps(false);
        cancel.setTextColor(Color.parseColor("#6E6E73")); cancel.setStateListAnimator(null); cancel.setElevation(0f);
        GradientDrawable xbg = new GradientDrawable(); xbg.setCornerRadius(dp(22)); xbg.setColor(Color.parseColor("#F5F5F7")); cancel.setBackground(xbg);
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        xlp.setMargins(0, dp(8), 0, 0); cancel.setLayoutParams(xlp);
        root.addView(cancel);

        confirm.setOnClickListener(v -> {
            try {
                double retQty = Double.parseDouble(qtyIn.getText().toString().trim());
                if (retQty <= 0 || retQty > qty) { Toast.makeText(this, "Enter between 1 and " + String.format(Locale.US, "%.0f", qty), Toast.LENGTH_SHORT).show(); return; }

                double unitMult = 1;
                if ("dozen".equalsIgnoreCase(unit)) unitMult = 12;
                else if ("carton".equalsIgnoreCase(unit)) {
                    Cursor pp = db.rawQuery("SELECT pieces_per_carton FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
                    double ppc = 12; if (pp.moveToFirst()) ppc = pp.getDouble(0); pp.close();
                    if (ppc <= 0) ppc = 12; unitMult = ppc;
                }

                double refund = (sell / qty) * retQty;
                boolean full = Math.abs(retQty - qty) < 0.01;

                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{retQty * unitMult, item});

                if (full) {
                    db.execSQL("UPDATE sales SET type = 'RETURN', sell = -sell, profit = -profit WHERE id = ?", new Object[]{id});
                } else {
                    // reduce qty & sell; insert a RETURN row for accounting
                    db.execSQL("UPDATE sales SET qty = qty - ?, sell = sell - ? WHERE id = ?", new Object[]{retQty, refund, id});
                    db.execSQL("INSERT INTO sales (date, receipt_no, client, item, model, qty, sell, buy, profit, type, unit, time) VALUES (?, 'RET', '', ?, '', ?, ?, 0, ?, 'RETURN', ?, ?)",
                        new Object[]{new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date()), item, retQty, -refund, -refund * 0.0, unit, new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date())});
                }

                CloudSync.upload(this);
                dialog.dismiss();
                reload();
                Toast.makeText(this, "Returned " + String.format(Locale.US, "%.0f", retQty) + " & restocked", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Invalid quantity", Toast.LENGTH_SHORT).show();
            }
        });
        cancel.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private int dp(int v){ return Math.round(v * getResources().getDisplayMetrics().density); }
}
