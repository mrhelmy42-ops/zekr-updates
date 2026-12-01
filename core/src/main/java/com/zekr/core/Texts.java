package com.zekr.core;

import android.content.Context;

import com.zekr.core.schema.Lists;
import com.zekr.core.schema.Setting;

/** كل نصوص الإعدادات من strings.xml (عربي/إنجليزي) بالاسم، من غير نص مكتوب في الكود */
public final class Texts {
    private Texts() {}

    private static String byName(Context c, String name, String fallback) {
        int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
        return id == 0 ? fallback : c.getString(id);
    }

    /** نص فيه رقم (مثل «%1$d ثانية») */
    private static String withNumber(Context c, String name, int v) {
        int id = name == null ? 0 : c.getResources().getIdentifier(name, "string", c.getPackageName());
        return id == 0 ? String.valueOf(v) : c.getString(id, v);
    }

    /** اسم الإعداد (لو مفيش نص، بيرجع المفتاح نفسه: مفيد لو الساعة أحدث من الريموت) */
    public static String label(Context c, String key) {
        return byName(c, "k_" + key.toLowerCase(java.util.Locale.ENGLISH), key);
    }

    public static String label(Context c, Setting s) { return label(c, s.key); }

    public static String section(Context c, String id) { return byName(c, "sec_" + id, id); }

    public static String sectionHint(Context c, String id) { return byName(c, "secd_" + id, ""); }

    /** نص الخيار رقم i في القايمة (الأرقام بتتعرض مع وحدتها: «30 ثانية») */
    public static String option(Context c, String list, int i) {
        String[] names = Lists.names(list);
        if (names != null) return byName(c, names[Math.max(0, Math.min(i, names.length - 1))], String.valueOf(i));
        int[] nums = Lists.nums(list);
        if (nums != null) {
            int v = nums[Math.max(0, Math.min(i, nums.length - 1))];
            return withNumber(c, Lists.unitRes(list), v);
        }
        return String.valueOf(i);
    }

    /** قيمة الإعداد للعرض: نعم/لا، أو الخيار، أو الرقم مع الوحدة */
    public static String value(Context c, Setting s, int v) {
        switch (s.type) {
            case Setting.BOOL: return c.getString(v != 0 ? R.string.yes : R.string.no);
            case Setting.CHOICE: case Setting.COLOR: return option(c, s.list, v);
            default:
                return s.unit == null ? String.valueOf(v) : withNumber(c, s.unit, v);
        }
    }
}
