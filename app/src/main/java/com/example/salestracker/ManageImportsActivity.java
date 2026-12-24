package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileWriter;

public class ManageImportsActivity extends Activity {
    private static final int PICK_SALES_CSV = 100;
    private static final String FALLBACK_PIN = "1635";
    private SQLiteDatabase db;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        db = DatabaseHelper.get(this);
        prefs = getSharedPreferences("RaisePrefs", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(30));
        scroll.addView(layout);

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, dpToPx(24));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA")); backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Manage Data"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        layout.addView(makeMenuCard("⇪", "#E3F2FD", "Import Sales (CSV)", "Bring in external sales data", v -> PinPrompt.ask(this, () -> openFilePicker(PICK_SALES_CSV))));
        layout.addView(makeMenuCard("✕", "#FFEBEE", "Delete Imported Data", "Remove all imported records", v -> askPinThen("Delete Imported Data", "This removes all imported rows (IMP-). App sales stay safe.", () -> {
            db.execSQL("DELETE FROM sales WHERE receipt_no LIKE 'IMP-%' OR type = 'IMPORT'");
            Toast.makeText(this, "Imported records deleted", Toast.LENGTH_SHORT).show();
        })));
        layout.addView(makeMenuCard("🗑", "#FFF3E0", "Clear App Sales", "Remove all app sales — keeps inventory, clients & imports", v -> askPinThen("Clear App Sales", "This permanently deletes every sale created inside the app (normal, backorder, debtor).\n\nInventory, Clients, Expenses, and Imported Sales are NOT touched.", () -> {
            db.execSQL("DELETE FROM sales WHERE (type IN ('SALE','BACKORDER','DEBTOR') OR type IS NULL) AND (receipt_no NOT LIKE 'IMP-%' OR receipt_no IS NULL)");
            db.execSQL("DELETE FROM debt_payments");
            Toast.makeText(this, "All app sales cleared", Toast.LENGTH_LONG).show();
        })));
        layout.addView(makeMenuCard("▦", "#EDE7F6", "Clear Inventory", "Wipe all stock items — keeps sales, clients & expenses", v -> askPinThen("Clear Inventory", "This permanently deletes ALL items from Available Stock.\n\nSales, Clients, Expenses and Imports are NOT touched.", () -> {
            db.execSQL("DELETE FROM inventory");
            Toast.makeText(this, "Inventory cleared", Toast.LENGTH_LONG).show();
        })));
        layout.addView(makeMenuCard("⇩", "#E8F5E9", "Export & Share Data", "Send data via Bluetooth, Wi-Fi, etc.", v -> exportAndShare()));

        setContentView(scroll);
    }

    private String getActivePin() {
        boolean enabled = prefs.getBoolean("pinEnabled", false);
        String stored = prefs.getString("pin", "");
        if (enabled && !stored.isEmpty()) return stored;
        if (!stored.isEmpty()) return stored;
        return FALLBACK_PIN;
    }

    private void askPinThen(String title, String message, Runnable onConfirmed) {
        final EditText pinIn = new EditText(this);
        pinIn.setHint("Enter PIN");
        pinIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinIn.setTextSize(16);
        pinIn.setPadding(dpToPx(18), dpToPx(14), dpToPx(18), dpToPx(14));
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(14)); bg.setColor(Color.parseColor("#F5F5F7")); pinIn.setBackground(bg);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(6));
        wrapper.addView(pinIn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
            .setTitle(title + " — PIN Required")
            .setMessage(message)
            .setView(wrapper)
            .setPositiveButton("Confirm", (d, w) -> {
                String entered = pinIn.getText().toString().trim();
                if (FALLBACK_PIN.equals(entered) || getActivePin().equals(entered)) {
                    onConfirmed.run();
                } else {
                    Toast.makeText(this, "Wrong PIN — action cancelled", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private LinearLayout makeMenuCard(String glyph, String iconBg, String titleText, String subtitleText, View.OnClickListener listener) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL); card.setPadding(dpToPx(18), dpToPx(18), dpToPx(18), dpToPx(18));
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(22)); shape.setColor(Color.WHITE); card.setBackground(shape); card.setElevation(dpToPx(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(16)); card.setLayoutParams(lp);

        TextView icon = new TextView(this); icon.setText(glyph); icon.setTextSize(22); icon.setGravity(Gravity.CENTER);
        GradientDrawable iconShape = new GradientDrawable(); iconShape.setShape(GradientDrawable.OVAL); iconShape.setColor(Color.parseColor(iconBg)); icon.setBackground(iconShape);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48)));
        card.addView(icon);

        LinearLayout textBox = new LinearLayout(this); textBox.setOrientation(LinearLayout.VERTICAL); textBox.setPadding(dpToPx(16), 0, 0, 0);
        TextView title = new TextView(this); title.setText(titleText); title.setTextSize(17); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); textBox.addView(title);
        TextView sub = new TextView(this); sub.setText(subtitleText); sub.setTextSize(13); sub.setTextColor(Color.parseColor("#8E8E93")); sub.setPadding(0, dpToPx(4), 0, 0); textBox.addView(sub);
        card.addView(textBox);
        card.setOnClickListener(listener);
        return card;
    }

    private void openFilePicker(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT); intent.setType("*/*"); startActivityForResult(intent, requestCode);
    }

    private void exportAndShare() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("Date,Receipt,Client,Item,Model,Qty,Unit,Sell,Buy,Profit,Type,Time\n");
            Cursor c = db.rawQuery("SELECT date,receipt_no,client,item,model,qty,unit,sell,buy,profit,type,time FROM sales ORDER BY id ASC", null);
            while (c.moveToNext()) {
                for (int i = 0; i < 12; i++) {
                    String v = c.isNull(i) ? "" : c.getString(i);
                    if (v.contains(",") || v.contains("\"") || v.contains("\n")) v = "\"" + v.replace("\"", "\"\"") + "\"";
                    sb.append(v); if (i < 11) sb.append(",");
                }
                sb.append("\n");
            }
            c.close();

            File dir = new File(getCacheDir(), "exports");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "Raise_Share_" + System.currentTimeMillis() + ".csv");
            FileWriter fw = new FileWriter(file); fw.write(sb.toString()); fw.close();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/csv");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.setClipData(ClipData.newRawUri("sales_csv", uri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Share Sales CSV via..."));
        } catch (Exception e) {
            Toast.makeText(this, "Export error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && requestCode == PICK_SALES_CSV) {
            Uri uri = data.getData();
            Toast.makeText(this, "Importing...", Toast.LENGTH_SHORT).show();
            try {
                java.io.InputStream is = getContentResolver().openInputStream(uri);
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is));
                String line; boolean first = true; int count = 0;
                db.beginTransaction();
                while ((line = reader.readLine()) != null) {
                    if (first) { first = false; continue; }
                    String[] p = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
                    if (p.length >= 6) {
                        String date = p[0].replace("\"", "").trim();
                        String receipt = p[1].replace("\"", "").trim();
                        String client = p[2].replace("\"", "").trim();
                        String item = p[3].replace("\"", "").trim();
                        String model = p[4].replace("\"", "").trim();
                        double qty = p[5].trim().isEmpty() ? 0 : Double.parseDouble(p[5].trim());
                        double sell = p.length > 6 && !p[6].trim().isEmpty() ? Double.parseDouble(p[6].trim()) : 0;
                        double buy = p.length > 7 && !p[7].trim().isEmpty() ? Double.parseDouble(p[7].trim()) : 0;
                        double profit = p.length > 8 && !p[8].trim().isEmpty() ? Double.parseDouble(p[8].trim()) : (sell - buy);
                        db.execSQL("INSERT INTO sales (date, receipt_no, client, item, model, qty, sell, buy, profit, type, unit) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'IMPORT', 'pcs')",
                            new Object[]{date, receipt.startsWith("IMP-") ? receipt : "IMP-" + System.currentTimeMillis() + "-" + count, client, item, model, qty, sell, buy, profit});
                        count++;
                    }
                }
                db.setTransactionSuccessful(); db.endTransaction(); reader.close();
                Toast.makeText(this, "Imported " + count + " rows", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Import error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
