package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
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
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.Locale;

public class DailySalesActivity extends Activity {
    private SQLiteDatabase db;
    private int[] columnWidths = {150, 90, 60, 90, 90};
    private HorizontalScrollView headerScroll, dataScroll;
    private LinearLayout dataContainer;
    private EditText searchInput;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        db = DatabaseHelper.get(this);
        selectedDate = getIntent().getStringExtra("date");
        String displayDate = getIntent().getStringExtra("displayDate");

        LinearLayout mainLayout = new LinearLayout(this); mainLayout.setOrientation(LinearLayout.VERTICAL); mainLayout.setBackgroundColor(Color.parseColor("#F5F5F7")); mainLayout.setPadding(20, 60, 20, 20);

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, 20);
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER); backBtn.setWidth(dpToPx(50)); backBtn.setHeight(dpToPx(50));
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish()); headerLayout.addView(backBtn);

        TextView title = new TextView(this); title.setText("Sales: " + displayDate); title.setTextSize(20); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(20), 0, 0, 0);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        title.setLayoutParams(titleParams); headerLayout.addView(title);

        // Modern circular Export button
        Button exportBtn = new Button(this);
        exportBtn.setText("⇪");
        exportBtn.setTextSize(20);
        exportBtn.setTextColor(Color.WHITE);
        exportBtn.setAllCaps(false);
        exportBtn.setStateListAnimator(null);
        exportBtn.setElevation(0f);
        GradientDrawable expShape = new GradientDrawable();
        expShape.setShape(GradientDrawable.OVAL);
        expShape.setColor(Color.parseColor("#1976D2"));
        exportBtn.setBackground(expShape);
        LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44));
        exportBtn.setLayoutParams(expLp);
        exportBtn.setOnClickListener(v -> CsvExporter.exportDaySales(this, selectedDate));
        headerLayout.addView(exportBtn);

        mainLayout.addView(headerLayout);

        searchInput = new EditText(this); searchInput.setHint("🔍 Search this day's sales..."); searchInput.setTextSize(14);
        GradientDrawable searchShape = new GradientDrawable(); searchShape.setCornerRadius(25); searchShape.setColor(Color.WHITE); searchInput.setBackground(searchShape); searchInput.setPadding(30, 20, 30, 20);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); searchParams.setMargins(0, 0, 0, 20); searchInput.setLayoutParams(searchParams); mainLayout.addView(searchInput);

        ScrollView verticalTableScroll = new ScrollView(this);
        LinearLayout tableWrapper = new LinearLayout(this); tableWrapper.setOrientation(LinearLayout.VERTICAL);
        tableWrapper.setBackgroundColor(Color.WHITE);
        GradientDrawable wrapperShape = new GradientDrawable(); wrapperShape.setCornerRadius(25); tableWrapper.setBackground(wrapperShape); tableWrapper.setClipToOutline(true);

        headerScroll = new HorizontalScrollView(this); headerScroll.setHorizontalScrollBarEnabled(false);
        TableLayout headerTable = new TableLayout(this); TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(Color.parseColor("#F2F2F7")); headerRow.setPadding(0, 15, 0, 15);
        headerRow.addView(createCell("Item", columnWidths[0], Color.TRANSPARENT, Color.parseColor("#8E8E93"), true, Gravity.LEFT, false));
        headerRow.addView(createCell("Model", columnWidths[1], Color.TRANSPARENT, Color.parseColor("#8E8E93"), true, Gravity.LEFT, false));
        headerRow.addView(createCell("Qty", columnWidths[2], Color.TRANSPARENT, Color.parseColor("#8E8E93"), true, Gravity.CENTER, false));
        headerRow.addView(createCell("Sold", columnWidths[3], Color.TRANSPARENT, Color.parseColor("#8E8E93"), true, Gravity.RIGHT, true));
        headerRow.addView(createCell("Profit", columnWidths[4], Color.TRANSPARENT, Color.parseColor("#8E8E93"), true, Gravity.RIGHT, true));
        headerTable.addView(headerRow); headerScroll.addView(headerTable); tableWrapper.addView(headerScroll);

        dataScroll = new HorizontalScrollView(this); dataScroll.setHorizontalScrollBarEnabled(true);
        dataContainer = new LinearLayout(this); dataContainer.setOrientation(LinearLayout.VERTICAL); dataScroll.addView(dataContainer);
        tableWrapper.addView(dataScroll);
        verticalTableScroll.addView(tableWrapper);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f); verticalTableScroll.setLayoutParams(scrollParams); mainLayout.addView(verticalTableScroll);

        dataScroll.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> headerScroll.scrollTo(scrollX, 0));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadTableData(selectedDate, dataContainer, s.toString()); }
        });

        loadTableData(selectedDate, dataContainer, "");
        setContentView(mainLayout);
    }

    private void loadTableData(String date, LinearLayout container, String searchQuery) {
        container.removeAllViews();
        TableLayout table = new TableLayout(this);
        TableLayout totalTable = new TableLayout(this); totalTable.setVisibility(View.GONE);

        String query = "SELECT id, item, model, qty, sell, profit, receipt_no, buy FROM sales WHERE date = ? AND type IN ('SALE','BACKORDER','IMPORT')";
        String[] args = {date};
        if (!searchQuery.isEmpty()) { query += " AND (item LIKE ? OR model LIKE ?)"; args = new String[]{date, "%" + searchQuery + "%", "%" + searchQuery + "%"}; }
        query += " ORDER BY item ASC";

        Cursor c = db.rawQuery(query, args);
        double totalSold = 0, totalProfit = 0; int count = 0;

        if (c.moveToFirst()) {
            do {
                final long saleId = c.getLong(0);
                String item = c.getString(1);
                String model = c.getString(2);
                double qty = c.getDouble(3);
                double sell = c.getDouble(4);
                double storedProfit = c.getDouble(5);
                String receiptNo = c.getString(6);
                double buy = c.getDouble(7);

                totalSold += sell;

                // Profit calculation — INCLUDING imported sales
                double displayProfit = storedProfit;
                if (Math.abs(displayProfit) < 0.0001 && buy > 0) {
                    displayProfit = sell - buy;
                }
                String profitDisplay = String.format(Locale.US, "%,.0f", displayProfit);
                int profitColor = displayProfit >= 0 ? Color.parseColor("#388E3C") : Color.RED;
                totalProfit += displayProfit;

                TableRow row = new TableRow(this); row.setBackgroundColor(Color.WHITE); row.setPadding(0, 15, 0, 15);
                row.addView(createCell(item, columnWidths[0], Color.WHITE, Color.parseColor("#1C1C1E"), false, Gravity.LEFT, false));
                row.addView(createCell(model == null || model.isEmpty() ? "-" : model, columnWidths[1], Color.WHITE, Color.parseColor("#8E8E93"), false, Gravity.LEFT, false));
                row.addView(createCell(String.format(Locale.US, "%.0f", qty), columnWidths[2], Color.WHITE, Color.parseColor("#1C1C1E"), false, Gravity.CENTER, false));
                row.addView(createCell(String.format(Locale.US, "%,.0f", sell), columnWidths[3], Color.WHITE, Color.parseColor("#1C1C1E"), false, Gravity.RIGHT, true));
                row.addView(createCell(profitDisplay, columnWidths[4], Color.WHITE, profitColor, false, Gravity.RIGHT, true));

                final String finalItem = item; final String finalModel = model == null ? "" : model; final double finalQty = qty; final String finalReceipt = receiptNo == null ? "" : receiptNo;
                row.setOnLongClickListener(v -> {
                    showRowActions(saleId, finalItem, finalModel, finalQty, finalReceipt);
                    return true;
                });

                table.addView(row);

                View line = new View(this); line.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE")); table.addView(line);
                count++;
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No sales found."); empty.setPadding(30, 30, 30, 30); empty.setTextColor(Color.GRAY); container.addView(empty);
        }
        c.close();

        if (count > 0) {
            TableRow totalRow = new TableRow(this); totalRow.setPadding(0, 20, 0, 20); totalRow.setBackgroundColor(Color.parseColor("#F2F2F7"));
            totalRow.addView(createCell("TOTALS", columnWidths[0] + columnWidths[1], Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.LEFT, false));
            totalRow.addView(createCell("", columnWidths[2], Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.CENTER, false));
            totalRow.addView(createCell(String.format(Locale.US, "%,.0f", totalSold), columnWidths[3], Color.TRANSPARENT, Color.parseColor("#1C1C1E"), true, Gravity.RIGHT, true));
            totalRow.addView(createCell(String.format(Locale.US, "%,.0f", totalProfit), columnWidths[4], Color.TRANSPARENT, Color.parseColor("#388E3C"), true, Gravity.RIGHT, true));
            totalTable.addView(totalRow); totalTable.setVisibility(View.VISIBLE);
        }
        container.addView(table); container.addView(totalTable);
    }

    private void showRowActions(long id, String item, String model, double qty, String receiptNo) {
        String[] actions = {"Edit Sale", "Delete + Restock", "View Receipt"};
        new AlertDialog.Builder(this)
            .setTitle(item + " — " + String.format(Locale.US, "%.0f", qty))
            .setItems(actions, (d, which) -> {
                if (which == 0) editSale(id);
                else if (which == 1) confirmDeleteSale(id, item, qty);
                else viewReceipt(receiptNo);
            }).show();
    }

    private void editSale(long id) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 20, 40, 20);

        final EditText itemIn = new EditText(this); itemIn.setHint("Item");
        final EditText qtyIn = new EditText(this); qtyIn.setHint("Qty");
        qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText sellIn = new EditText(this); sellIn.setHint("Sell Price");
        sellIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        Cursor c = db.rawQuery("SELECT item, qty, sell, buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
        double buy = 0;
        if (c.moveToFirst()) {
            itemIn.setText(c.getString(0));
            qtyIn.setText(String.format(Locale.US, "%.0f", c.getDouble(1)));
            sellIn.setText(String.format(Locale.US, "%.0f", c.getDouble(2)));
            buy = c.getDouble(3);
        }
        c.close();
        final double finalBuy = buy;

        ll.addView(itemIn); ll.addView(qtyIn); ll.addView(sellIn);

        new AlertDialog.Builder(this).setTitle("Edit Sale").setView(ll)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    String newItem = itemIn.getText().toString().trim();
                    double newQty = Double.parseDouble(qtyIn.getText().toString().trim());
                    double newSell = Double.parseDouble(sellIn.getText().toString().trim());
                    double newProfit = newSell - finalBuy;
                    db.execSQL("UPDATE sales SET item=?, qty=?, sell=?, profit=? WHERE id=?",
                        new Object[]{newItem, newQty, newSell, newProfit, id});
                    loadTableData(selectedDate, dataContainer, searchInput.getText().toString());
                    Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Bad input", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void confirmDeleteSale(long id, String item, double qty) {
        new AlertDialog.Builder(this)
            .setTitle("Delete sale?")
            .setMessage("Remove " + String.format(Locale.US, "%.0f", qty) + " × " + item + " and restock?")
            .setPositiveButton("Delete & Restock", (d, w) -> {
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)",
                    new Object[]{qty, item});
                db.execSQL("DELETE FROM sales WHERE id = ?", new Object[]{id});
                loadTableData(selectedDate, dataContainer, searchInput.getText().toString());
                Toast.makeText(this, "Deleted & restocked", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void viewReceipt(String receiptNo) {
        startActivity(new Intent(this, ReceiptsActivity.class));
    }

    private TextView createCell(String text, int widthDp, int bgColor, int textColor, boolean isBold, int gravity, boolean addRightPadding) {
        TextView tv = new TextView(this); tv.setText(text); tv.setBackgroundColor(bgColor); tv.setTextColor(textColor);
        if (addRightPadding) { tv.setPadding(15, 15, 30, 15); } else { tv.setPadding(30, 15, 15, 15); }
        tv.setGravity(gravity | Gravity.CENTER_VERTICAL); tv.setTextSize(13); tv.setWidth(dpToPx(widthDp));
        if (isBold) tv.setTypeface(null, Typeface.BOLD); return tv;
    }
    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
