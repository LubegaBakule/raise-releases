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
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class SummaryActivity extends Activity {
    private SQLiteDatabase db;
    private TextView monthLabel, salesText, profitText, detailHeader;
    private LinearLayout calendarContainer, detailTable;
    private Calendar currentMonth;
    private String selectedDate;
    private boolean editUnlockedSummary = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        db = DatabaseHelper.get(this);
        currentMonth = Calendar.getInstance();
        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL); main.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(30));
        scroll.addView(main);

        // Header
        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dpToPx(20));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        header.addView(backBtn);
        TextView title = new TextView(this); title.setText("Sales Summary"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        // Month summary card (APP SALES)
        LinearLayout summaryCard = new LinearLayout(this); summaryCard.setOrientation(LinearLayout.VERTICAL); summaryCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));
        GradientDrawable sumBg = new GradientDrawable(); sumBg.setCornerRadius(dpToPx(22)); sumBg.setColor(Color.WHITE); summaryCard.setBackground(sumBg); summaryCard.setElevation(dpToPx(2));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); sLp.setMargins(0, 0, 0, dpToPx(16)); summaryCard.setLayoutParams(sLp);

        TextView monthCap = new TextView(this); monthCap.setText("THIS MONTH (APP SALES)"); monthCap.setTextSize(12); monthCap.setTextColor(Color.parseColor("#8E8E93")); summaryCard.addView(monthCap);
        salesText = new TextView(this); salesText.setTextSize(22); salesText.setTypeface(null, Typeface.BOLD); salesText.setTextColor(Color.parseColor("#1976D2")); salesText.setPadding(0, dpToPx(8), 0, 0); summaryCard.addView(salesText);
        profitText = new TextView(this); profitText.setTextSize(20); profitText.setTypeface(null, Typeface.BOLD); profitText.setTextColor(Color.parseColor("#388E3C")); profitText.setPadding(0, dpToPx(4), 0, 0); summaryCard.addView(profitText);
        main.addView(summaryCard);

        // Calendar for APP SALES
        LinearLayout monthNav = new LinearLayout(this); monthNav.setOrientation(LinearLayout.HORIZONTAL); monthNav.setGravity(Gravity.CENTER_VERTICAL); monthNav.setPadding(0, 0, 0, dpToPx(12));
        TextView prev = new TextView(this); prev.setText("‹"); prev.setTextSize(28); prev.setTextColor(Color.parseColor("#1C1C1E")); prev.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4)); prev.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, -1); renderCalendar(); }); monthNav.addView(prev);
        monthLabel = new TextView(this); monthLabel.setTextSize(17); monthLabel.setTypeface(null, Typeface.BOLD); monthLabel.setTextColor(Color.parseColor("#1C1C1E")); monthLabel.setGravity(Gravity.CENTER); monthLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)); monthNav.addView(monthLabel);
        TextView next = new TextView(this); next.setText("›"); next.setTextSize(28); next.setTextColor(Color.parseColor("#1C1C1E")); next.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4)); next.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, 1); renderCalendar(); }); monthNav.addView(next);
        main.addView(monthNav);

        calendarContainer = new LinearLayout(this); calendarContainer.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable calBg = new GradientDrawable(); calBg.setCornerRadius(dpToPx(22)); calBg.setColor(Color.WHITE); calendarContainer.setBackground(calBg);
        calendarContainer.setPadding(dpToPx(10), dpToPx(10), dpToPx(10), dpToPx(10));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); cLp.setMargins(0, 0, 0, dpToPx(16)); calendarContainer.setLayoutParams(cLp);
        main.addView(calendarContainer);

        // Modern "Imported Sales" button
        Button importedBtn = new Button(this);
        importedBtn.setText("View Imported Sales"); importedBtn.setTextColor(Color.WHITE); importedBtn.setTextSize(15); importedBtn.setAllCaps(false); importedBtn.setTypeface(null, Typeface.BOLD);
        importedBtn.setStateListAnimator(null); importedBtn.setElevation(0f);
        GradientDrawable impShape = new GradientDrawable(); impShape.setCornerRadius(dpToPx(26)); impShape.setColor(Color.parseColor("#7B1FA2")); importedBtn.setBackground(impShape);
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(52)); impLp.setMargins(0, 0, 0, dpToPx(20)); importedBtn.setLayoutParams(impLp);
        importedBtn.setOnClickListener(v -> showImportedSalesDialog());
        main.addView(importedBtn);

        // Selected date detail header
        detailHeader = new TextView(this); detailHeader.setTextSize(17); detailHeader.setTypeface(null, Typeface.BOLD); detailHeader.setTextColor(Color.parseColor("#1C1C1E")); detailHeader.setPadding(0, 0, 0, dpToPx(10)); main.addView(detailHeader);

        detailTable = new LinearLayout(this); detailTable.setOrientation(LinearLayout.VERTICAL);
        main.addView(detailTable);

        setContentView(scroll);
        renderCalendar();
        refreshSummaryForMonth();
        loadDayDetail(selectedDate);
    }

    private void renderCalendar() {
        calendarContainer.removeAllViews();
        monthLabel.setText(new SimpleDateFormat("MMMM yyyy", Locale.US).format(currentMonth.getTime()));
        String[] days = {"M","T","W","T","F","S","S"};
        LinearLayout hRow = new LinearLayout(this); hRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String d : days) { TextView tv = new TextView(this); tv.setText(d); tv.setTextSize(12); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(Gravity.CENTER); tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(28), 1f)); hRow.addView(tv); }
        calendarContainer.addView(hRow);

        Calendar cal = (Calendar) currentMonth.clone(); cal.set(Calendar.DAY_OF_MONTH, 1);
        int offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < offset; i++) { TextView sp = new TextView(this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(42), 1f)); row.addView(sp); }

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (int d = 1; d <= maxDays; d++) {
            cal.set(Calendar.DAY_OF_MONTH, d);
            final String dateKey = keyFmt.format(cal.getTime());
            TextView tv = new TextView(this); tv.setText(String.valueOf(d)); tv.setTextSize(14); tv.setGravity(Gravity.CENTER);
            boolean isSelected = dateKey.equals(selectedDate);
            tv.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#1C1C1E"));
            tv.setTypeface(null, isSelected ? Typeface.BOLD : Typeface.NORMAL);
            if (isSelected) { GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(Color.parseColor("#1976D2")); tv.setBackground(circle); }
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(42), 1f));
            tv.setOnClickListener(v -> { selectedDate = dateKey; renderCalendar(); loadDayDetail(dateKey); });
            row.addView(tv);
            if ((offset + d) % 7 == 0 || d == maxDays) { calendarContainer.addView(row); row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); }
        }
    }

    private void refreshSummaryForMonth() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM", Locale.US);
        String prefix = fmt.format(currentMonth.getTime()) + "%";
        Cursor c = db.rawQuery("SELECT SUM(sell), SUM(profit) FROM sales WHERE date LIKE ? AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%'", new String[]{prefix});
        double sales = 0, profit = 0;
        if (c.moveToFirst()) { sales = c.getDouble(0); profit = c.getDouble(1); }
        c.close();
        salesText.setText("Sales: UGX " + String.format(Locale.US, "%,.0f", sales));
        profitText.setText("Profit: UGX " + String.format(Locale.US, "%,.0f", profit));
    }

    private void loadDayDetail(final String dateKey) {
        detailHeader.setText("Sales Detail — " + dateKey);
        detailTable.removeAllViews();

        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL); head.setBackgroundColor(Color.parseColor("#F2F2F7")); head.setPadding(dpToPx(10), dpToPx(10), dpToPx(10), dpToPx(10));
        head.addView(hCell("Item", 1.6f, Gravity.LEFT));
        head.addView(hCell("Qty", 0.5f, Gravity.CENTER));
        head.addView(hCell("Sold", 0.9f, Gravity.RIGHT));
        head.addView(hCell("Profit", 0.9f, Gravity.RIGHT));
        detailTable.addView(head);

        Cursor c = db.rawQuery("SELECT id, item, qty, sell, profit FROM sales WHERE date = ? AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' ORDER BY id ASC", new String[]{dateKey});
        double tSold = 0, tProfit = 0;
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        final boolean isPastDay = !dateKey.equals(today);
        if (c.moveToFirst()) {
            do {
                final long saleId = c.getLong(0);
                final String item = c.getString(1);
                final double qty = c.getDouble(2);
                final double sell = c.getDouble(3);
                final double profit = c.getDouble(4);
                tSold += sell; tProfit += profit;

                LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(dpToPx(10), dpToPx(9), dpToPx(10), dpToPx(9));
                r.addView(bCell(item, 1.6f, Gravity.LEFT, Color.parseColor("#1C1C1E")));
                r.addView(bCell(String.format(Locale.US, "%.0f", qty), 0.5f, Gravity.CENTER, Color.parseColor("#1C1C1E")));
                r.addView(bCell(String.format(Locale.US, "%,.0f", sell), 0.9f, Gravity.RIGHT, Color.parseColor("#1C1C1E")));
                if (profit == 0 && sell > 0) {
                    r.addView(bCell("Pending", 0.9f, Gravity.RIGHT, Color.parseColor("#D32F2F")));
                } else {
                    r.addView(bCell(String.format(Locale.US, "%,.0f", profit), 0.9f, Gravity.RIGHT, profit >= 0 ? Color.parseColor("#388E3C") : Color.RED));
                }

                r.setOnClickListener(v -> {
                    Runnable openActions = () -> showActions(saleId, item, "", qty, sell);
                    if (isPastDay) PinPrompt.ask(this, openActions, null);
                    else openActions.run();
                });

                detailTable.addView(r);
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)); line.setBackgroundColor(Color.parseColor("#EEEEEE")); detailTable.addView(line);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No app sales on this date."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(dpToPx(10), dpToPx(14), dpToPx(10), dpToPx(14)); detailTable.addView(empty);
        }
        c.close();

        LinearLayout totalRow = new LinearLayout(this); totalRow.setOrientation(LinearLayout.HORIZONTAL); totalRow.setBackgroundColor(Color.parseColor("#1976D2")); totalRow.setPadding(dpToPx(10), dpToPx(12), dpToPx(10), dpToPx(12));
        TextView tl = new TextView(this); tl.setText("TOTAL"); tl.setTextColor(Color.WHITE); tl.setTypeface(null, Typeface.BOLD); tl.setTextSize(14); tl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2.1f));
        TextView ts = new TextView(this); ts.setText(String.format(Locale.US, "%,.0f", tSold)); ts.setTextColor(Color.WHITE); ts.setTypeface(null, Typeface.BOLD); ts.setTextSize(14); ts.setGravity(Gravity.RIGHT); ts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f));
        TextView tp = new TextView(this); tp.setText(String.format(Locale.US, "%,.0f", tProfit)); tp.setTextColor(Color.WHITE); tp.setTypeface(null, Typeface.BOLD); tp.setTextSize(14); tp.setGravity(Gravity.RIGHT); tp.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f));
        totalRow.addView(tl); totalRow.addView(ts); totalRow.addView(tp);
        detailTable.addView(totalRow);
    }


    private TextView hCell(String text, float weight, int gravity) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(12); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(gravity);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)); return tv;
    }

    private TextView bCell(String text, float weight, int gravity, int color) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(13); tv.setTextColor(color); tv.setGravity(gravity);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)); return tv;
    }

    private void showImportedSalesDialog() {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));
        GradientDrawable rootBg = new GradientDrawable(); rootBg.setCornerRadius(dpToPx(24)); rootBg.setColor(Color.WHITE); root.setBackground(rootBg);

        TextView title = new TextView(this); title.setText("Imported Sales"); title.setTextSize(20); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#7B1FA2")); title.setPadding(0, 0, 0, dpToPx(14)); root.addView(title);

        // Imported calendar
        final Calendar[] impMonth = {Calendar.getInstance()};
        final LinearLayout[] calBox = new LinearLayout[1];
        final TextView[] monthLbl = new TextView[1];
        final TextView[] sumTxt = new TextView[1];
        final LinearLayout[] listBox = new LinearLayout[1];

        LinearLayout nav = new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL); nav.setGravity(Gravity.CENTER_VERTICAL); nav.setPadding(0, 0, 0, dpToPx(10));
        TextView prev = new TextView(this); prev.setText("‹"); prev.setTextSize(26); prev.setTextColor(Color.parseColor("#1C1C1E")); prev.setPadding(dpToPx(10), 0, dpToPx(10), 0);
        monthLbl[0] = new TextView(this); monthLbl[0].setTextSize(16); monthLbl[0].setTypeface(null, Typeface.BOLD); monthLbl[0].setTextColor(Color.parseColor("#1C1C1E")); monthLbl[0].setGravity(Gravity.CENTER); monthLbl[0].setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView next = new TextView(this); next.setText("›"); next.setTextSize(26); next.setTextColor(Color.parseColor("#1C1C1E")); next.setPadding(dpToPx(10), 0, dpToPx(10), 0);
        nav.addView(prev); nav.addView(monthLbl[0]); nav.addView(next); root.addView(nav);

        calBox[0] = new LinearLayout(this); calBox[0].setOrientation(LinearLayout.VERTICAL);
        GradientDrawable calBg = new GradientDrawable(); calBg.setCornerRadius(dpToPx(16)); calBg.setColor(Color.parseColor("#F5F5F7")); calBox[0].setBackground(calBg); calBox[0].setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
        root.addView(calBox[0]);

        sumTxt[0] = new TextView(this); sumTxt[0].setTextSize(14); sumTxt[0].setTypeface(null, Typeface.BOLD); sumTxt[0].setTextColor(Color.parseColor("#7B1FA2")); sumTxt[0].setPadding(0, dpToPx(10), 0, dpToPx(6)); root.addView(sumTxt[0]);

        ScrollView sv = new ScrollView(this); listBox[0] = new LinearLayout(this); listBox[0].setOrientation(LinearLayout.VERTICAL); sv.addView(listBox[0]);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(200)));

        final String[] impSelected = {new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date())};

        final Runnable[] renderImpCal = new Runnable[1];
        renderImpCal[0] = new Runnable() {
            @Override public void run() {
                monthLbl[0].setText(new SimpleDateFormat("MMMM yyyy", Locale.US).format(impMonth[0].getTime()));
                calBox[0].removeAllViews();
                String[] days = {"M","T","W","T","F","S","S"};
                LinearLayout hr = new LinearLayout(SummaryActivity.this); hr.setOrientation(LinearLayout.HORIZONTAL);
                for (String d : days) { TextView tv = new TextView(SummaryActivity.this); tv.setText(d); tv.setTextSize(11); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(Gravity.CENTER); tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(24), 1f)); hr.addView(tv); }
                calBox[0].addView(hr);

                Calendar cal = (Calendar) impMonth[0].clone(); cal.set(Calendar.DAY_OF_MONTH, 1);
                int offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                int maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
                LinearLayout row = new LinearLayout(SummaryActivity.this); row.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = 0; i < offset; i++) { TextView sp = new TextView(SummaryActivity.this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(36), 1f)); row.addView(sp); }
                SimpleDateFormat kf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                for (int d = 1; d <= maxDays; d++) {
                    cal.set(Calendar.DAY_OF_MONTH, d);
                    final String dk = kf.format(cal.getTime());
                    TextView tv = new TextView(SummaryActivity.this); tv.setText(String.valueOf(d)); tv.setTextSize(13); tv.setGravity(Gravity.CENTER);
                    boolean sel = dk.equals(impSelected[0]);
                    tv.setTextColor(sel ? Color.WHITE : Color.parseColor("#1C1C1E"));
                    tv.setTypeface(null, sel ? Typeface.BOLD : Typeface.NORMAL);
                    if (sel) { GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(Color.parseColor("#7B1FA2")); tv.setBackground(circle); }
                    tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(36), 1f));
                    tv.setOnClickListener(v -> { impSelected[0] = dk; run(); });
                    row.addView(tv);
                    if ((offset + d) % 7 == 0 || d == maxDays) { calBox[0].addView(row); row = new LinearLayout(SummaryActivity.this); row.setOrientation(LinearLayout.HORIZONTAL); }
                }
                loadImportedDay(dkSafe(impSelected[0]), sumTxt[0], listBox[0]);
            }
        };
        prev.setOnClickListener(v -> { impMonth[0].add(Calendar.MONTH, -1); renderImpCal[0].run(); });
        next.setOnClickListener(v -> { impMonth[0].add(Calendar.MONTH, 1); renderImpCal[0].run(); });

        renderImpCal[0].run();

        Button close = new Button(this); close.setText("Close"); close.setTextColor(Color.WHITE); close.setAllCaps(false); close.setTypeface(null, Typeface.BOLD); close.setStateListAnimator(null); close.setElevation(0f);
        GradientDrawable closeShape = new GradientDrawable(); closeShape.setCornerRadius(dpToPx(22)); closeShape.setColor(Color.parseColor("#7B1FA2")); close.setBackground(closeShape);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(44)); clp.setMargins(0, dpToPx(12), 0, 0); close.setLayoutParams(clp);
        close.setOnClickListener(v -> dialog.dismiss());
        root.addView(close);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) { dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); }
        dialog.show();
    }

    private String dkSafe(String d) { return d == null ? new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) : d; }

    private void loadImportedDay(String dateKey, TextView sumTxt, LinearLayout listBox) {
        listBox.removeAllViews();
        Cursor c = db.rawQuery("SELECT item, qty, sell, profit, model FROM sales WHERE date = ? AND (type = 'IMPORT' OR receipt_no LIKE 'IMP-%') ORDER BY id ASC", new String[]{dateKey});
        double sold = 0, profit = 0;
        if (c.moveToFirst()) {
            do {
                String item = c.getString(0); double qty = c.getDouble(1); double sell = c.getDouble(2); double pr = c.getDouble(3); String model = c.getString(4) == null ? "" : c.getString(4);
                sold += sell; profit += pr;
                LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(0, dpToPx(6), 0, dpToPx(6));
                TextView left = new TextView(this); left.setText(String.format(Locale.US, "%.0f × %s %s", qty, item, model.isEmpty() ? "" : "(" + model + ")")); left.setTextSize(13); left.setTextColor(Color.parseColor("#1C1C1E")); left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));
                TextView right = new TextView(this); right.setText(String.format(Locale.US, "%,.0f", sell)); right.setTextSize(13); right.setTextColor(Color.parseColor("#1C1C1E")); right.setGravity(Gravity.END); right.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f));
                r.addView(left); r.addView(right);
                listBox.addView(r);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No imported sales on " + dateKey); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dpToPx(8), 0, dpToPx(8)); listBox.addView(empty);
        }
        c.close();
        sumTxt.setText(String.format(Locale.US, "Sales: UGX %,.0f    Profit: UGX %,.0f", sold, profit));
    }


    private void showActions(long id, String item, String model, double qty, double sell) {
        // Only allow editing Buy price — no delete from summary
        showBuyEditDialog(id, item, model, qty, sell);
    }

    private void showBuyEditDialog(long id, String item, String model, double qty, double sell) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(12));

        // Show item name as a title
        TextView label = new TextView(this);
        label.setText(item + (model.isEmpty() ? "" : " (" + model + ")"));
        label.setTextSize(14);
        label.setTextColor(Color.parseColor("#6E6E73"));
        label.setPadding(0, 0, 0, dpToPx(10));
        ll.addView(label);

        // Current buy value (from sales row)
        Cursor cb = db.rawQuery("SELECT buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
        double curBuy = 0; if (cb.moveToFirst()) curBuy = cb.getDouble(0); cb.close();
        // Fallback from inventory if 0
        if (curBuy <= 0) {
            Cursor ci = db.rawQuery("SELECT buy_pcs FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
            if (ci.moveToFirst()) curBuy = ci.getDouble(0);
            ci.close();
        }

        final EditText buyIn = new EditText(this);
        buyIn.setHint("Buying price per piece");
        buyIn.setText(String.format(Locale.US, "%.0f", curBuy));
        buyIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        buyIn.setBackground(ModernDialog.roundedInput(this));
        buyIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        ll.addView(buyIn);

        ModernDialog.create(this, "Edit Buy Price", ll, "Save", "Cancel",
            (d) -> {
                try {
                    double nbPerPiece = Double.parseDouble(buyIn.getText().toString().trim());
                    double dbSell = sell;
                    double dbQty = 1;
                    Cursor cs = db.rawQuery("SELECT sell, qty FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
                    if (cs.moveToFirst()) { dbSell = cs.getDouble(0); dbQty = cs.getDouble(1); }
                    cs.close();
                    double buyTotal = nbPerPiece * dbQty;
                    double profit = dbSell - buyTotal;
                    db.execSQL("UPDATE sales SET buy = ?, profit = ? WHERE id = ?",
                        new Object[]{buyTotal, profit, id});
                    Toast.makeText(this, "Updated — buy total " + String.format(Locale.US, "%.0f", buyTotal) + ", profit " + String.format(Locale.US, "%.0f", profit), Toast.LENGTH_SHORT).show();
                    CloudSync.upload(this);
                    loadDayDetail(selectedDate);
                } catch (Exception e) {
                    Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show();
                }
            }, null
        ).show();
    }

    private void editSale(long id, String item, double qty, double sell) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(12));
        final EditText qtyIn = new EditText(this); qtyIn.setHint("Qty"); qtyIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); qtyIn.setText(String.format(Locale.US, "%.0f", qty));
        final EditText sellIn = new EditText(this); sellIn.setHint("Sell Price"); sellIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); sellIn.setText(String.format(Locale.US, "%.0f", sell));
        ll.addView(qtyIn); ll.addView(sellIn);
        new android.app.AlertDialog.Builder(this).setTitle("Edit " + item).setView(ll)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    double nq = Double.parseDouble(qtyIn.getText().toString().trim());
                    double ns = Double.parseDouble(sellIn.getText().toString().trim());
                    Cursor c = db.rawQuery("SELECT buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
                    double buy = 0; if (c.moveToFirst()) buy = c.getDouble(0); c.close();
                    if (buy <= 0) {
                        Cursor ci = db.rawQuery("SELECT buy_pcs FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
                        if (ci.moveToFirst()) buy = ci.getDouble(0);
                        ci.close();
                    }
                    db.execSQL("UPDATE sales SET qty=?, sell=?, profit=? WHERE id=?", new Object[]{nq, ns, ns - buy, id});
                    loadDayDetail(selectedDate);
                } catch (Exception e) { Toast.makeText(this, "Bad input", Toast.LENGTH_SHORT).show(); }
            }).setNegativeButton("Cancel", null).show();
    }

    private void confirmDelete(long id, String item, double qty) {
        new android.app.AlertDialog.Builder(this).setTitle("Delete sale?").setMessage("Remove " + String.format(Locale.US, "%.0f", qty) + " × " + item + " and restock?")
            .setPositiveButton("Delete & Restock", (d, w) -> {
                db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{qty, item});
                db.execSQL("DELETE FROM sales WHERE id = ?", new Object[]{id});
                loadDayDetail(selectedDate);
                Toast.makeText(this, "Deleted & restocked", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
