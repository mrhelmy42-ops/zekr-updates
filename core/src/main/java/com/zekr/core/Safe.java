package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * الوضع الآمن: بيتفعّل بس عند انهيار حقيقي متكرر (٣ مرات خلال ٣٠ ثانية)، وبيقفل لوحده بعد ما التطبيق يثبت دقيقة.
 * الوضع الآمن بيعطّل التأثيرات الزخرفية التقيلة بس (انظر Schema.SAFE_ZERO)؛ عمره ما بيمنع الأذان ولا المناسبات ولا التجارب ولا الأذكار.
 */
public final class Safe {
    private Safe() {}

    private static volatile int cache = -1;

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("safe", Context.MODE_PRIVATE); }

    public static boolean on(Context c) {
        int v = cache;
        if (v < 0) { v = sp(c).getInt("on", 0); cache = v; }
        return v != 0;
    }

    /** خروج بلا شروط: عدّاد الأعطال = ٠ والعلامة تتشال فورًا (زرار «الخروج من الوضع الآمن») */
    public static void exit(Context c) {
        cache = 0;
        // فترة سماح ١٠ دقايق: لو حصل عطل بعد الخروج اليدوي ما يرجّعش الوضع الآمن تاني (المستخدم قرّر)
        sp(c).edit().putInt("on", 0).putString("crashes", "").putLong("grace", System.currentTimeMillis() + SafeLogic.GRACE_MS).commit();
    }

    /** بيتنادى أول ما العملية تبدأ (App.onCreate): بيفك الوضع الآمن العالق من دورة قديمة (إقلاع الجهاز مثلًا) */
    public static void onProcessStart(Context c) {
        try {
            SharedPreferences s = sp(c);
            if (s.getInt("on", 0) != 0 && SafeLogic.staleAtStart(s.getString("crashes", ""), System.currentTimeMillis())) {
                s.edit().putInt("on", 0).putString("crashes", "").commit();
                Boot.note(c, "safe mode cleared at start");
            }
            cache = -1;
        } catch (Throwable ignored) {}
    }

    /** للتوافق مع الكود القديم */
    public static void set(Context c, boolean on) {
        if (!on) exit(c); else { cache = 1; sp(c).edit().putInt("on", 1).commit(); }
    }

    /** بيتنادى من معالج الأعطال (قبل ما العملية تموت، فبنستخدم commit) */
    public static void onCrash(Context c) {
        if (SafeLogic.inGrace(sp(c).getLong("grace", 0), System.currentTimeMillis())) return;
        String list = SafeLogic.addCrash(sp(c).getString("crashes", ""), System.currentTimeMillis());
        SharedPreferences.Editor e = sp(c).edit().putString("crashes", list);
        if (SafeLogic.trips(list)) { e.putInt("on", 1); cache = 1; }
        e.commit();
    }

    /** لو التطبيق ثبت دقيقة من غير عطل: نصفّر العدّاد ونخرج من الوضع الآمن تلقائيًا */
    public static void stable(Context c) {
        sp(c).edit().putInt("on", 0).putString("crashes", "").apply();
        cache = 0;
    }
}
