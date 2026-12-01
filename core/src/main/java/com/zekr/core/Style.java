package com.zekr.core;

import android.content.Context;

import com.zekr.core.time.ChristianDates;
import com.zekr.core.time.Occasion;
import com.zekr.core.time.OccasionStore;

import java.util.Calendar;

/** نمط المحتوى: ٠ إسلامي، ١ مسيحي، ٢ عام. بيحدد الأذكار الافتراضية والمناسبات وإخفاء الأذان والهجري (انظر Schema.STYLE_ZERO) */
public final class Style {
    private Style() {}

    public static final int ISLAMIC = 0, CHRISTIAN = 1, GENERAL = 2;
    static final long XMAS_COPTIC = 9100001L, XMAS = 9100002L, NEWYEAR = 9100003L, EPIPHANY = 9100004L, EASTER = 9100005L;
    private static final long[] SEEDED = {XMAS_COPTIC, XMAS, NEWYEAR, EPIPHANY, EASTER};

    public static int get(Context c) { return Prefs.raw(c, "style"); }

    /** بيتنادى أول ما النمط يتغيّر: الأذكار الافتراضية تتولّد بالنمط الجديد، والمناسبات المزروعة تتبدّل */
    public static void onChange(Context c, int style) {
        Prefs.sp(c).edit().remove("adhkar").remove("azver").apply();
        for (long id : SEEDED) OccasionStore.delete(c, id);
        if (style == CHRISTIAN) sync(c);
    }

    private static void put(Context c, long id, String nameRes, String msgRes, int month, int day) {
        Occasion o = new Occasion();
        o.id = id;
        o.name = c.getString(c.getResources().getIdentifier(nameRes, "string", c.getPackageName()));
        o.msg = c.getString(c.getResources().getIdentifier(msgRes, "string", c.getPackageName()));
        o.type = 0; o.month = month; o.day = day; o.hour = 9; o.minute = 0; o.on = true;
        OccasionStore.upsert(c, o);
    }

    /** بيزرع/بيحدّث مناسبات النمط المسيحي (تاريخ القيامة بيتحسب كل مرة) */
    public static void sync(Context c) {
        if (get(c) != CHRISTIAN) return;
        try {
            put(c, XMAS_COPTIC, "st_occ_xmas_coptic", "st_msg_xmas_coptic", Calendar.JANUARY, 7);
            put(c, XMAS, "st_occ_xmas", "st_msg_xmas", Calendar.DECEMBER, 25);
            put(c, NEWYEAR, "st_occ_newyear", "st_msg_newyear", Calendar.JANUARY, 1);
            put(c, EPIPHANY, "st_occ_epiphany", "st_msg_epiphany", Calendar.JANUARY, 19);
            int[] e = ChristianDates.nextEaster(Calendar.getInstance());
            put(c, EASTER, "st_occ_easter", "st_msg_easter", e[0], e[1]);
        } catch (Throwable t) {
            CrashLog.log(c, "style sync", t);
        }
    }
}
