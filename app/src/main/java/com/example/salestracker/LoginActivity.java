package com.example.salestracker;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LoginActivity extends Activity {
    private static final String DOMAIN = "@raisetracker.app";
    private FirebaseAuth auth;
    private EditText userIn, pinIn;
    private Button loginBtn, createBtn;
    private CheckBox rememberBox;
    private TextView title;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UpdateChecker.check(this);
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        window.setStatusBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        auth = FirebaseAuth.getInstance();
        SharedPreferences prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);

        // Auto-logoff when day changes
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String loginDay = prefs.getString("loginDate", "");
        boolean remember = prefs.getBoolean("rememberDevice", false) && System.currentTimeMillis() < prefs.getLong("rememberUntil", 0);
        if (auth.getCurrentUser() != null && !remember && !today.equals(loginDay)) {
            auth.signOut();
        }
        if (auth.getCurrentUser() != null) { goMain(true); return; }

        int bgColor; try { bgColor = Color.parseColor(prefs.getString("loginWallpaper", "#1A1A2E")); }
        catch (Exception e) { bgColor = Color.parseColor("#1A1A2E"); }

        FrameLayout fl = new FrameLayout(this); fl.setBackgroundColor(bgColor);

        ImageView bgImg = new ImageView(this);
        bgImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        java.io.File wf = WallpaperManager.getLocalFile(this);
        if (wf != null) bgImg.setImageBitmap(BitmapFactory.decodeFile(wf.getAbsolutePath()));
        fl.addView(bgImg, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Subtle dark scrim so text is always readable
        View scrim = new View(this);
        scrim.setBackgroundColor(Color.parseColor("#33000000"));
        fl.addView(scrim, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Light top fade so status bar icons are visible
        View topScrim = new View(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#55FFFFFF"), Color.parseColor("#00FFFFFF")});
        topScrim.setBackground(g);
        fl.addView(topScrim, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dpToPx(90)));

        // Glass-like container centered
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dpToPx(22), dpToPx(28), dpToPx(22), dpToPx(26));

        GradientDrawable glass = new GradientDrawable();
        glass.setCornerRadius(dpToPx(34));
        glass.setColor(Color.parseColor("#33FFFFFF")); // very translucent white (20%)
        glass.setStroke(dpToPx(1), Color.parseColor("#66FFFFFF"));
        root.setBackground(glass);
        root.setElevation(dpToPx(8));

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.CENTER;
        cardLp.setMargins(dpToPx(20), 0, dpToPx(20), 0);

        // Title + subtitle inside a soft white frosted badge
        LinearLayout headBox = new LinearLayout(this);
        headBox.setOrientation(LinearLayout.VERTICAL);
        headBox.setGravity(Gravity.CENTER);
        GradientDrawable headBg = new GradientDrawable();
        headBg.setCornerRadius(dpToPx(24));
        headBg.setColor(Color.parseColor("#66FFFFFF"));
        headBox.setBackground(headBg);
        headBox.setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(14));
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headLp.setMargins(0, 0, 0, dpToPx(18)); headBox.setLayoutParams(headLp);

        title = new TextView(this); title.setText(prefs.getString("lastBizName", prefs.getString("bizName", "Raise BLR"))); title.setTextSize(28); title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1C1C1E")); title.setGravity(Gravity.CENTER); headBox.addView(title);

        TextView sub = new TextView(this); sub.setText("Sign in or create an account"); sub.setTextSize(13);
        sub.setTextColor(Color.parseColor("#333333")); sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dpToPx(2), 0, 0); headBox.addView(sub);

        root.addView(headBox);

        userIn = createPillInput("Username"); userIn.setInputType(InputType.TYPE_CLASS_TEXT); root.addView(userIn);
        pinIn = createPillInput("6-digit PIN"); pinIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD); root.addView(pinIn);

        rememberBox = new CheckBox(this); rememberBox.setText("Remember this device (7 days)"); rememberBox.setTextSize(13); rememberBox.setTextColor(Color.parseColor("#EEEEEE")); root.addView(rememberBox);
        loginBtn = makePillBtn("LOGIN", "#1976D2", Color.WHITE); root.addView(loginBtn);
        createBtn = makePillBtn("CREATE NEW ACCOUNT", "#34A853", Color.WHITE); root.addView(createBtn);

        loginBtn.setOnClickListener(v -> doAuth(false));
        createBtn.setOnClickListener(v -> doAuth(true));

        fl.addView(root, cardLp);
        setContentView(fl);
    }

    private void doAuth(boolean isCreate) {
        String username = userIn.getText().toString().trim().toLowerCase();
        String pin = pinIn.getText().toString().trim();
        if (username.isEmpty() || username.length() < 3) { Toast.makeText(this, "Username needs 3+ characters", Toast.LENGTH_SHORT).show(); return; }
        if (pin.length() != 6) { Toast.makeText(this, "PIN must be 6 digits", Toast.LENGTH_SHORT).show(); return; }
        String email = username + DOMAIN;

        loginBtn.setEnabled(false);

        if (isCreate) {
            Toast.makeText(this, "Creating account...", Toast.LENGTH_SHORT).show();
            auth.createUserWithEmailAndPassword(email, pin)
                .addOnSuccessListener(a -> { saveLocalLogin(username, pin); Toast.makeText(this, "Account created", Toast.LENGTH_SHORT).show(); showBusinessSetup(username); })
                .addOnFailureListener(e -> { loginBtn.setEnabled(true); Toast.makeText(this, "Create failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); });
        } else {
            Toast.makeText(this, "Signing in...", Toast.LENGTH_SHORT).show();
            auth.signInWithEmailAndPassword(email, pin)
                .addOnSuccessListener(a -> { saveLocalLogin(username, pin); getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit().putBoolean("rememberDevice", rememberBox.isChecked()).putLong("rememberUntil", System.currentTimeMillis() + 7L*24*60*60*1000).apply(); pullBizNameAndGo(username); })
                .addOnFailureListener(e -> {
                    if (tryOfflineLogin(username, pin)) {
                        Toast.makeText(this, "Offline login", Toast.LENGTH_SHORT).show();
                        goMain(false);
                    } else {
                        loginBtn.setEnabled(true);
                        Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
        }
    }

    private void saveLocalLogin(String username, String pin) {
        SharedPreferences prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);
        prefs.edit()
            .putString("lastUsername", username)
            .putString("cachedUsername", username)
            .putString("cachedPinHash", String.valueOf(pin.hashCode()))
            .putString("loginDate", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()))
            .apply();
    }

    private boolean tryOfflineLogin(String username, String pin) {
        SharedPreferences prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);
        String cu = prefs.getString("cachedUsername", "");
        String ch = prefs.getString("cachedPinHash", "");
        if (cu.equals(username) && ch.equals(String.valueOf(pin.hashCode()))) {
            prefs.edit().putString("loginDate", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date())).apply();
            return true;
        }
        return false;
    }

    private void pullBizNameAndGo(String username) {
        getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit().putString("lastUsername", username).apply();
        FirebaseFirestore.getInstance().collection("usernames").document(username).get()
            .addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("bizName") != null && !doc.getString("bizName").isEmpty()) {
                    String bn = doc.getString("bizName");
                    title.setText(bn);
                    getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE).edit().putString("bizName", bn).putString("lastBizName", bn).apply();
                }
                goMain(true);
            })
            .addOnFailureListener(e -> goMain(true));
    }


    private void showBusinessSetup(String username) {
        SharedPreferences prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(8));

        TextView sec1 = new TextView(this); sec1.setText("Business Info"); sec1.setTextSize(15); sec1.setTypeface(null, Typeface.BOLD); sec1.setTextColor(Color.parseColor("#1C1C1E")); ll.addView(sec1);
        final EditText nameIn = createPillInput("Business Name"); nameIn.setText(prefs.getString("bizName", "")); ll.addView(nameIn);
        final EditText contactsIn = createPillInput("Contacts"); contactsIn.setText(prefs.getString("bizContacts", "")); ll.addView(contactsIn);
        final EditText addressIn = createPillInput("Address"); addressIn.setText(prefs.getString("bizAddress", "")); ll.addView(addressIn);

        TextView sec2 = new TextView(this); sec2.setText("Security PIN (4 digits)"); sec2.setTextSize(15); sec2.setTypeface(null, Typeface.BOLD); sec2.setTextColor(Color.parseColor("#1C1C1E")); sec2.setPadding(0, dpToPx(8), 0, 0); ll.addView(sec2);
        final EditText pinIn = createPillInput("4-digit PIN (optional)"); pinIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD); ll.addView(pinIn);

        TextView sec3 = new TextView(this); sec3.setText("Low Stock Threshold"); sec3.setTextSize(15); sec3.setTypeface(null, Typeface.BOLD); sec3.setTextColor(Color.parseColor("#1C1C1E")); sec3.setPadding(0, dpToPx(8), 0, 0); ll.addView(sec3);
        final EditText lowIn = createPillInput("Low stock threshold (e.g. 3)"); lowIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); lowIn.setText(String.valueOf(prefs.getInt("lowStockThreshold", 3))); ll.addView(lowIn);

        scroll.addView(ll);

        new android.app.AlertDialog.Builder(this)
            .setTitle("Setup Your App")
            .setMessage("Set up business info and security before you start.")
            .setView(scroll)
            .setPositiveButton("Save & Continue", (d, w) -> {
                String bizName = nameIn.getText().toString().trim();
                prefs.edit()
                    .putString("bizName", bizName)
                    .putString("lastBizName", bizName)
                    .putString("bizContacts", contactsIn.getText().toString().trim())
                    .putString("bizAddress", addressIn.getText().toString().trim())
                    .apply();

                String pin = pinIn.getText().toString().trim();
                if (pin.length() == 4) {
                    prefs.edit().putString("pin", pin).putBoolean("pinEnabled", true).apply();
                }
                try {
                    int th = Integer.parseInt(lowIn.getText().toString().trim());
                    prefs.edit().putInt("lowStockThreshold", th).apply();
                } catch (Exception ignored) {}

                Map<String, Object> map = new HashMap<>();
                map.put("bizName", bizName);
                FirebaseFirestore.getInstance().collection("usernames").document(username).set(map);

                goMain(false);
            })
            .setCancelable(false)
            .show();
    }


    private void goMain(boolean pullCloud) {
        if (pullCloud) {
            Toast.makeText(this, "Syncing data...", Toast.LENGTH_SHORT).show();
            CloudSync.download(this, () -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        } else {
            CloudSync.upload(this);
            startActivity(new Intent(this, MainActivity.class)); finish();
        }
    }

    private EditText createPillInput(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setTextSize(15);
        e.setHintTextColor(Color.parseColor("#9A9AA0"));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dpToPx(26));
        bg.setColor(Color.parseColor("#CCFFFFFF")); // 80% white pill input
        e.setBackground(bg);
        e.setPadding(dpToPx(22), dpToPx(16), dpToPx(22), dpToPx(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(12)); e.setLayoutParams(lp);
        return e;
    }

    private Button makePillBtn(String text, String color, int textColor) {
        Button b = new Button(this); b.setText(text); b.setTextColor(textColor); b.setTextSize(15); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setStateListAnimator(null); b.setElevation(0f);
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dpToPx(28)); bg.setColor(Color.parseColor(color)); b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(52));
        lp.setMargins(0, 0, 0, dpToPx(10)); b.setLayoutParams(lp);
        return b;
    }

    private int dpToPx(int dp) { return Math.round((float) dp * getResources().getDisplayMetrics().density); }
}
