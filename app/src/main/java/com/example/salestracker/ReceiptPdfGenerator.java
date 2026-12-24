package com.example.salestracker;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;

public class ReceiptPdfGenerator {

    private static final int PAGE_W = 300;
    private static final int MARGIN = 16;
    private static final int LINE_H = 15;

    public static Uri generateAndShare(Context ctx, String receiptNo, String date, String client) {
        SQLiteDatabase db = DatabaseHelper.get(ctx);

        Cursor info = db.rawQuery(
            "SELECT date,time,client FROM sales WHERE receipt_no = ? LIMIT 1",
            new String[]{receiptNo});
        String dateStr = "", time = "", clientName = "Walk-in";
        if (info.moveToFirst()) {
            dateStr = info.getString(0);
            time = info.getString(1) == null ? "" : info.getString(1);
            String cl = info.getString(2);
            if (cl != null && !cl.isEmpty()) clientName = cl;
        }
        info.close();

        boolean walkIn = client == null || client.isEmpty() || "Walk-in".equalsIgnoreCase(client);
        Cursor rows;
        if (walkIn) {
            rows = db.rawQuery(
                "SELECT item,model,qty,unit,sell FROM sales WHERE date = ? AND (client IS NULL OR client = '') AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' ORDER BY id ASC",
                new String[]{date != null && !date.isEmpty() ? date : dateStr});
        } else {
            rows = db.rawQuery(
                "SELECT item,model,qty,unit,sell FROM sales WHERE LOWER(client) = LOWER(?) AND type IN ('SALE','BACKORDER','DEBTOR') AND receipt_no NOT LIKE 'IMP-%' ORDER BY id ASC",
                new String[]{client});
        }
        int rowCount = rows.getCount();
        double total = 0;
        rows.moveToFirst();
        while (!rows.isAfterLast()) {
            total += rows.getDouble(4);
            rows.moveToNext();
        }
        rows.moveToFirst();

        int pageH = 210 + (rowCount * (LINE_H * 2)) + 110;

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo pi = new PdfDocument.PageInfo.Builder(PAGE_W, pageH, 1).create();
        PdfDocument.Page page = doc.startPage(pi);
        android.graphics.Canvas canvas = page.getCanvas();
        canvas.drawColor(Color.WHITE);

        Paint bold = new Paint(); bold.setColor(Color.BLACK); bold.setTextSize(13); bold.setFakeBoldText(true); bold.setAntiAlias(true);
        Paint normal = new Paint(); normal.setColor(Color.BLACK); normal.setTextSize(10); normal.setAntiAlias(true);
        Paint small = new Paint(); small.setColor(Color.parseColor("#666666")); small.setTextSize(9); small.setAntiAlias(true);
        Paint rightSmall = new Paint(); rightSmall.setColor(Color.parseColor("#666666")); rightSmall.setTextSize(9); rightSmall.setTextAlign(Paint.Align.RIGHT); rightSmall.setAntiAlias(true);
        Paint right = new Paint(); right.setColor(Color.BLACK); right.setTextSize(10); right.setTextAlign(Paint.Align.RIGHT); right.setAntiAlias(true);

        int y = 28;
        canvas.drawText("BK TIMOTHY KITCHENWARE", MARGIN, y, bold); y += 15;
        canvas.drawText("0702830949, 0782250844", MARGIN, y, small); y += 12;
        canvas.drawText("Nyumba Kubwa, XP113/114", MARGIN, y, small); y += 22;

        // Receipt on left, Date on right — same line
        String dateLine = date + (time.isEmpty() ? "" : " " + time);
        canvas.drawText(receiptNo, MARGIN, y, normal);
        canvas.drawText(dateLine, PAGE_W - MARGIN, y, right); y += 14;

        canvas.drawText("Client: " + clientName, MARGIN, y, normal); y += 20;

        // Items — no lines, no ITEM/AMOUNT headers, just clean columns
        while (!rows.isAfterLast()) {
            String item = rows.getString(0);
            String model = rows.getString(1) == null ? "" : rows.getString(1);
            double qty = rows.getDouble(2);
            String unit = rows.getString(3) == null || rows.getString(3).isEmpty() ? "pcs" : rows.getString(3);
            double sell = rows.getDouble(4);

            String line1 = String.format(Locale.US, "%.0f %s %s", qty, unit, item);
            String line2 = model.isEmpty() ? "" : "   (" + model + ")";
            String amt = String.format(Locale.US, "%,.0f", sell);

            canvas.drawText(line1, MARGIN, y, normal);
            canvas.drawText(amt, PAGE_W - MARGIN, y, right);
            y += LINE_H;
            if (!line2.isEmpty()) { canvas.drawText(line2, MARGIN, y, small); y += LINE_H - 3; }
            rows.moveToNext();
        }
        rows.close();

        y += 10;
        Paint totalPaint = new Paint(); totalPaint.setColor(Color.BLACK); totalPaint.setTextSize(14); totalPaint.setFakeBoldText(true); totalPaint.setTextAlign(Paint.Align.RIGHT); totalPaint.setAntiAlias(true);
        canvas.drawText("TOTAL: UGX " + String.format(Locale.US, "%,.0f", total), PAGE_W - MARGIN, y, totalPaint);
        y += 22;
        canvas.drawText("Thank you for your business!", MARGIN, y, small);

        doc.finishPage(page);

        try {
            File dir = new File(ctx.getCacheDir(), "receipts");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "receipt_" + receiptNo + ".pdf");
            FileOutputStream fos = new FileOutputStream(f);
            doc.writeTo(fos);
            fos.close();
            doc.close();

            Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", f);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/pdf");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Share receipt PDF via..."));
            return uri;
        } catch (Exception e) {
            android.widget.Toast.makeText(ctx, "PDF failed: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            doc.close();
            return null;
        }
    }
}
