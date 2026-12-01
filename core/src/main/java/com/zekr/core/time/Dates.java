package com.zekr.core.time;

import android.content.Context;

import com.zekr.core.R;

import java.util.Calendar;

/** أسماء الأيام والشهور الميلادية من strings (عربي/إنجليزي) */
public final class Dates {
    private Dates() {}

    public static String weekday(Context c, Calendar cal) {
        return c.getResources().getStringArray(R.array.weekdays)[cal.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public static String month(Context c, int month0) {
        return c.getResources().getStringArray(R.array.greg_months)[Math.max(0, Math.min(11, month0))];
    }
}
