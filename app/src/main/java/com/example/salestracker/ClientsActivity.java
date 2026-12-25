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
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import java.util.Locale;

public class ClientsActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout listContainer;
    private EditText searchInput, nameInput, phoneInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        db = DatabaseHelper.get(this);

        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL); main.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(30));
        scroll.addView(main);

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(0, 0, 0, dpToPx(20));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        header.addView(backBtn);
        TextView title = new TextView(this); title.setText("Clients"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        searchInput = new EditText(this); searchInput.setHint("Search clients..."); searchInput.setTextSize(15); searchInput.setSingleLine(true);
        GradientDrawable searchShape = new GradientDrawable(); searchShape.setCornerRadius(dpToPx(24)); searchShape.setColor(Color.WHITE); searchInput.setBackground(searchShape);
        searchInput.setPadding(dpToPx(20), dpToPx(16), dpToPx(20), dpToPx(16));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); sLp.setMargins(0, 0, 0, dpToPx(14)); searchInput.setLayoutParams(sLp);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadClients(s.toString().trim()); }
        });
        main.addView(searchInput);

        LinearLayout formCard = new LinearLayout(this); formCard.setOrientation(LinearLayout.VERTICAL); formCard.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18));
        GradientDrawable formBg = new GradientDrawable(); formBg.setCornerRadius(dpToPx(22)); formBg.setColor(Color.WHITE); formCard.setBackground(formBg); formCard.setElevation(dpToPx(2));
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); fLp.setMargins(0, 0, 0, dpToPx(20)); formCard.setLayoutParams(fLp);

        nameInput = createModernInput("Client Name"); formCard.addView(nameInput);
        phoneInput = createModernInput("Phone Number"); phoneInput.setInputType(android.text.InputType.TYPE_CLASS_PHONE); formCard.addView(phoneInput);

        Button createBtn = new Button(this); createBtn.setText("+  Create Client"); createBtn.setTextColor(Color.WHITE); createBtn.setTextSize(15); createBtn.setAllCaps(false); createBtn.setTypeface(null, Typeface.BOLD);
        createBtn.setStateListAnimator(null); createBtn.setElevation(0f);
        GradientDrawable btnShape = new GradientDrawable(); btnShape.setCornerRadius(dpToPx(26)); btnShape.setColor(Color.parseColor("#1976D2")); createBtn.setBackground(btnShape);
        createBtn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50)));
        createBtn.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String phone = phoneInput.getText().toString().trim();
            if (name.isEmpty()) { Toast.makeText(this, "Enter client name", Toast.LENGTH_SHORT).show(); return; }
            db.execSQL("INSERT OR REPLACE INTO clients (name, phone) VALUES (?, ?)", new Object[]{name, phone}); CloudSync.upload(this);
            nameInput.setText(""); phoneInput.setText("");
            loadClients(searchInput.getText().toString().trim());
            Toast.makeText(this, "Client saved", Toast.LENGTH_SHORT).show();
        });
        formCard.addView(createBtn);
        main.addView(formCard);

        listContainer = new LinearLayout(this); listContainer.setOrientation(LinearLayout.VERTICAL);
        main.addView(listContainer);

        loadClients("");
        setContentView(scroll);
    }

    private EditText createModernInput(String hint) {
        EditText input = new EditText(this); input.setHint(hint); input.setTextSize(15);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(16)); shape.setColor(Color.parseColor("#F5F5F7")); input.setBackground(shape);
        input.setPadding(dpToPx(18), dpToPx(14), dpToPx(18), dpToPx(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMargins(0, 0, 0, dpToPx(12)); input.setLayoutParams(lp);
        return input;
    }

    private void loadClients(String query) {
        listContainer.removeAllViews();
        String sql = "SELECT name, phone FROM clients";
        String[] args = null;
        if (!query.isEmpty()) { sql += " WHERE name LIKE ? OR phone LIKE ?"; args = new String[]{"%" + query + "%", "%" + query + "%"}; }
        sql += " ORDER BY name ASC";
        Cursor c = db.rawQuery(sql, args);
        if (c.moveToFirst()) {
            do {
                final String name = c.getString(0);
                final String phone = c.getString(1) == null ? "" : c.getString(1);

                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
                GradientDrawable cardBg = new GradientDrawable(); cardBg.setCornerRadius(dpToPx(20)); cardBg.setColor(Color.WHITE); card.setBackground(cardBg);
                card.setElevation(dpToPx(2));
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); cLp.setMargins(0, 0, 0, dpToPx(12)); card.setLayoutParams(cLp);

                TextView avatar = new TextView(this); avatar.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
                avatar.setTextSize(18); avatar.setTypeface(null, Typeface.BOLD); avatar.setTextColor(Color.parseColor("#1976D2")); avatar.setGravity(Gravity.CENTER);
                GradientDrawable avBg = new GradientDrawable(); avBg.setShape(GradientDrawable.OVAL); avBg.setColor(Color.parseColor("#E3F2FD")); avatar.setBackground(avBg);
                avatar.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
                card.addView(avatar);

                LinearLayout textBox = new LinearLayout(this); textBox.setOrientation(LinearLayout.VERTICAL); textBox.setPadding(dpToPx(14), 0, 0, 0);
                LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                textBox.setLayoutParams(tbLp);
                TextView tvName = new TextView(this); tvName.setText(name); tvName.setTextSize(17); tvName.setTypeface(null, Typeface.BOLD); tvName.setTextColor(Color.parseColor("#1C1C1E")); textBox.addView(tvName);
                TextView tvPhone = new TextView(this); tvPhone.setText(phone.isEmpty() ? "No phone" : phone); tvPhone.setTextSize(14); tvPhone.setTextColor(Color.parseColor("#8E8E93")); tvPhone.setPadding(0, dpToPx(2), 0, 0); textBox.addView(tvPhone);
                // Credit stats
                String statLine = getCreditStats(name);
                if (!statLine.isEmpty()) {
                    TextView st = new TextView(this); st.setText(statLine); st.setTextSize(11); st.setTextColor(Color.parseColor("#1976D2")); st.setPadding(0, dpToPx(2), 0, 0); textBox.addView(st);
                }
                card.addView(textBox);

                TextView arrow = new TextView(this); arrow.setText("›"); arrow.setTextSize(24); arrow.setTextColor(Color.parseColor("#C7C7CC")); card.addView(arrow);

                card.setOnClickListener(v -> showClientReceipts(name, phone));

                card.setOnLongClickListener(v -> {
                    new android.app.AlertDialog.Builder(this).setTitle("Delete client?").setMessage(name)
                        .setPositiveButton("Delete", (d, w) -> { db.execSQL("DELETE FROM clients WHERE name = ?", new Object[]{name}); loadClients(searchInput.getText().toString().trim()); })
                        .setNegativeButton("Cancel", null).show();
                    return true;
                });

                listContainer.addView(card);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No clients found."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dpToPx(16), 0, 0); empty.setGravity(Gravity.CENTER); listContainer.addView(empty);
        }
        c.close();
    }

    private void showClientReceipts(final String clientName, final String phone) {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(22), dpToPx(22), dpToPx(22), dpToPx(18));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(24)); bg.setColor(Color.WHITE); root.setBackground(bg);

        TextView title = new TextView(this); title.setText(clientName + " — Receipts"); title.setTextSize(19); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);
        if (!phone.isEmpty()) { TextView ph = new TextView(this); ph.setText(phone); ph.setTextSize(13); ph.setTextColor(Color.parseColor("#8E8E93")); ph.setPadding(0, dpToPx(4), 0, dpToPx(10)); root.addView(ph); }

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(320)));

        double total = 0, owed = 0;
        Cursor c = db.rawQuery("SELECT receipt_no, date, SUM(sell), SUM(balance) FROM sales WHERE LOWER(client) = LOWER(?) AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' GROUP BY receipt_no ORDER BY MAX(id) DESC", new String[]{clientName});
        if (c.moveToFirst()) {
            do {
                String rNo = c.getString(0); String date = c.getString(1); double amt = c.getDouble(2); double bal = c.getDouble(3);
                total += amt; owed += bal;
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
                GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dpToPx(12)); rbg.setColor(Color.parseColor("#F7F7FA")); row.setBackground(rbg);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); rlp.setMargins(0, 0, 0, dpToPx(8)); row.setLayoutParams(rlp);

                TextView top = new TextView(this); top.setText(rNo + "   •   " + date); top.setTextSize(13); top.setTextColor(Color.parseColor("#8E8E93")); row.addView(top);
                TextView bottom = new TextView(this); bottom.setText(String.format(Locale.US, "Total: UGX %,.0f", amt) + (bal > 0 ? String.format(Locale.US, "   |   Balance: UGX %,.0f", bal) : "   •   Paid"));
                bottom.setTextSize(14); bottom.setTypeface(null, Typeface.BOLD); bottom.setTextColor(bal > 0 ? Color.parseColor("#D32F2F") : Color.parseColor("#388E3C")); row.addView(bottom);

                list.addView(row);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No receipts for this client yet."); empty.setTextColor(Color.parseColor("#8E8E93")); empty.setPadding(0, dpToPx(10), 0, dpToPx(10)); list.addView(empty);
        }
        c.close();

        double totalSpent = 0;
        Cursor cspent = db.rawQuery("SELECT SUM(sell) FROM sales WHERE LOWER(client)=LOWER(?)", new String[]{clientName});
        if (cspent.moveToFirst()) totalSpent = cspent.getDouble(0); cspent.close();

        TextView statsTv = new TextView(this);
        statsTv.setText(String.format(Locale.US, "Lifetime Sales: UGX %,.0f   |   Owed: UGX %,.0f", totalSpent, owed));
        statsTv.setTextSize(14); statsTv.setTextColor(Color.parseColor("#1976D2")); statsTv.setPadding(0, dpToPx(8), 0, dpToPx(8));
        root.addView(statsTv);

        TextView sum = new TextView(this); sum.setText(String.format(Locale.US, "Total: UGX %,.0f   |   Owed: UGX %,.0f", total, owed));
        sum.setTextSize(15); sum.setTypeface(null, Typeface.BOLD); sum.setTextColor(owed > 0 ? Color.parseColor("#D32F2F") : Color.parseColor("#388E3C")); sum.setPadding(0, dpToPx(10), 0, dpToPx(10));
        root.addView(sum);

        Button close = new Button(this); close.setText("Close"); close.setTextColor(Color.WHITE); close.setAllCaps(false); close.setTypeface(null, Typeface.BOLD); close.setStateListAnimator(null); close.setElevation(0f);
        GradientDrawable cs = new GradientDrawable(); cs.setCornerRadius(dpToPx(22)); cs.setColor(Color.parseColor("#1976D2")); close.setBackground(cs);
        close.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(46)));
        close.setOnClickListener(v -> dialog.dismiss());
        root.addView(close);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) { dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT); }
        dialog.show();
    }

    private String getCreditStats(String clientName) {
        double owed = 0, total = 0; int count = 0, lateCount = 0;
        Cursor c = db.rawQuery("SELECT receipt_no, date, SUM(sell), SUM(balance) FROM sales WHERE LOWER(client)=LOWER(?) GROUP BY receipt_no", new String[]{clientName});
        if (c.moveToFirst()) {
            do {
                count++;
                total += c.getDouble(2);
                double bal = c.getDouble(3);
                owed += bal;
            } while (c.moveToNext());
        }
        c.close();
        if (count == 0) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(count).append(" order").append(count > 1 ? "s" : "");
        if (owed > 0.01) sb.append(String.format(Locale.US, "  •  Owed %,.0f", owed));
        else sb.append("  •  Cleared");
        return sb.toString();
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
