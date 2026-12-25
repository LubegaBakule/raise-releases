package com.example.salestracker;

import android.app.Activity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

public class RecordBookActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout moneyBox, itemsBox, fromMoneyBox, fromItemsBox;
    private TextView moneySummary, itemsSummary, fromMoneySummary, fromItemsSummary;
    private EditText search;
    private boolean showPrevious = false;
    private Button showPrevBtn;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow(); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.parseColor("#F5F5F7")); w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);

        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(20), dp(60), dp(20), dp(30)); main.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dp(16));
        TextView back = new TextView(this); back.setText("←"); back.setTextSize(24); back.setTextColor(Color.parseColor("#333333")); back.setGravity(Gravity.CENTER);
        GradientDrawable bs = new GradientDrawable(); bs.setShape(GradientDrawable.OVAL); bs.setColor(Color.parseColor("#E5E5EA")); back.setBackground(bs);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46))); back.setOnClickListener(v -> finish());
        header.addView(back);
        TextView title = new TextView(this); title.setText("Record Book"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dp(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        search = new EditText(this); search.setHint("🔍 Search..."); search.setTextSize(14);
        GradientDrawable sBg = new GradientDrawable(); sBg.setCornerRadius(dp(22)); sBg.setColor(Color.WHITE);
        search.setBackground(sBg); search.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(0, 0, 0, dp(14)); search.setLayoutParams(sLp);
        main.addView(search);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { reload(); }
        });

        // Toggle Previous Records
        showPrevBtn = new Button(this); showPrevBtn.setText("Show Previous Records");
        showPrevBtn.setTextSize(13); showPrevBtn.setAllCaps(false); showPrevBtn.setTypeface(null, Typeface.BOLD);
        showPrevBtn.setTextColor(Color.parseColor("#1976D2")); showPrevBtn.setStateListAnimator(null); showPrevBtn.setElevation(0f);
        GradientDrawable tbg = new GradientDrawable(); tbg.setCornerRadius(dp(22)); tbg.setColor(Color.parseColor("#E3F2FD")); showPrevBtn.setBackground(tbg);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        tlp.setMargins(0, 0, 0, dp(14)); showPrevBtn.setLayoutParams(tlp);
        showPrevBtn.setOnClickListener(v -> startActivity(new android.content.Intent(this, RecordHistoryActivity.class)));
        main.addView(showPrevBtn);

        LinearLayout moneyCard = card();
        TextView mt = new TextView(this); mt.setText("Borrowed Money"); mt.setTextSize(17); mt.setTypeface(null, Typeface.BOLD); mt.setTextColor(Color.parseColor("#1C1C1E")); moneyCard.addView(mt);
        moneySummary = new TextView(this); moneySummary.setTextSize(13); moneySummary.setTextColor(Color.parseColor("#8E8E93")); moneySummary.setPadding(0, dp(4), 0, dp(10)); moneyCard.addView(moneySummary);
        Button addMoneyBtn = pillButton("+ Add Loan Record", "#1976D2", Color.WHITE); addMoneyBtn.setOnClickListener(v -> addMoneyDialog()); moneyCard.addView(addMoneyBtn);
        moneyBox = new LinearLayout(this); moneyBox.setOrientation(LinearLayout.VERTICAL); moneyCard.addView(moneyBox);
        main.addView(moneyCard);

        LinearLayout itemsCard = card();
        TextView it = new TextView(this); it.setText("Taken Items"); it.setTextSize(17); it.setTypeface(null, Typeface.BOLD); it.setTextColor(Color.parseColor("#1C1C1E")); itemsCard.addView(it);
        itemsSummary = new TextView(this); itemsSummary.setTextSize(13); itemsSummary.setTextColor(Color.parseColor("#8E8E93")); itemsSummary.setPadding(0, dp(4), 0, dp(10)); itemsCard.addView(itemsSummary);
        Button addItemBtn = pillButton("+ Add Taken Item", "#7B1FA2", Color.WHITE); addItemBtn.setOnClickListener(v -> addItemDialog()); itemsCard.addView(addItemBtn);
        itemsBox = new LinearLayout(this); itemsBox.setOrientation(LinearLayout.VERTICAL); itemsCard.addView(itemsBox);
        main.addView(itemsCard);

        LinearLayout fromMoneyCard = card();
        TextView fmt = new TextView(this); fmt.setText("Money Taken From Others"); fmt.setTextSize(17); fmt.setTypeface(null, Typeface.BOLD); fmt.setTextColor(Color.parseColor("#1C1C1E")); fromMoneyCard.addView(fmt);
        fromMoneySummary = new TextView(this); fromMoneySummary.setTextSize(13); fromMoneySummary.setTextColor(Color.parseColor("#8E8E93")); fromMoneySummary.setPadding(0, dp(4), 0, dp(10)); fromMoneyCard.addView(fromMoneySummary);
        Button addFromMoneyBtn = pillButton("+ Add Taken Money", "#00897B", Color.WHITE); addFromMoneyBtn.setOnClickListener(v -> addFromMoneyDialog()); fromMoneyCard.addView(addFromMoneyBtn);
        fromMoneyBox = new LinearLayout(this); fromMoneyBox.setOrientation(LinearLayout.VERTICAL); fromMoneyCard.addView(fromMoneyBox);
        main.addView(fromMoneyCard);

        LinearLayout fromItemsCard = card();
        TextView fit = new TextView(this); fit.setText("Items Taken From Others"); fit.setTextSize(17); fit.setTypeface(null, Typeface.BOLD); fit.setTextColor(Color.parseColor("#1C1C1E")); fromItemsCard.addView(fit);
        fromItemsSummary = new TextView(this); fromItemsSummary.setTextSize(13); fromItemsSummary.setTextColor(Color.parseColor("#8E8E93")); fromItemsSummary.setPadding(0, dp(4), 0, dp(10)); fromItemsCard.addView(fromItemsSummary);
        Button addFromItemBtn = pillButton("+ Add Taken From Others", "#5E35B1", Color.WHITE); addFromItemBtn.setOnClickListener(v -> addFromItemDialog()); fromItemsCard.addView(addFromItemBtn);
        fromItemsBox = new LinearLayout(this); fromItemsBox.setOrientation(LinearLayout.VERTICAL); fromItemsCard.addView(fromItemsBox);
        main.addView(fromItemsCard);

        ScrollView sc = new ScrollView(this); sc.addView(main);
        setContentView(sc);
        reload();
    }

    private void reload() {
        moneyBox.removeAllViews(); itemsBox.removeAllViews(); fromMoneyBox.removeAllViews(); fromItemsBox.removeAllViews();
        String q = search.getText().toString().trim().toLowerCase();

        // --- Borrowed Money ---
        Cursor c = db.rawQuery("SELECT id, date, time, person, phone, amount, paid, method, note FROM record_money ORDER BY id DESC", null);
        double totalOutstanding = 0;
        boolean anyMoney = false;
        if (c.moveToFirst()) {
            do {
                final long id = c.getLong(0);
                String date = c.isNull(1) ? "" : c.getString(1);
                String time = c.isNull(2) ? "" : c.getString(2);
                String person = c.isNull(3) ? "" : c.getString(3);
                String phone = c.isNull(4) ? "" : c.getString(4);
                double amount = c.isNull(5) ? 0 : c.getDouble(5);
                double paid = c.isNull(6) ? 0 : c.getDouble(6);
                String method = c.isNull(7) ? "Cash" : c.getString(7);
                String note = c.isNull(8) ? "" : c.getString(8);
                double balance = Math.max(0, amount - paid);
                boolean settled = balance <= 0.01;
                // Show only pending by default
                if (settled) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || phone.toLowerCase().contains(q) || note.toLowerCase().contains(q))) continue;
                anyMoney = true;
                totalOutstanding += balance;

                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL);
                TextView name = new TextView(this); name.setText(person + "  —  " + date + " " + time + "  [" + method + "]"); name.setTextSize(14); name.setTypeface(null, Typeface.BOLD);
                name.setTextColor(Color.parseColor("#1C1C1E")); name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView bal = new TextView(this); bal.setText(String.format(Locale.US, "Bal: %,.0f", balance));
                bal.setTextSize(13); bal.setTypeface(null, Typeface.BOLD);
                bal.setTextColor(settled ? Color.parseColor("#388E3C") : Color.parseColor("#D32F2F"));
                top.addView(name); top.addView(bal); row.addView(top);
                if (!phone.isEmpty()) { TextView phTv = new TextView(this); phTv.setText("📞  " + phone); phTv.setTextSize(12); phTv.setTextColor(Color.parseColor("#6E6E73")); row.addView(phTv); }
                TextView detail = new TextView(this); detail.setText(String.format(Locale.US, "Borrowed %,.0f   •   Paid %,.0f", amount, paid)); detail.setTextSize(12); detail.setTextColor(Color.parseColor("#8E8E93")); row.addView(detail);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#6E6E73")); row.addView(nt); }

                LinearLayout actionRow = new LinearLayout(this); actionRow.setOrientation(LinearLayout.HORIZONTAL); actionRow.setPadding(0, dp(8), 0, 0);
                if (!settled) {
                    Button payBtn = miniBtn("Add Payment", "#E3F2FD", "#1976D2"); payBtn.setOnClickListener(v -> paymentDialog(id, amount, paid)); actionRow.addView(payBtn);
                    Button settleBtn = miniBtn("Mark Settled", "#E8F5E9", "#388E3C"); settleBtn.setOnClickListener(v -> settleDialog(id, amount, paid)); actionRow.addView(settleBtn);
                }
                Button delBtn = miniBtn("Delete", "#FFEBEE", "#D32F2F");
                delBtn.setOnClickListener(v -> {
                    new android.app.AlertDialog.Builder(this).setTitle("Delete record?").setMessage(person + " — " + String.format(Locale.US, "%,.0f", amount))
                        .setPositiveButton("Delete", (d, w) -> { db.execSQL("DELETE FROM record_money WHERE id = ?", new Object[]{id}); reload(); }).setNegativeButton("Cancel", null).show();
                });
                actionRow.addView(delBtn);
                row.addView(actionRow);

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                moneyBox.addView(row);
            } while (c.moveToNext());
        }
        c.close();
        if (!anyMoney) { TextView empty = new TextView(this); empty.setText(q.isEmpty() ? (showPrevious ? "No loan records." : "No pending loans.") : "No results."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dp(10), 0, dp(10)); moneyBox.addView(empty); }
        moneySummary.setText("Outstanding: UGX " + String.format(Locale.US, "%,.0f", totalOutstanding));

        // --- Taken Items ---
        Cursor ci = db.rawQuery("SELECT id, date, time, person, phone, item, qty, returned_qty, status, method, note FROM record_items ORDER BY id DESC", null);
        int outstandingItems = 0;
        boolean anyItems = false;
        if (ci.moveToFirst()) {
            do {
                final long id = ci.getLong(0);
                String date = ci.isNull(1) ? "" : ci.getString(1);
                String time = ci.isNull(2) ? "" : ci.getString(2);
                String person = ci.isNull(3) ? "" : ci.getString(3);
                String phone = ci.isNull(4) ? "" : ci.getString(4);
                String item = ci.isNull(5) ? "" : ci.getString(5);
                double qty = ci.isNull(6) ? 0 : ci.getDouble(6);
                double returnedQty = ci.isNull(7) ? 0 : ci.getDouble(7);
                String status = ci.isNull(8) ? "TAKEN" : ci.getString(8);
                String method = ci.isNull(9) ? "Cash" : ci.getString(9);
                String note = ci.isNull(10) ? "" : ci.getString(10);
                boolean fullyReturned = "RETURNED".equalsIgnoreCase(status);
                double remaining = Math.max(0, qty - returnedQty);
                if (fullyReturned) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || item.toLowerCase().contains(q) || phone.toLowerCase().contains(q) || note.toLowerCase().contains(q))) continue;
                anyItems = true;
                if (!fullyReturned) outstandingItems++;

                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                TextView l1 = new TextView(this); l1.setText(String.format(Locale.US, "%.0f × %s  →  %s  (%s %s)  [%s]", qty, item, person, date, time, method));
                l1.setTextSize(14); l1.setTypeface(null, Typeface.BOLD); l1.setTextColor(Color.parseColor("#1C1C1E")); row.addView(l1);
                if (!phone.isEmpty()) { TextView phTv = new TextView(this); phTv.setText("📞  " + phone); phTv.setTextSize(12); phTv.setTextColor(Color.parseColor("#6E6E73")); row.addView(phTv); }
                TextView l2 = new TextView(this); l2.setText("Returned: " + String.format(Locale.US, "%.0f", returnedQty) + " / " + String.format(Locale.US, "%.0f", qty) + "   (" + status + ")");
                l2.setTextSize(12); l2.setTextColor(fullyReturned ? Color.parseColor("#388E3C") : Color.parseColor("#D32F2F")); row.addView(l2);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#6E6E73")); row.addView(nt); }

                LinearLayout actionRow = new LinearLayout(this); actionRow.setOrientation(LinearLayout.HORIZONTAL); actionRow.setPadding(0, dp(8), 0, 0);
                if (!fullyReturned) {
                    Button retBtn = miniBtn("Return Some", "#E8F5E9", "#388E3C");
                    retBtn.setOnClickListener(v -> returnDialog(id, item, qty, returnedQty));
                    actionRow.addView(retBtn);
                }
                Button delBtn = miniBtn("Delete", "#FFEBEE", "#D32F2F");
                delBtn.setOnClickListener(v -> {
                    new android.app.AlertDialog.Builder(this).setTitle("Delete record?").setMessage(String.format(Locale.US, "%.0f", qty) + " × " + item)
                        .setPositiveButton("Delete", (d, w) -> { db.execSQL("DELETE FROM record_items WHERE id = ?", new Object[]{id}); reload(); }).setNegativeButton("Cancel", null).show();
                });
                actionRow.addView(delBtn);
                row.addView(actionRow);

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                itemsBox.addView(row);
            } while (ci.moveToNext());
        }
        ci.close();
        if (!anyItems) { TextView empty = new TextView(this); empty.setText(q.isEmpty() ? (showPrevious ? "No taken items." : "No pending items.") : "No results."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dp(10), 0, dp(10)); itemsBox.addView(empty); }
        itemsSummary.setText("Outstanding items: " + outstandingItems);

        Cursor cfm = db.rawQuery("SELECT id, date, time, person, phone, amount, returned, method, note FROM taken_from_money ORDER BY id DESC", null);
        double totalFromMoney = 0;
        boolean anyFromMoney = false;
        if (cfm.moveToFirst()) {
            do {
                final long id = cfm.getLong(0);
                String date = cfm.isNull(1) ? "" : cfm.getString(1);
                String time = cfm.isNull(2) ? "" : cfm.getString(2);
                String person = cfm.isNull(3) ? "" : cfm.getString(3);
                String phone = cfm.isNull(4) ? "" : cfm.getString(4);
                double amount = cfm.isNull(5) ? 0 : cfm.getDouble(5);
                double returned = cfm.isNull(6) ? 0 : cfm.getDouble(6);
                String method = cfm.isNull(7) ? "Cash" : cfm.getString(7);
                String note = cfm.isNull(8) ? "" : cfm.getString(8);
                double bal = Math.max(0, amount - returned);
                boolean settled = bal <= 0.01;
                if (settled) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || phone.toLowerCase().contains(q) || note.toLowerCase().contains(q))) continue;
                anyFromMoney = true;
                totalFromMoney += bal;

                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL);
                TextView name = new TextView(this); name.setText(person + "  —  " + date + " " + time + "  [" + method + "]"); name.setTextSize(14); name.setTypeface(null, Typeface.BOLD);
                name.setTextColor(Color.parseColor("#1C1C1E")); name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView balTv = new TextView(this); balTv.setText(String.format(Locale.US, "Owe: %,.0f", bal));
                balTv.setTextSize(13); balTv.setTypeface(null, Typeface.BOLD); balTv.setTextColor(Color.parseColor("#D32F2F"));
                top.addView(name); top.addView(balTv); row.addView(top);
                if (!phone.isEmpty()) { TextView phTv = new TextView(this); phTv.setText("📞  " + phone); phTv.setTextSize(12); phTv.setTextColor(Color.parseColor("#6E6E73")); row.addView(phTv); }
                TextView detail = new TextView(this); detail.setText(String.format(Locale.US, "Took %,.0f   •   Returned %,.0f", amount, returned)); detail.setTextSize(12); detail.setTextColor(Color.parseColor("#8E8E93")); row.addView(detail);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#6E6E73")); row.addView(nt); }

                LinearLayout actionRow = new LinearLayout(this); actionRow.setOrientation(LinearLayout.HORIZONTAL); actionRow.setPadding(0, dp(8), 0, 0);
                if (!settled) {
                    Button payBtn = miniBtn("Return Payment", "#E0F2F1", "#00897B"); payBtn.setOnClickListener(v -> fromMoneyPaymentDialog(id, amount, returned)); actionRow.addView(payBtn);
                    Button settleBtn = miniBtn("Mark Settled", "#E8F5E9", "#388E3C"); settleBtn.setOnClickListener(v -> fromMoneySettleDialog(id, amount, returned)); actionRow.addView(settleBtn);
                }
                Button delBtn = miniBtn("Delete", "#FFEBEE", "#D32F2F");
                delBtn.setOnClickListener(v -> {
                    new android.app.AlertDialog.Builder(this).setTitle("Delete record?").setMessage(person + " — " + String.format(Locale.US, "%,.0f", amount))
                        .setPositiveButton("Delete", (d, w) -> { db.execSQL("DELETE FROM taken_from_money WHERE id = ?", new Object[]{id}); reload(); }).setNegativeButton("Cancel", null).show();
                });
                actionRow.addView(delBtn);
                row.addView(actionRow);

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                fromMoneyBox.addView(row);
            } while (cfm.moveToNext());
        }
        cfm.close();
        if (!anyFromMoney) { TextView empty = new TextView(this); empty.setText(q.isEmpty() ? "No pending taken money." : "No results."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dp(10), 0, dp(10)); fromMoneyBox.addView(empty); }
        fromMoneySummary.setText("Owe: UGX " + String.format(Locale.US, "%,.0f", totalFromMoney));

        Cursor cfi = db.rawQuery("SELECT id, date, time, person, phone, item, qty, returned_qty, status, method, note FROM taken_from_items ORDER BY id DESC", null);
        int outstandingFromItems = 0;
        boolean anyFromItems = false;
        if (cfi.moveToFirst()) {
            do {
                final long id = cfi.getLong(0);
                String date = cfi.isNull(1) ? "" : cfi.getString(1);
                String time = cfi.isNull(2) ? "" : cfi.getString(2);
                String person = cfi.isNull(3) ? "" : cfi.getString(3);
                String phone = cfi.isNull(4) ? "" : cfi.getString(4);
                String item = cfi.isNull(5) ? "" : cfi.getString(5);
                double qty = cfi.isNull(6) ? 0 : cfi.getDouble(6);
                double returnedQty = cfi.isNull(7) ? 0 : cfi.getDouble(7);
                String status = cfi.isNull(8) ? "TAKEN" : cfi.getString(8);
                String method = cfi.isNull(9) ? "Cash" : cfi.getString(9);
                String note = cfi.isNull(10) ? "" : cfi.getString(10);
                boolean fullyReturned = "RETURNED".equalsIgnoreCase(status);
                if (fullyReturned) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || item.toLowerCase().contains(q) || phone.toLowerCase().contains(q) || note.toLowerCase().contains(q))) continue;
                anyFromItems = true; outstandingFromItems++;

                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                TextView l1 = new TextView(this); l1.setText(String.format(Locale.US, "%.0f × %s  ←  %s  (%s %s)  [%s]", qty, item, person, date, time, method));
                l1.setTextSize(14); l1.setTypeface(null, Typeface.BOLD); l1.setTextColor(Color.parseColor("#1C1C1E")); row.addView(l1);
                if (!phone.isEmpty()) { TextView phTv = new TextView(this); phTv.setText("📞  " + phone); phTv.setTextSize(12); phTv.setTextColor(Color.parseColor("#6E6E73")); row.addView(phTv); }
                TextView l2 = new TextView(this); l2.setText("Returned: " + String.format(Locale.US, "%.0f", returnedQty) + " / " + String.format(Locale.US, "%.0f", qty) + "   (" + status + ")");
                l2.setTextSize(12); l2.setTextColor(Color.parseColor("#D32F2F")); row.addView(l2);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#6E6E73")); row.addView(nt); }

                LinearLayout actionRow = new LinearLayout(this); actionRow.setOrientation(LinearLayout.HORIZONTAL); actionRow.setPadding(0, dp(8), 0, 0);
                Button retBtn = miniBtn("Return Some", "#E8F5E9", "#388E3C");
                retBtn.setOnClickListener(v -> fromItemReturnDialog(id, item, qty, returnedQty));
                actionRow.addView(retBtn);
                Button delBtn = miniBtn("Delete", "#FFEBEE", "#D32F2F");
                delBtn.setOnClickListener(v -> {
                    new android.app.AlertDialog.Builder(this).setTitle("Delete record?").setMessage(String.format(Locale.US, "%.0f", qty) + " × " + item)
                        .setPositiveButton("Delete", (d, w) -> { db.execSQL("DELETE FROM taken_from_items WHERE id = ?", new Object[]{id}); reload(); }).setNegativeButton("Cancel", null).show();
                });
                actionRow.addView(delBtn);
                row.addView(actionRow);

                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                fromItemsBox.addView(row);
            } while (cfi.moveToNext());
        }
        cfi.close();
        if (!anyFromItems) { TextView empty = new TextView(this); empty.setText(q.isEmpty() ? "No pending items from others." : "No results."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dp(10), 0, dp(10)); fromItemsBox.addView(empty); }
        fromItemsSummary.setText("Outstanding items: " + outstandingFromItems);
    }

    private void returnDialog(long id, String item, double qty, double returnedSoFar) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dp(24), dp(12), dp(24), dp(12));
        double remaining = Math.max(0, qty - returnedSoFar);
        TextView info = new TextView(this); info.setText(item + "\nTotal: " + String.format(Locale.US, "%.0f", qty) + "  •  Already returned: " + String.format(Locale.US, "%.0f", returnedSoFar) + "\nRemaining: " + String.format(Locale.US, "%.0f", remaining));
        info.setTextSize(13); info.setTextColor(Color.parseColor("#6E6E73")); info.setPadding(0, 0, 0, dp(10)); ll.addView(info);
        final EditText qtyIn = new EditText(this); qtyIn.setHint("How many returned now?");
        qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dp(14), dp(12), dp(14), dp(12)); ll.addView(qtyIn);

        final double finalRemaining = remaining;
        ModernDialog.create(this, "Mark Returned", ll, "Return", "Cancel", (d) -> {
            try {
                double r = Double.parseDouble(qtyIn.getText().toString().trim());
                if (r > finalRemaining) r = finalRemaining;
                if (r <= 0) { Toast.makeText(this, "Enter a positive number", Toast.LENGTH_SHORT).show(); return; }
                double newReturned = returnedSoFar + r;
                String newStatus = newReturned >= qty - 0.01 ? "RETURNED" : "PARTIAL";
                db.execSQL("UPDATE record_items SET returned_qty = ?, status = ? WHERE id = ?", new Object[]{newReturned, newStatus, id});
                reload();
                Toast.makeText(this, "Returned " + String.format(Locale.US, "%.0f", r), Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void addMoneyDialog() {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText personIn = field("Person (Borrower)", InputType.TYPE_CLASS_TEXT);
        final EditText phoneIn = field("Phone (optional)", InputType.TYPE_CLASS_PHONE);
        final EditText amountIn = field("Amount (UGX)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText noteIn = field("Note (optional)", InputType.TYPE_CLASS_TEXT);
        final Spinner methodSpinner = methodSpinner(this);
        ll.addView(personIn); ll.addView(phoneIn); ll.addView(amountIn); ll.addView(methodLabel(this)); ll.addView(methodSpinner); ll.addView(noteIn);
        ModernDialog.create(this, "Add Loan Record", ll, "Save", "Cancel", (d) -> {
            try {
                String p = personIn.getText().toString().trim();
                String ph = phoneIn.getText().toString().trim();
                double amt = Double.parseDouble(amountIn.getText().toString().trim());
                String note = noteIn.getText().toString().trim();
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String nowTime = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
                db.execSQL("INSERT INTO record_money (date, time, person, phone, amount, paid, method, note) VALUES (?, ?, ?, ?, ?, 0, ?, ?)",
                    new Object[]{today, nowTime, p, ph, amt, methodSpinner.getSelectedItem().toString(), note});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void addItemDialog() {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText personIn = field("Person", InputType.TYPE_CLASS_TEXT);
        final EditText phoneIn = field("Phone (optional)", InputType.TYPE_CLASS_PHONE);
        final EditText itemIn = field("Item", InputType.TYPE_CLASS_TEXT);
        final EditText qtyIn = field("Qty (pieces)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText noteIn = field("Note (optional)", InputType.TYPE_CLASS_TEXT);
        final Spinner methodSpinner = methodSpinner(this);
        ll.addView(personIn); ll.addView(phoneIn); ll.addView(itemIn); ll.addView(qtyIn); ll.addView(methodLabel(this)); ll.addView(methodSpinner); ll.addView(noteIn);
        ModernDialog.create(this, "Add Taken Item", ll, "Save", "Cancel", (d) -> {
            try {
                String p = personIn.getText().toString().trim();
                String ph = phoneIn.getText().toString().trim();
                String it = itemIn.getText().toString().trim();
                double q = Double.parseDouble(qtyIn.getText().toString().trim());
                String note = noteIn.getText().toString().trim();
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String nowTime = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
                db.execSQL("INSERT INTO record_items (date, time, person, phone, item, qty, returned_qty, status, method, note) VALUES (?, ?, ?, ?, ?, ?, 0, 'TAKEN', ?, ?)",
                    new Object[]{today, nowTime, p, ph, it, q, methodSpinner.getSelectedItem().toString(), note});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void paymentDialog(long id, double amount, double paid) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText amtIn = field("Amount Paid", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        ll.addView(amtIn);
        ModernDialog.create(this, "Record Payment", ll, "Add", "Cancel", (d) -> {
            try {
                double add = Double.parseDouble(amtIn.getText().toString().trim());
                double newPaid = Math.min(amount, paid + add);
                db.execSQL("UPDATE record_money SET paid = ? WHERE id = ?", new Object[]{newPaid, id});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void settleDialog(long id, double amount, double paid) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        TextView msg = new TextView(this); msg.setText("Mark this loan as fully settled?\n\nBorrowed: " + String.format(Locale.US, "%,.0f", amount) + "\nPaid: " + String.format(Locale.US, "%,.0f", paid));
        msg.setTextSize(13); msg.setTextColor(Color.parseColor("#6E6E73")); ll.addView(msg);
        ModernDialog.create(this, "Mark Settled", ll, "Settle", "Cancel", (d) -> {
            db.execSQL("UPDATE record_money SET paid = ? WHERE id = ?", new Object[]{amount, id});
            reload();
        }, null).show();
    }


    private Spinner methodSpinner(Activity act) {
        String[] methods = {"Cash", "Mobile Money", "Bank", "Item", "Other"};
        Spinner sp = new Spinner(act);
        sp.setAdapter(new ArrayAdapter<>(act, android.R.layout.simple_spinner_dropdown_item, methods));
        return sp;
    }

    private TextView methodLabel(Activity act) {
        TextView tv = new TextView(act); tv.setText("Payment / Return Method"); tv.setTextSize(12); tv.setTextColor(Color.parseColor("#6E6E73"));
        tv.setPadding(0, 0, 0, 4); return tv;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dp(20)); bg.setColor(Color.WHITE); c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(16)); c.setLayoutParams(lp);
        return c;
    }

    private Button pillButton(String text, String bg, int textColor) {
        Button b = new Button(this); b.setText(text); b.setTextColor(textColor); b.setTextSize(14); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setStateListAnimator(null); b.setElevation(0f);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(22)); g.setColor(Color.parseColor(bg)); b.setBackground(g);
        b.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        return b;
    }

    private Button miniBtn(String text, String bg, String textColor) {
        Button b = new Button(this); b.setText(text); b.setTextSize(11); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(Color.parseColor(textColor)); b.setStateListAnimator(null); b.setElevation(0f);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(18)); g.setColor(Color.parseColor(bg)); b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)); lp.setMargins(0, 0, dp(6), 0); b.setLayoutParams(lp);
        b.setPadding(dp(10), 0, dp(10), 0);
        return b;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(inputType); e.setTextSize(14);
        e.setBackground(ModernDialog.roundedInput(this)); e.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(10)); e.setLayoutParams(lp);
        return e;
    }

    private void addFromMoneyDialog() {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText personIn = field("Person (Lender)", InputType.TYPE_CLASS_TEXT);
        final EditText phoneIn = field("Phone (optional)", InputType.TYPE_CLASS_PHONE);
        final EditText amountIn = field("Amount (UGX)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText noteIn = field("Note (optional)", InputType.TYPE_CLASS_TEXT);
        final Spinner methodSpinner = methodSpinner(this);
        ll.addView(personIn); ll.addView(phoneIn); ll.addView(amountIn); ll.addView(methodLabel(this)); ll.addView(methodSpinner); ll.addView(noteIn);
        ModernDialog.create(this, "Money Taken From Others", ll, "Save", "Cancel", (d) -> {
            try {
                String p = personIn.getText().toString().trim();
                String ph = phoneIn.getText().toString().trim();
                double amt = Double.parseDouble(amountIn.getText().toString().trim());
                String note = noteIn.getText().toString().trim();
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String nowTime = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
                db.execSQL("INSERT INTO taken_from_money (date, time, person, phone, amount, returned, method, note) VALUES (?, ?, ?, ?, ?, 0, ?, ?)",
                    new Object[]{today, nowTime, p, ph, amt, methodSpinner.getSelectedItem().toString(), note});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void addFromItemDialog() {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText personIn = field("Person (Owner)", InputType.TYPE_CLASS_TEXT);
        final EditText phoneIn = field("Phone (optional)", InputType.TYPE_CLASS_PHONE);
        final EditText itemIn = field("Item", InputType.TYPE_CLASS_TEXT);
        final EditText qtyIn = field("Qty (pieces)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText noteIn = field("Note (optional)", InputType.TYPE_CLASS_TEXT);
        final Spinner methodSpinner = methodSpinner(this);
        ll.addView(personIn); ll.addView(phoneIn); ll.addView(itemIn); ll.addView(qtyIn); ll.addView(methodLabel(this)); ll.addView(methodSpinner); ll.addView(noteIn);
        ModernDialog.create(this, "Item Taken From Others", ll, "Save", "Cancel", (d) -> {
            try {
                String p = personIn.getText().toString().trim();
                String ph = phoneIn.getText().toString().trim();
                String it = itemIn.getText().toString().trim();
                double q = Double.parseDouble(qtyIn.getText().toString().trim());
                String note = noteIn.getText().toString().trim();
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String nowTime = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
                db.execSQL("INSERT INTO taken_from_items (date, time, person, phone, item, qty, returned_qty, status, method, note) VALUES (?, ?, ?, ?, ?, ?, 0, 'TAKEN', ?, ?)",
                    new Object[]{today, nowTime, p, ph, it, q, methodSpinner.getSelectedItem().toString(), note});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void fromMoneyPaymentDialog(long id, double amount, double returned) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        final EditText amtIn = field("Amount Returned", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        ll.addView(amtIn);
        ModernDialog.create(this, "Return Payment", ll, "Return", "Cancel", (d) -> {
            try {
                double add = Double.parseDouble(amtIn.getText().toString().trim());
                double newReturned = Math.min(amount, returned + add);
                db.execSQL("UPDATE taken_from_money SET returned = ? WHERE id = ?", new Object[]{newReturned, id});
                reload();
            } catch (Exception e) { Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private void fromMoneySettleDialog(long id, double amount, double returned) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        TextView msg = new TextView(this); msg.setText("Mark as fully settled?\n\nTook: " + String.format(Locale.US, "%,.0f", amount) + "\nReturned: " + String.format(Locale.US, "%,.0f", returned));
        msg.setTextSize(13); msg.setTextColor(Color.parseColor("#6E6E73")); ll.addView(msg);
        ModernDialog.create(this, "Mark Settled", ll, "Settle", "Cancel", (d) -> {
            db.execSQL("UPDATE taken_from_money SET returned = ? WHERE id = ?", new Object[]{amount, id});
            reload();
        }, null).show();
    }

    private void fromItemReturnDialog(long id, String item, double qty, double returnedSoFar) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL); ll.setPadding(dp(24), dp(12), dp(24), dp(12));
        double remaining = Math.max(0, qty - returnedSoFar);
        TextView info = new TextView(this); info.setText(item + "\nTotal: " + String.format(Locale.US, "%.0f", qty) + "  •  Already returned: " + String.format(Locale.US, "%.0f", returnedSoFar) + "\nRemaining: " + String.format(Locale.US, "%.0f", remaining));
        info.setTextSize(13); info.setTextColor(Color.parseColor("#6E6E73")); info.setPadding(0, 0, 0, dp(10)); ll.addView(info);
        final EditText qtyIn = new EditText(this); qtyIn.setHint("How many returning now?");
        qtyIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dp(14), dp(12), dp(14), dp(12)); ll.addView(qtyIn);
        final double finalRemaining = remaining;
        ModernDialog.create(this, "Return Some", ll, "Return", "Cancel", (d) -> {
            try {
                double r = Double.parseDouble(qtyIn.getText().toString().trim());
                if (r > finalRemaining) r = finalRemaining;
                if (r <= 0) { Toast.makeText(this, "Enter a positive number", Toast.LENGTH_SHORT).show(); return; }
                double newReturned = returnedSoFar + r;
                String newStatus = newReturned >= qty - 0.01 ? "RETURNED" : "PARTIAL";
                db.execSQL("UPDATE taken_from_items SET returned_qty = ?, status = ? WHERE id = ?", new Object[]{newReturned, newStatus, id});
                reload();
                Toast.makeText(this, "Returned " + String.format(Locale.US, "%.0f", r), Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
