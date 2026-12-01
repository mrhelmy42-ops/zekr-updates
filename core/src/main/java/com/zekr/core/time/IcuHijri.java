package com.zekr.core.time;

import android.icu.util.IslamicCalendar;

import java.util.TimeZone;

/** تحويل هجري (أم القرى) بمكتبة ICU الموجودة في أندرويد 7+ */
public final class IcuHijri implements Hijri.Converter {
    private final TimeZone tz;

    public IcuHijri(TimeZone tz) { this.tz = tz; }

    public IcuHijri() { this(TimeZone.getDefault()); }

    private IslamicCalendar cal() {
        IslamicCalendar c = new IslamicCalendar();
        c.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
        c.setTimeZone(android.icu.util.TimeZone.getTimeZone(tz.getID()));
        return c;
    }

    @Override public int[] of(long ms) {
        IslamicCalendar c = cal();
        c.setTimeInMillis(ms);
        return new int[]{c.get(IslamicCalendar.YEAR), c.get(IslamicCalendar.MONTH), c.get(IslamicCalendar.DAY_OF_MONTH)};
    }

    @Override public long toMillis(int y, int m, int d) {
        IslamicCalendar c = cal();
        c.clear();
        c.set(y, m, d);
        return c.getTimeInMillis();
    }
}
