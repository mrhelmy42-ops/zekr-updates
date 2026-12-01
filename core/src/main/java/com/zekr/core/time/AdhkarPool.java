package com.zekr.core.time;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** اختيار الأذكار المناسبة للوقت الحالي (صباح / مساء / جمعة / عام). منطق صافي */
public final class AdhkarPool {
    private AdhkarPool() {}

    /**
     * @param pt   مواقيت اليوم (من PrayerTimes.compute) أو null
     * @param dayOfWeek Calendar.FRIDAY وهكذا
     */
    public static List<String> pool(List<AdhkarItem> all, boolean autoAz, boolean friday, long[] pt, long now, int dayOfWeek) {
        int kind = AdhkarItem.GENERAL;
        if (autoAz && pt != null) {
            if (now >= pt[PrayerTimes.FAJR] && now < pt[PrayerTimes.DHUHR]) kind = AdhkarItem.MORNING;          // الفجر حتى الظهر
            else if (now >= pt[PrayerTimes.ASR] && now < pt[PrayerTimes.ISHA]) kind = AdhkarItem.EVENING;       // العصر حتى العشاء
        }
        boolean fri = friday && pt != null && dayOfWeek == Calendar.FRIDAY
                && now >= pt[PrayerTimes.FAJR] && now < pt[PrayerTimes.MAGHRIB];
        ArrayList<String> r = new ArrayList<>();
        for (AdhkarItem i : all) {
            if (!i.on) continue;
            if (i.k == kind || (fri && i.k == AdhkarItem.FRIDAY)) r.add(i.t);
        }
        if (r.isEmpty()) for (AdhkarItem i : all) if (i.on && i.k == AdhkarItem.GENERAL) r.add(i.t);
        return r;
    }
}
