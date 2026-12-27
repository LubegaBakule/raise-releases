package com.example.salestracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import androidx.core.widget.NestedScrollView;
import android.database.sqlite.SQLiteDatabase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import android.database.Cursor;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private SQLiteDatabase db;
    private SharedPreferences prefs;
    private String currentDate, displayDateStr;
    private LinearLayout sessionListContainer, stockListContainer;
    private NestedScrollView receiptScroll;
    private LinearLayout receiptCard;
    private double sessionTotal = 0;
    private boolean pendingFinishAfterShare = false;
    private TextView totalText, receiptClientText, receiptNoText, receiptTimeText, discountToggle;
    private EditText clientInput, itemInput, modelInput, qtyInput, sellInput, searchStockInput, paidInput, discountInput;
    private LinearLayout batchDeleteBar;
    private DebtorToggle debtorCheck;
    private Spinner unitSpinner;
    private String currentReceiptNo;
    private double hiddenBuyingPrice = 0;
    private boolean isNewSession = false;
    private boolean discountVisible = false;
    private boolean addInFlight = false;
    private boolean selectionMode = false;
    private java.util.Set<Long> selectedSaleIds = new java.util.HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(DatabaseHelper.PREFS, MODE_PRIVATE);
        checkAccountSwitch();
        UpdateChecker.check(this);

        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                java.io.File f = new java.io.File(getExternalFilesDir(null), "raise_crash.txt");
                java.io.PrintWriter pw = new java.io.PrintWriter(f);
                e.printStackTrace(pw); pw.close();
            } catch (Exception ignored) {}
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            getWindow().setStatusBarColor(Color.parseColor("#F8F9FA"));
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        isNewSession = getIntent().getBooleanExtra("NEW_SESSION", false);
        db = DatabaseHelper.get(this);
        DatabaseHelper.backupIfNeeded(this);

        db.execSQL("CREATE TABLE IF NOT EXISTS sales (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, receipt_no TEXT, client TEXT, item TEXT, model TEXT, qty REAL, sell REAL, buy REAL, profit REAL, type TEXT, unit TEXT DEFAULT 'pcs', time TEXT, paid REAL DEFAULT 0, balance REAL DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS clients (name TEXT PRIMARY KEY, phone TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS inventory (item TEXT PRIMARY KEY, model TEXT, capacity TEXT DEFAULT '', power TEXT DEFAULT '', qty REAL, buy_pcs REAL, buy_dzn REAL, buy_ctn REAL, pieces_per_carton REAL DEFAULT 12)");
        try { db.execSQL("ALTER TABLE sales ADD COLUMN type TEXT DEFAULT 'SALE'"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN model TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN receipt_no TEXT"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN client TEXT"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN unit TEXT DEFAULT 'pcs'"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN time TEXT"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN paid REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN balance REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN discount REAL DEFAULT 0"); } catch (Exception e) {}

        currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        displayDateStr = new SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(new Date());
        final String currentTimeStr = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());

        String todayPrefix = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        Cursor c = db.rawQuery("SELECT COUNT(DISTINCT receipt_no) FROM sales WHERE date = ?", new String[]{currentDate});
        int counter = 1; if (c.moveToFirst()) counter = c.getInt(0) + 1; c.close();
        currentReceiptNo = "BK-" + todayPrefix + "-" + String.format(Locale.US, "%03d", counter);

        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F5F5F7"));

        LinearLayout topBar = new LinearLayout(this); topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL); topBar.setPadding(dp(16), dp(10), dp(16), 6);
        topBar.setBackgroundColor(Color.parseColor("#FFFFFF"));
        TextView dateView = new TextView(this);
        dateView.setText(displayDateStr); dateView.setTextSize(15); dateView.setTypeface(null, Typeface.BOLD);
        dateView.setTextColor(Color.parseColor("#1C1C1E"));
        dateView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(dateView);

        LinearLayout buttonRow = new LinearLayout(this);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setGravity(Gravity.CENTER_VERTICAL);
        buttonRow.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        String parkedNo = prefs.getString("draftReceipt", "");
        TextView resumeTv = new TextView(this); resumeTv.setText(parkedNo.isEmpty() ? "Resume" : "Resume •"); resumeTv.setTextSize(12);
        resumeTv.setTextColor(Color.WHITE); resumeTv.setGravity(Gravity.CENTER);
        resumeTv.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable resBg = new GradientDrawable(); resBg.setCornerRadius(dp(18)); resBg.setColor(Color.parseColor("#FF9800"));
        resumeTv.setBackground(resBg);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
        rlp.setMargins(0, 0, dp(8), 0); resumeTv.setLayoutParams(rlp);
        resumeTv.setOnClickListener(v -> resumeParked());
        buttonRow.addView(resumeTv);

        Button menuBtn = new Button(this); menuBtn.setText("≡"); menuBtn.setTextSize(20);
        menuBtn.setTextColor(Color.parseColor("#333333")); menuBtn.setAllCaps(false);
        menuBtn.setPadding(0, 0, 0, 0);
        menuBtn.setGravity(Gravity.CENTER);
        menuBtn.setStateListAnimator(null); menuBtn.setElevation(0f);
        GradientDrawable menuShape = new GradientDrawable(); menuShape.setShape(GradientDrawable.OVAL); menuShape.setColor(Color.parseColor("#E5E5EA"));
        menuBtn.setBackground(menuShape);
        menuBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        menuBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, MenuActivity.class)));
        buttonRow.addView(menuBtn);

        topBar.addView(buttonRow);
        root.addView(topBar); 

        ScrollView contentScroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(16));
        contentScroll.addView(content);
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        contentScroll.setLayoutParams(cslp);
        root.addView(contentScroll);

        String qItem = getIntent().getStringExtra("QUICK_ADD_ITEM");
        String qModel = getIntent().getStringExtra("QUICK_ADD_MODEL");

        searchStockInput = new EditText(this); searchStockInput.setHint("Search stock..."); searchStockInput.setTextSize(14);
        GradientDrawable searchShape = new GradientDrawable(); searchShape.setCornerRadius(dp(22)); searchShape.setColor(Color.WHITE);
        searchShape.setStroke(dp(1), Color.parseColor("#E5E5EA"));
        searchStockInput.setBackground(searchShape);
        searchStockInput.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams sslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sslp.setMargins(0, 0, 0, dp(10)); searchStockInput.setLayoutParams(sslp);
        content.addView(searchStockInput);

        NestedScrollView stockScroll = new NestedScrollView(this);
        LinearLayout.LayoutParams stockLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(160));
        stockLp.setMargins(0, 0, 0, dp(14)); stockScroll.setLayoutParams(stockLp);
        GradientDrawable stockBg = new GradientDrawable(); stockBg.setCornerRadius(dp(16)); stockBg.setColor(Color.WHITE);
        stockBg.setStroke(dp(1), Color.parseColor("#E5E5EA"));
        stockScroll.setBackground(stockBg);
        stockScroll.setVerticalScrollBarEnabled(true);
        stockScroll.setNestedScrollingEnabled(true);
        stockScroll.setOnTouchListener((v, event) -> {
            android.view.ViewParent parent = v.getParent();
            if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
            int action = event.getAction();
            if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                if (parent != null) parent.requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        stockListContainer = new LinearLayout(this); stockListContainer.setOrientation(LinearLayout.VERTICAL);
        stockListContainer.setPadding(dp(8), dp(8), dp(8), dp(8));
        stockScroll.addView(stockListContainer);
        content.addView(stockScroll);

        searchStockInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { loadStockList(s.toString().trim()); }
        });

        LinearLayout formCard = new LinearLayout(this); formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable fbg = new GradientDrawable(); fbg.setCornerRadius(dp(18)); fbg.setColor(Color.WHITE);
        formCard.setBackground(fbg); formCard.setElevation(dp(2));
        LinearLayout.LayoutParams fclp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fclp.setMargins(0, 0, 0, dp(14)); formCard.setLayoutParams(fclp);

        clientInput = styledInput("Client (long-press to pick)"); formCard.addView(clientInput);
        clientInput.setOnLongClickListener(v -> { pickClientFromList(); return true; });

        LinearLayout itemRow = new LinearLayout(this); itemRow.setOrientation(LinearLayout.HORIZONTAL); itemRow.setGravity(Gravity.CENTER_VERTICAL);
        itemInput = styledInput("Item name"); itemInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        itemInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { hiddenBuyingPrice = 0; }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        itemRow.addView(itemInput);
        LinearLayout scanWrap = new LinearLayout(this);
        scanWrap.setGravity(Gravity.CENTER);
        GradientDrawable scanBg = new GradientDrawable();
        scanBg.setShape(GradientDrawable.OVAL);
        scanBg.setColor(Color.parseColor("#ECECF0"));
        scanWrap.setBackground(scanBg);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        scLp.setMargins(dp(6), 0, 0, dp(8));
        scanWrap.setLayoutParams(scLp);
        scanWrap.setOnClickListener(v -> startActivityForResult(new Intent(this, BarcodeScannerActivity.class), 777));

        ScanIconView scanIcon = new ScanIconView(this);
        scanIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        scanWrap.addView(scanIcon);
        itemRow.addView(scanWrap);
        formCard.addView(itemRow);

        modelInput = styledInput("Model / Size"); formCard.addView(modelInput);

        LinearLayout qtyRow = new LinearLayout(this); qtyRow.setOrientation(LinearLayout.HORIZONTAL); qtyRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams qrowLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qrowLp.setMargins(0, 0, 0, dp(8)); qtyRow.setLayoutParams(qrowLp);

        qtyInput = new EditText(this); qtyInput.setHint("Qty"); qtyInput.setTextSize(14);
        qtyInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyInput.setBackground(roundedBg()); qtyInput.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f); qlp.setMargins(0, 0, dp(6), 0);
        qtyInput.setLayoutParams(qlp); qtyRow.addView(qtyInput);

        unitSpinner = new Spinner(this);
        String[] units = {"pcs", "dozen", "carton"};
        unitSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, units));
        unitSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String typed = itemInput.getText().toString().trim();
                if (typed.isEmpty()) return;
                String unit = unitSpinner.getSelectedItem().toString();
                String col = "buy_pcs";
                if (unit.equals("carton")) col = "buy_ctn";
                else if (unit.equals("dozen")) col = "buy_dzn";
                Cursor inv = db.rawQuery("SELECT " + col + ", buy_pcs FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{typed});
                if (inv.moveToFirst()) {
                    double v = inv.getDouble(0);
                    if (v <= 0) v = inv.getDouble(1);
                    if (v > 0) hiddenBuyingPrice = v;
                }
                inv.close();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        unitSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                String typed = itemInput.getText().toString().trim();
                if (typed.isEmpty()) return;
                String unit = unitSpinner.getSelectedItem().toString();
                String col = "buy_pcs";
                if (unit.equals("carton")) col = "buy_ctn";
                else if (unit.equals("dozen")) col = "buy_dzn";
                Cursor inv = db.rawQuery("SELECT " + col + " FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{typed});
                if (inv.moveToFirst() && inv.getDouble(0) > 0) hiddenBuyingPrice = inv.getDouble(0);
                inv.close();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams uslp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); uslp.setMargins(0, 0, dp(6), 0);
        unitSpinner.setLayoutParams(uslp); qtyRow.addView(unitSpinner);

        sellInput = new EditText(this); sellInput.setHint("Sell price"); sellInput.setTextSize(14);
        sellInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sellInput.setBackground(roundedBg()); sellInput.setPadding(dp(14), dp(11), dp(14), dp(11));
        sellInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f));
        qtyRow.addView(sellInput);
        formCard.addView(qtyRow);

        discountToggle = new TextView(this); discountToggle.setText("▸ Add discount"); discountToggle.setTextSize(12);
        discountToggle.setTextColor(Color.parseColor("#1976D2"));
        discountToggle.setPadding(0, dp(2), 0, dp(6));
        discountToggle.setOnClickListener(v -> {
            discountVisible = !discountVisible;
            discountInput.setVisibility(discountVisible ? View.VISIBLE : View.GONE);
            discountToggle.setText(discountVisible ? "▾ Discount" : "▸ Add discount");
        });
        formCard.addView(discountToggle);

        discountInput = styledInput("Discount (UGX) - optional");
        discountInput.setVisibility(View.GONE);
        formCard.addView(discountInput);

        LinearLayout payRow = new LinearLayout(this); payRow.setOrientation(LinearLayout.HORIZONTAL); payRow.setGravity(Gravity.CENTER_VERTICAL);
        paidInput = new EditText(this); paidInput.setHint("Paid now (UGX)"); paidInput.setTextSize(14);
        paidInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        paidInput.setBackground(roundedBg()); paidInput.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); plp.setMargins(0, 0, dp(8), 0);
        paidInput.setLayoutParams(plp); payRow.addView(paidInput);

        LinearLayout debtorWrap = new LinearLayout(this);
        debtorWrap.setOrientation(LinearLayout.HORIZONTAL);
        debtorWrap.setGravity(Gravity.CENTER_VERTICAL);

        debtorCheck = new DebtorToggle(this);
        debtorWrap.addView(debtorCheck);

        TextView debtorLabel = new TextView(this);
        debtorLabel.setText("Debtor"); debtorLabel.setTextSize(13);
        debtorLabel.setTextColor(Color.parseColor("#D32F2F"));
        LinearLayout.LayoutParams dLabelLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dLabelLp.setMargins(dp(6), 0, 0, 0);
        debtorLabel.setLayoutParams(dLabelLp);
        debtorWrap.addView(debtorLabel);

        debtorWrap.setOnClickListener(v -> { debtorCheck.setOn(!debtorCheck.isOn()); });
        payRow.addView(debtorWrap);
        formCard.addView(payRow);

        Button addBtn = new Button(this); addBtn.setText("Add Item to Receipt");
        addBtn.setTextSize(15); addBtn.setGravity(Gravity.CENTER); addBtn.setPadding(0, 0, 0, 0); addBtn.setTextColor(Color.WHITE); addBtn.setAllCaps(false); addBtn.setTypeface(null, Typeface.BOLD);
        addBtn.setStateListAnimator(null); addBtn.setElevation(0f);
        GradientDrawable addBg = new GradientDrawable(); addBg.setCornerRadius(dp(50)); addBg.setColor(Color.parseColor("#1976D2"));
        addBtn.setBackground(addBg);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        addLp.setMargins(0, dp(12), 0, 0); addBtn.setLayoutParams(addLp);
        formCard.addView(addBtn);
        content.addView(formCard);

        receiptCard = new LinearLayout(this); receiptCard.setOrientation(LinearLayout.VERTICAL);
        receiptCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable rbg = new GradientDrawable(); rbg.setCornerRadius(dp(18)); rbg.setColor(Color.WHITE);
        receiptCard.setBackground(rbg); receiptCard.setElevation(dp(2));
        receiptCard.setVisibility(View.GONE);
        content.addView(receiptCard);

        TextView bizName = new TextView(this); bizName.setText(prefs.getString("bizName", "BK TIMOTHY KITCHENWARE"));
        bizName.setTextSize(17); bizName.setTypeface(null, Typeface.BOLD); bizName.setGravity(Gravity.CENTER);
        bizName.setTextColor(Color.parseColor("#212121")); receiptCard.addView(bizName);
        TextView contacts = new TextView(this); contacts.setText(prefs.getString("bizContacts", "0702830949, 0782250844"));
        contacts.setTextSize(12); contacts.setTextColor(Color.GRAY); contacts.setGravity(Gravity.CENTER); receiptCard.addView(contacts);
        TextView address = new TextView(this); address.setText(prefs.getString("bizAddress", "Nyumba Kubwa, XP113/114"));
        address.setTextSize(12); address.setTextColor(Color.GRAY); address.setGravity(Gravity.CENTER); receiptCard.addView(address);

        receiptNoText = new TextView(this); receiptNoText.setTextSize(12); receiptNoText.setPadding(0, dp(10), 0, 0);
        receiptNoText.setTextColor(Color.GRAY); receiptCard.addView(receiptNoText);
        receiptTimeText = new TextView(this); receiptTimeText.setTextSize(12); receiptTimeText.setPadding(0, 0, 0, dp(6));
        receiptTimeText.setTextColor(Color.GRAY); receiptCard.addView(receiptTimeText);
        receiptClientText = new TextView(this); receiptClientText.setTextSize(14); receiptClientText.setTypeface(null, Typeface.BOLD);
        receiptClientText.setTextColor(Color.parseColor("#212121")); receiptCard.addView(receiptClientText);
        receiptClientText.setOnClickListener(v -> showClientEditDialog());

        View divider = new View(this); LinearLayout.LayoutParams divP = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        divP.setMargins(0, dp(8), 0, dp(8)); divider.setLayoutParams(divP); divider.setBackgroundColor(Color.parseColor("#EEEEEE")); receiptCard.addView(divider);

        receiptScroll = new NestedScrollView(this);
        LinearLayout.LayoutParams rsLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(240));
        receiptScroll.setLayoutParams(rsLp);
        receiptScroll.setVerticalScrollBarEnabled(true);
        receiptScroll.setNestedScrollingEnabled(true);
        receiptScroll.setOnTouchListener((v, event) -> {
            android.view.ViewParent parent = v.getParent();
            if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
            int action = event.getAction();
            if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
                if (parent != null) parent.requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        sessionListContainer = new LinearLayout(this); sessionListContainer.setOrientation(LinearLayout.VERTICAL);
        receiptScroll.addView(sessionListContainer); receiptCard.addView(receiptScroll);

        View divider2 = new View(this); LinearLayout.LayoutParams divP2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        divP2.setMargins(0, dp(8), 0, dp(8)); divider2.setLayoutParams(divP2); divider2.setBackgroundColor(Color.parseColor("#EEEEEE")); receiptCard.addView(divider2);

        totalText = new TextView(this); totalText.setText("TOTAL: UGX 0"); totalText.setTextSize(20); totalText.setTypeface(null, Typeface.BOLD);
        totalText.setGravity(Gravity.END); totalText.setTextColor(Color.parseColor("#1976D2")); receiptCard.addView(totalText);

        batchDeleteBar = new LinearLayout(this); batchDeleteBar.setOrientation(LinearLayout.HORIZONTAL);
        batchDeleteBar.setVisibility(View.GONE); batchDeleteBar.setPadding(0, dp(8), 0, dp(8));
        Button delSelBtn = new Button(this); delSelBtn.setText("Delete selected"); delSelBtn.setAllCaps(false);
        delSelBtn.setTextColor(Color.WHITE); delSelBtn.setStateListAnimator(null); delSelBtn.setElevation(0f);
        GradientDrawable delBg = new GradientDrawable(); delBg.setCornerRadius(dp(22)); delBg.setColor(Color.parseColor("#D32F2F"));
        delSelBtn.setBackground(delBg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, dp(42), 1.2f); dlp.setMargins(0, 0, dp(8), 0);
        delSelBtn.setLayoutParams(dlp);
        delSelBtn.setOnClickListener(v -> batchDeleteSelected());
        batchDeleteBar.addView(delSelBtn);
        Button cancelSelBtn = new Button(this); cancelSelBtn.setText("Cancel"); cancelSelBtn.setAllCaps(false);
        cancelSelBtn.setTextColor(Color.parseColor("#333333")); cancelSelBtn.setStateListAnimator(null); cancelSelBtn.setElevation(0f);
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dp(22)); cbg.setColor(Color.parseColor("#E5E5EA"));
        cancelSelBtn.setBackground(cbg);
        cancelSelBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1.2f));
        cancelSelBtn.setOnClickListener(v -> exitSelectionMode());
        batchDeleteBar.addView(cancelSelBtn);
        receiptCard.addView(batchDeleteBar);

        LinearLayout bottomBar = new LinearLayout(this); bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setPadding(dp(12), dp(10), dp(12), dp(12)); bottomBar.setBackgroundColor(Color.WHITE);

        Button parkBtn = new Button(this); parkBtn.setText("Park"); parkBtn.setTextSize(13); parkBtn.setGravity(Gravity.CENTER); parkBtn.setPadding(0, 0, 0, 0); parkBtn.setGravity(Gravity.CENTER); parkBtn.setPadding(0, 0, 0, 0); parkBtn.setAllCaps(false);
        parkBtn.setTextColor(Color.parseColor("#333333")); parkBtn.setStateListAnimator(null); parkBtn.setElevation(0f);
        GradientDrawable parkBg = new GradientDrawable(); parkBg.setCornerRadius(dp(24)); parkBg.setColor(Color.parseColor("#FFE0B2"));
        parkBtn.setBackground(parkBg);
        LinearLayout.LayoutParams plp2 = new LinearLayout.LayoutParams(0, dp(32), 1f); plp2.setMargins(0, 0, dp(8), 0);
        parkBtn.setLayoutParams(plp2);
        parkBtn.setOnClickListener(v -> parkCurrentReceipt());
        bottomBar.addView(parkBtn);

        Button saveFinishBtn = new Button(this); saveFinishBtn.setText("Save & Finish");
        saveFinishBtn.setTextSize(13); saveFinishBtn.setGravity(Gravity.CENTER); saveFinishBtn.setPadding(0, 0, 0, 0); saveFinishBtn.setGravity(Gravity.CENTER); saveFinishBtn.setPadding(0, 0, 0, 0); saveFinishBtn.setGravity(Gravity.CENTER); saveFinishBtn.setPadding(0, 0, 0, 0); saveFinishBtn.setAllCaps(false); saveFinishBtn.setTextColor(Color.WHITE);
        saveFinishBtn.setTypeface(null, Typeface.BOLD); saveFinishBtn.setStateListAnimator(null); saveFinishBtn.setElevation(0f);
        GradientDrawable finishBg = new GradientDrawable(); finishBg.setCornerRadius(dp(24)); finishBg.setColor(Color.parseColor("#4CAF50"));
        saveFinishBtn.setBackground(finishBg);
        saveFinishBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 2f));
        saveFinishBtn.setOnClickListener(v -> {
            if (sessionTotal > 0) {
                showCashCalculatorDialog(() -> {
                    prefs.edit().remove("draftReceipt").remove("draftClient").apply();
                    Toast.makeText(this, "Receipt Saved!", Toast.LENGTH_LONG).show();
                    showShareReceiptDialog();
                });
            } else {
                Toast.makeText(this, "No items to save.", Toast.LENGTH_SHORT).show();
            }
        });
        bottomBar.addView(saveFinishBtn);
        root.addView(bottomBar);

        itemInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String typed = itemInput.getText().toString().trim();
                if (!typed.isEmpty()) {
                    String unit = unitSpinner.getSelectedItem().toString();
                    String col = "buy_pcs";
                    if (unit.equals("carton")) col = "buy_ctn";
                    else if (unit.equals("dozen")) col = "buy_dzn";
                    Cursor inv = db.rawQuery("SELECT " + col + " FROM inventory WHERE item = ?", new String[]{typed});
                    if (inv.moveToFirst() && inv.getDouble(0) > 0) { hiddenBuyingPrice = inv.getDouble(0); }
                    else {
                        Cursor c2 = db.rawQuery("SELECT buy FROM sales WHERE item = ? AND buy > 0 ORDER BY id DESC LIMIT 1", new String[]{typed});
                        if (c2.moveToFirst()) { hiddenBuyingPrice = c2.getDouble(0); } else { hiddenBuyingPrice = 0; }
                        c2.close();
                    }
                    inv.close();
                }
            }
        });

        addBtn.setOnClickListener(v -> {
            if (addInFlight) { Toast.makeText(this, "Please wait...", Toast.LENGTH_SHORT).show(); return; }
            String item = itemInput.getText().toString();
            String model = modelInput.getText().toString();
            String qtyStr = qtyInput.getText().toString();
            String sellStr = sellInput.getText().toString();
            if (item.isEmpty() || sellStr.isEmpty()) { Toast.makeText(this, "Enter item and price", Toast.LENGTH_SHORT).show(); return; }
            if (!item.isEmpty()) item = item.substring(0, 1).toUpperCase() + item.substring(1);
            final String finalItem = item;
            final String finalClient = clientInput.getText().toString().trim();
            final String finalUnit = unitSpinner.getSelectedItem().toString();
            double qty = qtyStr.isEmpty() ? 1 : Double.parseDouble(qtyStr);
            double sell = Double.parseDouble(sellStr);
            String discStr = discountInput.getText().toString().trim();
            double discount = discStr.isEmpty() ? 0 : Double.parseDouble(discStr);
            if (discount > sell) discount = 0;
            sell = sell - discount;
            final double finalQty = qty;
            final double finalSell = sell;
            // Unit conversion for buying price per piece
            double unitMult = 1;
            if ("dozen".equalsIgnoreCase(finalUnit)) unitMult = 12;
            else if ("carton".equalsIgnoreCase(finalUnit)) {
                Cursor pp = db.rawQuery("SELECT pieces_per_carton FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{finalItem});
                double ppc = 12; if (pp.moveToFirst()) ppc = pp.getDouble(0); pp.close();
                if (ppc <= 0) ppc = 12; unitMult = ppc;
            }
            final double finalBuyTotal = hiddenBuyingPrice * qty * unitMult;
            // #11: if buying price unknown -> profit 0 (Pending)
            final double finalProfit = hiddenBuyingPrice <= 0 ? 0 : (sell - finalBuyTotal);
            final String finalModel = model;

            Cursor stockCur = db.rawQuery("SELECT qty FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{finalItem});
            double avail = -1; if (stockCur.moveToFirst()) avail = stockCur.getDouble(0); stockCur.close();
            if (avail >= 0 && finalQty > avail) {
                final double shortfall = finalQty - avail;
                new AlertDialog.Builder(this).setTitle("Low Stock")
                    .setMessage("Only " + String.format(Locale.US, "%.0f", avail) + " in stock. Selling " + String.format(Locale.US, "%.0f", finalQty) + " (" + String.format(Locale.US, "%.0f", shortfall) + " short).\n\nProceed as BACKORDER?")
                    .setPositiveButton("Proceed", (d, w) -> commitSale(finalItem, finalModel, finalClient, finalUnit, finalQty, finalSell, finalBuyTotal, finalProfit, currentTimeStr, "BACKORDER"))
                    .setNegativeButton("Cancel", null).show();
                return;
            }
            addInFlight = true;
            addBtn.setEnabled(false);
            commitSale(finalItem, finalModel, finalClient, finalUnit, finalQty, finalSell, finalBuyTotal, finalProfit, currentTimeStr, "SALE");
        });

        if (isNewSession) {
            receiptNoText.setText("Receipt No: " + currentReceiptNo);
            receiptTimeText.setText("Time: " + currentTimeStr);
            receiptClientText.setText("");
            sessionListContainer.removeAllViews();
            totalText.setText("TOTAL: UGX 0");
            sessionTotal = 0;
        } else {
            String savedReceipt = prefs.getString("draftReceipt", "");
            String savedClient = prefs.getString("draftClient", "");
            if (!savedReceipt.isEmpty()) {
                currentReceiptNo = savedReceipt;
                if (!savedClient.isEmpty()) clientInput.setText(savedClient);
            }
        }

        if (qItem != null && !qItem.isEmpty()) {
            itemInput.setText(qItem);
            if (qModel != null) modelInput.setText(qModel);
            sellInput.requestFocus();
        }

        CloudSync.claimActiveDevice(this);
        CloudSync.download(this, () -> loadStockList(""));

        android.os.Handler hb = new android.os.Handler();
        Runnable beat = new Runnable() {
            @Override public void run() { CloudSync.heartbeat(MainActivity.this); hb.postDelayed(this, 30_000); }
        };
        hb.postDelayed(beat, 30_000);

        loadStockList("");
        // Compact one-line profit card
        {
            String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            double daySales = 0, dayCost = 0, dayExp = 0;
            Cursor cs = db.rawQuery("SELECT COALESCE(SUM(sell),0), COALESCE(SUM(buy),0) FROM sales WHERE date = ?", new String[]{todayStr});
            if (cs.moveToFirst()) { daySales = cs.getDouble(0); dayCost = cs.getDouble(1); } cs.close();
            Cursor ce = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM expenses WHERE date = ?", new String[]{todayStr});
            if (ce.moveToFirst()) { dayExp = ce.getDouble(0); } ce.close();
            double net = daySales - dayCost - dayExp;

            LinearLayout pc = new LinearLayout(this); pc.setOrientation(LinearLayout.HORIZONTAL); pc.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable pbg = new GradientDrawable(); pbg.setCornerRadius(dp(14)); pbg.setColor(Color.WHITE); pc.setBackground(pbg);
            pc.setPadding(dp(12), dp(6), dp(12), dp(6));
            LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pclp.setMargins(0, dp(4), 0, dp(4)); pc.setLayoutParams(pclp);

            TextView pval = new TextView(this);
            pval.setText(String.format(Locale.US, "Profit: UGX %,.0f", net));
            final String realProfit = pval.getText().toString();
            final boolean[] hidden = { prefs.getBoolean("profitHidden", false) };
            if (hidden[0]) pval.setText("Profit: •••••");
            pval.setOnClickListener(v -> {
                hidden[0] = !hidden[0];
                pval.setText(hidden[0] ? "Profit: •••••" : realProfit);
                prefs.edit().putBoolean("profitHidden", hidden[0]).apply();
            });
            pval.setTextSize(14); pval.setTypeface(null, Typeface.BOLD);
            pval.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            pval.setTextColor(net >= 0 ? Color.parseColor("#388E3C") : Color.parseColor("#D32F2F"));
            pc.addView(pval);

            TextView psub = new TextView(this);
            psub.setText(String.format(Locale.US, "Sales %,.0f  •  Exp %,.0f", daySales, dayExp));
            psub.setTextSize(13); psub.setTextColor(Color.parseColor("#8E8E93"));
            psub.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            psub.setGravity(Gravity.END);
            pc.addView(psub);

            root.addView(pc);
        }
        setContentView(root);
        // Hide status bar / full screen
        setTheme(R.style.AppTheme);
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingFinishAfterShare) {
            pendingFinishAfterShare = false;
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("NEW_SESSION", true);
            startActivity(intent); finish();
        }
    }

    private void commitSale(String item, String model, String client, String unit, double qty, double sell, double buy, double profit, String time, String type) {
        CloudSync.verifyActiveCached(this, active -> {
            addInFlight = false;
            runOnUiThread(() -> {
                if (findViewById(android.R.id.content) != null) { /* re-enable add button safely below */ }
            });
            if (!active) {
                Toast.makeText(this, "This account is active on another device.", Toast.LENGTH_LONG).show();
                return;
            }
            commitSaleReal(item, model, client, unit, qty, sell, buy, profit, time, type);
            // Reenable add button
            runOnUiThread(() -> {
                Button addB = findAddBtn();
                if (addB != null) addB.setEnabled(true);
            });
        });
    }

    private Button findAddBtn() {
        // Walk the view tree for "Add Item to Receipt" button
        android.view.ViewGroup root = findViewById(android.R.id.content);
        if (root == null) return null;
        return findButtonByText(root, "Add Item to Receipt");
    }

    private Button findButtonByText(android.view.ViewGroup parent, String text) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            android.view.View v = parent.getChildAt(i);
            if (v instanceof Button && text.equals(((Button) v).getText().toString())) return (Button) v;
            if (v instanceof android.view.ViewGroup) {
                Button b = findButtonByText((android.view.ViewGroup) v, text);
                if (b != null) return b;
            }
        }
        return null;
    }

    private void commitSaleReal(String item, String model, String client, String unit, double qty, double sell, double buy, double profit, String time, String type) {
        // Only auto-fill from past sales if the item is NOT in inventory
        boolean itemInInventory = false;
        {
            Cursor invChk = db.rawQuery("SELECT 1 FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
            itemInInventory = invChk.moveToFirst();
            invChk.close();
        }
        if (!itemInInventory && buy <= 0) {
            Cursor lastBuy = db.rawQuery("SELECT buy, qty, unit FROM sales WHERE LOWER(item) = LOWER(?) AND buy > 0 ORDER BY id DESC LIMIT 1", new String[]{item});
            if (lastBuy.moveToFirst()) {
                double oldBuyTotal = lastBuy.getDouble(0);
                double oldQty = lastBuy.getDouble(1);
                String oldUnit = lastBuy.isNull(2) || lastBuy.getString(2).isEmpty() ? "pcs" : lastBuy.getString(2);
                double oldPieces = oldQty;
                if ("dozen".equalsIgnoreCase(oldUnit)) oldPieces = oldQty * 12;
                else if ("carton".equalsIgnoreCase(oldUnit)) oldPieces = oldQty * 12;
                if (oldPieces > 0) {
                    double buyPerPiece = oldBuyTotal / oldPieces;
                    // Apply to current sale based on current unit
                    double currentPieces = qty;
                    if ("dozen".equalsIgnoreCase(unit)) currentPieces = qty * 12;
                    else if ("carton".equalsIgnoreCase(unit)) currentPieces = qty * 12;
                    buy = buyPerPiece * currentPieces;
                } else {
                    buy = oldBuyTotal;
                }
            }
            lastBuy.close();
            profit = sell - buy;
        }
        double paid = 0;
        String paidStr = paidInput.getText().toString().trim();
        if (!paidStr.isEmpty()) { try { paid = Double.parseDouble(paidStr); } catch (Exception e) { paid = 0; } }
        boolean isDebtor = debtorCheck.isOn();
        if (!isDebtor && paid == 0) paid = sell;
        if (paid > sell) paid = sell;
        double balance = Math.max(0, sell - paid);
        if (isDebtor && balance > 0) type = "DEBTOR";

        double unitMult = 1;
        if ("dozen".equalsIgnoreCase(unit)) unitMult = 12;
        else if ("carton".equalsIgnoreCase(unit)) {
            Cursor ppcCur = db.rawQuery("SELECT pieces_per_carton FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
            double ppc = 12; if (ppcCur.moveToFirst()) ppc = ppcCur.getDouble(0); ppcCur.close();
            if (ppc <= 0) ppc = 12; unitMult = ppc;
        }
        double stockToReduce = qty * unitMult;

        db.execSQL("UPDATE inventory SET qty = MAX(0, qty - ?) WHERE LOWER(item) = LOWER(?)", new Object[]{stockToReduce, item});
        db.execSQL("INSERT INTO sales (date, receipt_no, client, item, model, qty, sell, buy, profit, type, unit, time, paid, balance) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            new Object[]{currentDate, currentReceiptNo, client, item, model, qty, sell, buy, profit, type, unit, time, paid, balance});

        if (!client.isEmpty() && receiptClientText.getText().toString().isEmpty()) receiptClientText.setText("Client: " + client);
        if (!client.isEmpty()) { try { Cursor cc = db.rawQuery("SELECT name FROM clients WHERE LOWER(name) = LOWER(?)", new String[]{client}); if (!cc.moveToFirst()) db.execSQL("INSERT INTO clients (name, phone) VALUES (?, ?)", new Object[]{client, ""}); cc.close(); } catch (Exception e) {} }

        loadLatestSession();
        CloudSync.upload(this);
        checkLowStock();

        itemInput.setText(""); modelInput.setText(""); qtyInput.setText(""); sellInput.setText("");
        paidInput.setText(""); discountInput.setText(""); discountVisible = false;
        discountInput.setVisibility(View.GONE); discountToggle.setText("▸ Add discount");
        debtorCheck.setOn(false); itemInput.requestFocus();
    }

    private void loadStockList(String searchQuery) {
        stockListContainer.removeAllViews();

        // --- inventory items ---
        String query = "SELECT item, model, buy_pcs FROM inventory";
        String[] args = null;
        if (!searchQuery.isEmpty()) {
            query += " WHERE item LIKE ? OR model LIKE ?";
            args = new String[]{"%" + searchQuery + "%", "%" + searchQuery + "%"};
        }
        query += " ORDER BY item ASC";
        Cursor c = db.rawQuery(query, args);
        if (c.moveToFirst()) {
            do {
                final String item = c.getString(0); final String model = c.getString(1);
                Cursor qcur = db.rawQuery("SELECT qty FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
                double qavail = 0; if (qcur.moveToFirst()) qavail = qcur.getDouble(0); qcur.close();
                TextView row = new TextView(this);
                row.setText(item + "  " + (model == null || model.isEmpty() ? "" : "(" + model + ")") + (qavail <= 0 ? "  ⚠" : ""));
                row.setTextSize(14); row.setPadding(dp(8), dp(10), dp(8), dp(10));
                row.setTextColor(qavail <= 0 ? Color.parseColor("#F9A825") : Color.parseColor("#212121"));
                View line = new View(this); line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                line.setBackgroundColor(Color.parseColor("#EEEEEE"));
                row.setOnClickListener(v -> { itemInput.setText(item); modelInput.setText(model); sellInput.setText(""); sellInput.requestFocus(); });
                stockListContainer.addView(row); stockListContainer.addView(line);
            } while (c.moveToNext());
        }
        c.close();

        // --- past sold items not in inventory (suggestions) ---
        String pastQ = "SELECT item, model FROM sales WHERE type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%'";
        String[] pastArgs = null;
        if (!searchQuery.isEmpty()) {
            pastQ += " AND (item LIKE ? OR model LIKE ?)";
            pastArgs = new String[]{"%" + searchQuery + "%", "%" + searchQuery + "%"};
        }
        pastQ += " GROUP BY LOWER(item) ORDER BY MAX(id) DESC LIMIT 20";
        Cursor pc = db.rawQuery(pastQ, pastArgs);
        if (pc.moveToFirst()) {
            java.util.List<String> notInStock = new java.util.ArrayList<>();
            java.util.List<String> pastModels = new java.util.ArrayList<>();
            do {
                final String item = pc.getString(0);
                final String model = pc.getString(1) == null ? "" : pc.getString(1);
                Cursor chk = db.rawQuery("SELECT 1 FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{item});
                boolean inStock = chk.moveToFirst();
                chk.close();
                if (!inStock) {
                    notInStock.add(item);
                    pastModels.add(model);
                }
            } while (pc.moveToNext());

            if (!notInStock.isEmpty()) {
                TextView pastHeader = new TextView(this);
                pastHeader.setText("Past items (not in stock):");
                pastHeader.setTextSize(11);
                pastHeader.setTextColor(Color.parseColor("#8E8E93"));
                pastHeader.setPadding(dp(8), dp(8), dp(8), dp(4));
                stockListContainer.addView(pastHeader);

                for (int i = 0; i < notInStock.size(); i++) {
                    final String item = notInStock.get(i);
                    final String model = pastModels.get(i);
                    TextView row = new TextView(this);
                    row.setText("·  " + item + (model.isEmpty() ? "" : " (" + model + ")") + "   (past)");
                    row.setTextSize(13);
                    row.setPadding(dp(8), dp(8), dp(8), dp(8));
                    row.setTextColor(Color.parseColor("#8E8E93"));
                    row.setOnClickListener(v -> {
                        itemInput.setText(item);
                        modelInput.setText(model);
                        sellInput.setText("");
                        sellInput.requestFocus();
                    });
                    stockListContainer.addView(row);
                }
            }
        }
        pc.close();

        // --- empty-state (only if nothing shown at all) ---
        if (stockListContainer.getChildCount() == 0) {
            TextView empty = new TextView(this); empty.setText("No items in stock");
            empty.setPadding(dp(10), dp(10), dp(10), dp(10));
            empty.setTextColor(Color.GRAY);
            stockListContainer.addView(empty);
        }
    }


    private void loadLatestSession() {
        String lr = currentReceiptNo, lt = "", lc = "";
        if (lr == null || lr.isEmpty()) {
            Cursor last = db.rawQuery("SELECT receipt_no, time, client FROM sales WHERE date = ? ORDER BY id DESC LIMIT 1", new String[]{currentDate});
            if (last.moveToFirst()) { lr = last.getString(0); lt = last.getString(1); lc = last.getString(2); }
            last.close();
        } else {
            Cursor last = db.rawQuery("SELECT time, client FROM sales WHERE receipt_no = ? LIMIT 1", new String[]{lr});
            if (last.moveToFirst()) { lt = last.getString(0); lc = last.getString(1); }
            last.close();
        }
        currentReceiptNo = lr;

        receiptCard.setVisibility(View.VISIBLE);
        receiptNoText.setText("Receipt No: " + currentReceiptNo);
        receiptTimeText.setText("Time: " + (lt == null ? "" : lt));
        receiptClientText.setText(lc != null && !lc.isEmpty() ? "Client: " + lc : "");

        sessionListContainer.removeAllViews(); sessionTotal = 0;
        Cursor cursor = db.rawQuery("SELECT id, item, model, qty, sell, unit FROM sales WHERE receipt_no = ? ORDER BY id ASC", new String[]{currentReceiptNo});
        if (cursor.moveToFirst()) {
            do {
                long id = cursor.getLong(0); String item = cursor.getString(1); String model = cursor.getString(2);
                double qty = cursor.getDouble(3); double sell = cursor.getDouble(4); String unit = cursor.getString(5);
                if (unit == null || unit.isEmpty()) unit = "pcs";
                sessionTotal += sell;
                LinearLayout rowWrap = new LinearLayout(this);
                rowWrap.setOrientation(LinearLayout.HORIZONTAL);
                rowWrap.setGravity(Gravity.CENTER_VERTICAL);
                rowWrap.setPadding(0, dp(4), 0, dp(4));

                final long finalId = id;
                final TextView chk = new TextView(this);
                chk.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
                chk.setGravity(Gravity.CENTER);
                chk.setTextSize(16);
                final boolean[] checked = { selectedSaleIds.contains(finalId) };
                Runnable drawTick = () -> {
                    GradientDrawable bg = new GradientDrawable();
                    bg.setShape(GradientDrawable.OVAL);
                    if (checked[0]) {
                        bg.setColor(Color.parseColor("#1976D2"));
                        chk.setText("✓");
                        chk.setTextColor(Color.WHITE);
                    } else {
                        bg.setColor(Color.parseColor("#F5F5F7"));
                        bg.setStroke(dp(2), Color.parseColor("#C7C7CC"));
                        chk.setText("");
                    }
                    chk.setBackground(bg);
                };
                drawTick.run();
                LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(dp(28), dp(28));
                chkLp.setMargins(0, 0, dp(10), 0);
                chk.setLayoutParams(chkLp);
                chk.setOnClickListener(v -> {
                    checked[0] = !checked[0];
                    if (checked[0]) selectedSaleIds.add(finalId);
                    else selectedSaleIds.remove(finalId);
                    drawTick.run();
                    updateBatchDeleteBar();
                });
                rowWrap.addView(chk);

                TextView row = new TextView(this);
                String qtyDisplay = (qty == 1) ? "1 " + unit : String.format(Locale.US, "%.0f %s", qty, unit);
                row.setText(qtyDisplay + "  " + item + (model == null || model.isEmpty() ? "" : " (" + model + ")") + "  —  " + String.format(Locale.US, "%,.0f", sell));
                row.setTextSize(14); row.setTextColor(Color.parseColor("#424242"));
                row.setPadding(0, dp(4), 0, dp(4));
                row.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                final String finalItem = item; final String finalModel = model;
                final double finalQty = qty; final double finalSell = sell; final String finalUnit = unit;
                row.setOnClickListener(v -> {
                    if (selectionMode) chk.performClick();
                    else showItemEditDialog(finalId, finalItem, finalModel, finalQty, finalSell, finalUnit);
                });
                row.setOnLongClickListener(v -> {
                    if (!selectionMode) {
                        selectionMode = true;
                        selectedSaleIds.clear();
                        selectedSaleIds.add(finalId);
                        loadLatestSession();
                        Toast.makeText(this, "Select items to delete", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                });
                rowWrap.addView(row);
                sessionListContainer.addView(rowWrap);
            } while (cursor.moveToNext());
        }
        cursor.close();
        totalText.setText("TOTAL: UGX " + String.format(Locale.US, "%,.0f", sessionTotal));

        updateBatchDeleteBar();
        receiptScroll.post(() -> receiptScroll.fullScroll(View.FOCUS_DOWN));

        prefs.edit().putString("draftReceipt", currentReceiptNo).putString("draftClient", clientInput.getText().toString()).apply();
    }

    private void showClientEditDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Edit Client Name");
        final EditText input = new EditText(this);
        input.setText(receiptClientText.getText().toString().replace("Client: ", ""));
        b.setView(input);
        b.setPositiveButton("Save", (d, w) -> {
            String nc = input.getText().toString().trim();
            if (!nc.isEmpty()) { receiptClientText.setText("Client: " + nc); db.execSQL("UPDATE sales SET client = ? WHERE receipt_no = ?", new Object[]{nc, currentReceiptNo}); }
            else { receiptClientText.setText(""); db.execSQL("UPDATE sales SET client = '' WHERE receipt_no = ?", new Object[]{currentReceiptNo}); }
        }).setNegativeButton("Cancel", null).show();
    }

    private void showItemEditDialog(final long id, String item, String model, final double qty, final double sell, String unit) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dp(24), dp(12), dp(24), dp(12));

        final EditText itemIn = new EditText(this); itemIn.setHint("Item"); itemIn.setText(item);
        itemIn.setBackground(ModernDialog.roundedInput(this)); itemIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        final EditText modelIn = new EditText(this); modelIn.setHint("Model"); modelIn.setText(model == null ? "" : model);
        modelIn.setBackground(ModernDialog.roundedInput(this)); modelIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        final EditText qtyIn = new EditText(this); qtyIn.setHint("Qty");
        qtyIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        qtyIn.setText(String.format(java.util.Locale.US, "%.0f", qty));
        qtyIn.setBackground(ModernDialog.roundedInput(this)); qtyIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        final EditText sellIn = new EditText(this); sellIn.setHint("Sell Price");
        sellIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        sellIn.setText(String.format(java.util.Locale.US, "%.0f", sell));
        sellIn.setBackground(ModernDialog.roundedInput(this)); sellIn.setPadding(dp(14), dp(12), dp(14), dp(12));

        ll.addView(itemIn); ll.addView(modelIn); ll.addView(qtyIn); ll.addView(sellIn);

        ModernDialog.create(this, "Edit " + item, ll, "Save", "Cancel", (d) -> {
            try {
                String ni = itemIn.getText().toString().trim();
                String nm = modelIn.getText().toString().trim();
                double nq = Double.parseDouble(qtyIn.getText().toString().trim());
                double ns = Double.parseDouble(sellIn.getText().toString().trim());
                Cursor c = db.rawQuery("SELECT buy FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
                double buy = 0; if (c.moveToFirst()) buy = c.getDouble(0); c.close();
                db.execSQL("UPDATE sales SET item=?, model=?, qty=?, sell=?, profit=? WHERE id=?", new Object[]{ni, nm, nq, ns, ns - buy, id});
                loadLatestSession();
            } catch (Exception e) { Toast.makeText(this, "Bad input", Toast.LENGTH_SHORT).show(); }
        }, null).show();
    }


    private void pickClientFromList() {
        Cursor c = db.rawQuery("SELECT name FROM clients ORDER BY name ASC", null);
        final java.util.List<String> list = new java.util.ArrayList<>();
        while (c.moveToNext()) list.add(c.getString(0));
        c.close();
        if (list.isEmpty()) { Toast.makeText(this, "No clients yet", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Choose Client")
            .setItems(list.toArray(new String[0]), (d, w) -> clientInput.setText(list.get(w)))
            .setNegativeButton("Cancel", null).show();
    }

    private void parkCurrentReceipt() {
        if (sessionTotal <= 0) { Toast.makeText(this, "Nothing to park", Toast.LENGTH_SHORT).show(); return; }
        prefs.edit().putString("parked_" + currentReceiptNo, currentReceiptNo).apply();
        Toast.makeText(this, "Parked: " + currentReceiptNo, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MainActivity.class); intent.putExtra("NEW_SESSION", true);
        startActivity(intent); finish();
    }

    private void resumeParked() {
        java.util.Map<String, ?> all = prefs.getAll();
        final java.util.List<String> receipts = new java.util.ArrayList<>();
        for (String k : all.keySet()) if (k.startsWith("parked_")) receipts.add(String.valueOf(all.get(k)));
        if (receipts.isEmpty()) { Toast.makeText(this, "No parked receipts", Toast.LENGTH_SHORT).show(); return; }
        // Modern pill-button picker
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dp(24), dp(12), dp(24), dp(12));
        for (int i = 0; i < receipts.size(); i++) {
            final String r = receipts.get(i);
            TextView t = new TextView(this);
            t.setText(r);
            t.setTextSize(15); t.setTypeface(null, Typeface.BOLD); t.setTextColor(Color.parseColor("#1976D2"));
            t.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(22)); g.setColor(Color.parseColor("#E3F2FD"));
            t.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
            lp.setMargins(0, 0, 0, dp(10)); t.setLayoutParams(lp);
            t.setOnClickListener(v -> {
                prefs.edit().remove("parked_" + r).apply();
                currentReceiptNo = r; loadLatestSession();
                try { ((Dialog) t.getRootView().getParent()).dismiss(); } catch (Exception ignored) {}
            });
            ll.addView(t);
        }

        Button closeBtn = new Button(this);
        closeBtn.setText("Close"); closeBtn.setAllCaps(false);
        closeBtn.setTextColor(Color.parseColor("#6E6E73")); closeBtn.setStateListAnimator(null); closeBtn.setElevation(0f);
        GradientDrawable cbg = new GradientDrawable(); cbg.setCornerRadius(dp(22)); cbg.setColor(Color.parseColor("#F5F5F7")); closeBtn.setBackground(cbg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        clp.setMargins(0, dp(6), 0, 0); closeBtn.setLayoutParams(clp);
        ll.addView(closeBtn);
        final Dialog[] dRef = new Dialog[1];
        closeBtn.setOnClickListener(v -> { if (dRef[0] != null) dRef[0].dismiss(); });
        dRef[0] = ModernDialog.create(this, "Resume Parked Receipt", ll, "", "", null, null);
        dRef[0].show();
    }

    private void checkLowStock() {
        try {
            int th = prefs.getInt("lowStockThreshold", 3);
            Cursor c = db.rawQuery("SELECT COUNT(*) FROM inventory WHERE qty <= ?", new String[]{String.valueOf(th)});
            int lowCount = 0; if (c.moveToFirst()) lowCount = c.getInt(0); c.close();
            if (lowCount > 0) {
                android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    android.app.NotificationChannel ch = new android.app.NotificationChannel("low_stock", "Low Stock", android.app.NotificationManager.IMPORTANCE_LOW);
                    nm.createNotificationChannel(ch);
                }
                android.app.Notification n = new android.app.Notification.Builder(this)
                    .setContentTitle("Low Stock").setContentText(lowCount + " item(s) at/below threshold (" + th + ")")
                    .setSmallIcon(android.R.drawable.ic_dialog_alert).build();
                nm.notify(1234, n);
            }
        } catch (Exception ignored) {}
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 777 && resultCode == RESULT_OK && data != null) {
            String barcode = data.getStringExtra("barcode");
            if (barcode != null) {
                Cursor c = db.rawQuery("SELECT item, model, buy_pcs FROM inventory WHERE LOWER(model) = LOWER(?) OR LOWER(item) = LOWER(?)", new String[]{barcode, barcode});
                if (c.moveToFirst()) {
                    itemInput.setText(c.getString(0)); modelInput.setText(c.getString(1));
                    hiddenBuyingPrice = c.getDouble(2); sellInput.requestFocus();
                } else { modelInput.setText(barcode); }
                c.close();
            }
        }
    }

    private EditText styledInput(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setTextSize(14);
        e.setBackground(roundedBg()); e.setPadding(dp(14), dp(11), dp(14), dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8)); e.setLayoutParams(lp);
        return e;
    }

    private GradientDrawable roundedBg() {
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(14));
        g.setColor(Color.parseColor("#F5F5F7")); g.setStroke(dp(1), Color.parseColor("#E5E5EA"));
        return g;
    }


    private void updateBatchDeleteBar() {
        if (batchDeleteBar == null) return;
        batchDeleteBar.setVisibility(selectionMode && !selectedSaleIds.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void exitSelectionMode() {
        selectionMode = false;
        selectedSaleIds.clear();
        if (batchDeleteBar != null) batchDeleteBar.setVisibility(View.GONE);
        loadLatestSession();
    }

    private void batchDeleteSelected() {
        if (selectedSaleIds.isEmpty()) { Toast.makeText(this, "No items selected", Toast.LENGTH_SHORT).show(); return; }
        PinPrompt.ask(this, () -> {
            int deleted = 0;
            for (Long idLong : selectedSaleIds) {
            long id = idLong;
                Cursor c = db.rawQuery("SELECT item, qty, unit FROM sales WHERE id = ?", new String[]{String.valueOf(id)});
                if (c.moveToFirst()) {
                    String it = c.getString(0); double q = c.getDouble(1); String un = c.getString(2);
                    if (un == null || un.isEmpty()) un = "pcs";
                    double mult = 1;
                    if ("dozen".equalsIgnoreCase(un)) mult = 12;
                    else if ("carton".equalsIgnoreCase(un)) {
                        Cursor pp = db.rawQuery("SELECT pieces_per_carton FROM inventory WHERE LOWER(item) = LOWER(?)", new String[]{it});
                        double ppc = 12; if (pp.moveToFirst()) ppc = pp.getDouble(0); pp.close();
                        if (ppc <= 0) ppc = 12; mult = ppc;
                    }
                    db.execSQL("UPDATE inventory SET qty = qty + ? WHERE LOWER(item) = LOWER(?)", new Object[]{q * mult, it});
                    Toast.makeText(this, "Deleting id=" + id, Toast.LENGTH_SHORT).show();
                    db.execSQL("DELETE FROM sales WHERE id = ?", new Object[]{id});
                    Cursor v = db.rawQuery("SELECT changes()", null);
                    int ch = 0; if (v.moveToFirst()) ch = v.getInt(0); v.close();
                    Toast.makeText(this, "changes=" + ch, Toast.LENGTH_SHORT).show();
                    if (ch > 0) deleted++;
                }
                c.close();
            }
            CloudSync.upload(this);
            selectionMode = false;
            selectedSaleIds.clear();
            if (batchDeleteBar != null) batchDeleteBar.setVisibility(View.GONE);
            Cursor cnt = db.rawQuery("SELECT COUNT(*) FROM sales WHERE receipt_no = ?", new String[]{currentReceiptNo});
            int remaining = 0; if (cnt.moveToFirst()) remaining = cnt.getInt(0); cnt.close();
            if (remaining == 0) {
                currentReceiptNo = "";
                sessionListContainer.removeAllViews();
                sessionTotal = 0;
                totalText.setText("TOTAL: UGX 0");
                receiptCard.setVisibility(View.GONE);
                prefs.edit().remove("draftReceipt").remove("draftClient").apply();
                String newNo = "BK-" + new java.text.SimpleDateFormat("yyyyMMdd", Locale.US).format(new java.util.Date()) + "-" + String.format(Locale.US, "%03d", System.currentTimeMillis() % 1000);
                currentReceiptNo = newNo;
                receiptNoText.setText("Receipt No: " + currentReceiptNo);
            } else {
                loadLatestSession();
            }
            Toast.makeText(this, "Deleted " + deleted + " items", Toast.LENGTH_SHORT).show();
        });
    }


    private void checkAccountSwitch() {
        try {
            com.google.firebase.auth.FirebaseUser u = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
            if (u == null) return;
            String curUid = u.getUid();
            String prevUid = prefs.getString("lastUid", "");
            if (!prevUid.isEmpty() && !prevUid.equals(curUid)) {
                SQLiteDatabase d = DatabaseHelper.get(this);
                d.execSQL("DELETE FROM sales");
                d.execSQL("DELETE FROM inventory");
                d.execSQL("DELETE FROM clients");
                d.execSQL("DELETE FROM expenses");
                d.execSQL("DELETE FROM debt_payments");
                d.execSQL("DELETE FROM closed_days");
                Toast.makeText(this, "Account switched — local data refreshed from cloud", Toast.LENGTH_LONG).show();
            }
            prefs.edit().putString("lastUid", curUid).apply();
        } catch (Exception ignored) {}
    }

    private int dp(int v) { return Math.round((float) v * getResources().getDisplayMetrics().density); }


    private void showCashCalculatorDialog(Runnable onDone) {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        TextView totalTv = new TextView(this);
        totalTv.setText(String.format(java.util.Locale.US, "Total: UGX %,.0f", sessionTotal));
        totalTv.setTextSize(15); totalTv.setTypeface(null, android.graphics.Typeface.BOLD);
        totalTv.setTextColor(Color.parseColor("#1C1C1E")); totalTv.setPadding(0, 0, 0, dp(10));
        ll.addView(totalTv);

        TextView label = new TextView(this);
        label.setText("Money provided by customer (optional)");
        label.setTextSize(12); label.setTextColor(Color.parseColor("#6E6E73"));
        label.setPadding(0, 0, 0, dp(4)); ll.addView(label);

        final EditText providedIn = new EditText(this);
        providedIn.setHint("Amount received");
        providedIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        providedIn.setTextSize(16);
        providedIn.setBackground(ModernDialog.roundedInput(this));
        providedIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        ll.addView(providedIn);

        final TextView changeTv = new TextView(this);
        changeTv.setTextSize(14); changeTv.setTypeface(null, android.graphics.Typeface.BOLD);
        changeTv.setPadding(0, dp(10), 0, 0);
        ll.addView(changeTv);

        providedIn.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                String t = s.toString().trim();
                if (t.isEmpty()) { changeTv.setText(""); return; }
                try {
                    double paid = Double.parseDouble(t);
                    double diff = paid - sessionTotal;
                    if (diff > 0.01) {
                        changeTv.setText(String.format(java.util.Locale.US, "Change to give back: UGX %,.0f", diff));
                        changeTv.setTextColor(Color.parseColor("#388E3C"));
                    } else if (diff < -0.01) {
                        changeTv.setText(String.format(java.util.Locale.US, "Short by: UGX %,.0f", -diff));
                        changeTv.setTextColor(Color.parseColor("#D32F2F"));
                    } else {
                        changeTv.setText("Exact amount. No change.");
                        changeTv.setTextColor(Color.parseColor("#6E6E73"));
                    }
                } catch (Exception e) { changeTv.setText(""); }
            }
        });

        ModernDialog.create(this, "Cash Received", ll, "Save Receipt", "Skip", (d) -> onDone.run(), null).show();
    }

    private void showShareReceiptDialog() {
        LinearLayout ll = new LinearLayout(this); ll.setOrientation(LinearLayout.VERTICAL);
        TextView msg = new TextView(this);
        msg.setText("Receipt " + currentReceiptNo + " saved.\n\nShare it with customer?");
        msg.setTextSize(14); msg.setTextColor(Color.parseColor("#6E6E73")); msg.setPadding(0, 0, 0, dp(10));
        ll.addView(msg);
        ModernDialog.create(this, "Receipt Saved", ll, "Share", "New Sale", (d) -> {
            pendingFinishAfterShare = true;
            shareReceiptText();
        }, () -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("NEW_SESSION", true);
            startActivity(intent); finish();
        }).show();
    }

    private void shareReceiptText() {
        StringBuilder sb = new StringBuilder();
        sb.append("🧾 RECEIPT ").append(currentReceiptNo).append("\n");
        sb.append("Date: ").append(currentDate).append("\n");
        String client = receiptClientText.getText().toString().replace("Client: ", "").trim();
        if (!client.isEmpty()) sb.append("Client: ").append(client).append("\n");
        sb.append("────────────────\n");
        Cursor c = db.rawQuery("SELECT item, model, qty, unit, sell FROM sales WHERE receipt_no = ?", new String[]{currentReceiptNo});
        double total = 0;
        if (c.moveToFirst()) {
            do {
                String item = c.isNull(0) ? "" : c.getString(0);
                String model = c.isNull(1) ? "" : c.getString(1);
                double qty = c.getDouble(2);
                String unit = c.isNull(3) ? "pcs" : c.getString(3);
                double sell = c.getDouble(4);
                total += sell;
                sb.append(String.format(java.util.Locale.US, "%.0f %s × %s%s = UGX %,.0f\n",
                    qty, unit, item, model.isEmpty() ? "" : " (" + model + ")", sell));
            } while (c.moveToNext());
        }
        c.close();
        sb.append("────────────────\n");
        sb.append(String.format(java.util.Locale.US, "TOTAL: UGX %,.0f\n", total));
        sb.append("\nThank you for your business! 🙏");

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Receipt " + currentReceiptNo);
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, "Share receipt via"));
    }
}
