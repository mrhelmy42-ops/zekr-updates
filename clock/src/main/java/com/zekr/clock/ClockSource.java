package com.zekr.clock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.zekr.core.Prefs;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.HijriText;
import com.zekr.core.time.OccasionStore;
import com.zekr.core.time.IcuHijri;
import com.zekr.core.time.PrayerTimes;
import com.zekr.core.time.Prayers;
import com.zekr.core.R;

import java.io.File;
import java.util.Calendar;

/** بيملّي الرسم المشترك (TvPreview) من إعدادات الساعة والوقت الحقيقي */
final class ClockSource implements TvPreview.Source {
    private final Context c;
    private final IcuHijri cv = new IcuHijri();
    private String hijri = "", occasion = "", next = "";
    /** الذكر الحالي (الجزء الخاص بالأذكار بيحدّده) واسم الصلاة للأذان */
    volatile String dhikrText = "", adhanName = "", msgText = "";
    /** صورة حافظ الشاشة الحالية (SaverPart بيحدّدها) */
    volatile Bitmap saverBmp;
    private Bitmap photoBmp;
    private long photoId = -1;
    private long[] pt;
    private int ptDay = -1;
    private long lastInfo = 0;

    ClockSource(Context c) { this.c = c; }

    @Override public int pi(String k) { return Prefs.g(c, k); }
    @Override public int screenW() { return 960; }
    @Override public int screenH() { return 540; }
    @Override public String info(String k) {
        if ("hijri".equals(k)) return hijri;
        if ("occasion".equals(k)) return occasion;
        if ("next".equals(k)) return next;
        if ("adhan".equals(k)) return adhanName;
        if ("msg".equals(k)) return msgText;
        if ("weather".equals(k)) return com.zekr.core.time.Weather.text;
        return "";
    }
    @Override public float ring() { return ringAt(System.currentTimeMillis()); }
    @Override public String dhikr() { return dhikrText; }
    @Override public boolean hidden() { return false; }
    @Override public Bitmap prayerImage() { return null; }
    @Override public Bitmap photo(long id) {
        if (id == photoId && photoBmp != null) return photoBmp;
        try {
            String path = OccasionStore.photoPath(c, id);
            if (!new File(path).exists()) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            Bitmap b = BitmapFactory.decodeFile(path, o);
            photoBmp = b;
            photoId = id;
            return b;
        } catch (Throwable t) {
            return null;
        }
    }
    @Override public Bitmap saverFirst() { return saverBmp; }

    /** مواقيت اليوم: فجر، ظهر، عصر، مغرب، عشاء، شروق */
    long[] times(long now) {
        ensureTimes(now);
        return pt;
    }

    /** نسخة من المصدر لنافذة بحجم معيّن (بالـ dp). الحجم قابل للتغيير من غير ما نعمل نافذة جديدة */
    final class SizedView implements TvPreview.Source {
        int w, h;
        /** مكان وحجم الساعة بعد القص (x,y,w,h) علشان الساعة ما تخرجش برّه الشاشة؛ null = من الإعدادات زي ما هي */
        int[] xywh;
        SizedView(int w, int h, int[] xywh) { this.w = w; this.h = h; this.xywh = xywh; }
        @Override public int pi(String k) {
            if (xywh != null) {
                if ("x".equals(k)) return xywh[0];
                if ("y".equals(k)) return xywh[1];
                if ("w".equals(k)) return xywh[2];
                if ("h".equals(k)) return xywh[3];
            }
            return ClockSource.this.pi(k);
        }
        @Override public int screenW() { return w; }
        @Override public int screenH() { return h; }
        @Override public String info(String k) { return ClockSource.this.info(k); }
        @Override public float ring() { return ClockSource.this.ring(); }
        @Override public String dhikr() { return ClockSource.this.dhikr(); }
        @Override public boolean hidden() { return ClockSource.this.hidden(); }
        @Override public Bitmap prayerImage() { return ClockSource.this.prayerImage(); }
        @Override public Bitmap photo(long id) { return ClockSource.this.photo(id); }
        @Override public Bitmap saverFirst() { return ClockSource.this.saverFirst(); }
    }

    SizedView sized(int wDp, int hDp) { return new SizedView(wDp, hDp, null); }

    SizedView sized(int wDp, int hDp, int[] xywh) { return new SizedView(wDp, hDp, xywh); }

    private void ensureTimes(long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        int day = cal.get(Calendar.YEAR) * 400 + cal.get(Calendar.DAY_OF_YEAR);
        if (pt == null || day != ptDay) {
            pt = Prayers.today(c, cal);
            ptDay = day;
        }
    }

    private long tomorrowFajr(long now) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.add(Calendar.DAY_OF_YEAR, 1);
        return Prayers.today(c, cal)[PrayerTimes.FAJR];
    }

    /** نسبة التقدم من الصلاة اللي فاتت للجاية (0..1) */
    float ringAt(long now) {
        ensureTimes(now);
        long prev = pt[PrayerTimes.ISHA] - 86400000L, nxt = 0;
        for (int i = 0; i < 5; i++) {
            if (pt[i] <= now) prev = pt[i];
            else { nxt = pt[i]; break; }
        }
        if (nxt == 0) nxt = tomorrowFajr(now);
        if (nxt <= prev) return 0f;
        return Math.max(0f, Math.min(1f, (now - prev) / (float) (nxt - prev)));
    }

    private String nextText(long now) {
        ensureTimes(now);
        String[] names = c.getResources().getStringArray(R.array.prayer_names6);
        int[] nameIdx = {0, 2, 3, 4, 5}; // فجر ظهر عصر مغرب عشا (الشروق في الترتيب السادس)
        long tgt = 0;
        String name = names[0];
        for (int i = 0; i < 5; i++) {
            if (pt[i] > now) { tgt = pt[i]; name = names[nameIdx[i]]; break; }
        }
        if (tgt == 0) tgt = tomorrowFajr(now);
        long m = (tgt - now + 59999) / 60000;
        long hh = m / 60, mm = m % 60;
        String rem = hh > 0 ? c.getString(R.string.dur_hm, (int) hh, (int) mm) : c.getString(R.string.dur_min, (int) mm);
        return c.getString(R.string.next_prayer_fmt, name, rem);
    }

    /** بيحدّث نصوص المعلومات (الهجري/المناسبة/الصلاة الجاية). بيتنادى كل ٣٠ ثانية */
    void refresh(long now) {
        if (now - lastInfo < 30000L && lastInfo != 0) return;
        lastInfo = now;
        try {
            int adj = Prefs.g(c, "hijriAdj");
            hijri = HijriText.date(c, cv, now, adj);
            String o = HijriText.occasion(c, cv, now, adj);
            occasion = o == null ? "" : o;
            next = nextText(now);
            if (Prefs.b(c, "infoWeather")) com.zekr.core.time.Weather.refresh(c);
        } catch (Exception ignored) {}
    }
}
