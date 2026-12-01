package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;

import com.zekr.core.schema.Schema;
import com.zekr.core.schema.Setting;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * تخزين الإعدادات (أرقام بس، والمنطقي ٠/١) فوق المخطط. نفس ملف التخزين القديم ("p") ونفس المفاتيح،
 * فالنسخ الاحتياطية القديمة بتشتغل. القيم والحدود كلها من Schema.
 */
public final class Prefs {
    private Prefs() {}

    public static SharedPreferences sp(Context c) { return c.getSharedPreferences("p", Context.MODE_PRIVATE); }

    /** تعديلات مؤقتة (ثيم رمضان/العيد/الوقت): بتغطي القيمة المحفوظة من غير ما تغيّرها */
    private static volatile Map<String, Integer> overrides = new HashMap<>();

    public static void setOverrides(Map<String, Integer> m) { overrides = new HashMap<>(m); }

    /** القيمة المحفوظة فعلًا (من غير تغطية الثيم ولا «ساعة فقط») */
    public static int raw(Context c, String k) {
        return Schema.clamp(k, sp(c).getInt(k, Schema.def(k)));
    }

    /** «ساعة فقط»: بيشتغل لو اخترته، وبيتفرض لو PRO مقفول */
    public static boolean clockOnly(Context c) {
        return !Pro.on(c) || sp(c).getInt("only", 0) != 0;
    }

    /** القيمة الفعلية (مع المفروض والتغطية المؤقتة) */
    public static int g(Context c, String k) {
        return Schema.resolve(k, raw(c, k), overrides.get(k), clockOnly(c), Safe.on(c), raw(c, "style"));
    }

    public static boolean b(Context c, String k) { return g(c, k) != 0; }

    public static void s(Context c, String k, int v) {
        if (!Schema.has(k)) return;
        int nv = Schema.clamp(k, v);
        int old = "style".equals(k) ? raw(c, k) : -1;
        sp(c).edit().putInt(k, nv).apply();
        if (old >= 0 && old != nv) Style.onChange(c, nv);
    }

    /** كل الإعدادات بقيمها المحفوظة (للنسخ الاحتياطي ولإرسالها للريموت) */
    public static Map<String, Integer> all(Context c) {
        TreeMap<String, Integer> m = new TreeMap<>();
        for (Setting s : Schema.all()) m.put(s.key, raw(c, s.key));
        return m;
    }

    /** إعادة الضبط (بيحافظ على حالة تشغيل الساعة) */
    public static void reset(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (Setting s : Schema.all()) if (!s.key.equals("enabled")) e.remove(s.key);
        e.apply();
    }
}
