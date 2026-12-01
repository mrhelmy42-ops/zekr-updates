package com.zekr.core.time;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.R;

import org.json.JSONObject;

import java.util.Locale;

/** درجة الحرارة وحالة الجو من Open-Meteo (من غير مفتاح) لمدينة المواقيت. بيتحدّث كل 30 دقيقة (3 لو فشل) */
public final class Weather {
    private Weather() {}

    public static volatile String text = "";
    private static long next = 0;
    private static boolean busy = false;

    /** اسم مورد النص لكود الطقس (WMO). دالة صافية */
    public static String key(int c) {
        if (c == 0) return "wx_clear";
        if (c <= 2) return "wx_partly";
        if (c == 3) return "wx_cloudy";
        if (c == 45 || c == 48) return "wx_fog";
        if (c >= 51 && c <= 67) return "wx_rain";
        if (c >= 71 && c <= 77) return "wx_snow";
        if (c >= 80 && c <= 82) return "wx_showers";
        if (c >= 95) return "wx_storm";
        return "";
    }

    public static String describe(Context c, int code) {
        String k = key(code);
        int id = k.isEmpty() ? 0 : c.getResources().getIdentifier(k, "string", c.getPackageName());
        return id == 0 ? "" : c.getString(id);
    }

    public static void refresh(final Context ctx) {
        long now = System.currentTimeMillis();
        if (now < next || busy) return;
        busy = true;
        final Context c = ctx.getApplicationContext();
        final int city = Math.max(0, Math.min(Prefs.g(c, "city"), PrayerTimes.CITY.length - 1));
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = false;
                try {
                    String u = String.format(Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&timezone=auto",
                            PrayerTimes.CITY[city][0], PrayerTimes.CITY[city][1]);
                    String body = new String(com.zekr.core.Updater.fetchSecure(c, u, 20000), "UTF-8");
                    JSONObject cur = new JSONObject(body).getJSONObject("current");
                    long t = Math.round(cur.getDouble("temperature_2m"));
                    String d = describe(c, cur.getInt("weather_code"));
                    text = (d.isEmpty() ? "" : d + "  ") + t + "°";
                    ok = true;
                } catch (Exception ignored) {}
                next = System.currentTimeMillis() + (ok ? 30 * 60000L : 3 * 60000L);
                busy = false;
            }
        }).start();
    }
}
