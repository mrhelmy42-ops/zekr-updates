package com.zekr.core.net;

/** فحص الـPIN: ٥ محاولات غلط = قفل دقيقة (بيحمي من التخمين على الشبكة). دالة صافية بتتختبر */
public final class PinGuard {
    /** أرقام عربية/هندية → إنجليزي، ويشيل أي حاجة مش رقم */
    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + ch - '\u06F0'));
            else if (ch >= '0' && ch <= '9') b.append(ch);
        }
        return b.toString();
    }

    private final String pin;
    private int fails = 0;
    private long lockUntil = 0;

    public PinGuard(String pin) { this.pin = normalize(pin); }

    public synchronized boolean check(String given0, long now) {
        String given = normalize(given0);
        if (now < lockUntil) return false;
        boolean ok = given.length() == pin.length();
        int diff = 0;
        if (ok) for (int i = 0; i < pin.length(); i++) diff |= pin.charAt(i) ^ given.charAt(i);
        if (ok && diff == 0) { fails = 0; return true; }
        if (++fails >= 5) { fails = 0; lockUntil = now + 60000L; }
        return false;
    }

    public synchronized boolean locked(long now) { return now < lockUntil; }
}
