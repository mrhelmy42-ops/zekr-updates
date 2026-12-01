package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

/** قياس توقيت الإقلاع: وصول إشارة التشغيل (recv)، بدء الخدمة (svc)، أول ظهور للساعة (first). بالمللي ثانية من تشغيل الجهاز */
public final class Boot {
    private Boot() {}

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("boot", Context.MODE_PRIVATE); }

    public static void mark(Context c, String k) {
        try {
            long e = SystemClock.elapsedRealtime();
            sp(c).edit().putLong(k, e).putLong("bootAt", System.currentTimeMillis() - e).apply();
        } catch (Exception ignored) {}
    }

    /** القيمة المسجّلة أو -1 (لو القياس ده من تشغيل جهاز قديم بيرجّع -1 برضه) */
    public static long get(Context c, String k) {
        try {
            SharedPreferences s = sp(c);
            long bootNow = System.currentTimeMillis() - SystemClock.elapsedRealtime();
            if (Math.abs(s.getLong("bootAt", 0) - bootNow) > 15000L) return -1;
            return s.getLong(k, -1);
        } catch (Exception e) {
            return -1;
        }
    }

    /** ملاحظة تشخيص (آخر حاجة حصلت في الإقلاع/الخدمة) */
    public static void note(Context c, String text) {
        try { sp(c).edit().putString("note", text).apply(); } catch (Exception ignored) {}
    }

    public static String lastNote(Context c) {
        try { return sp(c).getString("note", ""); } catch (Exception e) { return ""; }
    }
}
