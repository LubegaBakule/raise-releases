package com.example.salestracker;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class WallpaperManager {
    private static final String FILE_NAME = "login_wallpaper.jpg";

    public static File getLocalFile(Context ctx) {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        return f.exists() ? f : null;
    }

    public static boolean setWallpaperFromUri(Context ctx, Uri uri) {
        try {
            InputStream in = ctx.getContentResolver().openInputStream(uri);
            File out = new File(ctx.getFilesDir(), FILE_NAME);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close(); fos.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void clear(Context ctx) {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        if (f.exists()) f.delete();
    }
}
