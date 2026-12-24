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
import java.text.SimpleDateFormat;
import java.util.*;

public class ZReportActivity extends Activity {
    private SQLiteDatabase db;
    private TextView titleTv, statusTv, statsTv, monthLabel;
    private LinearLayout calendarContainer;
    private Calendar currentMonth;
    private String selectedDate;
    private Button closeBtn;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        currentMonth = Calendar.getInstance();
        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL); main.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(30));
        scroll.addView(main);

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dpToPx(16));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        header.addView(backBtn);
        titleTv = new TextView(this); titleTv.setText("Z-Report"); titleTv.setTextSize(22); titleTv.setTypeface(null, Typeface.BOLD); titleTv.setTextColor(Color.parseColor("#1C1C1E")); titleTv.setPadding(dpToPx(16), 0, 0, 0); header.addView(titleTv);
        main.addView(header);

        // Month nav for calendar
        LinearLayout nav = new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL); nav.setGravity(Gravity.CENTER_VERTICAL); nav.setPadding(0, 0, 0, dpToPx(12));
        TextView prev = new TextView(this); prev.setText("‹"); prev.setTextSize(28); prev.setTextColor(Color.parseColor("#1C1C1E")); prev.setPadding(dpToPx(16), dpToPx(4), dpToPx(16), dpToPx(4)); prev.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, -1); renderCalendar(); }); nav.addView(prev);
        monthLabel = new TextView(this); monthLabel.setTextSize(17); monthLabel.setTypeface(null, Typeface.BOLD); monthLabel.setTextColor(Color.parseColor("#1C1C1E")); monthLabel.setGravity(Gravity.CENTER); monthLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)); nav.addView(monthLabel);
        TextView next = new TextView(this); next.setText("›"); next.setTextSize(28); next.setTextColor(Color.parseColor("#1C1C1E")); next.setPadding(dpToPx(16), dpToPx(4), dpToPx(16), dpToPx(4)); next.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, 1); renderCalendar(); }); nav.addView(next);
        main.addView(nav);

        calendarContainer = new LinearLayout(this); calendarContainer.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable calBg = new GradientDrawable(); calBg.setCornerRadius(dpToPx(20)); calBg.setColor(Color.WHITE); calendarContainer.setBackground(calBg);
        calendarContainer.setPadding(dpToPx(10), dpToPx(10), dpToPx(10), dpToPx(10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); clp.setMargins(0, 0, 0, dpToPx(16)); calendarContainer.setLayoutParams(clp);
        main.addView(calendarContainer);

        statusTv = new TextView(this); statusTv.setTextSize(14); statusTv.setTypeface(null, Typeface.BOLD); statusTv.setPadding(0, 0, 0, dpToPx(12)); main.addView(statusTv);

        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dpToPx(22)); cbg.setColor(Color.WHITE); card.setBackground(cbg); main.addView(card);
        statsTv = new TextView(this); statsTv.setTextSize(15); statsTv.setTextColor(Color.parseColor("#1C1C1E")); statsTv.setLineSpacing(dpToPx(4), 1f); card.addView(statsTv);

        Button shareBtn = makeBtn("Share Z-Report", "#1976D2", Color.WHITE);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50)); slp.setMargins(0, dpToPx(20), 0, dpToPx(10)); shareBtn.setLayoutParams(slp);
        shareBtn.setOnClickListener(v -> {
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(android.content.Intent.EXTRA_TEXT, statsTv.getText().toString());
            startActivity(android.content.Intent.createChooser(share, "Share Z-Report via..."));
        });
        main.addView(shareBtn);

        closeBtn = makeBtn("Close Day (Lock Edits)", "#D32F2F", Color.WHITE);
        closeBtn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50)));
        closeBtn.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
            .setTitle("Close Day?")
            .setMessage("This locks " + selectedDate + " so sales can't be edited afterward.")
            .setPositiveButton("Close Day", (d, w) -> {
                DatabaseHelper.closeDay(this, selectedDate);
                Toast.makeText(this, "Day closed", Toast.LENGTH_SHORT).show();
                loadReport();
            }).setNegativeButton("Cancel", null).show());
        main.addView(closeBtn);

        setContentView(scroll);
        renderCalendar();
        loadReport();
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
        for (int i = 0; i < offset; i++) { TextView sp = new TextView(this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(40), 1f)); row.addView(sp); }

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (int d = 1; d <= maxDays; d++) {
            cal.set(Calendar.DAY_OF_MONTH, d);
            final String dateKey = keyFmt.format(cal.getTime());
            TextView tv = new TextView(this); tv.setText(String.valueOf(d)); tv.setTextSize(14); tv.setGravity(Gravity.CENTER);
            boolean isSel = dateKey.equals(selectedDate);
            boolean closed = DatabaseHelper.isDayClosed(this, dateKey);
            tv.setTextColor(isSel ? Color.WHITE : (closed ? Color.parseColor("#388E3C") : Color.parseColor("#1C1C1E")));
            tv.setTypeface(null, (isSel || closed) ? Typeface.BOLD : Typeface.NORMAL);
            if (isSel) { GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(Color.parseColor("#1976D2")); tv.setBackground(circle); }
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(40), 1f));
            tv.setOnClickListener(v -> { selectedDate = dateKey; renderCalendar(); loadReport(); });
            row.addView(tv);
            if ((offset + d) % 7 == 0 || d == maxDays) { calendarContainer.addView(row); row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); }
        }
    }

    private void loadReport() {
        titleTv.setText("Z-Report — " + selectedDate);
        double totalSales = 0, totalProfit = 0, cashPaid = 0, credit = 0, totalExpenses = 0; int txCount = 0;
        Cursor c = db.rawQuery("SELECT sell, profit, paid, balance FROM sales WHERE date = ? AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%'", new String[]{selectedDate});
        while (c.moveToNext()) { totalSales += c.getDouble(0); totalProfit += c.getDouble(1); cashPaid += c.getDouble(2); credit += c.getDouble(3); txCount++; }
        c.close();
        Cursor ce = db.rawQuery("SELECT SUM(amount) FROM expenses WHERE date = ?", new String[]{selectedDate});
        if (ce.moveToFirst()) totalExpenses = ce.getDouble(0); ce.close();
        double net = totalProfit - totalExpenses;

        StringBuilder sb = new StringBuilder();
        sb.append("Transactions: ").append(txCount).append("\n");
        sb.append("Gross Sales: UGX ").append(fmt(totalSales)).append("\n");
        sb.append("Credit Given: UGX ").append(fmt(credit)).append("\n");
        sb.append("Total Expenses: UGX ").append(fmt(totalExpenses)).append("\n");
        sb.append("Gross Profit: UGX ").append(fmt(totalProfit)).append("\n");
        sb.setLength(sb.length() - 1); // trim trailing newline
        statsTv.setText(sb.toString());

        boolean closed = DatabaseHelper.isDayClosed(this, selectedDate);
        statusTv.setText(closed ? "● This day is CLOSED" : "● This day is OPEN");
        statusTv.setTextColor(closed ? Color.parseColor("#388E3C") : Color.parseColor("#FF9800"));
        closeBtn.setEnabled(!closed);
        closeBtn.setText(closed ? "Day Already Closed" : "Close Day (Lock Edits)");
    }

    private Button makeBtn(String text, String color, int textColor) {
        Button b = new Button(this); b.setText(text); b.setTextColor(textColor); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD); b.setTextSize(15);
        b.setStateListAnimator(null); b.setElevation(0f);
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(25)); bg.setColor(Color.parseColor(color)); b.setBackground(bg); return b;
    }
    private String fmt(double v) { return String.format(Locale.US, "%,.0f", v); }
    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
