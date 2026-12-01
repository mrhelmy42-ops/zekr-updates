package com.zekr.core;

/** منطق الوضع الآمن النقي (من غير أندرويد) علشان يتختبر: ٣ أعطال خلال ٣٠ ثانية = وضع آمن */
public final class SafeLogic {
    private SafeLogic() {}

    public static final int LIMIT = 3;
    public static final long WINDOW_MS = 30000L;
    public static final long STABLE_MS = 60000L;

    /** بيرجّع قايمة الأعطال الجديدة (أوقات مفصولة بفاصلة) بعد إضافة عطل الآن وحذف القديم خارج النافذة */
    public static String addCrash(String old, long now) {
        StringBuilder sb = new StringBuilder();
        for (String s : (old == null ? "" : old).split(",")) {
            if (s.isEmpty()) continue;
            try {
                long t = Long.parseLong(s);
                if (now - t < WINDOW_MS && t <= now) sb.append(t).append(',');
            } catch (NumberFormatException ignored) {}
        }
        return sb.append(now).toString();
    }

    public static int count(String list) {
        int n = 0;
        for (String s : (list == null ? "" : list).split(",")) if (!s.isEmpty()) n++;
        return n;
    }

    public static boolean trips(String list) { return count(list) >= LIMIT; }

    /** فترة سماح بعد الخروج اليدوي: أي أعطال فيها ما بتفعّلش الوضع الآمن تاني (١٠ دقايق) */
    public static final long GRACE_MS = 10 * 60000L;

    public static boolean inGrace(long graceUntil, long now) { return now < graceUntil && graceUntil - now <= GRACE_MS; }

    /** وقت آخر عطل مسجّل (أو ٠) */
    public static long lastCrash(String list) {
        long last = 0;
        for (String s : (list == null ? "" : list).split(",")) {
            if (s.isEmpty()) continue;
            try { last = Math.max(last, Long.parseLong(s)); } catch (NumberFormatException ignored) {}
        }
        return last;
    }

    /**
     * عند بدء العملية: الوضع الآمن المتعلّق من دورة سابقة بيتشال لو آخر عطل أقدم من نافذة الحلقة (٤٥ ثانية)،
     * يعني التطبيق مش في حلقة أعطال دلوقتي (إقلاع الجهاز أو فتح التطبيق بعد وقت). أثناء حلقة أعطال حقيقية (إعادة تشغيل كل ثواني) بيفضل شغّال.
     */
    public static boolean staleAtStart(String list, long now) {
        long last = lastCrash(list);
        return last == 0 || now - last > 45000L || last > now;
    }
}
