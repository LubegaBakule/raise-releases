package com.example.salestracker;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.Locale;

/**
 * ESC/POS thermal printer helper.
 * Supports 58mm (32 chars/line) and 80mm (48 chars/line) widths.
 * Wire it up once you have a Bluetooth printer: call buildReceiptCommands(receiptNo)
 * and send the returned bytes to your BluetoothSocket's OutputStream.
 */
public class ThermalPrinter {

    public static final int WIDTH_58MM = 32;
    public static final int WIDTH_80MM = 48;

    private static final byte ESC = 0x1B;
    private static final byte GS  = 0x1D;

    public static byte[] init() { return new byte[]{ESC, '@'}; }
    public static byte[] alignLeft()   { return new byte[]{ESC, 'a', 0}; }
    public static byte[] alignCenter() { return new byte[]{ESC, 'a', 1}; }
    public static byte[] alignRight()  { return new byte[]{ESC, 'a', 2}; }
    public static byte[] boldOn()  { return new byte[]{ESC, 'E', 1}; }
    public static byte[] boldOff() { return new byte[]{ESC, 'E', 0}; }
    public static byte[] doubleH() { return new byte[]{GS, '!', 0x10}; }
    public static byte[] normal()  { return new byte[]{GS, '!', 0x00}; }
    public static byte[] feed(int lines) {
        byte[] out = new byte[lines + 1];
        out[0] = ESC; out[1] = 'd'; out[2] = (byte) lines;
        for (int i = 0; i < lines; i++) out[i + 3 - 1] = 0x0A;
        return new byte[]{ESC, 'd', (byte) lines};
    }
    public static byte[] cut() { return new byte[]{GS, 'V', 66, 0}; }

    /** Returns full ESC/POS byte stream for a receipt. */
    public static byte[] buildReceipt(Context ctx, String receiptNo, int lineWidth) {
        SQLiteDatabase db = ctx.openOrCreateDatabase("RaiseDB", Context.MODE_PRIVATE, null);
        Cursor info = db.rawQuery(
            "SELECT date,time,client FROM sales WHERE receipt_no = ? LIMIT 1",
            new String[]{receiptNo});
        String date = "", time = "", client = "Walk-in";
        if (info.moveToFirst()) {
            date = info.getString(0);
            time = info.getString(1) == null ? "" : info.getString(1);
            String cl = info.getString(2);
            if (cl != null && !cl.isEmpty()) client = cl;
        }
        info.close();

        StringBuilder sb = new StringBuilder();
        sb.append("BK TIMOTHY KITCHENWARE\n");
        sb.append("0702830949, 0782250844\n");
        sb.append("Nyumba Kubwa, XP113/114\n");
        sb.append("--------------------------------\n");
        sb.append("Receipt: ").append(receiptNo).append("\n");
        sb.append("Date: ").append(date).append(" ").append(time).append("\n");
        sb.append("Client: ").append(client).append("\n");
        sb.append("--------------------------------\n");

        Cursor rows = db.rawQuery(
            "SELECT item,model,qty,unit,sell FROM sales WHERE receipt_no = ? ORDER BY id ASC",
            new String[]{receiptNo});
        double total = 0;
        while (rows.moveToNext()) {
            String item = rows.getString(0);
            String model = rows.getString(1) == null ? "" : rows.getString(1);
            double qty = rows.getDouble(2);
            String unit = rows.getString(3) == null || rows.getString(3).isEmpty() ? "pcs" : rows.getString(3);
            double sell = rows.getDouble(4);
            total += sell;

            String left = String.format(Locale.US, "%.0f%s %s", qty, unit, item);
            String right = String.format(Locale.US, "%,.0f", sell);
            sb.append(padTwoColumn(left, right, lineWidth)).append("\n");
            if (!model.isEmpty()) sb.append("   (").append(model).append(")\n");
        }
        rows.close();

        sb.append("--------------------------------\n");
        sb.append(padTwoColumn("TOTAL", "UGX " + String.format(Locale.US, "%,.0f", total), lineWidth)).append("\n");
        sb.append("Thank you!\n\n\n");

        return sb.toString().getBytes();
    }

    private static String padTwoColumn(String left, String right, int width) {
        int gap = width - left.length() - right.length();
        if (gap < 1) gap = 1;
        return left + new String(new char[gap]).replace('\0', ' ') + right;
    }

    /** Send bytes to a Bluetooth OutputStream (call from your BT pairing flow). */
    public static boolean send(OutputStream out, byte[] data) {
        try {
            out.write(init());
            out.write(alignLeft());
            out.write(data);
            out.write(feed(3));
            out.write(cut());
            out.flush();
            return true;
        } catch (Exception e) { return false; }
    }

    public static void showNotConfigured(Context ctx) {
        Toast.makeText(ctx,
            "Bluetooth printer not paired yet. Pair a 58mm or 80mm ESC/POS printer in Android settings first.",
            Toast.LENGTH_LONG).show();
    }
}
