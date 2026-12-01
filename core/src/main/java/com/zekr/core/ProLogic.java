package com.zekr.core;

import java.nio.charset.Charset;

/** منطق ترخيص Pro النقي (قابل للاختبار): كود التفعيل = YYYYMMDD (أو 00000000 دائم) + "." + توقيع Ed25519 (base64url) على رسالة الجهاز */
public final class ProLogic {
    private ProLogic() {}

    public static final int OK = 0, BAD = 1, EXPIRED = 2;

    public static String message(String uuid, String exp) {
        return "GOPLAY-PRO|" + uuid.trim().toLowerCase(java.util.Locale.ENGLISH) + "|" + exp;
    }

    static byte[] hex(String s) {
        if (s == null || s.length() % 2 != 0) return null;
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) {
            int a = Character.digit(s.charAt(2 * i), 16), b = Character.digit(s.charAt(2 * i + 1), 16);
            if (a < 0 || b < 0) return null;
            r[i] = (byte) (a * 16 + b);
        }
        return r;
    }

    static byte[] b64url(String s) {
        String al = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        int buf = 0, bits = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '=') break;
            int v = al.indexOf(ch);
            if (v < 0) return null;
            buf = (buf << 6) | v;
            bits += 6;
            if (bits >= 8) { bits -= 8; o.write((buf >> bits) & 0xFF); }
        }
        return o.toByteArray();
    }

    /** todayYmd مثل 20270131 */
    public static int check(String pubHex, String uuid, String token, int todayYmd) {
        try {
            byte[] pub = hex(pubHex);
            if (pub == null || pub.length != 32 || token == null) return BAD;
            String t = token.trim();
            int dot = t.indexOf('.');
            if (dot != 8) return BAD;
            String exp = t.substring(0, 8);
            for (int i = 0; i < 8; i++) if (exp.charAt(i) < '0' || exp.charAt(i) > '9') return BAD;
            byte[] sig = b64url(t.substring(9));
            if (sig == null || sig.length != 64) return BAD;
            if (!Ed25519.verify(pub, message(uuid, exp).getBytes(Charset.forName("UTF-8")), sig)) return BAD;
            int e = Integer.parseInt(exp);
            return e != 0 && todayYmd > e ? EXPIRED : OK;
        } catch (Exception ex) {
            return BAD;
        }
    }

    public static boolean lifetime(String token) { return token != null && token.trim().startsWith("00000000"); }
}
