package com.zekr.core.schema;

import java.util.HashMap;
import java.util.Map;

/**
 * الثيمات التلقائية (دالة صافية): موسم رمضان/العيد حسب التاريخ الهجري + ألوان حسب وقت اليوم.
 * بترجّع «تغطيات» مؤقتة فوق إعدادات المستخدم (من غير ما تغيّر المحفوظ).
 * pt: فجر، ظهر، عصر، مغرب، عشاء (بالمللي ثانية).
 */
public final class AutoTheme {
    private AutoTheme() {}

    public static final int NONE = 0, RAMADAN = 1, EID = 2;
    // أرقام الإطارات والأشكال (نفس Frames/ShapeView)
    private static final int F_RAMADAN = 1, F_EID = 2, S_LANTERN = 4, S_GIFT = 9;

    /** الموسم الحالي: test = إعداد «تجربة الموسم» (١ رمضان، ٢ عيد) */
    public static int season(int test, int hijriMonth, int hijriDay) {
        if (test == 1 || test == 2) return test;
        if (hijriMonth == 8) return RAMADAN;
        if (hijriMonth == 9 && hijriDay <= 3) return EID;
        if (hijriMonth == 11 && hijriDay >= 10 && hijriDay <= 13) return EID;
        return NONE;
    }

    public static Map<String, Integer> compute(long now, long[] pt, int hijriMonth, int hijriDay,
                                               boolean dayTheme, boolean seasonOn, int seasonTest, int rawFanim) {
        HashMap<String, Integer> m = new HashMap<>();
        if (dayTheme && pt != null) {
            int[] pal; // خلفية، خط، نيون
            if (now >= pt[4] || now < pt[0]) pal = new int[]{15, 18, 6};          // ليل
            else if (now < pt[1]) pal = new int[]{13, 0, 4};                      // صباح
            else if (now < pt[2]) pal = new int[]{5, 0, 18};                      // ضحى/ظهر
            else if (now < pt[3]) pal = new int[]{15, 11, 9};                     // عصر
            else pal = new int[]{14, 0, 7};                                       // مغرب
            m.put("bgcolor", pal[0]);
            m.put("tcolor", pal[1]);
            m.put("neonColor", pal[2]);
        }
        if (seasonOn) {
            int sea = season(seasonTest, hijriMonth, hijriDay);
            if (sea == RAMADAN) {
                m.put("pframe", F_RAMADAN);
                m.put("gframe", 2);
                m.put("pShape", S_LANTERN);
                m.put("fanim", Math.max(1, rawFanim));
                m.put("neonBox", 1);
                m.put("neonColor", 16);
                m.put("tcolor", 16);
                m.put("bgcolor", 15);
                m.put("infoRam", 1);
            } else if (sea == EID) {
                m.put("pframe", F_EID);
                m.put("gframe", 3);
                m.put("pShape", S_GIFT);
                m.put("fanim", 2);
                m.put("neonBox", 1);
                m.put("neonColor", 11);
                m.put("tcolor", 0);
                m.put("bgcolor", 14);
            }
        }
        return m;
    }
}
