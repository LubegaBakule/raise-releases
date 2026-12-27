package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import androidx.core.widget.NestedScrollView;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.Locale;

public class ReceiptsActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout listContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        db = DatabaseHelper.get(this);
        LinearLayout layout = new LinearLayout(ReceiptsActivity.this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(30, 60, 30, 30); layout.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout headerLayout = new LinearLayout(ReceiptsActivity.this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, 20);
        TextView backBtn = new TextView(ReceiptsActivity.this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER); backBtn.setWidth(dpToPx(50)); backBtn.setHeight(dpToPx(50));
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish()); headerLayout.addView(backBtn);
        TextView title = new TextView(ReceiptsActivity.this); title.setText("All Receipts"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(20), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        ScrollView scroll = new ScrollView(this); listContainer = new LinearLayout(ReceiptsActivity.this); listContainer.setOrientation(LinearLayout.VERTICAL); scroll.addView(listContainer); layout.addView(scroll);
        loadReceipts(""); setContentView(layout);
    }

    private void loadReceipts(String q) {
        listContainer.removeAllViews();
        String query = "SELECT CASE WHEN client IS NULL OR client = '' THEN 'Walk-in' ELSE MIN(client) END as clientName, " +
                       "date, MIN(receipt_no) as receipt, SUM(sell) as total " +
                       "FROM sales WHERE receipt_no NOT LIKE 'IMP-%' AND type IN ('SALE','BACKORDER','DEBTOR') " +
                       "GROUP BY CASE WHEN client IS NULL OR client = '' THEN date ELSE receipt_no END " +
                       "ORDER BY MAX(id) DESC";
        String[] args = null;
        if (q != null && !q.isEmpty()) {
            query = query.replace("ORDER BY MAX(id) DESC", "");
            query = query.replace("GROUP BY CASE WHEN client IS NULL OR client = '' THEN date ELSE LOWER(client) END ",
                "GROUP BY CASE WHEN client IS NULL OR client = '' THEN date ELSE LOWER(client) END HAVING (CASE WHEN client IS NULL OR client = '' THEN date ELSE client END) LIKE ? OR receipt LIKE ? OR date LIKE ? ");
            query += " ORDER BY MAX(id) DESC";
            args = new String[]{"%" + q + "%", "%" + q + "%", "%" + q + "%"};
        }
        Cursor c = db.rawQuery(query, args);
        if (c.moveToFirst()) {
            do {
                final String rNo = c.getString(2); final String date = c.getString(1); final String client = c.getString(0); double total = c.getDouble(3);
                LinearLayout card = new LinearLayout(ReceiptsActivity.this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(30, 30, 30, 30);
                GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(20); shape.setColor(Color.WHITE); card.setBackground(shape);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); params.setMargins(0, 0, 0, 20); card.setLayoutParams(params);
                TextView tvNo = new TextView(ReceiptsActivity.this); tvNo.setText(rNo); tvNo.setTypeface(null, Typeface.BOLD); tvNo.setTextSize(18); tvNo.setTextColor(Color.parseColor("#1976D2"));
                TextView tvTotal = new TextView(ReceiptsActivity.this); tvTotal.setText("Total: " + String.format(Locale.US, "%,.0f", total)); tvTotal.setTextSize(16); tvTotal.setTextColor(Color.parseColor("#388E3C"));
                TextView tvClient = new TextView(ReceiptsActivity.this); tvClient.setText("Client: " + (client == null || client.isEmpty() ? "Walk-in" : client)); tvClient.setTextSize(14);
                TextView tvDate = new TextView(ReceiptsActivity.this); tvDate.setText(date); tvDate.setTextSize(12); tvDate.setTextColor(Color.GRAY);
                card.addView(tvNo); card.addView(tvTotal); card.addView(tvClient); card.addView(tvDate);
                card.setOnClickListener(v -> showReceiptDetails(rNo, date, client));
                listContainer.addView(card);
            } while (c.moveToNext());
        } else { TextView empty = new TextView(ReceiptsActivity.this); empty.setText("No app receipts found yet."); empty.setPadding(20, 20, 20, 20); empty.setTextColor(Color.GRAY); listContainer.addView(empty); }
        c.close();
    }

    private void showReceiptDetails(final String rNo, final String date, final String client) {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(ReceiptsActivity.this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(20));
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(28)); shape.setColor(Color.WHITE); root.setBackground(shape);

        TextView title = new TextView(ReceiptsActivity.this); title.setText("BK TIMOTHY KITCHENWARE"); title.setTypeface(null, Typeface.BOLD); title.setTextSize(19); title.setGravity(Gravity.CENTER); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);

        TextView info = new TextView(ReceiptsActivity.this);
        info.setText("Receipt: " + rNo + "\nDate: " + date + "\nClient: " + (client == null || client.isEmpty() ? "Walk-in" : client));
        info.setPadding(0, dpToPx(14), 0, dpToPx(10)); info.setTextSize(14); info.setTextColor(Color.parseColor("#8E8E93"));
        info.setLineSpacing(dpToPx(2), 1f); root.addView(info);

        TextView hint = new TextView(ReceiptsActivity.this);
        hint.setText("Tap any item to edit or delete");
        hint.setTextSize(11); hint.setTextColor(Color.parseColor("#AAAAAA"));
        hint.setPadding(0, 0, 0, dpToPx(8)); root.addView(hint);

        ScrollView itemScroll = new ScrollView(this);
        LinearLayout itemsContainer = new LinearLayout(ReceiptsActivity.this); itemsContainer.setOrientation(LinearLayout.VERTICAL);
        itemScroll.addView(itemsContainer);
        LinearLayout.LayoutParams isLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(300));
        itemScroll.setLayoutParams(isLp);
        root.addView(itemScroll);

        final TextView tvTotal = new TextView(ReceiptsActivity.this);

        Runnable loadRows = new Runnable() {
            @Override public void run() {
                itemsContainer.removeAllViews();
                double total = 0;
                Cursor c = queryItemsForReceipt(rNo, date, client);
                if (c.moveToFirst()) {
                    do {
                        final long id = c.getLong(0);
                        final String item = c.getString(1);
                        final String model = c.getString(2) == null ? "" : c.getString(2);
                        final double qty = c.getDouble(3);
                        final String unit = c.getString(4) == null || c.getString(4).isEmpty() ? "pcs" : c.getString(4);
                        final double sell = c.getDouble(5);
                        total += sell;

                        LinearLayout rowWrap = new LinearLayout(ReceiptsActivity.this); rowWrap.setOrientation(LinearLayout.VERTICAL); rowWrap.setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8));
                        GradientDrawable rowBg = new GradientDrawable(); rowBg.setCornerRadius(dpToPx(12)); rowBg.setColor(Color.parseColor("#F7F7FA")); rowWrap.setBackground(rowBg);
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        rlp.setMargins(0, 0, 0, dpToPx(8)); rowWrap.setLayoutParams(rlp);

                        LinearLayout topRow = new LinearLayout(ReceiptsActivity.this); topRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView left = new TextView(ReceiptsActivity.this);
                        String modelStr = model.isEmpty() ? "" : " (" + model + ")";
                        left.setText(String.format(Locale.US, "%.0f %s %s%s", qty, unit, item, modelStr));
                        left.setTextSize(14); left.setTextColor(Color.parseColor("#222222"));
                        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                        left.setLayoutParams(leftLp);
                        TextView right = new TextView(ReceiptsActivity.this);
                        right.setText(String.format(Locale.US, "%,.0f", sell));
                        right.setTextSize(14); right.setTextColor(Color.parseColor("#222222")); right.setTypeface(null, Typeface.BOLD);
                        topRow.addView(left); topRow.addView(right);
                        rowWrap.addView(topRow);

                        rowWrap.setOnClickListener(v -> PinPrompt.ask(ReceiptsActivity.this, () -> showEditDeleteItemDialog(id, item, model, qty, sell, unit, () -> run())));
                        itemsContainer.addView(rowWrap);
                    } while (c.moveToNext());
                }
                c.close();

                tvTotal.setText("TOTAL: UGX " + String.format(Locale.US, "%,.0f", total));
            }
        };
        loadRows.run();

        tvTotal.setTextSize(21); tvTotal.setTypeface(null, Typeface.BOLD);
        tvTotal.setGravity(Gravity.END); tvTotal.setTextColor(Color.parseColor("#1976D2"));
        tvTotal.setPadding(0, dpToPx(8), 0, dpToPx(10));
        root.addView(tvTotal);

        // Small circular icon buttons, aligned bottom-left
        LinearLayout actionBar = new LinearLayout(ReceiptsActivity.this);
        actionBar.setOrientation(LinearLayout.HORIZONTAL);
        actionBar.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        actionBar.setPadding(0, dpToPx(6), 0, 0);

        actionBar.addView(createIconButton("📄", "#E3F2FD", "#1976D2",
            v -> ReceiptPdfGenerator.generateAndShare(this, rNo, date, client)));

        Button printBtn = createIconButton("🖨", "#FFF3E0", "#E65100",
            v -> ThermalPrinter.showNotConfigured(this));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        gap.setMargins(dpToPx(8), 0, dpToPx(8), 0);
        printBtn.setLayoutParams(gap);
        actionBar.addView(printBtn);

        actionBar.addView(createIconButton("✕", "#F2F2F7", "#333333",
            v -> dialog.dismiss()));

        root.addView(actionBar);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private Cursor queryItemsForReceipt(String rNo, String date, String client) {
        boolean walkIn = client == null || client.isEmpty() || "Walk-in".equalsIgnoreCase(client);
        if (walkIn) {
            return db.rawQuery(
                "SELECT id, item, model, qty, unit, sell FROM sales " +
                "WHERE date = ? AND (client IS NULL OR client = '') AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' " +
                "ORDER BY id ASC", new String[]{date});
        } else {
            return db.rawQuery(
                "SELECT id, item, model, qty, unit, sell FROM sales " +
                "WHERE receipt_no = ? AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' " +
                "ORDER BY id ASC", new String[]{rNo});
        }
    }



    private void showEditDeleteItemDialog(final long id, String item, String model, final double qty, final double sell, String unit, final Runnable onChanged) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(12));

        final EditText itemIn = new EditText(this); itemIn.setHint("Item name"); itemIn.setText(item);
        itemIn.setBackground(ModernDialog.roundedInput(this)); itemIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        final EditText modelIn = new EditText(this); modelIn.setHint("Model"); modelIn.setText(model == null ? "" : model);
        modelIn.setBackground(ModernDialog.roundedInput(this)); modelIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        final EditText qtyIn = new EditText(this); qtyIn.setHint("Qty");
        qtyIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setText(String.format(java.util.Locale.US, "%.0f", qty));
        qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        final EditText sellIn = new EditText(this); sellIn.setHint("Selling price");
        sellIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sellIn.setText(String.format(java.util.Locale.US, "%.0f", sell));
        sellIn.setBackground(ModernDialog.roundedInput(this)); sellIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));

        ll.addView(itemIn); ll.addView(modelIn); ll.addView(qtyIn); ll.addView(sellIn);

        // Extra row: Delete button inside the dialog (ModernDialog only has Save / Cancel)
        // Use ModernDialog with Save = save; onCancel = cancel; and a separate delete button inside content
        Button delBtn = new Button(this); delBtn.setText("Delete item"); delBtn.setAllCaps(false); delBtn.setTextColor(Color.WHITE);
        delBtn.setTypeface(null, Typeface.BOLD); delBtn.setStateListAnimator(null); delBtn.setElevation(0f);
        GradientDrawable delBg = new GradientDrawable(); delBg.setCornerRadius(dpToPx(22)); delBg.setColor(Color.parseColor("#D32F2F"));
        delBtn.setBackground(delBg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(44));
        dlp.setMargins(0, dpToPx(8), 0, dpToPx(4)); delBtn.setLayoutParams(dlp);
        delBtn.setOnClickListener(v -> {
            LinearLayout dl = new LinearLayout(this); dl.setOrientation(LinearLayout.VERTICAL);
            TextView msg = new TextView(this); msg.setText("Remove " + item + " and restock " + String.format(java.util.Locale.US, "%.0f", qty) + "?");
            msg.setTextSize(13); msg.setTextColor(Color.parseColor("#6E6E73")); dl.addView(msg);
            ModernDialog.create(this, "Delete item?", dl, "Delete & Restock", "Cancel", (dd) -> {
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{qty, item});
                db.execSQL("DELETE FROM sales WHERE id = ?", new Object[]{id});
                Toast.makeText(this, "Deleted & restocked", Toast.LENGTH_SHORT).show();
                onChanged.run();
            }, null).show();
        });
        ll.addView(delBtn);

        ModernDialog.create(this, "Edit Sale Item", ll, "Save", "Cancel", (d) -> {
            try {
                String newItem = itemIn.getText().toString().trim();
                String newModel = modelIn.getText().toString().trim();
                double newQty = Double.parseDouble(qtyIn.getText().toString().trim());
                double newSell = Double.parseDouble(sellIn.getText().toString().trim());
                android.database.Cursor c = db.rawQuery("SELECT buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
                double buy = 0; if (c.moveToFirst()) buy = c.getDouble(0); c.close();
                db.execSQL("UPDATE sales SET item = ?, model = ?, qty = ?, sell = ?, profit = ? WHERE id = ?",
                    new Object[]{newItem, newModel, newQty, newSell, newSell - buy, id});
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                onChanged.run();
            } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }


    private Button createIconButton(String emoji, String bgHex, String textHex, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(emoji);
        btn.setTextSize(16);
        btn.setTextColor(Color.parseColor(textHex));
        btn.setAllCaps(false);
        btn.setPadding(0, 0, 0, 0);
        btn.setStateListAnimator(null);
        btn.setElevation(0f);

        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(Color.parseColor(bgHex));
        btn.setBackground(shape);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        btn.setLayoutParams(lp);
        btn.setOnClickListener(listener);
        return btn;
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
