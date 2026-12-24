package com.example.salestracker;

import android.app.Activity;
import android.app.Dialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class DeadStockActivity extends Activity {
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
        TextView title = new TextView(this); title.setText("Dead Stock"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dp(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        countTv = new TextView(this); countTv.setTextSize(13); countTv.setTextColor(Color.parseColor("#8E8E93"));
        countTv.setPadding(0, 0, 0, dp(12)); main.addView(countTv);

        Button pickBtn = new Button(this); pickBtn.setText("+ Mark Dead Stock");
        pickBtn.setTextColor(Color.WHITE); pickBtn.setAllCaps(false); pickBtn.setTypeface(null, Typeface.BOLD); pickBtn.setTextSize(14);
        pickBtn.setStateListAnimator(null); pickBtn.setElevation(0f);
        GradientDrawable pbg = new GradientDrawable(); pbg.setCornerRadius(dp(24)); pbg.setColor(Color.parseColor("#7B1FA2")); pickBtn.setBackground(pbg);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        plp.setMargins(0, 0, 0, dp(14)); pickBtn.setLayoutParams(plp);
        pickBtn.setOnClickListener(v -> pickDialog());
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
        Cursor c = db.rawQuery("SELECT item, model, qty, dead_qty FROM inventory WHERE dead_stock = 1 ORDER BY item ASC", null);
        int count = 0;
        if (c.moveToFirst()) {
            do {
                final String item = c.getString(0);
                String model = c.isNull(1) ? "" : c.getString(1);
                double qty = c.getDouble(2);
                double deadQty = c.getDouble(3);
                count++;
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                LinearLayout textCol = new LinearLayout(this); textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView name = new TextView(this); name.setText(item + (model.isEmpty() ? "" : " (" + model + ")"));
                name.setTextSize(14); name.setTypeface(null, Typeface.BOLD); name.setTextColor(Color.parseColor("#1C1C1E")); textCol.addView(name);
                TextView qtyTv = new TextView(this); qtyTv.setText(String.format(Locale.US, "Total: %.0f   •   Dead: %.0f", qty, deadQty));
                qtyTv.setTextSize(12); qtyTv.setTextColor(Color.parseColor("#8E8E93")); textCol.addView(qtyTv);
                row.addView(textCol);

                Button editBtn = new Button(this); editBtn.setText("Edit Qty"); editBtn.setTextSize(11); editBtn.setAllCaps(false); editBtn.setTypeface(null, Typeface.BOLD);
                editBtn.setTextColor(Color.parseColor("#1976D2")); editBtn.setStateListAnimator(null); editBtn.setElevation(0f);
                GradientDrawable ebg = new GradientDrawable(); ebg.setCornerRadius(dp(18)); ebg.setColor(Color.parseColor("#E3F2FD")); editBtn.setBackground(ebg);
                LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(dp(72), dp(36)); editBtn.setLayoutParams(elp);
                editBtn.setOnClickListener(v -> editDeadQty(item, model, qty, deadQty));
                row.addView(editBtn);

                Button removeBtn = new Button(this); removeBtn.setText("Unmark"); removeBtn.setTextSize(11); removeBtn.setAllCaps(false); removeBtn.setTypeface(null, Typeface.BOLD);
                removeBtn.setTextColor(Color.parseColor("#D32F2F")); removeBtn.setStateListAnimator(null); removeBtn.setElevation(0f);
                GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dp(18)); rbg.setColor(Color.parseColor("#FFEBEE")); removeBtn.setBackground(rbg);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(72), dp(36)); rlp.setMargins(dp(6), 0, 0, 0); removeBtn.setLayoutParams(rlp);
                removeBtn.setOnClickListener(v -> {
                    db.execSQL("UPDATE inventory SET dead_stock = 0, dead_qty = 0 WHERE item = ?", new Object[]{item});
                    CloudSync.upload(DeadStockActivity.this);
                    reload();
                    Toast.makeText(DeadStockActivity.this, "Unmarked " + item, Toast.LENGTH_SHORT).show();
                });
                row.addView(removeBtn);

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                box.addView(row);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No items marked as dead stock yet.\nTap '+ Mark Dead Stock' to select them.");
            empty.setTextColor(Color.parseColor("#8E8E93")); empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(10), dp(24), dp(10), dp(24)); box.addView(empty);
        }
        c.close();
        countTv.setText(count + " item(s) marked as dead stock");
    }

    private void editDeadQty(String item, String model, double totalQty, double deadQty) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dp(24), dp(12), dp(24), dp(12));
        TextView label = new TextView(this); label.setText(item + (model.isEmpty() ? "" : " (" + model + ")") + "\nTotal in stock: " + String.format(Locale.US, "%.0f", totalQty));
        label.setTextSize(13); label.setTextColor(Color.parseColor("#6E6E73")); label.setPadding(0, 0, 0, dp(10)); ll.addView(label);
        final EditText qtyIn = new EditText(this); qtyIn.setHint("How many are dead?"); qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setText(String.format(Locale.US, "%.0f", deadQty)); qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dp(14), dp(12), dp(14), dp(12)); ll.addView(qtyIn);

        ModernDialog.create(this, "Dead Quantity", ll, "Save", "Cancel", (d) -> {
            try {
                double dq = Double.parseDouble(qtyIn.getText().toString().trim());
                if (dq > totalQty) dq = totalQty;
                if (dq < 0) dq = 0;
                db.execSQL("UPDATE inventory SET dead_qty = ? WHERE item = ?", new Object[]{dq, item});
                CloudSync.upload(DeadStockActivity.this);
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    /** Modern picker — each row has item + dead-qty field directly */
    private void pickDialog() {
        Cursor c = db.rawQuery("SELECT item, model, qty, dead_stock, dead_qty FROM inventory ORDER BY item ASC", null);
        if (!c.moveToFirst()) { c.close(); Toast.makeText(this, "No inventory items", Toast.LENGTH_SHORT).show(); return; }

        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20), dp(20), dp(20), dp(16));
        GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dp(24)); rbg.setColor(Color.WHITE); root.setBackground(rbg);

        TextView title = new TextView(this); title.setText("Mark Dead Stock"); title.setTextSize(19); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(0, 0, 0, dp(12)); root.addView(title);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list); root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360)));

        final java.util.List<String> itemList = new java.util.ArrayList<>();
        final java.util.List<EditText> qtyList = new java.util.ArrayList<>();

        do {
            final String item = c.getString(0);
            String model = c.isNull(1) ? "" : c.getString(1);
            double qty = c.getDouble(2);
            boolean marked = c.getInt(3) == 1;
            double dq = c.getDouble(4);
            itemList.add(item);

            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, dp(6), 0, dp(6));

            LinearLayout nameCol = new LinearLayout(this); nameCol.setOrientation(LinearLayout.VERTICAL);
            nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView name = new TextView(this); name.setText(item + (model.isEmpty() ? "" : " (" + model + ")"));
            name.setTextSize(13); name.setTextColor(Color.parseColor("#1C1C1E")); nameCol.addView(name);
            TextView qtyLbl = new TextView(this); qtyLbl.setText(String.format(Locale.US, "Stock %.0f", qty));
            qtyLbl.setTextSize(11); qtyLbl.setTextColor(Color.parseColor("#8E8E93")); nameCol.addView(qtyLbl);
            row.addView(nameCol);

            final EditText dqIn = new EditText(this); dqIn.setHint("dead qty");
            dqIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            dqIn.setText(marked ? String.format(Locale.US, "%.0f", dq) : "");
            dqIn.setBackground(ModernDialog.roundedInput(this)); dqIn.setPadding(dp(8), dp(6), dp(8), dp(6));
            dqIn.setTextSize(12);
            dqIn.setLayoutParams(new LinearLayout.LayoutParams(dp(80), dp(40)));
            qtyList.add(dqIn);
            row.addView(dqIn);

            list.addView(row);
            View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
            line.setBackgroundColor(Color.parseColor("#EEEEEE")); list.addView(line);
        } while (c.moveToNext());
        c.close();

        LinearLayout btnRow = new LinearLayout(this); btnRow.setOrientation(LinearLayout.HORIZONTAL); btnRow.setPadding(0, dp(14), 0, 0);
        Button cancelBtn = new Button(this); cancelBtn.setText("Cancel"); cancelBtn.setAllCaps(false); cancelBtn.setTypeface(null, Typeface.BOLD);
        cancelBtn.setTextColor(Color.parseColor("#6E6E73")); cancelBtn.setStateListAnimator(null); cancelBtn.setElevation(0f);
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dp(22)); cbg.setColor(Color.parseColor("#F2F2F7")); cancelBtn.setBackground(cbg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(46), 1f); clp.setMargins(0, 0, dp(8), 0); cancelBtn.setLayoutParams(clp);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(cancelBtn);

        Button applyBtn = new Button(this); applyBtn.setText("Apply"); applyBtn.setAllCaps(false); applyBtn.setTypeface(null, Typeface.BOLD);
        applyBtn.setTextColor(Color.WHITE); applyBtn.setStateListAnimator(null); applyBtn.setElevation(0f);
        GradientDrawable abg = new GradientDrawable(); abg.setCornerRadius(dp(22)); abg.setColor(Color.parseColor("#7B1FA2")); applyBtn.setBackground(abg);
        applyBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        applyBtn.setOnClickListener(v -> {
            db.beginTransaction();
            try {
                for (int i = 0; i < itemList.size(); i++) {
                    String item = itemList.get(i);
                    String txt = qtyList.get(i).getText().toString().trim();
                    if (txt.isEmpty()) {
                        db.execSQL("UPDATE inventory SET dead_stock = 0, dead_qty = 0 WHERE item = ?", new Object[]{item});
                    } else {
                        try {
                            double dq = Double.parseDouble(txt);
                            if (dq > 0) {
                                db.execSQL("UPDATE inventory SET dead_stock = 1, dead_qty = ? WHERE item = ?", new Object[]{dq, item});
                            } else {
                                db.execSQL("UPDATE inventory SET dead_stock = 0, dead_qty = 0 WHERE item = ?", new Object[]{item});
                            }
                        } catch (Exception ignored) {}
                    }
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
            CloudSync.upload(DeadStockActivity.this);
            dialog.dismiss();
            reload();
            Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(applyBtn);
        root.addView(btnRow);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
