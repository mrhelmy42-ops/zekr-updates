package com.zekr.core.time;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.R;
import com.zekr.core.Texts;

import java.util.Calendar;
import java.util.Locale;

/** مواقيت الصلاة بإعدادات المستخدم (المدينة وطريقة الحساب والتعديل) + النصوص */
public final class Prayers {
    private Prayers() {}

    /** مواقيت اليوم: فجر، ظهر، عصر، مغرب، عشاء، شروق (بالمللي ثانية) */
    public static long[] today(Context c, Calendar day) {
        return PrayerTimes.compute(Prefs.g(c, "city"), Prefs.g(c, "pmethod"), Prefs.g(c, "padj"), day);
    }

    /** وقت بصيغة 12 ساعة: 5:42 ص */
    public static String fmt(Context c, long ms) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ms);
        int h = cal.get(Calendar.HOUR);
        if (h == 0) h = 12;
        return String.format(Locale.US, "%d:%02d %s", h, cal.get(Calendar.MINUTE),
                c.getString(cal.get(Calendar.AM_PM) == Calendar.AM ? R.string.prayer_am : R.string.prayer_pm));
    }

    public static String todayText(Context c) {
        long[] t = today(c, Calendar.getInstance());
        String[] names = c.getResources().getStringArray(R.array.prayer_names6);
        long[] order = {t[PrayerTimes.FAJR], t[PrayerTimes.SUNRISE], t[PrayerTimes.DHUHR], t[PrayerTimes.ASR],
                t[PrayerTimes.MAGHRIB], t[PrayerTimes.ISHA]};
        StringBuilder sb = new StringBuilder();
        sb.append(Texts.option(c, "city", Prefs.g(c, "city"))).append("\n\n");
        for (int i = 0; i < 6; i++) sb.append(names[i]).append(":  ").append(fmt(c, order[i])).append("\n");
        return sb.toString();
    }

    private static final int[] NAME_IDX = {0, 2, 3, 4, 5}; // فجر ظهر عصر مغرب عشا (الشروق السادس في المصفوفة)

    /** اسم الصلاة الجاية (من الخمسة) */
    public static String nextName(Context c, long now) {
        String[] names = c.getResources().getStringArray(R.array.prayer_names6);
        long[] pt = today(c, Calendar.getInstance());
        for (int i = 0; i < 5; i++) if (pt[i] > now) return names[NAME_IDX[i]];
        return names[0];
    }

    /** «المغرب بعد 2 س 5 د» */
    public static String nextText(Context c, long now) {
        String[] names = c.getResources().getStringArray(R.array.prayer_names6);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        long[] pt = today(c, cal);
        long tgt = 0;
        String name = names[0];
        for (int i = 0; i < 5; i++) if (pt[i] > now) { tgt = pt[i]; name = names[NAME_IDX[i]]; break; }
        if (tgt == 0) {
            Calendar t = (Calendar) cal.clone();
            t.add(Calendar.DAY_OF_YEAR, 1);
            tgt = today(c, t)[PrayerTimes.FAJR];
        }
        long m = (tgt - now + 59999) / 60000;
        long hh = m / 60, mm = m % 60;
        String rem = hh > 0 ? c.getString(R.string.dur_hm, (int) hh, (int) mm) : c.getString(R.string.dur_min, (int) mm);
        return c.getString(R.string.next_prayer_fmt, name, rem);
    }

    /** سطر واحد بمواقيت اليوم الخمسة (للتشخيص) */
    public static String oneLine(Context c) {
        long[] t = today(c, Calendar.getInstance());
        String[] n = c.getResources().getStringArray(R.array.prayer_names6);
        return n[0] + " " + fmt(c, t[PrayerTimes.FAJR]) + " • " + n[2] + " " + fmt(c, t[PrayerTimes.DHUHR]) + " • " + n[3] + " "
                + fmt(c, t[PrayerTimes.ASR]) + " • " + n[4] + " " + fmt(c, t[PrayerTimes.MAGHRIB]) + " • " + n[5] + " " + fmt(c, t[PrayerTimes.ISHA]);
    }
}
