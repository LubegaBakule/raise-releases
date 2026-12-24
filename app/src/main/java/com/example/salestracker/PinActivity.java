package com.example.salestracker;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import com.google.firebase.auth.FirebaseAuth;

public class PinActivity extends Activity {
    private SharedPreferences prefs;
    private TextView statusText, thresholdStatus, topSellerStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow(); window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.parseColor("#F5F5F7")); window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#F5F5F7"));
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(dpToPx(20), dpToPx(60), dpToPx(20), dpToPx(30));
        scroll.addView(layout);

        LinearLayout headerLayout = new LinearLayout(this); headerLayout.setOrientation(LinearLayout.HORIZONTAL); headerLayout.setGravity(Gravity.CENTER_VERTICAL); headerLayout.setPadding(0, 0, 0, dpToPx(24));
        TextView backBtn = new TextView(this); backBtn.setText("←"); backBtn.setTextSize(24); backBtn.setTextColor(Color.parseColor("#333333")); backBtn.setGravity(Gravity.CENTER);
        GradientDrawable backShape = new GradientDrawable(); backShape.setShape(GradientDrawable.OVAL); backShape.setColor(Color.parseColor("#E5E5EA"));
        backBtn.setBackground(backShape); backBtn.setOnClickListener(v -> finish());
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(46), dpToPx(46)));
        headerLayout.addView(backBtn);
        TextView title = new TextView(this); title.setText("Settings"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); title.setTextColor(Color.parseColor("#1C1C1E")); title.setPadding(dpToPx(16), 0, 0, 0); headerLayout.addView(title);
        layout.addView(headerLayout);

        // 1. Business info
        LinearLayout bizCard = makeCard();
        TextView bizTitle = new TextView(this); bizTitle.setText("Business Info (shown on receipts)"); bizTitle.setTextSize(18); bizTitle.setTypeface(null, Typeface.BOLD); bizTitle.setTextColor(Color.parseColor("#1C1C1E")); bizCard.addView(bizTitle);

        final EditText bizName = createModernInput("Business Name"); bizName.setText(prefs.getString("bizName", "BK TIMOTHY KITCHENWARE")); bizCard.addView(bizName);
        final EditText bizContacts = createModernInput("Contacts"); bizContacts.setText(prefs.getString("bizContacts", "0702830949, 0782250844")); bizCard.addView(bizContacts);
        final EditText bizAddress = createModernInput("Address"); bizAddress.setText(prefs.getString("bizAddress", "Nyumba Kubwa, XP113/114")); bizCard.addView(bizAddress);

        Button saveBiz = createPillButton("Save Business Info", "#1976D2", Color.WHITE);
        final EditText creditLimitIn = createModernInput("Debtor Credit Limit (UGX)");
        creditLimitIn.setText(String.valueOf(prefs.getInt("debtorCreditLimit", 0)));
        bizCard.addView(creditLimitIn);
        saveBiz.setOnClickListener(v -> {
            try { prefs.edit().putInt("debtorCreditLimit", Integer.parseInt(creditLimitIn.getText().toString().trim())).apply(); } catch (Exception ignored) {}
            prefs.edit().putString("bizName", bizName.getText().toString().trim())
                .putString("lastBizName", bizName.getText().toString().trim())
                .putString("bizContacts", bizContacts.getText().toString().trim())
                .putString("bizAddress", bizAddress.getText().toString().trim()).apply();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        });
        bizCard.addView(saveBiz);
        final Spinner tplSpinner = new Spinner(this);
        tplSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Template 1 — Classic", "Template 2 — Modern", "Template 3 — Minimal", "Template 4 — Bold", "Template 5 — Receipt"}));
        tplSpinner.setSelection(prefs.getInt("receiptTemplate", 0));
        bizCard.addView(tplSpinner);
        Button saveTpl = createPillButton("Save Receipt Template", "#1976D2", Color.WHITE);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        tlp.setMargins(0, dpToPx(10), 0, 0); saveTpl.setLayoutParams(tlp);
        saveTpl.setOnClickListener(v -> { prefs.edit().putInt("receiptTemplate", tplSpinner.getSelectedItemPosition()).apply(); Toast.makeText(this, "Template saved", Toast.LENGTH_SHORT).show(); });
        bizCard.addView(saveTpl);

        layout.addView(bizCard);

        // 2. PIN Protection
        LinearLayout pinCard = makeCard();
        TextView pinTitle = new TextView(this); pinTitle.setText("PIN Protection"); pinTitle.setTextSize(18); pinTitle.setTypeface(null, Typeface.BOLD); pinTitle.setTextColor(Color.parseColor("#1C1C1E")); pinCard.addView(pinTitle);
        statusText = new TextView(this); statusText.setTextSize(13); statusText.setPadding(0, dpToPx(6), 0, dpToPx(16)); pinCard.addView(statusText);
        updateStatus();

        final EditText currentPinInput = createModernInput("Current 4-digit PIN (if set)"); pinCard.addView(currentPinInput);
        final EditText newPinInput = createModernInput("New 4-digit PIN"); pinCard.addView(newPinInput);

        Button saveBtn = createPillButton("Set / Change PIN", "#1976D2", Color.WHITE);
        saveBtn.setOnClickListener(v -> {
            String oldPin = prefs.getString("pin", "");
            String currentPin = currentPinInput.getText().toString().trim();
            String newPin = newPinInput.getText().toString().trim();
            if (!oldPin.isEmpty() && !currentPin.equals(oldPin)) { Toast.makeText(this, "Wrong current PIN", Toast.LENGTH_SHORT).show(); return; }
            if (newPin.length() != 4) { Toast.makeText(this, "PIN must be 4 digits", Toast.LENGTH_SHORT).show(); return; }
            prefs.edit().putString("pin", newPin).putBoolean("pinEnabled", true).apply();
            currentPinInput.setText(""); newPinInput.setText(""); updateStatus();
            Toast.makeText(this, "PIN saved", Toast.LENGTH_SHORT).show();
        });
        pinCard.addView(saveBtn);

        Button toggleBtn = createPillButton("Enable / Disable PIN", "#F2F2F7", Color.parseColor("#1C1C1E"));
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        tbLp.setMargins(0, dpToPx(10), 0, 0); toggleBtn.setLayoutParams(tbLp);
        toggleBtn.setOnClickListener(v -> {
            boolean enabled = prefs.getBoolean("pinEnabled", false);
            if (enabled) {
                prefs.edit().putBoolean("pinEnabled", false).remove("pin").apply();
                currentPinInput.setText(""); newPinInput.setText(""); updateStatus();
                Toast.makeText(this, "PIN disabled. Old PIN removed.", Toast.LENGTH_SHORT).show();
            } else {
                String newPin = newPinInput.getText().toString().trim();
                if (newPin.length() != 4) { Toast.makeText(this, "Enter a 4-digit PIN first", Toast.LENGTH_SHORT).show(); return; }
                prefs.edit().putString("pin", newPin).putBoolean("pinEnabled", true).apply();
                newPinInput.setText(""); updateStatus();
                Toast.makeText(this, "PIN enabled", Toast.LENGTH_SHORT).show();
            }
        });
        pinCard.addView(toggleBtn);
        layout.addView(pinCard);

        // 3. Low Stock threshold
        LinearLayout stockCard = makeCard();
        TextView stockTitle = new TextView(this); stockTitle.setText("Low Stock Threshold"); stockTitle.setTextSize(18); stockTitle.setTypeface(null, Typeface.BOLD); stockTitle.setTextColor(Color.parseColor("#1C1C1E")); stockCard.addView(stockTitle);
        thresholdStatus = new TextView(this); thresholdStatus.setTextSize(13); thresholdStatus.setPadding(0, dpToPx(6), 0, dpToPx(16)); stockCard.addView(thresholdStatus);
        updateThresholdStatus();
        final EditText thresholdInput = createModernInput("New threshold (e.g. 5)"); thresholdInput.setInputType(InputType.TYPE_CLASS_NUMBER); stockCard.addView(thresholdInput);
        Button thresholdBtn = createPillButton("Save Threshold", "#4CAF50", Color.WHITE);
        thresholdBtn.setOnClickListener(v -> {
            String val = thresholdInput.getText().toString().trim();
            if (val.isEmpty()) { Toast.makeText(this, "Enter a number", Toast.LENGTH_SHORT).show(); return; }
            try {
                int t = Integer.parseInt(val);
                prefs.edit().putInt("lowStockThreshold", t).apply();
                thresholdInput.setText(""); updateThresholdStatus();
                Toast.makeText(this, "Threshold set to " + t, Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        });
        stockCard.addView(thresholdBtn);
        layout.addView(stockCard);

        // 4. Top Seller threshold
        LinearLayout topCard = makeCard();
        TextView topTitle = new TextView(this); topTitle.setText("Top Seller Threshold"); topTitle.setTextSize(18); topTitle.setTypeface(null, Typeface.BOLD); topTitle.setTextColor(Color.parseColor("#1C1C1E")); topCard.addView(topTitle);
        topSellerStatus = new TextView(this); topSellerStatus.setTextSize(13); topSellerStatus.setPadding(0, dpToPx(6), 0, dpToPx(16)); topCard.addView(topSellerStatus);
        updateTopSellerStatus();
        final EditText topInput = createModernInput("Min sales to be 'top seller'"); topInput.setInputType(InputType.TYPE_CLASS_NUMBER); topCard.addView(topInput);
        Button topBtn = createPillButton("Save Top Seller Threshold", "#1976D2", Color.WHITE);
        topBtn.setOnClickListener(v -> {
            try {
                int t = Integer.parseInt(topInput.getText().toString().trim());
                prefs.edit().putInt("topSellerThreshold", t).apply();
                topInput.setText(""); updateTopSellerStatus();
                Toast.makeText(this, "Top seller threshold: " + t, Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show(); }
        });
        topCard.addView(topBtn);
        layout.addView(topCard);

        // 5. Printer selection
        LinearLayout printCard = makeCard();
        TextView printTitle = new TextView(this); printTitle.setText("Printer Mode"); printTitle.setTextSize(18); printTitle.setTypeface(null, Typeface.BOLD); printTitle.setTextColor(Color.parseColor("#1C1C1E")); printCard.addView(printTitle);
        TextView printSub = new TextView(this); printSub.setText("Used when you tap 🖨 on a receipt"); printSub.setTextSize(13); printSub.setTextColor(Color.parseColor("#8E8E93")); printSub.setPadding(0, dpToPx(6), 0, dpToPx(14)); printCard.addView(printSub);

        final String[] modes = {"PDF Share (generic)", "Bluetooth Thermal 58mm", "Bluetooth Thermal 80mm"};
        Spinner spinner = new Spinner(this); spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, modes));
        int savedMode = prefs.getInt("printerMode", 0);
        spinner.setSelection(savedMode);
        printCard.addView(spinner);

        Button savePrinter = createPillButton("Save Printer Mode", "#1976D2", Color.WHITE);
        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        spl.setMargins(0, dpToPx(10), 0, 0); savePrinter.setLayoutParams(spl);
        savePrinter.setOnClickListener(v -> {
            int idx = spinner.getSelectedItemPosition();
            prefs.edit().putInt("printerMode", idx).apply();
            Toast.makeText(this, "Printer mode saved", Toast.LENGTH_SHORT).show();
        });
        printCard.addView(savePrinter);
        layout.addView(printCard);

        // 6. Wallpaper (offline image picker)
        LinearLayout wallCard = makeCard();
        TextView wallTitle = new TextView(this); wallTitle.setText("Login Wallpaper"); wallTitle.setTextSize(18); wallTitle.setTypeface(null, Typeface.BOLD); wallTitle.setTextColor(Color.parseColor("#1C1C1E")); wallCard.addView(wallTitle);
        TextView wallSub = new TextView(this); wallSub.setText("Pick an image from your phone. Stays the same until you change it.");
        wallSub.setTextSize(13); wallSub.setTextColor(Color.parseColor("#8E8E93")); wallSub.setPadding(0, dpToPx(6), 0, dpToPx(14)); wallCard.addView(wallSub);

        ImageView preview = new ImageView(this);
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(140));
        pvLp.setMargins(0, 0, 0, dpToPx(12)); preview.setLayoutParams(pvLp);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        java.io.File wf = WallpaperManager.getLocalFile(this);
        if (wf != null) preview.setImageBitmap(BitmapFactory.decodeFile(wf.getAbsolutePath()));
        wallCard.addView(preview);

        Button pickBtn = createPillButton("Pick Wallpaper from Phone", "#1976D2", Color.WHITE);
        pickBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT); i.setType("image/*");
            startActivityForResult(i, 900);
        });
        wallCard.addView(pickBtn);

        Button clearBtn = createPillButton("Remove Wallpaper", "#F2F2F7", Color.parseColor("#1C1C1E"));
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        clp2.setMargins(0, dpToPx(10), 0, 0); clearBtn.setLayoutParams(clp2);
        clearBtn.setOnClickListener(v -> { WallpaperManager.clear(this); preview.setImageDrawable(null); Toast.makeText(this, "Wallpaper removed", Toast.LENGTH_SHORT).show(); });
        wallCard.addView(clearBtn);

        layout.addView(wallCard);

        // 7. Cloud Backup
        LinearLayout syncCard = makeCard();
        TextView syncTitle = new TextView(this); syncTitle.setText("Cloud Backup"); syncTitle.setTextSize(18); syncTitle.setTypeface(null, Typeface.BOLD); syncTitle.setTextColor(Color.parseColor("#1C1C1E")); syncCard.addView(syncTitle);
        TextView syncSub = new TextView(this); syncSub.setText("Push local data to the cloud now."); syncSub.setTextSize(13); syncSub.setTextColor(Color.parseColor("#8E8E93")); syncSub.setPadding(0, dpToPx(6), 0, dpToPx(14)); syncCard.addView(syncSub);
        Button pushBtn = createPillButton("Sync Now (Upload)", "#7B1FA2", Color.WHITE);
        pushBtn.setOnClickListener(v -> { CloudSync.upload(this); Toast.makeText(this, "Uploading to cloud...", Toast.LENGTH_SHORT).show(); });
        syncCard.addView(pushBtn);

        Button pullBtn = createPillButton("Pull from Cloud", "#F57C00", Color.WHITE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        plp.setMargins(0, dpToPx(10), 0, 0); pullBtn.setLayoutParams(plp);
        pullBtn.setOnClickListener(v -> {
            CloudSync.download(this, () -> {
                Toast.makeText(this, "Pulled from cloud — reopen screens to see updates", Toast.LENGTH_LONG).show();
            });
        });
        syncCard.addView(pullBtn);

        Button backupBtn = createPillButton("Export Full Backup", "#00897B", Color.WHITE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        blp.setMargins(0, dpToPx(10), 0, 0); backupBtn.setLayoutParams(blp);
        backupBtn.setOnClickListener(v -> BackupExporter.exportFullBackup(this));
        syncCard.addView(backupBtn);

        Button logoutBtn = createPillButton("Log Out", "#D32F2F", Color.WHITE);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50));
        llp.setMargins(0, dpToPx(10), 0, 0); logoutBtn.setLayoutParams(llp);
        logoutBtn.setOnClickListener(v -> {
            CloudSync.releaseActiveDevice(this);
            FirebaseAuth.getInstance().signOut();
            getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit()
                .remove("loginDate")
                .remove("cachedPinHash")
                .apply();
            Intent i = new Intent(this, LoginActivity.class); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i); finish();
        });
        syncCard.addView(logoutBtn);
        layout.addView(syncCard);


        // 8. Change Login Credentials (online only)
        LinearLayout changeCredsCard = makeCard();
        TextView credsTitle = new TextView(this); credsTitle.setText("Change Login Credentials"); credsTitle.setTextSize(18); credsTitle.setTypeface(null, Typeface.BOLD); credsTitle.setTextColor(Color.parseColor("#1C1C1E")); changeCredsCard.addView(credsTitle);
        TextView credsSub = new TextView(this); credsSub.setText("Requires internet. Changes username and/or 6-digit PIN."); credsSub.setTextSize(13); credsSub.setTextColor(Color.parseColor("#8E8E93")); credsSub.setPadding(0, dpToPx(6), 0, dpToPx(14)); changeCredsCard.addView(credsSub);

        final EditText curPinIn = createModernInput("Current PIN"); curPinIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD); changeCredsCard.addView(curPinIn);
        final EditText newUserIn = createModernInput("New Username (leave blank to keep)"); newUserIn.setInputType(InputType.TYPE_CLASS_TEXT); changeCredsCard.addView(newUserIn);
        final EditText newPinIn = createModernInput("New 6-digit PIN (leave blank to keep)"); newPinIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD); changeCredsCard.addView(newPinIn);

        Button saveCredsBtn = createPillButton("Save Credentials", "#1976D2", Color.WHITE);
        saveCredsBtn.setOnClickListener(v -> {
            // Online check
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            boolean online = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            if (!online) { Toast.makeText(this, "Internet required to change credentials", Toast.LENGTH_LONG).show(); return; }

            String curPin = curPinIn.getText().toString().trim();
            String newUser = newUserIn.getText().toString().trim().toLowerCase();
            String newPin = newPinIn.getText().toString().trim();

            FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
            if (u == null) { Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show(); return; }
            if (curPin.length() != 6) { Toast.makeText(this, "Enter current 6-digit PIN", Toast.LENGTH_SHORT).show(); return; }
            if (!newUser.isEmpty() && newUser.length() < 3) { Toast.makeText(this, "New username must be 3+ chars", Toast.LENGTH_SHORT).show(); return; }
            if (!newPin.isEmpty() && newPin.length() != 6) { Toast.makeText(this, "New PIN must be 6 digits", Toast.LENGTH_SHORT).show(); return; }
            if (newUser.isEmpty() && newPin.isEmpty()) { Toast.makeText(this, "Nothing to change", Toast.LENGTH_SHORT).show(); return; }

            String oldEmail = u.getEmail();
            u.reauthenticate(com.google.firebase.auth.EmailAuthProvider.getCredential(oldEmail, curPin))
                .addOnSuccessListener(a -> {
                    // Update PIN first
                    if (!newPin.isEmpty()) {
                        u.updatePassword(newPin).addOnFailureListener(e -> Toast.makeText(this, "PIN update failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                    // Update username (email) if provided
                    if (!newUser.isEmpty()) {
                        String newEmail = newUser + "@raisetracker.app";
                        // Move bizName mapping in Firestore
                        String oldUsername = oldEmail.replace("@raisetracker.app", "");
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("usernames").document(oldUsername).get()
                            .addOnSuccessListener(doc -> {
                                String storedBizName = doc.exists() ? doc.getString("bizName") : "";
                                u.updateEmail(newEmail).addOnSuccessListener(v2 -> {
                                    com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                        .collection("usernames").document(newUser)
                                        .set(new java.util.HashMap<String, Object>() {{ put("bizName", storedBizName == null ? "" : storedBizName); }});
                                    getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit()
                                        .putString("lastUsername", newUser)
                                        .putString("cachedUsername", newUser)
                                        .apply();
                                    Toast.makeText(this, "Credentials updated", Toast.LENGTH_SHORT).show();
                                }).addOnFailureListener(e -> Toast.makeText(this, "Username change failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                            });
                    }
                    // Update local cache
                    if (!newPin.isEmpty()) {
                        getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit()
                            .putString("cachedPinHash", String.valueOf(newPin.hashCode()))
                            .apply();
                    }
                    curPinIn.setText(""); newUserIn.setText(""); newPinIn.setText("");
                    Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Wrong current PIN: " + e.getMessage(), Toast.LENGTH_LONG).show());
        });
        changeCredsCard.addView(saveCredsBtn);
        layout.addView(changeCredsCard);

        setContentView(scroll);
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(22)); shape.setColor(Color.WHITE); card.setBackground(shape);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(18)); card.setLayoutParams(lp); return card;
    }

    private EditText createModernInput(String hint) {
        EditText input = new EditText(this); input.setHint(hint); input.setTextSize(15);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(14)); shape.setColor(Color.parseColor("#F5F5F7")); input.setBackground(shape);
        input.setPadding(dpToPx(16), dpToPx(14), dpToPx(16), dpToPx(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dpToPx(12)); input.setLayoutParams(params); return input;
    }

    private Button createPillButton(String text, String bgColor, int textColor) {
        Button btn = new Button(this); btn.setText(text); btn.setTextColor(textColor); btn.setTextSize(15); btn.setAllCaps(false); btn.setTypeface(null, Typeface.BOLD);
        btn.setStateListAnimator(null); btn.setElevation(0f);
        GradientDrawable shape = new GradientDrawable(); shape.setCornerRadius(dpToPx(28)); shape.setColor(Color.parseColor(bgColor)); btn.setBackground(shape);
        btn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(50)));
        return btn;
    }

    private void updateStatus() {
        boolean enabled = prefs.getBoolean("pinEnabled", false);
        String pin = prefs.getString("pin", "");
        if (enabled && !pin.isEmpty()) { statusText.setText("Status: Enabled"); statusText.setTextColor(Color.parseColor("#388E3C")); }
        else { statusText.setText("Status: Disabled"); statusText.setTextColor(Color.parseColor("#D32F2F")); }
    }

    private void updateThresholdStatus() {
        int t = prefs.getInt("lowStockThreshold", 3);
        thresholdStatus.setText("Current threshold: " + t + " units");
        thresholdStatus.setTextColor(Color.parseColor("#8E8E93"));
    }

    private void updateTopSellerStatus() {
        int t = prefs.getInt("topSellerThreshold", 10);
        topSellerStatus.setText("Current: " + t + " units sold");
        topSellerStatus.setTextColor(Color.parseColor("#8E8E93"));
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && requestCode == 900 && data.getData() != null) {
            boolean ok = WallpaperManager.setWallpaperFromUri(this, data.getData());
            if (ok) { Toast.makeText(this, "Wallpaper saved", Toast.LENGTH_SHORT).show(); recreate(); }
            else { Toast.makeText(this, "Could not save wallpaper", Toast.LENGTH_SHORT).show(); }
        }
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
