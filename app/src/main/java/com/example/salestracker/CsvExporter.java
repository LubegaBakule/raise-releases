package com.example.salestracker;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CsvExporter {

    public static Uri exportDaySales(Context ctx, String date) {
        StringBuilder sb = new StringBuilder();
        sb.append("Date,Receipt,Client,Item,Model,Qty,Unit,Sell,Buy,Profit,Type,Time\n");
        SQLiteDatabase db = ctx.openOrCreateDatabase("RaiseDB", Context.MODE_PRIVATE, null);
        Cursor c = db.rawQuery(
            "SELECT date,receipt_no,client,item,model,qty,unit,sell,buy,profit,type,time " +
            "FROM sales WHERE date = ? ORDER BY id ASC", new String[]{date});
        int count = 0;
        while (c.moveToNext()) {
            count++;
            for (int i = 0; i < 12; i++) {
                String v = c.isNull(i) ? "" : c.getString(i);
                sb.append(esc(v));
                if (i < 11) sb.append(",");
            }
            sb.append("\n");
        }
        c.close();
        return writeAndShare(ctx, sb.toString(), "sales_" + date + ".csv", count);
    }

    public static Uri exportAllSales(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("Date,Receipt,Client,Item,Model,Qty,Unit,Sell,Buy,Profit,Type,Time\n");
        SQLiteDatabase db = ctx.openOrCreateDatabase("RaiseDB", Context.MODE_PRIVATE, null);
        Cursor c = db.rawQuery(
            "SELECT date,receipt_no,client,item,model,qty,unit,sell,buy,profit,type,time " +
            "FROM sales ORDER BY id ASC", null);
        int count = 0;
        while (c.moveToNext()) {
            count++;
            for (int i = 0; i < 12; i++) {
                String v = c.isNull(i) ? "" : c.getString(i);
                sb.append(esc(v));
                if (i < 11) sb.append(",");
            }
            sb.append("\n");
        }
        c.close();
        return writeAndShare(ctx, sb.toString(), "sales_all_" + today() + ".csv", count);
    }

    public static Uri exportInventory(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("Item,Model,Capacity,Power,Qty,PCS_Price,CTN_Price\n");
        SQLiteDatabase db = ctx.openOrCreateDatabase("RaiseDB", Context.MODE_PRIVATE, null);
        Cursor c = db.rawQuery(
            "SELECT item,model,capacity,power,qty,buy_pcs,buy_ctn FROM inventory ORDER BY item ASC", null);
        int count = 0;
        while (c.moveToNext()) {
            count++;
            for (int i = 0; i < 7; i++) {
                String v = c.isNull(i) ? "" : c.getString(i);
                sb.append(esc(v));
                if (i < 6) sb.append(",");
            }
            sb.append("\n");
        }
        c.close();
        return writeAndShare(ctx, sb.toString(), "inventory_" + today() + ".csv", count);
    }

    private static Uri writeAndShare(Context ctx, String content, String filename, int count) {
        try {
            File dir = new File(ctx.getCacheDir(), "exports");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, filename);
            FileWriter fw = new FileWriter(file);
            fw.write(content);
            fw.close();

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);

            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/csv");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Sales Export (" + count + " rows)");
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Share CSV (" + count + " rows) via..."));
            return uri;
        } catch (Exception e) {
            android.widget.Toast.makeText(ctx, "Export failed: " + e.getMessage(),
                android.widget.Toast.LENGTH_LONG).show();
            return null;
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n"))
            return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }
}
