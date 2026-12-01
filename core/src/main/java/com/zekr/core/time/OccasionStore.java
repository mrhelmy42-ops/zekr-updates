package com.zekr.core.time;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import com.zekr.core.Prefs;
import com.zekr.core.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** تخزين مناسباتك وتهانيك (نفس صيغة القديم: مفتاح "occ") + صور المناسبات */
public final class OccasionStore {
    private OccasionStore() {}

    /** أقصى بُعد للصورة المحفوظة (يحمي أجهزة أندرويد 7 من OOM) */
    public static final int MAXPX = 800;

    public static String raw(Context c) { return Prefs.sp(c).getString("occ", "[]"); }

    public static List<Occasion> load(Context c) {
        ArrayList<Occasion> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(raw(c));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Occasion it = new Occasion();
                it.id = o.getLong("id");
                it.name = o.optString("name", "");
                it.msg = o.optString("msg", "");
                it.photo = o.optString("photo", "");
                it.type = o.optInt("type", 0);
                it.month = o.optInt("month", 0);
                it.day = o.optInt("day", 1);
                it.hour = o.optInt("hour", 9);
                it.minute = Math.max(0, Math.min(59, o.optInt("minute", 0)));
                it.on = o.optBoolean("on", true);
                it.frame = o.optInt("frame", 0);
                l.add(it);
            }
        } catch (Exception ignored) {}
        return l;
    }

    public static void save(Context c, List<Occasion> l) {
        try {
            JSONArray a = new JSONArray();
            for (Occasion it : l) {
                a.put(new JSONObject().put("id", it.id).put("name", it.name).put("msg", it.msg)
                        .put("photo", it.photo).put("type", it.type).put("month", it.month)
                        .put("day", it.day).put("hour", it.hour).put("minute", it.minute).put("on", it.on).put("frame", it.frame));
            }
            Prefs.sp(c).edit().putString("occ", a.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static String photoPath(Context c, long id) {
        return new File(c.getFilesDir(), "occ_" + id + ".jpg").getAbsolutePath();
    }

    /** ياخد الصورة من المعرض/الفلاشة، يقصّها مربعة ويصغّرها */
    public static boolean importPhoto(Context c, Uri uri, long id) {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int s = 1;
            while (o.outWidth / s > MAXPX || o.outHeight / s > MAXPX) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = s;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(in, null, o2);
            in.close();
            if (b == null) return false;
            int side = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
            FileOutputStream out = new FileOutputStream(photoPath(c, id));
            sq.compress(Bitmap.CompressFormat.JPEG, 90, out);
            out.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** صورة جاية كبايتات (رفع من الموبايل): تصغير بـ inSampleSize وقص مربع */
    public static boolean importBytes(Context c, byte[] data, long id) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int s = 1;
            while (o.outWidth / s > MAXPX || o.outHeight / s > MAXPX) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = s;
            Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o2);
            if (b == null) return false;
            int side = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
            FileOutputStream out = new FileOutputStream(photoPath(c, id));
            sq.compress(Bitmap.CompressFormat.JPEG, 88, out);
            out.close();
            if (sq != b) sq.recycle();
            b.recycle();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    /** صورة من ملف على الفلاشة/الذاكرة (من متصفح FilePickerActivity الداخلي) */
    public static boolean importFile(Context c, String path, long id) {
        try {
            File f = new File(path);
            if (!f.isFile() || f.length() > 25L * 1024 * 1024) return false;
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int off = 0, n;
            while (off < buf.length && (n = in.read(buf, off, buf.length - off)) > 0) off += n;
            in.close();
            return importBytes(c, buf, id);
        } catch (Throwable e) {
            return false;
        }
    }

    public static long newId(List<Occasion> l) {
        long m = System.currentTimeMillis();
        for (Occasion it : l) if (it.id >= m) m = it.id + 1;
        return m;
    }

    public static void delete(Context c, long id) {
        List<Occasion> l = load(c);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == id) l.remove(i);
        save(c, l);
        new File(photoPath(c, id)).delete();
    }

    /** يحفظ/يحدّث مناسبة (id=0 → جديدة) ويرجّع الـ id */
    public static long upsert(Context c, Occasion n) {
        List<Occasion> l = load(c);
        if (n.id <= 0) { n.id = newId(l); l.add(n); }
        else {
            boolean found = false;
            for (int i = 0; i < l.size(); i++) if (l.get(i).id == n.id) { l.set(i, n); found = true; }
            if (!found) l.add(n);
        }
        save(c, l);
        return n.id;
    }

    public static String json(Context c) {
        JSONArray a = new JSONArray();
        try {
            for (Occasion it : load(c)) {
                a.put(new JSONObject().put("id", it.id).put("name", it.name).put("msg", it.msg)
                        .put("type", it.type).put("month", it.month).put("day", it.day).put("hour", it.hour).put("minute", it.minute)
                        .put("frame", it.frame).put("on", it.on)
                        .put("photo", new File(photoPath(c, it.id)).exists())
                        .put("text", dateText(c, it)));
            }
        } catch (Exception ignored) {}
        return a.toString();
    }

    public static String dateText(Context c, Occasion it) {
        if (it.type == 0)
            return c.getString(R.string.occ_date_greg, it.day, Dates.month(c, it.month), it.hour, it.minute);
        return c.getString(R.string.occ_date_hijri, it.day,
                c.getResources().getStringArray(R.array.hijri_months)[Math.max(0, Math.min(11, it.month))], it.hour, it.minute);
    }
}
