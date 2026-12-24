package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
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
import java.text.SimpleDateFormat;
import java.util.*;

public class ExpensesActivity extends Activity {
    private SQLiteDatabase db;
    private TextView monthLabel;
    private LinearLayout calendarContainer;
    private Calendar currentMonth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        db.execSQL("CREATE TABLE IF NOT EXISTS expenses (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, description TEXT, amount REAL)");

        currentMonth = Calendar.getInstance();

        LinearLayout layout = new LinearLayout(ExpensesActivity.this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(20)); layout.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout headerLayout = new LinearLayout(ExpensesActivity.this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, dpToPx(20));
        TextView backBtn = new TextView(ExpensesActivity.this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(ExpensesActivity.this); title.setText("Expenses"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        // Month nav
        LinearLayout monthNav = new LinearLayout(ExpensesActivity.this); monthNav.setOrientation(LinearLayout.HORIZONTAL); monthNav.setGravity(Gravity.CENTER_VERTICAL); monthNav.setPadding(0, 0, 0, dpToPx(16));
        TextView prev = new TextView(ExpensesActivity.this); prev.setText("‹"); prev.setTextSize(30); prev.setTextColor(Color.parseColor("#1C1C1E")); prev.setPadding(dpToPx(16), dpToPx(6), dpToPx(16), dpToPx(6)); prev.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, -1); renderCalendar(); }); monthNav.addView(prev);
        monthLabel = new TextView(ExpensesActivity.this); monthLabel.setTextSize(18); monthLabel.setTypeface(null, Typeface.BOLD); monthLabel.setTextColor(Color.parseColor("#1C1C1E")); monthLabel.setGravity(Gravity.CENTER); monthLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)); monthNav.addView(monthLabel);
        TextView next = new TextView(ExpensesActivity.this); next.setText("›"); next.setTextSize(30); next.setTextColor(Color.parseColor("#1C1C1E")); next.setPadding(dpToPx(16), dpToPx(6), dpToPx(16), dpToPx(6)); next.setOnClickListener(v -> { currentMonth.add(Calendar.MONTH, 1); renderCalendar(); }); monthNav.addView(next);
        layout.addView(monthNav);

        calendarContainer = new LinearLayout(ExpensesActivity.this); calendarContainer.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable calCard = new GradientDrawable(); calCard.setCornerRadius(dpToPx(22)); calCard.setColor(Color.WHITE); calendarContainer.setBackground(calCard);
        calendarContainer.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        layout.addView(calendarContainer);

        TextView hint = new TextView(ExpensesActivity.this); hint.setText("Tap any date to view or add expenses");
        hint.setTextSize(13); hint.setTextColor(Color.parseColor("#8E8E93")); hint.setGravity(Gravity.CENTER); hint.setPadding(0, dpToPx(18), 0, 0);
        layout.addView(hint);

        setContentView(layout);
        renderCalendar();
    }

    private void renderCalendar() {
        calendarContainer.removeAllViews();
        SimpleDateFormat monthFmt = new SimpleDateFormat("MMMM yyyy", Locale.US);
        monthLabel.setText(monthFmt.format(currentMonth.getTime()));

        String[] days = {"M","T","W","T","F","S","S"};
        LinearLayout headerRow = new LinearLayout(ExpensesActivity.this); headerRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String d : days) {
            TextView tv = new TextView(ExpensesActivity.this); tv.setText(d); tv.setTextSize(13); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(Gravity.CENTER);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(32), 1f)); headerRow.addView(tv);
        }
        calendarContainer.addView(headerRow);

        Calendar cal = (Calendar) currentMonth.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int firstDay = cal.get(Calendar.DAY_OF_WEEK); // 1=Sun..7=Sat
        int offset = (firstDay + 5) % 7; // Monday = 0
        int maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        LinearLayout row = new LinearLayout(ExpensesActivity.this); row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < offset; i++) { TextView sp = new TextView(ExpensesActivity.this); sp.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(46), 1f)); row.addView(sp); }

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String todayKey = keyFmt.format(new Date());

        for (int d = 1; d <= maxDays; d++) {
            cal.set(Calendar.DAY_OF_MONTH, d);
            final String dateKey = keyFmt.format(cal.getTime());

            TextView dayTv = new TextView(ExpensesActivity.this);
            dayTv.setText(String.valueOf(d)); dayTv.setTextSize(15); dayTv.setGravity(Gravity.CENTER);
            boolean isToday = dateKey.equals(todayKey);
            dayTv.setTextColor(isToday ? Color.WHITE : Color.parseColor("#1C1C1E"));
            dayTv.setTypeface(null, isToday ? Typeface.BOLD : Typeface.NORMAL);
            if (isToday) {
                GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(Color.parseColor("#1976D2")); dayTv.setBackground(circle);
            }
            dayTv.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(46), 1f));
            dayTv.setOnClickListener(v -> showDayExpenses(dateKey));
            row.addView(dayTv);

            if ((offset + d) % 7 == 0 || d == maxDays) {
                calendarContainer.addView(row);
                row = new LinearLayout(ExpensesActivity.this); row.setOrientation(LinearLayout.HORIZONTAL);
            }
        }
    }

    private void showDayExpenses(final String dateKey) {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(ExpensesActivity.this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(24), dpToPx(24), dpToPx(24), dpToPx(20));
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(24)); shape.setColor(Color.WHITE); root.setBackground(shape);

        TextView title = new TextView(ExpensesActivity.this); title.setText("Expenses — " + dateKey); title.setTextSize(19); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);

        // Table header
        LinearLayout thead = new LinearLayout(ExpensesActivity.this); thead.setOrientation(LinearLayout.HORIZONTAL); thead.setPadding(0, dpToPx(14), 0, dpToPx(10));
        thead.addView(tableHeader("Description", 1f, Gravity.LEFT));
        thead.addView(tableHeader("Amount", 0.7f, Gravity.RIGHT));
        root.addView(thead);

        ScrollView scroll = new ScrollView(this);
        LinearLayout listBox = new LinearLayout(ExpensesActivity.this); listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        root.addView(scroll);

        final TextView totalText = new TextView(this);
        totalText.setTextSize(16); totalText.setTypeface(null, Typeface.BOLD); totalText.setGravity(Gravity.END); totalText.setTextColor(Color.parseColor("#D32F2F")); totalText.setPadding(0, dpToPx(8), 0, dpToPx(12));

        double[] total = {0};
        Runnable reload = new Runnable() {
            @Override public void run() {
                listBox.removeAllViews(); total[0] = 0;
                Cursor c = db.rawQuery("SELECT id, description, amount FROM expenses WHERE date = ? ORDER BY id ASC", new String[]{dateKey});
                if (c.moveToFirst()) {
                    do {
                        final int id = c.getInt(0); String desc = c.getString(1); double amt = c.getDouble(2);
                        total[0] += amt;
                        LinearLayout r = new LinearLayout(ExpensesActivity.this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(0, dpToPx(8), 0, dpToPx(8));
                        TextView d = new TextView(ExpensesActivity.this); d.setText(desc); d.setTextSize(14); d.setTextColor(Color.parseColor("#1C1C1E")); d.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        TextView a = new TextView(ExpensesActivity.this); a.setText(String.format(Locale.US, "%,.0f", amt)); a.setTextSize(14); a.setTextColor(Color.parseColor("#D32F2F")); a.setGravity(Gravity.END); a.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f));
                        r.addView(d); r.addView(a);
                        r.setOnLongClickListener(v -> {
                            new AlertDialog.Builder(ExpensesActivity.this).setTitle("Delete expense?").setMessage(desc + " — " + String.format(Locale.US, "%,.0f", amt))
                                .setPositiveButton("Delete", (dd, ww) -> { db.execSQL("DELETE FROM expenses WHERE id = ?", new Object[]{id}); run(); }).setNegativeButton("Cancel", null).show();
                            return true;
                        });
                        r.setOnClickListener(vv -> askPin(() -> showEditExpense(id, desc, amt, dateKey, this::run)));
                        r.setOnLongClickListener(vv -> {
                            new AlertDialog.Builder(ExpensesActivity.this).setTitle("Delete expense?").setMessage(desc + " — " + String.format(Locale.US, "%,.0f", amt))
                                .setPositiveButton("Delete", (dd, ww) -> askPin(() -> { db.execSQL("DELETE FROM expenses WHERE id = ?", new Object[]{id}); run(); }))
                                .setNegativeButton("Cancel", null).show();
                            return true;
                        });
                        listBox.addView(r);
                    } while (c.moveToNext());
                } else {
                    TextView empty = new TextView(ExpensesActivity.this); empty.setText("No expenses on this date."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dpToPx(10), 0, dpToPx(10)); listBox.addView(empty);
                }
                c.close();
                if (totalText != null) totalText.setText("TOTAL: UGX " + String.format(Locale.US, "%,.0f", total[0]));
            }
        };
        reload.run();

        root.addView(totalText);

        // Add new expense inputs
        final EditText descIn = new EditText(this); descIn.setHint("Expense Name (e.g. Transport)"); descIn.setTextSize(14); descIn.setBackgroundColor(Color.parseColor("#F5F5F7")); descIn.setPadding(dpToPx(14), dpToPx(10), dpToPx(14), dpToPx(10));
        final EditText amtIn = new EditText(this); amtIn.setHint("Amount (UGX)"); amtIn.setTextSize(14); amtIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); amtIn.setBackgroundColor(Color.parseColor("#F5F5F7")); amtIn.setPadding(dpToPx(14), dpToPx(10), dpToPx(14), dpToPx(10));
        LinearLayout.LayoutParams inpLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); inpLp.setMargins(0, 0, 0, dpToPx(10)); descIn.setLayoutParams(inpLp);
        root.addView(descIn); root.addView(amtIn);

        LinearLayout btnRow = new LinearLayout(ExpensesActivity.this); btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button addBtn = new Button(this); addBtn.setText("+ Add Expense"); addBtn.setTextColor(Color.WHITE); addBtn.setAllCaps(false); addBtn.setTypeface(null, Typeface.BOLD); addBtn.setStateListAnimator(null); addBtn.setElevation(0f);
        GradientDrawable addShape = new GradientDrawable(); addShape.setCornerRadius(dpToPx(22)); addShape.setColor(Color.parseColor("#1976D2")); addBtn.setBackground(addShape);
        addBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(46), 1f));
        addBtn.setOnClickListener(v -> {
            final String desc = descIn.getText().toString().trim();
            final String amtStr = amtIn.getText().toString().trim();
            if (desc.isEmpty() || amtStr.isEmpty()) { Toast.makeText(this, "Enter name and amount", Toast.LENGTH_SHORT).show(); return; }
            askPin(() -> {
                try {
                    double amt = Double.parseDouble(amtStr);
                    db.execSQL("INSERT INTO expenses (date, description, amount) VALUES (?, ?, ?)", new Object[]{dateKey, desc, amt});
                    CloudSync.upload(this);
                    descIn.setText(""); amtIn.setText(""); reload.run();
                } catch (Exception e) { Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show(); }
            });
        });
        btnRow.addView(addBtn);

        Button closeBtn = new Button(this); closeBtn.setText("Close"); closeBtn.setTextColor(Color.parseColor("#1C1C1E")); closeBtn.setAllCaps(false); closeBtn.setStateListAnimator(null); closeBtn.setElevation(0f);
        GradientDrawable closeShape = new GradientDrawable(); closeShape.setCornerRadius(dpToPx(22)); closeShape.setColor(Color.parseColor("#F2F2F7")); closeBtn.setBackground(closeShape);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dpToPx(46), 1f); cLp.setMargins(dpToPx(10), 0, 0, 0); closeBtn.setLayoutParams(cLp);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(closeBtn);
        root.addView(btnRow);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) { dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); }
        dialog.show();
    }

    private TextView tableHeader(String text, float weight, int gravity) {
        TextView tv = new TextView(ExpensesActivity.this); tv.setText(text); tv.setTextSize(12); tv.setTextColor(Color.parseColor("#8E8E93")); tv.setGravity(gravity); tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)); return tv;
    }


    private void askPin(Runnable onOk) {
        PinPrompt.ask(this, onOk);
    }

    private void showEditExpense(int id, String desc, double amt, String dateKey, Runnable refresh) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(12));
        final EditText dIn = new EditText(this); dIn.setHint("Description"); dIn.setText(desc);
        final EditText aIn = new EditText(this); aIn.setHint("Amount"); aIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); aIn.setText(String.format(Locale.US, "%.0f", amt));
        ll.addView(dIn); ll.addView(aIn);
        new AlertDialog.Builder(this).setTitle("Edit Expense").setView(ll)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    String nd = dIn.getText().toString().trim();
                    double na = Double.parseDouble(aIn.getText().toString().trim());
                    db.execSQL("UPDATE expenses SET description = ?, amount = ? WHERE id = ?", new Object[]{nd, na, id});
                    refresh.run();
                } catch (Exception ex) { Toast.makeText(this, "Bad input", Toast.LENGTH_SHORT).show(); }
            }).setNegativeButton("Cancel", null).show();
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
