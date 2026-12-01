package com.zekr.core.time;

import java.util.Calendar;
import java.util.TimeZone;

/** حساب مواقيت الصلاة بدون إنترنت (خوارزمية PrayTimes) — منقول من القديم بنفس المعادلات. دوال صافية من غير أندرويد */
public final class PrayerTimes {
    private PrayerTimes() {}

    /** إحداثيات المدن (نفس ترتيب قايمة city في Lists): خط العرض، خط الطول */
    public static final double[][] CITY = {{30.0444, 31.2357}, {30.0131, 31.2089}, {31.2001, 29.9187}, {31.2653, 32.3019},
            {29.9668, 32.5498}, {30.5965, 32.2715}, {31.0409, 31.3785}, {30.7865, 31.0004}, {30.5877, 31.5020},
            {31.0341, 30.4682}, {30.4660, 31.1850}, {30.5594, 31.0119}, {31.1107, 30.9388}, {31.4165, 31.8133},
            {29.0661, 31.0994}, {29.3084, 30.8428}, {28.1099, 30.7503}, {27.1809, 31.1837}, {26.5591, 31.6957},
            {26.1551, 32.7160}, {25.6872, 32.6396}, {24.0889, 32.8998}, {27.2579, 33.8116}, {27.9158, 34.3300},
            {31.3543, 27.2373}, {31.1316, 33.7984}, {21.3891, 39.8579}, {24.4709, 39.6122}, {24.7136, 46.6753}};

    /** فهارس مصفوفة النتيجة */
    public static final int FAJR = 0, DHUHR = 1, ASR = 2, MAGHRIB = 3, ISHA = 4, SUNRISE = 5;

    /** طرق الحساب: 0 المساحة المصرية، 1 أم القرى، 2 رابطة العالم الإسلامي */
    public static final int METHODS = 3;

    /**
     * مواقيت اليوم بالمللي ثانية: فجر، ظهر، عصر، مغرب، عشاء، والشروق في آخر عنصر.
     * المنطقة الزمنية بتتاخد من day نفسه. adjMin = تعديل بالدقايق.
     */
    public static long[] compute(int city, int method, int adjMin, Calendar day) {
        city = Math.max(0, Math.min(city, CITY.length - 1));
        double lat = CITY[city][0], lng = CITY[city][1];
        int y = day.get(Calendar.YEAR), m = day.get(Calendar.MONTH) + 1, d = day.get(Calendar.DAY_OF_MONTH);

        Calendar noon = (Calendar) day.clone();
        noon.set(Calendar.HOUR_OF_DAY, 12); noon.set(Calendar.MINUTE, 0);
        noon.set(Calendar.SECOND, 0); noon.set(Calendar.MILLISECOND, 0);
        double tz = day.getTimeZone().getOffset(noon.getTimeInMillis()) / 3600000.0;

        double[] t = hours(y, m, d, lat, lng, tz, method);
        long adj = adjMin * 60000L;
        long[] r = new long[6];
        // نحسب من منتصف الليل بالتوقيت العالمي: ما يتأثرش بيوم تغيير التوقيت الصيفي
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(y, m - 1, d, 0, 0, 0);
        long base = utc.getTimeInMillis();
        for (int i = 0; i < 6; i++) r[i] = base + Math.round((t[i] - tz) * 3600000.0) + adj;
        return r;
    }

    /** الأوقات كساعات عشرية محلية: فجر، ظهر، عصر، مغرب، عشاء، شروق */
    public static double[] hours(int y, int m, int d, double lat, double lng, double tz, int method) {
        double fajrA = 19.5, ishaA = 17.5, ishaMin = 0;
        if (method == 1) { fajrA = 18.5; ishaMin = 90; }
        else if (method == 2) { fajrA = 18; ishaA = 17; }
        double jd = julian(y, m, d) - lng / 360.0;
        double fajr = angleTime(jd, lat, fajrA, 5 / 24.0, true);
        double sunrise = angleTime(jd, lat, 0.833, 6 / 24.0, true);
        double dhuhr = midDay(jd, 12 / 24.0);
        double asr = asrTime(jd, lat, 1, 13 / 24.0);
        double sunset = angleTime(jd, lat, 0.833, 18 / 24.0, false);
        double isha = ishaMin > 0 ? sunset + ishaMin / 60.0 : angleTime(jd, lat, ishaA, 18 / 24.0, false);
        double shift = tz - lng / 15.0;
        return new double[]{fix24(fajr + shift), fix24(dhuhr + shift), fix24(asr + shift),
                fix24(sunset + shift), fix24(isha + shift), fix24(sunrise + shift)};
    }

    private static double rad(double a) { return Math.toRadians(a); }
    private static double deg(double r) { return Math.toDegrees(r); }
    private static double fix24(double a) { return a - 24 * Math.floor(a / 24); }
    private static double fix360(double a) { return a - 360 * Math.floor(a / 360); }

    private static double julian(int y, int m, int d) {
        if (m <= 2) { y -= 1; m += 12; }
        double a = Math.floor(y / 100.0), b = 2 - a + Math.floor(a / 4);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5;
    }

    /** returns {declination, equationOfTime} */
    private static double[] sun(double jd) {
        double D = jd - 2451545.0;
        double g = fix360(357.529 + 0.98560028 * D);
        double q = fix360(280.459 + 0.98564736 * D);
        double L = fix360(q + 1.915 * Math.sin(rad(g)) + 0.020 * Math.sin(rad(2 * g)));
        double e = 23.439 - 0.00000036 * D;
        double ra = fix24(deg(Math.atan2(Math.cos(rad(e)) * Math.sin(rad(L)), Math.cos(rad(L)))) / 15.0);
        double eqt = q / 15.0 - ra;
        double decl = deg(Math.asin(Math.sin(rad(e)) * Math.sin(rad(L))));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) { return fix24(12 - sun(jd + t)[1]); }

    private static double angleTime(double jd, double lat, double angle, double t, boolean ccw) {
        double decl = sun(jd + t)[0];
        double noon = midDay(jd, t);
        double v = (-Math.sin(rad(angle)) - Math.sin(rad(decl)) * Math.sin(rad(lat)))
                / (Math.cos(rad(decl)) * Math.cos(rad(lat)));
        v = Math.max(-1, Math.min(1, v));
        double diff = deg(Math.acos(v)) / 15.0;
        return noon + (ccw ? -diff : diff);
    }

    private static double asrTime(double jd, double lat, double factor, double t) {
        double decl = sun(jd + t)[0];
        double angle = -deg(Math.atan(1.0 / (factor + Math.tan(rad(Math.abs(lat - decl))))));
        return angleTime(jd, lat, angle, t, false);
    }
}
