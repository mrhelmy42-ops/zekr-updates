package com.zekr.core.time;

import java.util.Calendar;
import java.util.TimeZone;

/** التاريخ الهجري (أم القرى) + عدّاد المناسبات. التحويل بين الميلادي والهجري بيتعمل بـ Converter (ICU على أندرويد، وJDK في الاختبارات) */
public final class Hijri {
    private Hijri() {}

    public interface Converter {
        /** {سنة، شهر(0-11)، يوم} للحظة دي */
        int[] of(long ms);
        /** بداية اليوم الهجري ده بالمللي ثانية */
        long toMillis(int year, int month0, int day);
    }

    /** المناسبات: رمضان، عيد الفطر، عرفة، الأضحى، رأس السنة، المولد، الإسراء والمعراج (شهر 0-11، يوم) */
    public static final int EVENTS = 7;
    public static final int[] EV_M = {8, 9, 11, 11, 0, 2, 6};
    public static final int[] EV_D = {1, 1, 9, 10, 1, 12, 27};
    public static final long DAY = 86400000L;

    /** المناسبة القادمة: رقمها وعدد الأيام لحد ما تيجي (٠ = النهارده) */
    public static final class Next {
        public final int event, days;
        Next(int event, int days) { this.event = event; this.days = days; }
    }

    public static int[] of(Converter cv, long ms, int adjDays) { return cv.of(ms + adjDays * DAY); }

    /** أقرب مناسبة خلال 60 يوم، أو null */
    public static Next next(Converter cv, long now, int adjDays, TimeZone tz) {
        int[] h = of(cv, now, adjDays);
        Calendar t = Calendar.getInstance(tz);
        t.setTimeInMillis(now);
        t.set(Calendar.HOUR_OF_DAY, 0); t.set(Calendar.MINUTE, 0); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
        long today0 = t.getTimeInMillis();
        long best = Long.MAX_VALUE;
        int bi = -1;
        for (int off = 0; off <= 1; off++) {
            for (int i = 0; i < EVENTS; i++) {
                long target = cv.toMillis(h[0] + off, EV_M[i], EV_D[i]) - adjDays * DAY;
                long days = Math.round((target - today0) / (double) DAY);
                if (days >= 0 && days < best) { best = days; bi = i; }
            }
        }
        if (bi < 0 || best > 60) return null;
        return new Next(bi, (int) best);
    }
}
