package com.zekr.core.time;

import java.util.Calendar;

/**
 * إطار الساعة حسب المناسبة (دالة صافية قابلة للاختبار).
 * mode (إعداد clockFrame): 0 بدون، 1 تلقائي، 2..6 اختيار يدوي لنوع ١..٥.
 * الأنواع: 1 رمضان، 2 عيد الفطر، 3 عيد الأضحى، 4 المولد النبوي/رأس السنة الهجرية، 5 الجمعة. الشهر الهجري 0-based (محرم = 0).
 */
public final class Season {
    private Season() {}

    public static final int NONE = 0, RAMADAN = 1, FITR = 2, ADHA = 3, MAWLID = 4, JUMUA = 5, XMAS = 6, EASTER = 7, SUN = 8;

    public static int kind(int mode, int hijriMonth, int hijriDay, int dayOfWeek) {
        if (mode <= 0) return NONE;
        if (mode >= 2) return Math.min(JUMUA, mode - 1);
        if (hijriMonth == 8) return RAMADAN;
        if (hijriMonth == 9 && hijriDay >= 1 && hijriDay <= 3) return FITR;
        if (hijriMonth == 11 && hijriDay >= 9 && hijriDay <= 13) return ADHA;
        if ((hijriMonth == 2 && hijriDay == 12) || (hijriMonth == 0 && hijriDay == 1)) return MAWLID;
        if (dayOfWeek == Calendar.FRIDAY) return JUMUA;
        return NONE;
    }

    /** إطار الساعة مع النمط: ٠ إسلامي (زي قبل)، ١ مسيحي (ميلاد/قيامة/أحد)، ٢ عام (من غير إطارات دينية) */
    public static int kindFor(int style, int mode, int hijriMonth, int hijriDay, Calendar cal) {
        if (style == 2 || mode <= 0 && style != 0) return NONE;
        if (style == 1) {
            int m = cal.get(Calendar.MONTH), d = cal.get(Calendar.DAY_OF_MONTH), y = cal.get(Calendar.YEAR);
            if ((m == Calendar.DECEMBER && d >= 24 && d <= 26) || (m == Calendar.JANUARY && (d == 1 || (d >= 6 && d <= 8)))) return XMAS;
            int[] e = ChristianDates.easterOrthodox(y);
            int eDoy = new java.util.GregorianCalendar(y, e[0], e[1]).get(Calendar.DAY_OF_YEAR), doy = cal.get(Calendar.DAY_OF_YEAR);
            if (doy == eDoy || doy == eDoy + 1) return EASTER;
            return cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY ? SUN : NONE;
        }
        return kind(mode, hijriMonth, hijriDay, cal.get(Calendar.DAY_OF_WEEK));
    }
}
