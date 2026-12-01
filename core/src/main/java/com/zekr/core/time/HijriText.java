package com.zekr.core.time;

import android.content.Context;

import com.zekr.core.R;

import java.util.TimeZone;

/** نصوص التاريخ الهجري وعدّاد المناسبات (من strings) */
public final class HijriText {
    private HijriText() {}

    public static String date(Context c, Hijri.Converter cv, long ms, int adjDays) {
        int[] h = Hijri.of(cv, ms, adjDays);
        return c.getString(R.string.hijri_date_fmt, h[2], c.getResources().getStringArray(R.array.hijri_months)[h[1]], h[0]);
    }

    /** نص أقرب مناسبة (خلال 60 يوم) أو null */
    public static String occasion(Context c, Hijri.Converter cv, long now, int adjDays) {
        Hijri.Next n = Hijri.next(cv, now, adjDays, TimeZone.getDefault());
        if (n == null) return null;
        String name = c.getResources().getStringArray(R.array.hijri_events)[n.event];
        if (n.days == 0) return c.getResources().getStringArray(R.array.hijri_events_today)[n.event];
        if (n.days == 1) return c.getString(R.string.hijri_tomorrow, name);
        return c.getString(R.string.hijri_in_days, n.days, name);
    }
}
