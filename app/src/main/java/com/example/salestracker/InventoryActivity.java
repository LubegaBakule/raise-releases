package com.example.salestracker;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class InventoryActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout tableContainer;
    private EditText searchInput;
    private HorizontalScrollView hScroll;
    private SharedPreferences prefs;
    private TextView capitalText;
    private static final int PICK_STOCK_CSV = 200;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);

        LinearLayout mainLayout = new LinearLayout(this); mainLayout.setOrientation(LinearLayout.VERTICAL); mainLayout.setPadding(20, 60, 20, 20); mainLayout.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, 14);
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Available Stock"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        mainLayout.addView(headerLayout);

        // Capital display (#2)
        capitalText = new TextView(this); capitalText.setTextSize(15); capitalText.setTypeface(null, Typeface.BOLD); capitalText.setPadding(0, 0, 0, dpToPx(12)); mainLayout.addView(capitalText);
        updateCapital();

        // Search
        LinearLayout searchRow = new LinearLayout(this); searchRow.setOrientation(LinearLayout.HORIZONTAL); searchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); srParams.setMargins(0, 0, 0, dpToPx(14)); searchRow.setLayoutParams(srParams);

        searchInput = new EditText(this); searchInput.setHint("Search inventory..."); searchInput.setTextSize(15);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(25); shape.setColor(Color.WHITE); searchInput.setBackground(shape);
        searchInput.setPadding(30, 18, 30, 18);
        searchInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadInventoryTable(s.toString()); }
        });
        searchRow.addView(searchInput);
        mainLayout.addView(searchRow);

        // Action buttons: Add, Import, Low Stock, Top Sellers (#8)
        LinearLayout btnRow = new LinearLayout(this); btnRow.setOrientation(LinearLayout.HORIZONTAL); btnRow.setPadding(0, 0, 0, dpToPx(16));
        btnRow.addView(createPillButton("+ Add", "#1976D2", Color.WHITE, v -> showAddItemDialog()));
        btnRow.addView(createPillButton("Import", "#E5E5EA", Color.parseColor("#1C1C1E"), v -> PinPrompt.ask(this, () -> openPicker(PICK_STOCK_CSV))));
        btnRow.addView(createPillButton("Low", "#FF9800", Color.WHITE, v -> startActivity(new Intent(this, LowStockActivity.class))));
        btnRow.addView(createPillButton("Top", "#4CAF50", Color.WHITE, v -> showTopSellersDialog()));
        mainLayout.addView(btnRow);

        ScrollView verticalTableScroll = new ScrollView(this);
        hScroll = new HorizontalScrollView(this); hScroll.setHorizontalScrollBarEnabled(true);
        tableContainer = new LinearLayout(this); tableContainer.setOrientation(LinearLayout.VERTICAL); tableContainer.setBackgroundColor(Color.WHITE);
        GradientDrawable tableShape = new GradientDrawable(); tableShape.setCornerRadius(25); tableShape.setColor(Color.WHITE); tableContainer.setBackground(tableShape); tableContainer.setClipToOutline(true);
        hScroll.addView(tableContainer); verticalTableScroll.addView(hScroll);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f); verticalTableScroll.setLayoutParams(scrollParams); mainLayout.addView(verticalTableScroll);

        loadInventoryTable("");
        setContentView(mainLayout);
    }

    private void updateCapital() {
        double cap = DatabaseHelper.getTotalCapital(this);
        capitalText.setText("Inventory Capital: UGX " + String.format(Locale.US, "%,.0f", cap));
        capitalText.setTextColor(Color.parseColor("#1976D2"));
    }

    private Button createPillButton(String text, String bgColor, int textColor, View.OnClickListener listener) {
        Button btn = new Button(this); btn.setText(text); btn.setTextColor(textColor); btn.setTextSize(12); btn.setAllCaps(false); btn.setTypeface(null, Typeface.BOLD);
        btn.setStateListAnimator(null); btn.setElevation(0f); btn.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(20)); shape.setColor(Color.parseColor(bgColor)); btn.setBackground(shape);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dpToPx(44), 1f); params.setMargins(0, 0, dpToPx(6), 0); btn.setLayoutParams(params);
        btn.setOnClickListener(listener); return btn;
    }

    private void openPicker(int requestCode) { Intent intent = new Intent(Intent.ACTION_GET_CONTENT); intent.setType("*/*"); startActivityForResult(intent, requestCode); }
    private void loadInventoryTable(String searchQuery) {
        tableContainer.removeAllViews(); TableLayout table = new TableLayout(this); table.setBackgroundColor(Color.WHITE);
        TableRow header = new TableRow(this); header.setBackgroundColor(Color.parseColor("#F2F2F7")); header.setPadding(0, 15, 0, 15);
        header.addView(createCell("ITEM", 140, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.LEFT));
        header.addView(createCell("MODEL", 90, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.LEFT));
        header.addView(createCell("QTY", 60, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.CENTER));
        header.addView(createCell("PCS", 90, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.RIGHT));
        header.addView(createCell("DZN", 90, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.RIGHT));
        header.addView(createCell("CTN", 90, Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.RIGHT));
        table.addView(header);

        String query = "SELECT item, model, qty, buy_pcs, buy_dzn, buy_ctn FROM inventory"; String[] args = null;
        if (!searchQuery.isEmpty()) { query += " WHERE item LIKE ? OR model LIKE ?"; args = new String[]{"%" + searchQuery + "%", "%" + searchQuery + "%"}; }
        query += " ORDER BY item ASC";
        Cursor c = db.rawQuery(query, args);
        int threshold = prefs.getInt("lowStockThreshold", 3);
        if (c.moveToFirst()) {
            do {
                final String item = c.getString(0); String model = c.getString(1); double qty = c.getDouble(2); double pcs = c.getDouble(3); double dzn = c.getDouble(4); double ctn = c.getDouble(5);
                int qtyColor = (qty <= threshold) ? Color.parseColor("#D32F2F") : Color.parseColor("#388E3C");
                TableRow row = new TableRow(this); row.setBackgroundColor(Color.WHITE); row.setPadding(0, 15, 0, 15);
                row.addView(createCell(item, 140, Color.WHITE, Color.BLACK, false, Gravity.LEFT));
                row.addView(createCell(model == null || model.isEmpty() ? "-" : model, 90, Color.WHITE, Color.BLACK, false, Gravity.LEFT));
                row.addView(createCell(String.format(Locale.US, "%.0f", qty), 60, Color.WHITE, qtyColor, qty <= threshold, Gravity.CENTER));
                row.addView(createCell(String.format(Locale.US, "%,.0f", pcs), 90, Color.WHITE, Color.BLACK, false, Gravity.RIGHT));
                row.addView(createCell(dzn > 0 ? String.format(Locale.US, "%,.0f", dzn) : "-", 90, Color.WHITE, Color.BLACK, false, Gravity.RIGHT));
                row.addView(createCell(ctn > 0 ? String.format(Locale.US, "%,.0f", ctn) : "-", 90, Color.WHITE, Color.BLACK, false, Gravity.RIGHT));
                View line = new View(this); line.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE"));
                table.addView(row); table.addView(line);
                row.setOnClickListener(v -> requirePinForEdit(item, model, qty, pcs, dzn, ctn));
                row.setOnLongClickListener(v -> {
                    Intent i = new Intent(this, MainActivity.class);
                    i.putExtra("QUICK_ADD_ITEM", item);
                    i.putExtra("QUICK_ADD_MODEL", model);
                    startActivity(i);
                    return true;
                });
            } while (c.moveToNext());
        } else { TextView empty = new TextView(this); empty.setText("No items found."); empty.setPadding(40, 40, 40, 40); empty.setTextColor(Color.GRAY); tableContainer.addView(empty); }
        c.close(); tableContainer.addView(table); hScroll.post(() -> hScroll.scrollTo(0, 0));
    }

    private void showTopSellersDialog() {
        int threshold = prefs.getInt("topSellerThreshold", 10);
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(22), dpToPx(22), dpToPx(22), dpToPx(18));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(24)); bg.setColor(Color.WHITE); root.setBackground(bg);

        TextView title = new TextView(this); title.setText("Top Sellers (≥ " + threshold + " sold)"); title.setTextSize(19); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);

        ScrollView sv = new ScrollView(this); LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(300)));

        Cursor c = db.rawQuery("SELECT LOWER(item) as it, SUM(qty) as q, SUM(sell) as s FROM sales WHERE type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' GROUP BY LOWER(item) HAVING q >= ? ORDER BY q DESC", new String[]{String.valueOf(threshold)});
        if (c.moveToFirst()) {
            do {
                String item = c.getString(0); double q = c.getDouble(1); double s = c.getDouble(2);
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dpToPx(8), 0, dpToPx(8));
                TextView left = new TextView(this); left.setText(item); left.setTextSize(14); left.setTextColor(Color.parseColor("#1C1C1E")); left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
                TextView mid = new TextView(this); mid.setText(String.format(Locale.US, "%.0f sold", q)); mid.setTextSize(13); mid.setTextColor(Color.parseColor("#8E8E93")); mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f));
                TextView right = new TextView(this); right.setText(String.format(Locale.US, "%,.0f", s)); right.setTextSize(13); right.setTextColor(Color.parseColor("#388E3C")); right.setGravity(Gravity.END); right.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f));
                row.addView(left); row.addView(mid); row.addView(right);
                list.addView(row);
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE")); list.addView(line);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No items have sold " + threshold + "+ times yet."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dpToPx(12), 0, dpToPx(12)); list.addView(empty);
        }
        c.close();

        Button close = new Button(this); close.setText("Close"); close.setTextColor(Color.WHITE); close.setAllCaps(false); close.setTypeface(null, Typeface.BOLD); close.setStateListAnimator(null); close.setElevation(0f);
        GradientDrawable cs = new GradientDrawable(); cs.setCornerRadius(dpToPx(22)); cs.setColor(Color.parseColor("#1976D2")); close.setBackground(cs);
        close.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(46)));
        close.setOnClickListener(v -> dialog.dismiss());
        root.addView(close);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) { dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); }
        dialog.show();
    }

    private void requirePinForEdit(String item, String model, double qty, double pcs, double dzn, double ctn) {
        PinPrompt.ask(this, () -> showEditItemDialog(item, model, qty, pcs, dzn, ctn));
    }

    private void showEditItemDialog(final String item, String model, double qty, double pcs, double dzn, double ctn) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText nameIn = makeField(item, "Item Name"); ll.addView(nameIn);
        final EditText modelIn = makeField(model, "Model"); ll.addView(modelIn);
        final EditText qtyIn = makeField(String.valueOf(qty), "Quantity"); qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); ll.addView(qtyIn);
        final EditText pcsIn = makeField(String.valueOf(pcs), "PCS Price"); pcsIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); ll.addView(pcsIn);
        final EditText dznIn = makeField(String.valueOf(dzn), "DZN Price"); dznIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); ll.addView(dznIn);
        final EditText ctnIn = makeField(String.valueOf(ctn), "CTN Price"); ctnIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); ll.addView(ctnIn);

        ModernDialog.create(this, "Edit " + item, ll, "Save", "Cancel",
            (d) -> {
                try {
                    String newName = nameIn.getText().toString().trim();
                    String newModel = modelIn.getText().toString().trim();
                    double newQty = Double.parseDouble(qtyIn.getText().toString().trim());
                    double newPcs = Double.parseDouble(pcsIn.getText().toString().trim());
                    double newDzn = Double.parseDouble(dznIn.getText().toString().trim());
                    double newCtn = Double.parseDouble(ctnIn.getText().toString().trim());
                    if (newName.isEmpty()) return;
                    if (!newName.equals(item)) db.execSQL("DELETE FROM inventory WHERE item = ?", new Object[]{item});
                    db.execSQL("INSERT OR REPLACE INTO inventory (item, model, qty, buy_pcs, buy_dzn, buy_ctn) VALUES (?, ?, ?, ?, ?, ?)", new Object[]{newName, newModel, newQty, newPcs, newDzn, newCtn});
                    CloudSync.upload(this);
                    loadInventoryTable(searchInput.getText().toString());
                    updateCapital();
                } catch (Exception e) { Toast.makeText(this, "Bad input", Toast.LENGTH_SHORT).show(); }
            }, null
        ).show();
    }

    private EditText makeField(String value, String hint) {
        EditText e = new EditText(this);
        e.setText(value); e.setHint(hint); e.setTextSize(15);
        e.setBackground(ModernDialog.roundedInput(this));
        e.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(10)); e.setLayoutParams(lp);
        return e;
    }

    private void showAddItemDialog() {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(50, 50, 50, 50);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(40); shape.setColor(Color.WHITE); layout.setBackground(shape);
        TextView title = new TextView(this); title.setText("Add New Item"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD); title.setPadding(0, 0, 0, 20); layout.addView(title);
        final EditText nameIn = createStyledInput("Item Name", InputType.TYPE_CLASS_TEXT); layout.addView(nameIn);
        final EditText modelIn = createStyledInput("Model Number", InputType.TYPE_CLASS_TEXT); layout.addView(modelIn);
        final EditText qtyIn = createStyledInput("Quantity", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); layout.addView(qtyIn);
        final EditText pcsIn = createStyledInput("Buying Price per Piece", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); layout.addView(pcsIn);
        final EditText dznIn = createStyledInput("Buying Price per Dozen", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); layout.addView(dznIn);
        final EditText ctnIn = createStyledInput("Buying Price per Carton", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); layout.addView(ctnIn);
        final EditText ppcIn = createStyledInput("Pieces per Carton (default 12)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); ppcIn.setText("12"); layout.addView(ppcIn);
        final TextView photoStatus = new TextView(this);
        photoStatus.setText("No photo attached");
        photoStatus.setTextSize(12); photoStatus.setTextColor(Color.parseColor("#8E8E93"));
        photoStatus.setPadding(0, 0, 0, dpToPx(8));
        layout.addView(photoStatus);

        Button photoBtn = new Button(this);
        photoBtn.setText("Pick Photo (optional)");
        photoBtn.setAllCaps(false);
        photoBtn.setTextColor(Color.WHITE);
        photoBtn.setTextSize(14);
        photoBtn.setTypeface(null, Typeface.BOLD);
        photoBtn.setStateListAnimator(null);
        photoBtn.setElevation(0f);
        GradientDrawable pShape = new GradientDrawable();
        pShape.setCornerRadius(dpToPx(22));
        pShape.setColor(Color.parseColor("#7B1FA2"));
        photoBtn.setBackground(pShape);
        photoBtn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(44)));
        photoBtn.setOnClickListener(v -> {
            String nm = nameIn.getText().toString().trim();
            if (nm.isEmpty()) { Toast.makeText(this, "Enter Item Name first", Toast.LENGTH_SHORT).show(); return; }
            pendingItemName = nm;
            Intent p = new Intent(Intent.ACTION_GET_CONTENT);
            p.setType("image/*");
            startActivityForResult(p, 900);
        });
        layout.addView(photoBtn);

        LinearLayout btnLayout = new LinearLayout(this); btnLayout.setOrientation(LinearLayout.HORIZONTAL); btnLayout.setGravity(Gravity.END);
        Button cancel = new Button(this); cancel.setText("CANCEL"); cancel.setBackgroundColor(Color.TRANSPARENT); cancel.setTextColor(Color.GRAY); cancel.setOnClickListener(v -> dialog.dismiss());
        Button save = new Button(this); save.setText("SAVE"); save.setBackgroundColor(Color.TRANSPARENT); save.setTextColor(Color.parseColor("#007AFF")); save.setTypeface(null, Typeface.BOLD);
        save.setOnClickListener(v -> {
            String name = nameIn.getText().toString().trim(); if (!name.isEmpty()) name = name.substring(0, 1).toUpperCase() + name.substring(1);
            double qty = qtyIn.getText().toString().isEmpty() ? 0 : Double.parseDouble(qtyIn.getText().toString());
            double pcs = pcsIn.getText().toString().isEmpty() ? 0 : Double.parseDouble(pcsIn.getText().toString());
            double dzn = dznIn.getText().toString().isEmpty() ? 0 : Double.parseDouble(dznIn.getText().toString());
            double ctn = ctnIn.getText().toString().isEmpty() ? 0 : Double.parseDouble(ctnIn.getText().toString());
            if (name.isEmpty()) return;
            double ppc = ppcIn.getText().toString().isEmpty() ? 12 : Double.parseDouble(ppcIn.getText().toString());
            db.execSQL("INSERT OR REPLACE INTO inventory (item, model, qty, buy_pcs, buy_dzn, buy_ctn, pieces_per_carton) VALUES (?, ?, ?, ?, ?, ?, ?)", new Object[]{name, modelIn.getText().toString(), qty, pcs, dzn, ctn, ppc});
            CloudSync.upload(this);
            loadInventoryTable(searchInput.getText().toString()); updateCapital(); dialog.dismiss();
        });
        btnLayout.addView(cancel); btnLayout.addView(save); layout.addView(btnLayout);
        dialog.setContentView(layout);
        if (dialog.getWindow() != null) { dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); }
        dialog.show();
    }

    private EditText createStyledInput(String hint, int inputType) {
        EditText input = new EditText(this); input.setHint(hint); input.setTextSize(16); input.setInputType(inputType);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(20); shape.setColor(Color.parseColor("#F2F2F7")); input.setBackground(shape); input.setPadding(30, 25, 30, 25);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); params.setMargins(0, 0, 0, 20); input.setLayoutParams(params); return input;
    }

    private TextView createCell(String text, int widthDp, int bgColor, int textColor, boolean isBold, int gravity) {
        TextView tv = new TextView(this); tv.setText(text); tv.setBackgroundColor(bgColor); tv.setTextColor(textColor);
        if (gravity == Gravity.LEFT) { tv.setPadding(20, 15, 10, 15); } else { tv.setPadding(10, 15, 20, 15); }
        tv.setGravity(gravity | Gravity.CENTER_VERTICAL); tv.setTextSize(12); tv.setWidth(dpToPx(widthDp)); if (isBold) tv.setTypeface(null, Typeface.BOLD); return tv;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 900 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit()
                .putString("photo_" + pendingItemName, data.getData().toString()).apply();
            Toast.makeText(this, "Photo saved for " + pendingItemName, Toast.LENGTH_SHORT).show();
        }
    }
    private String pendingItemName = "";
    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
