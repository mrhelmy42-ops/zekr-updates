package com.zekr.core;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;

import java.util.Locale;

/** لغة التطبيق: ٠ تلقائي (لغة الجهاز) ، ١ عربي ، ٢ إنجليزي. بتتطبّق على الأنشطة والخدمة عن طريق attachBaseContext */
public final class Lang {
    private Lang() {}

    /** القيمة المحفوظة (من غير أي تحويل علشان تتنادى بدري قبل ما الـ Context يكتمل) */
    public static int pref(Context base) {
        try {
            return base.getSharedPreferences("p", Context.MODE_PRIVATE).getInt("lang", 0);
        } catch (Exception e) {
            return 0;
        }
    }

    public static Context wrap(Context base) {
        int l = pref(base);
        if (l != 1 && l != 2) return base;
        Locale loc = new Locale(l == 1 ? "ar" : "en");
        Locale.setDefault(loc);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(loc);
        cfg.setLayoutDirection(loc);
        return base.createConfigurationContext(cfg);
    }

    /** اتجاه الواجهة: يمين لشمال للعربي، شمال ليمين لغيره */
    public static int direction(Context c) {
        return "ar".equals(c.getResources().getConfiguration().locale.getLanguage())
                ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
    }
}
