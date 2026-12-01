package com.zekr.core.draw;

import android.graphics.Color;

import com.zekr.core.time.Occasion;

/** إطارات جاهزة لرسائل الصلاة والمناسبات + اختيار الإطار المناسب تلقائيًا لكل مناسبة */
public class Frames {
    public static final int NONE = 0, RAMADAN = 1, EID = 2, JUMA = 3, CLASSIC = 4, JOY = 5, ROYAL = 6, NEON2 = 7, NIGHT = 8;

    /** أسماء الإطارات في strings: l_frames_N. قايمة التهاني: l_gframe_*، وقايمة المناسبة: l_iframe_* */

    /** نتيجة قيمة الإعداد العام للتهاني (g) + قيمة المناسبة (v) → رقم الإطار الفعلي */
    public static int resolveGreeting(int g, int v, Occasion it) {
        return resolveGreeting(g, v, it.name, it.msg, it.type, it.month);
    }

    /** نفس الدالة بمعطيات بسيطة (الريموت بيستلم المناسبة JSON) */
    public static int resolveGreeting(int g, int v, String name, String msg, int type, int month) {
        int code = v > 0 ? v - 1 : g;      // نفس مقياس قايمة gframe (٠ بدون، ١ تلقائي، بعدها الإطارات)
        if (code <= 0) return NONE;
        if (code == 1) return auto(name, msg, type, month);
        return code - 1;
    }

    /** يخمّن الإطار من اسم المناسبة ونصها وتاريخها الهجري */
    public static int auto(Occasion it) { return auto(it.name, it.msg, it.type, it.month); }

    public static int auto(String name, String msg, int type, int month) {
        String s = (name + " " + msg);
        if (s.contains("رمضان")) return RAMADAN;
        if (s.contains("عيد") && !s.contains("ميلاد")) return EID;
        if (s.contains("جمعة") || s.contains("مسجد") || s.contains("حج") || s.contains("عرفة")) return JUMA;
        if (s.contains("هجري") || s.contains("مولد") || s.contains("إسراء") || s.contains("معراج")) return CLASSIC;
        if (s.contains("ميلاد") || s.contains("زواج") || s.contains("فرح") || s.contains("نجاح")
                || s.contains("تخرج") || s.contains("مبروك") || s.contains("خطوبة")) return JOY;
        if (type == 1) {
            if (month == 8) return RAMADAN;
            if (month == 9 || month == 11) return EID;
            if (month == 0 || month == 2 || month == 6) return CLASSIC;
        }
        return ROYAL;
    }

    /** الشكل الجانبي المناسب لكل إطار (للتهاني في وضع التلقائي) */
    public static int defaultShape(int preset) {
        switch (preset) {
            case RAMADAN: return ShapeView.LANTERN;
            case EID: return ShapeView.GIFT;
            case JUMA: return ShapeView.MOSQUE;
            case CLASSIC: return ShapeView.STAR;
            case JOY: return ShapeView.HEART;
            case ROYAL: return ShapeView.CRESCENT;
            case NIGHT: return ShapeView.CRESCENT;
            default: return ShapeView.NONE;
        }
    }

    /** لون الإطار التلقائي لكل نوع */
    public static int defaultAccent(int preset) {
        switch (preset) {
            case RAMADAN: return 0xFFFFD36B;
            case EID: return 0xFFFFC83D;
            case JUMA: return 0xFF6FE3B0;
            case CLASSIC: return 0xFFE6C068;
            case JOY: return 0xFFFF6FA8;
            case ROYAL: return 0xFFFFD700;
            case NEON2: return 0xFF00F0FF;
            case NIGHT: return 0xFFCFD8FF;
            default: return 0xFFFFD700;
        }
    }

    /** مساحة الزخارف خارج الإطار (بالـ dp) */
    public static int marginDp(int preset) {
        switch (preset) {
            case RAMADAN: case EID: case JUMA: case JOY: case NIGHT: return 22;
            case NEON2: return 14;
            default: return 12;
        }
    }

    /** مسافة المحتوى من الأطراف (بالـ dp): {أفقي، أعلى، أسفل} — فوق الهامش */
    public static int[] contentDp(int preset) {
        switch (preset) {
            case RAMADAN: return new int[]{44, 36, 26};
            case EID: return new int[]{40, 32, 26};
            case JUMA: return new int[]{40, 44, 26};
            case JOY: return new int[]{40, 32, 26};
            default: return new int[]{34, 24, 24};
        }
    }

    public static int lighter(int c) {
        return Color.argb(255, (Color.red(c) + 255 * 2) / 3, (Color.green(c) + 255 * 2) / 3, (Color.blue(c) + 255 * 2) / 3);
    }

    /** لون مكمّل (لإطار النيون المزدوج) */
    public static int complement(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[0] = (hsv[0] + 150f) % 360f;
        if (hsv[1] < 0.35f) hsv[1] = 0.6f;
        hsv[2] = 1f;
        return Color.HSVToColor(hsv);
    }
}
