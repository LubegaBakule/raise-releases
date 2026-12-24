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
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DebtorsActivity extends Activity {
    private SQLiteDatabase db;
    private LinearLayout listContainer;
    private TextView totalOwedText;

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
        TextView title = new TextView(this); title.setText("Debtors"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); header.addView(title);
        main.addView(header);

        totalOwedText = new TextView(this); totalOwedText.setTextSize(15); totalOwedText.setTypeface(null, Typeface.BOLD); totalOwedText.setTextColor(Color.parseColor("#D32F2F")); totalOwedText.setPadding(0, 0, 0, dpToPx(16));
        main.addView(totalOwedText);

        listContainer = new LinearLayout(this); listContainer.setOrientation(LinearLayout.VERTICAL);
        main.addView(listContainer);

        setContentView(scroll);
        loadDebtors();
    }

    @Override
    protected void onResume() { super.onResume(); loadDebtors(); }

    private void loadDebtors() {
        listContainer.removeAllViews();
        double grandTotal = 0;

        Cursor c = db.rawQuery(
            "SELECT CASE WHEN client IS NULL OR client = '' THEN 'Walk-in / Unnamed' ELSE client END as cname, " +
            "SUM(balance) as owed, SUM(paid) as paidSum, COUNT(*) as cnt " +
            "FROM sales WHERE balance > 0 AND type IN ('SALE','BACKORDER','DEBTOR') " +
            "GROUP BY LOWER(CASE WHEN client IS NULL OR client = '' THEN 'Walk-in / Unnamed' ELSE client END) " +
            "ORDER BY owed DESC", null);

        if (c.moveToFirst()) {
            do {
                final String client = c.getString(0);
                final double owed = c.getDouble(1);
                double paid = c.getDouble(2);
                int count = c.getInt(3);
                grandTotal += owed;

                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dpToPx(18), dpToPx(16), dpToPx(18), dpToPx(16));
                GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(20)); bg.setColor(Color.WHITE); card.setBackground(bg);
                card.setElevation(dpToPx(2));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.setMargins(0, 0, 0, dpToPx(12)); card.setLayoutParams(clp);

                LinearLayout topRow = new LinearLayout(this); topRow.setOrientation(LinearLayout.HORIZONTAL);
                TextView tvName = new TextView(this); tvName.setText(client); tvName.setTextSize(17); tvName.setTypeface(null, Typeface.BOLD); tvName.setTextColor(Color.parseColor("#1C1C1E"));
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                int limit = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).getInt("debtorCreditLimit", 0);
                boolean overLimit = limit > 0 && owed > limit;
                TextView tvOwed = new TextView(this); tvOwed.setText(String.format(Locale.US, "UGX %,.0f%s", owed, overLimit ? "  ⚠ over limit" : "")); tvOwed.setTextSize(16); tvOwed.setTypeface(null, Typeface.BOLD); tvOwed.setTextColor(overLimit ? Color.parseColor("#B71C1C") : Color.parseColor("#D32F2F")); tvOwed.setGravity(Gravity.END);
                topRow.addView(tvName); topRow.addView(tvOwed);
                card.addView(topRow);

                TextView sub = new TextView(this);
                sub.setText(count + " unpaid item(s)  •  Paid so far: " + String.format(Locale.US, "UGX %,.0f", paid));
                sub.setTextSize(13); sub.setTextColor(Color.parseColor("#8E8E93")); sub.setPadding(0, dpToPx(4), 0, 0);
                card.addView(sub);

                card.setOnClickListener(v -> showDebtorDetails(client, owed));
                listContainer.addView(card);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No outstanding debts. All settled!"); empty.setTextColor(Color.parseColor("#388E3C")); empty.setTextSize(15); empty.setGravity(Gravity.CENTER); empty.setPadding(0, dpToPx(24), 0, 0);
            listContainer.addView(empty);
        }
        c.close();

        totalOwedText.setText("Total Outstanding: UGX " + String.format(Locale.US, "%,.0f", grandTotal));
    }

    private void showDebtorDetails(final String client, final double owed) {
        final Dialog dialog = new Dialog(this); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dpToPx(22), dpToPx(22), dpToPx(22), dpToPx(18));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(24)); bg.setColor(Color.WHITE); root.setBackground(bg);

        TextView title = new TextView(this); title.setText(client); title.setTextSize(20); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); root.addView(title);
        TextView sub = new TextView(this); sub.setText("Outstanding: UGX " + String.format(Locale.US, "%,.0f", owed)); sub.setTextSize(15); sub.setTypeface(null, Typeface.BOLD); sub.setTextColor(Color.parseColor("#D32F2F")); sub.setPadding(0, dpToPx(6), 0, dpToPx(12)); root.addView(sub);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(180)));

        Cursor c = db.rawQuery("SELECT id, receipt_no, date, item, sell, paid, balance FROM sales WHERE LOWER(client) = LOWER(?) AND balance > 0 ORDER BY id DESC", new String[]{client});
        if (c.moveToFirst()) {
            do {
                final long rowSaleId = c.getLong(0);
                String date = c.getString(2); String item = c.getString(3);
                double sell = c.getDouble(4); double paid = c.getDouble(5); double bal = c.getDouble(6);
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.VERTICAL); row.setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8));
                GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dpToPx(10)); rbg.setColor(Color.parseColor("#F7F7FA")); row.setBackground(rbg);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, 0, 0, dpToPx(6)); row.setLayoutParams(rlp);

                TextView t1 = new TextView(this); t1.setText(item + "  •  " + date); t1.setTextSize(13); t1.setTextColor(Color.parseColor("#1C1C1E")); row.addView(t1);
                TextView t2 = new TextView(this); t2.setText(String.format(Locale.US, "Total %,.0f  |  Paid %,.0f  |  Bal %,.0f", sell, paid, bal)); t2.setTextSize(12); t2.setTextColor(Color.parseColor("#D32F2F")); row.addView(t2);
                row.setOnClickListener(vv -> recordPaymentForSale(rowSaleId, client, bal));
                        list.addView(row);
            } while (c.moveToNext());
        } else {
            TextView empty = new TextView(this); empty.setText("No unpaid items."); empty.setTextColor(Color.parseColor("#8E8E93")); list.addView(empty);
        }
        c.close();

        final EditText payIn = new EditText(this); payIn.setHint("Amount received now (UGX)"); payIn.setTextSize(15);
        payIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        GradientDrawable inBg = new GradientDrawable(); inBg.setCornerRadius(dpToPx(14)); inBg.setColor(Color.parseColor("#F5F5F7")); payIn.setBackground(inBg);
        payIn.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(0, dpToPx(10), 0, dpToPx(10)); payIn.setLayoutParams(plp);
        root.addView(payIn);

        LinearLayout btnRow = new LinearLayout(this); btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button payBtn = new Button(this); payBtn.setText("Record Payment"); payBtn.setTextColor(Color.WHITE); payBtn.setAllCaps(false); payBtn.setTypeface(null, Typeface.BOLD);
        payBtn.setStateListAnimator(null); payBtn.setElevation(0f);
        GradientDrawable ps = new GradientDrawable(); ps.setCornerRadius(dpToPx(22)); ps.setColor(Color.parseColor("#388E3C")); payBtn.setBackground(ps);
        payBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dpToPx(46), 1f));
        payBtn.setOnClickListener(v -> {
            String val = payIn.getText().toString().trim();
            if (val.isEmpty()) { Toast.makeText(this, "Enter amount", Toast.LENGTH_SHORT).show(); return; }
            try {
                double amount = Double.parseDouble(val);
                askPinForPayment(() -> { recordPayment(client, amount); loadDebtors(); dialog.dismiss(); });
                Toast.makeText(this, "Payment recorded", Toast.LENGTH_SHORT).show();
                loadDebtors();
                dialog.dismiss();
            } catch (Exception e) { Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show(); }
        });
        btnRow.addView(payBtn);

        Button closeBtn = new Button(this); closeBtn.setText("Close"); closeBtn.setTextColor(Color.parseColor("#1C1C1E")); closeBtn.setAllCaps(false);
        closeBtn.setStateListAnimator(null); closeBtn.setElevation(0f);
        GradientDrawable cs = new GradientDrawable(); cs.setCornerRadius(dpToPx(22)); cs.setColor(Color.parseColor("#F2F2F7")); closeBtn.setBackground(cs);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dpToPx(46), 1f); clp.setMargins(dpToPx(10), 0, 0, 0); closeBtn.setLayoutParams(clp);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(closeBtn);

        Button printDebt = new Button(this); printDebt.setText("Print Debt Receipt"); printDebt.setTextColor(Color.WHITE); printDebt.setAllCaps(false); printDebt.setTypeface(null, Typeface.BOLD); printDebt.setStateListAnimator(null); printDebt.setElevation(0f);
        GradientDrawable pdBg = new GradientDrawable(); pdBg.setCornerRadius(dpToPx(22)); pdBg.setColor(Color.parseColor("#1976D2")); printDebt.setBackground(pdBg);
        LinearLayout.LayoutParams pdlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(46)); pdlp.setMargins(0, dpToPx(10), 0, 0); printDebt.setLayoutParams(pdlp);
        printDebt.setOnClickListener(v -> printDebtReceipt(client));
        root.addView(printDebt);

        root.addView(btnRow);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void recordPayment(String client, double amount) {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        db.execSQL("INSERT INTO debt_payments (client, date, amount, note) VALUES (?, ?, ?, 'Payment')", new Object[]{client, today, amount}); CloudSync.upload(this);

        double remaining = amount;
        Cursor c = db.rawQuery("SELECT id, balance, paid FROM sales WHERE LOWER(client) = LOWER(?) AND balance > 0 ORDER BY id ASC", new String[]{client});
        while (c.moveToNext() && remaining > 0) {
            long id = c.getLong(0); double bal = c.getDouble(1); double paid = c.getDouble(2);
            double apply = Math.min(bal, remaining);
            double newBal = bal - apply;
            double newPaid = paid + apply;
            db.execSQL("UPDATE sales SET balance = ?, paid = ? WHERE id = ?", new Object[]{newBal, newPaid, id});
            remaining -= apply;
        }
        c.close();
    }


    private void printDebtReceipt(final String client) {
        try {
            android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
            android.graphics.Paint bold = new android.graphics.Paint(); bold.setColor(Color.BLACK); bold.setTextSize(13); bold.setFakeBoldText(true); bold.setAntiAlias(true);
            android.graphics.Paint normal = new android.graphics.Paint(); normal.setColor(Color.BLACK); normal.setTextSize(10); normal.setAntiAlias(true);
            android.graphics.Paint small = new android.graphics.Paint(); small.setColor(Color.DKGRAY); small.setTextSize(9); small.setAntiAlias(true);
            android.graphics.Paint right = new android.graphics.Paint(); right.setColor(Color.BLACK); right.setTextSize(10); right.setTextAlign(android.graphics.Paint.Align.RIGHT); right.setAntiAlias(true);
            android.graphics.Paint dashed = new android.graphics.Paint(); dashed.setColor(Color.LTGRAY); dashed.setStrokeWidth(1);

            // Count rows
            Cursor counter = db.rawQuery("SELECT COUNT(*) FROM sales WHERE LOWER(client) = LOWER(?) AND balance > 0", new String[]{client});
            int rows = 0; if (counter.moveToFirst()) rows = counter.getInt(0); counter.close();
            int pageH = 320 + (rows * 30) + 120;

            android.graphics.pdf.PdfDocument.PageInfo pi = new android.graphics.pdf.PdfDocument.PageInfo.Builder(300, pageH, 1).create();
            android.graphics.pdf.PdfDocument.Page page = doc.startPage(pi);
            android.graphics.Canvas canvas = page.getCanvas();
            canvas.drawColor(Color.WHITE);

            int MARGIN = 16; int y = 24;
            canvas.drawText("BK TIMOTHY KITCHENWARE", MARGIN, y, bold); y += 15;
            canvas.drawText("0702830949, 0782250844", MARGIN, y, small); y += 12;
            canvas.drawText("Nyumba Kubwa, XP113/114", MARGIN, y, small); y += 18;
            canvas.drawLine(MARGIN, y, 300 - MARGIN, y, dashed); y += 16;

            canvas.drawText("DEBT STATEMENT", MARGIN, y, bold); y += 14;
            canvas.drawText("Client: " + client, MARGIN, y, normal); y += 14;
            canvas.drawText("Date: " + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()), MARGIN, y, normal); y += 18;
            canvas.drawLine(MARGIN, y, 300 - MARGIN, y, dashed); y += 16;

            canvas.drawText("ITEM", MARGIN, y, small);
            canvas.drawText("BALANCE", 300 - MARGIN, y, right);
            y += 14;
            canvas.drawLine(MARGIN, y, 300 - MARGIN, y, dashed); y += 16;

            double totalOwed = 0;
            Cursor c = db.rawQuery("SELECT item, date, sell, paid, balance FROM sales WHERE LOWER(client) = LOWER(?) AND balance > 0 ORDER BY id ASC", new String[]{client});
            while (c.moveToNext()) {
                String item = c.getString(0);
                String d = c.getString(1);
                double sell = c.getDouble(2);
                double paid = c.getDouble(3);
                double bal = c.getDouble(4);
                totalOwed += bal;
                String line1 = String.format(Locale.US, "%s  (%s)", item, d);
                String line2 = String.format(Locale.US, "  Total %,.0f  Paid %,.0f  Bal %,.0f", sell, paid, bal);
                canvas.drawText(line1, MARGIN, y, normal);
                canvas.drawText(String.format(Locale.US, "%,.0f", bal), 300 - MARGIN, y, right);
                y += 14;
                canvas.drawText(line2, MARGIN, y, small); y += 16;
            }
            c.close();

            canvas.drawLine(MARGIN, y, 300 - MARGIN, y, dashed); y += 20;
            android.graphics.Paint totalPaint = new android.graphics.Paint(); totalPaint.setColor(Color.BLACK); totalPaint.setTextSize(14); totalPaint.setFakeBoldText(true); totalPaint.setTextAlign(android.graphics.Paint.Align.RIGHT); totalPaint.setAntiAlias(true);
            canvas.drawText("TOTAL OUTSTANDING: UGX " + String.format(Locale.US, "%,.0f", totalOwed), 300 - MARGIN, y, totalPaint);
            y += 20;
            canvas.drawText("Signature: ____________________", MARGIN, y, small);
            doc.finishPage(page);

            java.io.File dir = new java.io.File(getCacheDir(), "receipts"); if (!dir.exists()) dir.mkdirs();
            java.io.File f = new java.io.File(dir, "debt_" + client.replaceAll("[^a-zA-Z0-9]", "_") + "_" + System.currentTimeMillis() + ".pdf");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            doc.writeTo(fos); fos.close(); doc.close();

            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", f);
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("application/pdf"); share.putExtra(android.content.Intent.EXTRA_STREAM, uri);
            share.setClipData(android.content.ClipData.newRawUri("debt_receipt", uri));
            share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(android.content.Intent.createChooser(share, "Share Debt Receipt PDF via..."));
        } catch (Exception e) {
            Toast.makeText(this, "Print error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }



    private void askPinForPayment(Runnable onOk) {
        PinPrompt.ask(this, onOk);
    }


    private void recordPaymentForSale(long saleId, String client, double bal) {
        final EditText amtIn = new EditText(this);
        amtIn.setHint("Amount (UGX)");
        amtIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        new android.app.AlertDialog.Builder(this).setTitle("Pay this sale: " + client)
            .setView(amtIn)
            .setPositiveButton("Record", (d, w) -> {
                try {
                    double amt = Double.parseDouble(amtIn.getText().toString().trim());
                    if (amt > bal) amt = bal;
                    Toast.makeText(this, "Looking up id=" + saleId, Toast.LENGTH_LONG).show();
                    Cursor c = db.rawQuery("SELECT paid, balance FROM sales WHERE id = ?", new String[]{String.valueOf(saleId)});
                    double curPaid = 0, curBal = 0;
                    if (c.moveToFirst()) { curPaid = c.getDouble(0); curBal = c.getDouble(1); }
                    else Toast.makeText(this, "Row not found (id=" + saleId + ")", Toast.LENGTH_LONG).show();
                    c.close();
                    double newBal = Math.max(0, curBal - amt);
                    db.execSQL("UPDATE sales SET paid = ?, balance = ? WHERE id = ?", new Object[]{curPaid + amt, newBal, saleId});
                    Cursor __v = db.rawQuery("SELECT changes()", null);
                    int __ch = 0; if (__v.moveToFirst()) __ch = __v.getInt(0); __v.close();
                    Toast.makeText(this, "changes=" + __ch + " newBal=" + newBal, Toast.LENGTH_LONG).show();
                    db.execSQL("INSERT INTO debt_payments (client, date, amount, note) VALUES (?, ?, ?, 'Sale payment')",
                        new Object[]{client, new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()), amt});
                    Toast.makeText(this, "Payment recorded", Toast.LENGTH_SHORT).show();
                    loadDebtors();
                } catch (Exception e) { Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show(); }
            })
            .setNegativeButton("Cancel", null).show();
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
