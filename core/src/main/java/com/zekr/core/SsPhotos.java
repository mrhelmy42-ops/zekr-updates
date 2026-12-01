package com.zekr.core;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;

/** مخزن صور حافظ الشاشة (بترفع من الموبايل). كل صورة بتتصغّر لحد ١٦٠٠ بكسل وبتتحفظ JPEG */
public class SsPhotos {
    public static final int MAX = 40;

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "ss");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static String[] list(Context c) {
        String[] l = dir(c).list();
        if (l == null) return new String[0];
        Arrays.sort(l);
        return l;
    }

    public static String add(Context c, byte[] data) {
        if (list(c).length >= MAX) return null;
        Bitmap bm = decodeSampled(data, 1600);
        if (bm == null) return null;
        int mx = Math.max(bm.getWidth(), bm.getHeight());
        if (mx > 1600) {
            float k = 1600f / mx;
            bm = Bitmap.createScaledBitmap(bm, Math.max(1, Math.round(bm.getWidth() * k)), Math.max(1, Math.round(bm.getHeight() * k)), true);
        }
        String name = "p" + System.currentTimeMillis() + ".jpg";
        try {
            FileOutputStream fo = new FileOutputStream(new File(dir(c), name));
            bm.compress(Bitmap.CompressFormat.JPEG, 88, fo);
            fo.close();
            return name;
        } catch (Exception e) {
            return null;
        }
    }

    /** يفك الصورة بحجم مناسب من البداية (عشان الصور الكبيرة ماتخلّصش الذاكرة على الأجهزة الضعيفة) */
    public static Bitmap decodeSampled(byte[] data, int maxDim) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        int s = 1;
        while (o.outWidth / (s * 2) >= maxDim || o.outHeight / (s * 2) >= maxDim) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        return BitmapFactory.decodeByteArray(data, 0, data.length, o2);
    }

    public static boolean delete(Context c, String name) {
        if (name == null || name.contains("/") || name.contains("\\") || name.contains("..")) return false;
        return new File(dir(c), name).delete();
    }

    /** يفك الصورة بحجم مناسب للشاشة (RGB_565 لتوفير الذاكرة) */
    public static Bitmap decode(File f, int w, int h) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        while (o.outWidth / (sample * 2) >= w && o.outHeight / (sample * 2) >= h) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        o2.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
    }

    public static byte[] thumb(File f, int size) {
        Bitmap b = decode(f, size, size);
        if (b == null) return null;
        int mx = Math.max(b.getWidth(), b.getHeight());
        if (mx > size) {
            float k = size / (float) mx;
            b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * k)), Math.max(1, Math.round(b.getHeight() * k)), true);
        }
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 80, bo);
        return bo.toByteArray();
    }

    // ---------- صور أونلاين (كاش لآخر ٨ صور) ----------
    public static final int ONLINE_KEEP = 8;

    public static File onlineDir(Context c) {
        File d = new File(c.getCacheDir(), "ssnet");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File[] onlineList(Context c) {
        File[] l = onlineDir(c).listFiles();
        if (l == null) return new File[0];
        Arrays.sort(l);
        return l;
    }

    /** بيحفظ صورة أونلاين (JPEG مصغّرة) ويمسح الأقدم لحد آخر ٨. بيرجّع الملف أو null */
    public static File addOnline(Context c, byte[] data) {
        Bitmap bm = decodeSampled(data, 1600);
        if (bm == null) return null;
        File f = new File(onlineDir(c), "n" + System.currentTimeMillis() + ".jpg");
        try {
            FileOutputStream fo = new FileOutputStream(f);
            bm.compress(Bitmap.CompressFormat.JPEG, 85, fo);
            fo.close();
        } catch (Exception e) { return null; }
        File[] l = onlineList(c);
        for (int i = 0; i < l.length - ONLINE_KEEP; i++) l[i].delete();
        return f;
    }
}
