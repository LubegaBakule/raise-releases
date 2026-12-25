package com.example.salestracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "RaiseDB";
    public static final int DB_VERSION = 15;
    public static final String PREFS = "RaisePrefs";

    private static DatabaseHelper instance;

    public static synchronized SQLiteDatabase get(Context ctx) {
        if (instance == null) instance = new DatabaseHelper(ctx.getApplicationContext());
        SQLiteDatabase d = instance.getWritableDatabase();
        // Self-heal: ensure new columns exist (safe — wrapped in try/catch)
        try { d.execSQL("ALTER TABLE inventory ADD COLUMN dead_stock INTEGER DEFAULT 0"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE inventory ADD COLUMN dead_qty REAL DEFAULT 0"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_money ADD COLUMN phone TEXT DEFAULT ''"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_items ADD COLUMN phone TEXT DEFAULT ''"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_items ADD COLUMN returned_qty REAL DEFAULT 0"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_money ADD COLUMN time TEXT DEFAULT ''"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_money ADD COLUMN method TEXT DEFAULT 'Cash'"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_items ADD COLUMN time TEXT DEFAULT ''"); } catch (Exception e) {}
        try { d.execSQL("ALTER TABLE record_items ADD COLUMN method TEXT DEFAULT 'Cash'"); } catch (Exception e) {}
        try { d.execSQL("CREATE TABLE IF NOT EXISTS record_events (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, kind TEXT, person TEXT, item TEXT, amount REAL, method TEXT, note TEXT)"); } catch (Exception e) {}
        return d;
    }

    private DatabaseHelper(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sales (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, receipt_no TEXT, client TEXT, item TEXT, model TEXT, qty REAL, sell REAL, buy REAL, profit REAL, discount REAL DEFAULT 0, type TEXT, unit TEXT DEFAULT 'pcs', time TEXT, paid REAL DEFAULT 0, balance REAL DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS clients (name TEXT PRIMARY KEY, phone TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS inventory (item TEXT PRIMARY KEY, model TEXT, capacity TEXT DEFAULT '', power TEXT DEFAULT '', qty REAL, buy_pcs REAL, buy_dzn REAL, buy_ctn REAL, pieces_per_carton REAL DEFAULT 12, dead_stock INTEGER DEFAULT 0, dead_qty REAL DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS expenses (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, description TEXT, amount REAL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS debt_payments (id INTEGER PRIMARY KEY AUTOINCREMENT, client TEXT, date TEXT, amount REAL, note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS closed_days (date TEXT PRIMARY KEY, closed_at TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS record_money (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', amount REAL, paid REAL DEFAULT 0, method TEXT DEFAULT 'Cash', note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS record_items (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', item TEXT, qty REAL, returned_qty REAL DEFAULT 0, status TEXT DEFAULT 'TAKEN', method TEXT DEFAULT 'Cash', note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS taken_from_money (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', amount REAL, returned REAL DEFAULT 0, method TEXT DEFAULT 'Cash', note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS taken_from_items (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', item TEXT, qty REAL, returned_qty REAL DEFAULT 0, status TEXT DEFAULT 'TAKEN', method TEXT DEFAULT 'Cash', note TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // Defensive migration for record book + dead stock columns
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN dead_stock INTEGER DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN dead_qty REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_money ADD COLUMN phone TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_items ADD COLUMN phone TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_items ADD COLUMN returned_qty REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_money ADD COLUMN time TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_money ADD COLUMN method TEXT DEFAULT 'Cash'"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_items ADD COLUMN time TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE record_items ADD COLUMN method TEXT DEFAULT 'Cash'"); } catch (Exception e) {}
        try { db.execSQL("CREATE TABLE IF NOT EXISTS record_events (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, kind TEXT, person TEXT, item TEXT, amount REAL, method TEXT, note TEXT)"); } catch (Exception e) {}

        try { db.execSQL("ALTER TABLE sales ADD COLUMN unit TEXT DEFAULT 'pcs'"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN time TEXT"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN paid REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE sales ADD COLUMN balance REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN capacity TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN power TEXT DEFAULT ''"); } catch (Exception e) {}
        try { db.execSQL("CREATE TABLE IF NOT EXISTS debt_payments (id INTEGER PRIMARY KEY AUTOINCREMENT, client TEXT, date TEXT, amount REAL, note TEXT)"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN pieces_per_carton REAL DEFAULT 12"); } catch (Exception e) {}
        try { db.execSQL("ALTER TABLE inventory ADD COLUMN dead_stock INTEGER DEFAULT 0, dead_qty REAL DEFAULT 0"); } catch (Exception e) {}
        try { db.execSQL("CREATE TABLE IF NOT EXISTS record_money (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', amount REAL, paid REAL DEFAULT 0, method TEXT DEFAULT 'Cash', note TEXT)"); } catch (Exception e) {}
        try { db.execSQL("CREATE TABLE IF NOT EXISTS record_items (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', item TEXT, qty REAL, returned_qty REAL DEFAULT 0, status TEXT DEFAULT 'TAKEN', method TEXT DEFAULT 'Cash', note TEXT)"); } catch (Exception e) {}
        try { db.execSQL("CREATE TABLE IF NOT EXISTS closed_days (date TEXT PRIMARY KEY, closed_at TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS record_money (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', amount REAL, paid REAL DEFAULT 0, method TEXT DEFAULT 'Cash', note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS record_items (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', item TEXT, qty REAL, returned_qty REAL DEFAULT 0, status TEXT DEFAULT 'TAKEN', method TEXT DEFAULT 'Cash', note TEXT)"); } catch (Exception e) {}
        db.execSQL("CREATE TABLE IF NOT EXISTS taken_from_money (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', amount REAL, returned REAL DEFAULT 0, method TEXT DEFAULT 'Cash', note TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS taken_from_items (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT, time TEXT, person TEXT, phone TEXT DEFAULT '', item TEXT, qty REAL, returned_qty REAL DEFAULT 0, status TEXT DEFAULT 'TAKEN', method TEXT DEFAULT 'Cash', note TEXT)");
        try { db.execSQL("ALTER TABLE sales ADD COLUMN discount REAL DEFAULT 0"); } catch (Exception e) {}
    }


    public static String getDeviceId(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = p.getString("deviceId", "");
        if (id.isEmpty()) {
            id = "dev_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            p.edit().putString("deviceId", id).apply();
        }
        return id;
    }

    public static void backupIfNeeded(Context ctx) {
        try {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            File dir = new File(ctx.getCacheDir(), "backups");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "RaiseDB_" + today + ".db");
            if (out.exists()) return;
            File src = ctx.getDatabasePath(DB_NAME);
            if (!src.exists()) return;
            FileInputStream in = new FileInputStream(src);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close(); fos.close();
        } catch (Exception ignored) {}
    }

    public static double getTotalCapital(Context ctx) {
        SQLiteDatabase db = get(ctx);
        double total = 0;
        Cursor c = db.rawQuery("SELECT qty, buy_pcs FROM inventory", null);
        while (c.moveToNext()) total += c.getDouble(0) * c.getDouble(1);
        c.close();
        return total;
    }

    public static int getLowStockCount(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int threshold = p.getInt("lowStockThreshold", 3);
        SQLiteDatabase db = get(ctx);
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM inventory WHERE qty <= ?", new String[]{String.valueOf(threshold)});
        int count = 0; if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public static boolean isDayClosed(Context ctx, String date) {
        SQLiteDatabase db = get(ctx);
        Cursor c = db.rawQuery("SELECT 1 FROM closed_days WHERE date = ?", new String[]{date});
        boolean closed = c.moveToFirst();
        c.close();
        return closed;
    }

    public static void closeDay(Context ctx, String date) {
        SQLiteDatabase db = get(ctx);
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        db.execSQL("INSERT OR REPLACE INTO closed_days (date, closed_at) VALUES (?, ?)", new Object[]{date, now});
    }
}
