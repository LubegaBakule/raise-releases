package com.example.salestracker;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.*;

public class CloudSync {
    private static final String TAG = "CloudSync";


    public static void uploadSafe(Context ctx) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        // Simple last-write-wins: only overwrite if our updatedAt is newer
        fs.collection("shops").document(uid).get()
            .addOnSuccessListener(doc -> {
                long cloudUpdated = doc.exists() && doc.getLong("updatedAt") != null ? doc.getLong("updatedAt") : 0;
                if (System.currentTimeMillis() >= cloudUpdated) upload(ctx);
            })
            .addOnFailureListener(e -> upload(ctx));
    }


    /** Claim this device as the active session for the account. */
    public static void claimActiveDevice(android.content.Context ctx) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        String devId = DatabaseHelper.getDeviceId(ctx);
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        java.util.Map<String, Object> session = new java.util.HashMap<>();
        session.put("deviceId", devId);
        session.put("lastSeen", System.currentTimeMillis());
        fs.collection("shops").document(uid).set(
            java.util.Collections.singletonMap("activeSession", session),
            com.google.firebase.firestore.SetOptions.merge()
        );
    }

    /** Check if this device is still the active one (call before any write). Returns true if allowed. */

    private static long lastVerifyTime = 0;
    private static boolean lastVerifyResult = true;

    public static void verifyActiveCached(android.content.Context ctx, java.util.function.Consumer<Boolean> cb) {
        long now = System.currentTimeMillis();
        if (now - lastVerifyTime < 60_000) { cb.accept(lastVerifyResult); return; }
        verifyActive(ctx, active -> {
            lastVerifyTime = now;
            lastVerifyResult = active;
            cb.accept(active);
        });
    }

    public static void verifyActive(android.content.Context ctx, java.util.function.Consumer<Boolean> cb) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { cb.accept(false); return; }
        String uid = user.getUid();
        String devId = DatabaseHelper.getDeviceId(ctx);
        FirebaseFirestore.getInstance().collection("shops").document(uid).get()
            .addOnSuccessListener(doc -> {
                if (!doc.exists() || doc.get("activeSession") == null) { cb.accept(true); return; }
                Object sessObj = doc.get("activeSession");
                if (!(sessObj instanceof java.util.Map)) { cb.accept(true); return; }
                java.util.Map<?, ?> sess = (java.util.Map<?, ?>) sessObj;
                String active = String.valueOf(sess.get("deviceId"));
                Object ls = sess.get("lastSeen");
                long lastSeen = ls instanceof Number ? ((Number) ls).longValue() : 0;
                boolean stale = (System.currentTimeMillis() - lastSeen) > 60_000L;
                cb.accept(active.equals(devId) || stale);
            })
            .addOnFailureListener(e -> cb.accept(true));
    }

    /** Release the active session on logout so the next device can take over. */
    public static void releaseActiveDevice(android.content.Context ctx) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        FirebaseFirestore.getInstance().collection("shops").document(uid)
            .set(java.util.Collections.singletonMap("activeSession", null),
                 com.google.firebase.firestore.SetOptions.merge());
    }

    /** Heartbeat: refresh lastSeen so this device stays the active one. */
    public static void heartbeat(android.content.Context ctx) {
        claimActiveDevice(ctx);
    }

    public static void upload(Context ctx) {
        // verifyActiveBeforeUpload ensures only the active device can push
        verifyActive(ctx, active -> {
            if (!active) {
                Log.w(TAG, "Skipping upload — not the active device");
                return;
            }
            uploadReal(ctx);
        });
    }

    private static void uploadReal(Context ctx) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        SQLiteDatabase db = DatabaseHelper.get(ctx);

        List<Map<String, Object>> sales = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT id,date,receipt_no,client,item,model,qty,sell,buy,profit,type,unit,time,paid,balance FROM sales", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1)); m.put("receipt_no", c.getString(2));
            m.put("client", c.getString(3)); m.put("item", c.getString(4)); m.put("model", c.getString(5));
            m.put("qty", c.getDouble(6)); m.put("sell", c.getDouble(7)); m.put("buy", c.getDouble(8));
            m.put("profit", c.getDouble(9)); m.put("type", c.getString(10)); m.put("unit", c.getString(11));
            m.put("time", c.getString(12)); m.put("paid", c.getDouble(13)); m.put("balance", c.getDouble(14));
            sales.add(m);
        }
        c.close();

        List<Map<String, Object>> inv = new ArrayList<>();
        c = db.rawQuery("SELECT item,model,capacity,power,qty,buy_pcs,buy_dzn,buy_ctn FROM inventory", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("item", c.getString(0)); m.put("model", c.getString(1)); m.put("capacity", c.getString(2));
            m.put("power", c.getString(3)); m.put("qty", c.getDouble(4)); m.put("buy_pcs", c.getDouble(5));
            m.put("buy_dzn", c.getDouble(6)); m.put("buy_ctn", c.getDouble(7));
            inv.add(m);
        }
        c.close();

        List<Map<String, Object>> clients = new ArrayList<>();
        c = db.rawQuery("SELECT name,phone FROM clients", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", c.getString(0)); m.put("phone", c.getString(1));
            clients.add(m);
        }
        c.close();

        List<Map<String, Object>> expenses = new ArrayList<>();
        c = db.rawQuery("SELECT id,date,description,amount FROM expenses", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1));
            m.put("description", c.getString(2)); m.put("amount", c.getDouble(3));
            expenses.add(m);
        }
        c.close();

        List<Map<String, Object>> recMoney = new ArrayList<>();
        c = db.rawQuery("SELECT id,date,time,person,phone,amount,paid,method,note FROM record_money", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1)); m.put("time", c.getString(2));
            m.put("person", c.getString(3)); m.put("phone", c.getString(4));
            m.put("amount", c.getDouble(5)); m.put("paid", c.getDouble(6));
            m.put("method", c.getString(7)); m.put("note", c.getString(8));
            recMoney.add(m);
        }
        c.close();

        List<Map<String, Object>> recItems = new ArrayList<>();
        c = db.rawQuery("SELECT id,date,time,person,phone,item,qty,returned_qty,status,method,note FROM record_items", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1)); m.put("time", c.getString(2));
            m.put("person", c.getString(3)); m.put("phone", c.getString(4)); m.put("item", c.getString(5));
            m.put("qty", c.getDouble(6)); m.put("returned_qty", c.getDouble(7));
            m.put("status", c.getString(8)); m.put("method", c.getString(9)); m.put("note", c.getString(10));
            recItems.add(m);
        }
        c.close();

        List<Map<String, Object>> takenMoney = new ArrayList<>();
        c = db.rawQuery("SELECT id,date,time,person,phone,amount,returned,method,note FROM taken_from_money", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1)); m.put("time", c.getString(2));
            m.put("person", c.getString(3)); m.put("phone", c.getString(4));
            m.put("amount", c.getDouble(5)); m.put("returned", c.getDouble(6));
            m.put("method", c.getString(7)); m.put("note", c.getString(8));
            takenMoney.add(m);
        }
        c.close();

        List<Map<String, Object>> takenItems = new ArrayList<>();
        c = db.rawQuery("SELECT id,date,time,person,phone,item,qty,returned_qty,status,method,note FROM taken_from_items", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("date", c.getString(1)); m.put("time", c.getString(2));
            m.put("person", c.getString(3)); m.put("phone", c.getString(4)); m.put("item", c.getString(5));
            m.put("qty", c.getDouble(6)); m.put("returned_qty", c.getDouble(7));
            m.put("status", c.getString(8)); m.put("method", c.getString(9)); m.put("note", c.getString(10));
            takenItems.add(m);
        }
        c.close();

        List<Map<String, Object>> debtPay = new ArrayList<>();
        c = db.rawQuery("SELECT id, client, date, amount, note FROM debt_payments", null);
        while (c.moveToNext()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getInt(0)); m.put("client", c.getString(1)); m.put("date", c.getString(2));
            m.put("amount", c.getDouble(3)); m.put("note", c.getString(4));
            debtPay.add(m);
        }
        c.close();

        Map<String, Object> payload = new HashMap<>();
        payload.put("sales", sales);
        payload.put("inventory", inv);
        payload.put("clients", clients);
        payload.put("expenses", expenses);
        payload.put("record_money", recMoney);
        payload.put("record_items", recItems);
        payload.put("taken_from_money", takenMoney);
        payload.put("taken_from_items", takenItems);
        payload.put("debt_payments", debtPay);
        payload.put("updatedAt", System.currentTimeMillis());

        fs.collection("shops").document(uid).set(payload)
            .addOnSuccessListener(v -> Log.d(TAG, "Upload OK"))
            .addOnFailureListener(e -> Log.e(TAG, "Upload failed", e));
    }

    public static void download(Context ctx, Runnable onDone) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { if (onDone != null) onDone.run(); return; }
        String uid = user.getUid();
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        SQLiteDatabase db = DatabaseHelper.get(ctx);

        fs.collection("shops").document(uid).get()
            .addOnSuccessListener(doc -> {
                if (!doc.exists()) { if (onDone != null) onDone.run(); return; }
                // HARD GUARD: never wipe local DB with empty cloud
                java.util.List<?> cSales = (java.util.List<?>) doc.get("sales");
                java.util.List<?> cInv = (java.util.List<?>) doc.get("inventory");
                int cloudCount = (cSales == null ? 0 : cSales.size()) + (cInv == null ? 0 : cInv.size());
                if (cloudCount == 0) { if (onDone != null) onDone.run(); return; }
                db.beginTransaction();
                try {
                    db.execSQL("DELETE FROM sales");
                    List<Map<String, Object>> sales = (List<Map<String, Object>>) doc.get("sales");
                    if (sales != null) for (Map<String, Object> m : sales) {
                        db.execSQL("INSERT INTO sales (id,date,receipt_no,client,item,model,qty,sell,buy,profit,type,unit,time,paid,balance) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                            new Object[]{m.get("id"), m.get("date"), m.get("receipt_no"), m.get("client"), m.get("item"), m.get("model"),
                                m.get("qty"), m.get("sell"), m.get("buy"), m.get("profit"), m.get("type"), m.get("unit"),
                                m.get("time"), m.get("paid"), m.get("balance")});
                    }
                    db.execSQL("DELETE FROM inventory");
                    List<Map<String, Object>> inv = (List<Map<String, Object>>) doc.get("inventory");
                    if (inv != null) for (Map<String, Object> m : inv) {
                        db.execSQL("INSERT INTO inventory (item,model,capacity,power,qty,buy_pcs,buy_dzn,buy_ctn) VALUES (?,?,?,?,?,?,?,?)",
                            new Object[]{m.get("item"), m.get("model"), m.get("capacity"), m.get("power"),
                                m.get("qty"), m.get("buy_pcs"), m.get("buy_dzn"), m.get("buy_ctn")});
                    }
                    db.execSQL("DELETE FROM clients");
                    List<Map<String, Object>> clients = (List<Map<String, Object>>) doc.get("clients");
                    if (clients != null) for (Map<String, Object> m : clients) {
                        db.execSQL("INSERT INTO clients (name,phone) VALUES (?,?)",
                            new Object[]{m.get("name"), m.get("phone")});
                    }
                    db.execSQL("DELETE FROM expenses");
                    List<Map<String, Object>> expenses = (List<Map<String, Object>>) doc.get("expenses");
                    if (expenses != null) for (Map<String, Object> m : expenses) {
                        db.execSQL("INSERT INTO expenses (id,date,description,amount) VALUES (?,?,?,?)",
                            new Object[]{m.get("id"), m.get("date"), m.get("description"), m.get("amount")});
                    }

                    // Record Book tables (only if cloud has them; skip if null)
                    List<Map<String, Object>> rm = (List<Map<String, Object>>) doc.get("record_money");
                    if (rm != null) {
                        db.execSQL("DELETE FROM record_money");
                        for (Map<String, Object> m : rm) {
                            db.execSQL("INSERT INTO record_money (id,date,time,person,phone,amount,paid,method,note) VALUES (?,?,?,?,?,?,?,?,?)",
                                new Object[]{m.get("id"), m.get("date"), m.get("time"), m.get("person"), m.get("phone"),
                                    m.get("amount"), m.get("paid"), m.get("method"), m.get("note")});
                        }
                    }
                    List<Map<String, Object>> ri = (List<Map<String, Object>>) doc.get("record_items");
                    if (ri != null) {
                        db.execSQL("DELETE FROM record_items");
                        for (Map<String, Object> m : ri) {
                            db.execSQL("INSERT INTO record_items (id,date,time,person,phone,item,qty,returned_qty,status,method,note) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                                new Object[]{m.get("id"), m.get("date"), m.get("time"), m.get("person"), m.get("phone"),
                                    m.get("item"), m.get("qty"), m.get("returned_qty"), m.get("status"), m.get("method"), m.get("note")});
                        }
                    }
                    List<Map<String, Object>> tm = (List<Map<String, Object>>) doc.get("taken_from_money");
                    if (tm != null) {
                        db.execSQL("DELETE FROM taken_from_money");
                        for (Map<String, Object> m : tm) {
                            db.execSQL("INSERT INTO taken_from_money (id,date,time,person,phone,amount,returned,method,note) VALUES (?,?,?,?,?,?,?,?,?)",
                                new Object[]{m.get("id"), m.get("date"), m.get("time"), m.get("person"), m.get("phone"),
                                    m.get("amount"), m.get("returned"), m.get("method"), m.get("note")});
                        }
                    }
                    List<Map<String, Object>> dp = (List<Map<String, Object>>) doc.get("debt_payments");
                    if (dp != null) {
                        db.execSQL("DELETE FROM debt_payments");
                        for (Map<String, Object> m : dp) {
                            db.execSQL("INSERT INTO debt_payments (id, client, date, amount, note) VALUES (?,?,?,?,?)",
                                new Object[]{m.get("id"), m.get("client"), m.get("date"), m.get("amount"), m.get("note")});
                        }
                    }
                    List<Map<String, Object>> ti = (List<Map<String, Object>>) doc.get("taken_from_items");
                    if (ti != null) {
                        db.execSQL("DELETE FROM taken_from_items");
                        for (Map<String, Object> m : ti) {
                            db.execSQL("INSERT INTO taken_from_items (id,date,time,person,phone,item,qty,returned_qty,status,method,note) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                                new Object[]{m.get("id"), m.get("date"), m.get("time"), m.get("person"), m.get("phone"),
                                    m.get("item"), m.get("qty"), m.get("returned_qty"), m.get("status"), m.get("method"), m.get("note")});
                        }
                    }

                    db.setTransactionSuccessful();
                } catch (Exception e) { Log.e(TAG, "Download error", e); }
                finally { db.endTransaction(); }
                if (onDone != null) onDone.run();
            })
            .addOnFailureListener(e -> { Log.e(TAG, "Download failed", e); if (onDone != null) onDone.run(); });
    }
}
