package com.example.salestracker;

import android.app.Activity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class RecordHistoryActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout box;
    private TextView countTv;
    private EditText search;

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
        TextView title = new TextView(this); title.setText("Previous Records"); title.setTextSize(22); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dp(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        search = new EditText(this); search.setHint("🔍 Search records..."); search.setTextSize(14);
        search.setSingleLine(true);
        GradientDrawable sBg = new GradientDrawable(); sBg.setCornerRadius(dp(22)); sBg.setColor(Color.WHITE);
        search.setBackground(sBg); search.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(0, 0, 0, dp(14)); search.setLayoutParams(sLp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { reload(); }
        });
        main.addView(search);


        countTv = new TextView(this); countTv.setTextSize(13); countTv.setTextColor(Color.parseColor("#8E8E93"));
        countTv.setPadding(0, 0, 0, dp(12)); main.addView(countTv);

        ScrollView sc = new ScrollView(this); box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable(); cardBg.setCornerRadius(dp(20)); cardBg.setColor(Color.WHITE);
        box.setBackground(cardBg); box.setPadding(dp(12), dp(12), dp(12), dp(12));
        sc.addView(box); main.addView(sc);
        setContentView(main);
        reload();
    }

    private void reload() {
        box.removeAllViews();
        int count = 0;
        String q = search.getText().toString().trim().toLowerCase();

        // History = settled loans + fully returned items
        Cursor c = db.rawQuery("SELECT date, time, person, amount, paid, method, note FROM record_money WHERE paid >= amount - 0.01 ORDER BY id DESC", null);
        if (c.moveToFirst()) {
            do {
                count++;
                String date = c.isNull(0) ? "" : c.getString(0);
                String time = c.isNull(1) ? "" : c.getString(1);
                String person = c.isNull(2) ? "" : c.getString(2);
                double amount = c.getDouble(3);
                double paid = c.getDouble(4);
                String method = c.isNull(5) ? "Cash" : c.getString(5);
                String note = c.isNull(6) ? "" : c.getString(6);
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || note.toLowerCase().contains(q) || method.toLowerCase().contains(q) || date.toLowerCase().contains(q))) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || note.toLowerCase().contains(q) || method.toLowerCase().contains(q) || date.toLowerCase().contains(q))) continue;
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                TextView t1 = new TextView(this); t1.setText("Loan → " + person + "  •  " + date + " " + time);
                t1.setTextSize(13); t1.setTypeface(null, Typeface.BOLD); t1.setTextColor(Color.parseColor("#1C1C1E")); row.addView(t1);
                TextView t2 = new TextView(this); t2.setText(String.format(Locale.US, "Amount %,.0f  •  Paid %,.0f  •  Method: %s", amount, paid, method));
                t2.setTextSize(12); t2.setTextColor(Color.parseColor("#6E6E73")); row.addView(t2);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#8E8E93")); row.addView(nt); }
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                box.addView(row);
            } while (c.moveToNext());
        }
        c.close();

        Cursor ci = db.rawQuery("SELECT date, time, person, item, qty, returned_qty, method, note FROM record_items WHERE returned_qty >= qty - 0.01 ORDER BY id DESC", null);
        if (ci.moveToFirst()) {
            do {
                count++;
                String date = ci.isNull(0) ? "" : ci.getString(0);
                String time = ci.isNull(1) ? "" : ci.getString(1);
                String person = ci.isNull(2) ? "" : ci.getString(2);
                String item = ci.isNull(3) ? "" : ci.getString(3);
                double qty = ci.getDouble(4);
                double returned = ci.getDouble(5);
                String method = ci.isNull(6) ? "Cash" : ci.getString(6);
                String note = ci.isNull(7) ? "" : ci.getString(7);
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || item.toLowerCase().contains(q) || note.toLowerCase().contains(q) || method.toLowerCase().contains(q) || date.toLowerCase().contains(q))) continue;
                if (!q.isEmpty() && !(person.toLowerCase().contains(q) || item.toLowerCase().contains(q) || note.toLowerCase().contains(q) || method.toLowerCase().contains(q) || date.toLowerCase().contains(q))) continue;
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(0, dp(10), 0, dp(10));
                TextView t1 = new TextView(this); t1.setText("Item → " + String.format(Locale.US, "%.0f × %s", qty, item) + "  •  " + person + "  •  " + date + " " + time);
                t1.setTextSize(13); t1.setTypeface(null, Typeface.BOLD); t1.setTextColor(Color.parseColor("#1C1C1E")); row.addView(t1);
                TextView t2 = new TextView(this); t2.setText(String.format(Locale.US, "Returned %.0f/%.0f  •  Method: %s", returned, qty, method));
                t2.setTextSize(12); t2.setTextColor(Color.parseColor("#6E6E73")); row.addView(t2);
                if (!note.isEmpty()) { TextView nt = new TextView(this); nt.setText("Note: " + note); nt.setTextSize(12); nt.setTextColor(Color.parseColor("#8E8E93")); row.addView(nt); }
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE")); row.addView(line);
                box.addView(row);
            } while (ci.moveToNext());
        }
        ci.close();

        if (count == 0) {
            TextView empty = new TextView(this); empty.setText(q.isEmpty() ? "No previous records yet." : "No results."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(10), dp(24), dp(10), dp(24)); box.addView(empty);
        }
        countTv.setText(count + " completed record(s)");
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
