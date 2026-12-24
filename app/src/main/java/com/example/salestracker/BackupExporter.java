package com.example.salestracker;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileWriter;
import java.util.Locale;

public class BackupExporter {

    public static void exportFullBackup(Context ctx) {
        try {
            SQLiteDatabase db = DatabaseHelper.get(ctx);
            StringBuilder sb = new StringBuilder();
            sb.append("=== SALES ===\n");
            sb.append("Date,Receipt,Client,Item,Model,Qty,Unit,Sell,Buy,Profit,Type,Paid,Balance,Time\n");
            Cursor c = db.rawQuery("SELECT date,receipt_no,client,item,model,qty,unit,sell,buy,profit,type,paid,balance,time FROM sales ORDER BY id ASC", null);
            while (c.moveToNext()) {
                for (int i = 0; i < 14; i++) {
                    String v = c.isNull(i) ? "" : c.getString(i);
                    if (v.contains(",") || v.contains("\"")) v = "\"" + v.replace("\"", "\"\"") + "\"";
                    sb.append(v); if (i < 13) sb.append(",");
                }
                sb.append("\n");
            }
            c.close();

            sb.append("\n=== INVENTORY ===\nItem,Model,Qty,PCS,DZN,CTN\n");
            c = db.rawQuery("SELECT item,model,qty,buy_pcs,buy_dzn,buy_ctn FROM inventory ORDER BY item ASC", null);
            while (c.moveToNext()) {
                for (int i = 0; i < 6; i++) { String v = c.isNull(i) ? "" : c.getString(i); sb.append(v); if (i < 5) sb.append(","); }
                sb.append("\n");
            }
            c.close();

            sb.append("\n=== CLIENTS ===\nName,Phone\n");
            c = db.rawQuery("SELECT name,phone FROM clients ORDER BY name ASC", null);
            while (c.moveToNext()) sb.append(c.getString(0)).append(",").append(c.isNull(1) ? "" : c.getString(1)).append("\n");
            c.close();

            sb.append("\n=== EXPENSES ===\nDate,Description,Amount\n");
            c = db.rawQuery("SELECT date,description,amount FROM expenses ORDER BY id ASC", null);
            while (c.moveToNext()) sb.append(c.getString(0)).append(",").append(c.getString(1)).append(",").append(String.format(Locale.US, "%.0f", c.getDouble(2))).append("\n");
            c.close();

            File dir = new File(ctx.getCacheDir(), "exports"); if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "Raise_Backup_" + System.currentTimeMillis() + ".txt");
            FileWriter fw = new FileWriter(file); fw.write(sb.toString()); fw.close();

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.setClipData(android.content.ClipData.newRawUri("backup", uri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Share Backup via..."));
        } catch (Exception e) {
            Toast.makeText(ctx, "Backup failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
