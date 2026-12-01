package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

/**
 * بوابة PRO الواحدة: Pro.on(ctx). الترخيص: كود جهاز (UUID) + كود تفعيل موقّع Ed25519 بمفتاح الناشر الخاص (برّه التطبيق خالص).
 * PUBKEY_HEX فاضي = نظام الترخيص لسه مش مفعّل والكل مفتوح. أول ما تحط مفتاحك العام (tools/license_tool.py genkeys) الميزات المتقدمة بتتقفل لحد التفعيل.
 */
public final class Pro {
    private Pro() {}

    /** المفتاح العام للناشر (٦٤ حرف hex) */
    public static final String PUBKEY_HEX = "";

    private static volatile int state = -1;   // -1 لسه، ٠ مش مفعّل، ١ مفعّل
    private static volatile int stateDay = 0;

    public static boolean enforced() { return PUBKEY_HEX.length() == 64; }

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("lic", Context.MODE_PRIVATE); }

    private static int today() {
        Calendar k = Calendar.getInstance();
        return k.get(Calendar.YEAR) * 10000 + (k.get(Calendar.MONTH) + 1) * 100 + k.get(Calendar.DAY_OF_MONTH);
    }

    /** كود الجهاز (UUID بيتولّد مرة واحدة) */
    public static String deviceCode(Context c) {
        SharedPreferences s = sp(c);
        String u = s.getString("uuid", null);
        if (u == null || u.length() < 30) {
            u = UUID.randomUUID().toString();
            s.edit().putString("uuid", u).commit();
        }
        return u.toUpperCase(Locale.ENGLISH);
    }

    public static String token(Context c) { return sp(c).getString("token", ""); }

    /** بيرجّع ProLogic.OK / BAD / EXPIRED وبيحفظ الكود لو صح */
    public static int activate(Context c, String token) {
        int r = ProLogic.check(PUBKEY_HEX, deviceCode(c), token, today());
        if (r == ProLogic.OK) sp(c).edit().putString("token", token.trim()).commit();
        state = -1;
        return r;
    }

    public static boolean licensed(Context c) {
        int d = today();
        if (state < 0 || d != stateDay) {
            String t = token(c);
            state = !t.isEmpty() && ProLogic.check(PUBKEY_HEX, deviceCode(c), t, d) == ProLogic.OK ? 1 : 0;
            stateDay = d;
        }
        return state == 1;
    }

    public static boolean on(Context c) { return !enforced() || licensed(c); }

    /** تاريخ الانتهاء YYYYMMDD أو "" (دائم/غير مفعّل) */
    public static String expiry(Context c) {
        String t = token(c);
        return t.length() >= 8 && !ProLogic.lifetime(t) ? t.substring(0, 8) : "";
    }
}
