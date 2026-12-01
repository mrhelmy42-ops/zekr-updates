package com.zekr.core.time;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** مواعيد مسيحية (دوال صافية): عيد القيامة بالتقويم القبطي/الأرثوذكسي */
public final class ChristianDates {
    private ChristianDates() {}

    /** {شهر (٠-١١)، يوم} ميلادي لعيد القيامة الأرثوذكسي في السنة دي (صالح من ١٩٠٠ لـ ٢٠٩٩) */
    public static int[] easterOrthodox(int year) {
        int a = year % 4, b = year % 7, c = year % 19;
        int d = (19 * c + 15) % 30;
        int e = (2 * a + 4 * b - d + 34) % 7;
        int month = (d + e + 114) / 31;       // ٣ مارس، ٤ أبريل (جوليان)
        int day = ((d + e + 114) % 31) + 1;
        GregorianCalendar g = new GregorianCalendar(year, month - 1, day);
        g.add(Calendar.DAY_OF_MONTH, 13);       // من جوليان لميلادي
        return new int[]{g.get(Calendar.MONTH), g.get(Calendar.DAY_OF_MONTH)};
    }

    /** أقرب عيد قيامة من النهارده أو بعده: {شهر، يوم} */
    public static int[] nextEaster(Calendar today) {
        int y = today.get(Calendar.YEAR);
        int[] e = easterOrthodox(y);
        GregorianCalendar g = new GregorianCalendar(y, e[0], e[1]);
        GregorianCalendar t = new GregorianCalendar(y, today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH));
        return g.before(t) ? easterOrthodox(y + 1) : e;
    }
}
