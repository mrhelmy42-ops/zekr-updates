package com.zekr.core.schema;

import java.util.Locale;

/** وصف إعداد واحد: الاسم (مفتاح نص في settings.xml) والنوع والحدود والقسم وسريع/متقدم وPRO */
public final class Setting {
    public static final int BOOL = 0;    // ٠ / ١
    public static final int INT = 1;     // رقم بحدود وخطوة
    public static final int CHOICE = 2;  // فهرس في قايمة
    public static final int COLOR = 3;   // فهرس في قايمة الألوان (palette)

    public static final int QUICK = 0, ADVANCED = 1;

    public final String key;
    public final int type;
    public final int def;
    /** الحدود الصارمة (بتتقصّ عندها أي قيمة، حتى من ملف نسخة احتياطية) */
    public final int min, max;
    /** حدود وخطوة السلايدر في الشاشات */
    public final int uiMin, uiMax, step;
    /** اسم مورد نص الوحدة (مثل u_pct) أو null */
    public final String unit;
    /** اسم القايمة (Lists) لو النوع CHOICE/COLOR */
    public final String list;
    public final String section;
    public final int level;
    public final boolean pro;
    /** مخفي من الشاشات العامة (بيتغيّر بأدوات خاصة: مكان بالريموت، تعلّم زرار...) */
    public final boolean hidden;

    Setting(String key, int type, int def, int min, int max, int uiMin, int uiMax, int step,
            String unit, String list, String section, int level, boolean pro, boolean hidden) {
        this.key = key; this.type = type; this.def = def; this.min = min; this.max = max;
        this.uiMin = uiMin; this.uiMax = uiMax; this.step = step; this.unit = unit; this.list = list;
        this.section = section; this.level = level; this.pro = pro; this.hidden = hidden;
    }

    public int clamp(int v) { return Math.max(min, Math.min(max, v)); }

    /** اسم مورد النص (العنوان) */
    public String labelRes() { return "k_" + key.toLowerCase(Locale.ENGLISH); }
}
