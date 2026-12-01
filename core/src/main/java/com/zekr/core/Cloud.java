package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;

/**
 * التحكم من خارج البيت عبر Firebase Realtime Database بـ REST (بدون مكتبات جوجل).
 * الغرفة = كود عشوائي طويل بيعمل دور السر. الريموت بيكتب أمر في /zekr/&lt;room&gt;/cmd.json والساعة بتقراه كل ٦ ثواني وبتمسحه.
 */
public final class Cloud {
    private Cloud() {}

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("cloud", Context.MODE_PRIVATE); }

    public static String url(Context c) { return sp(c).getString("url", ""); }

    public static String room(Context c) { return sp(c).getString("room", ""); }

    public static boolean on(Context c) { return sp(c).getInt("on", 0) == 1 && validUrl(url(c)) && validRoom(room(c)); }

    public static void set(Context c, String url, String room, boolean on) {
        sp(c).edit().putString("url", clean(url)).putString("room", room).putInt("on", on ? 1 : 0).commit();
    }

    public static String clean(String u) {
        String s = u == null ? "" : u.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static boolean validUrl(String u) {
        String s = clean(u);
        if (s.length() < 20 || s.length() > 200 || !s.startsWith("https://") || s.indexOf(' ') >= 0 || s.indexOf('?') >= 0) return false;
        String host = s.substring(8);
        int sl = host.indexOf('/');
        if (sl >= 0) return false;
        return host.endsWith(".firebaseio.com") || host.endsWith(".firebasedatabase.app");
    }

    /** الربط اتعمل (رابط صالح + غرفة)؟ */
    public static boolean linked(Context c) { return validUrl(url(c)) && validRoom(room(c)); }

    /** الرابط مخفي: أول ٤ حروف من اسم القاعدة + نقط (للعرض بس) */
    public static String masked(String u) {
        String s = clean(u);
        if (s.startsWith("https://")) s = s.substring(8);
        if (s.length() < 6) return "\u2022\u2022\u2022\u2022\u2022\u2022";
        return s.substring(0, 4) + "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";
    }

    public static boolean validRoom(String r) { return r != null && r.matches("[0-9a-f]{24,40}"); }

    public static String newRoom() {
        byte[] b = new byte[12];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static String base(Context c) { return url(c) + "/zekr/" + room(c); }

    public static void send(Context c, String cmdJson) throws Exception {
        Updater.request(c, "PUT", base(c) + "/cmd.json", cmdJson, 10000);
    }

    /** آخر أمر مستني (أو "null") */
    public static String peek(Context c) throws Exception {
        return Updater.request(c, "GET", base(c) + "/cmd.json", null, 8000);
    }

    public static void clear(Context c) throws Exception { Updater.request(c, "DELETE", base(c) + "/cmd.json", null, 8000); }

    public static void heartbeat(Context c) throws Exception {
        Updater.request(c, "PUT", base(c) + "/status.json", "{\"t\":" + System.currentTimeMillis() + "}", 8000);
    }

    /** وقت آخر ظهور للساعة (مللي) أو 0 */
    public static long lastSeen(Context c) {
        try {
            String s = Updater.request(c, "GET", base(c) + "/status.json", null, 8000);
            int i = s.indexOf("\"t\":");
            if (i < 0) return 0;
            int j = i + 4;
            StringBuilder n = new StringBuilder();
            while (j < s.length() && (Character.isDigit(s.charAt(j)))) n.append(s.charAt(j++));
            return n.length() == 0 ? 0 : Long.parseLong(n.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' || ch == '\\') b.append('\\').append(ch);
            else if (ch < 0x20) b.append(' ');
            else b.append(ch);
        }
        return b.toString();
    }

    /** أمر جديد: a = msg | screen_off | screen_on | saver | saver_off | timer */
    public static String cmd(String a, String text, int sec, int min) {
        long id = 1 + (new SecureRandom().nextLong() >>> 24);
        return "{\"id\":" + id + ",\"t\":" + System.currentTimeMillis() + ",\"a\":\"" + esc(a) + "\",\"text\":\"" + esc(text == null ? "" : text)
                + "\",\"sec\":" + sec + ",\"min\":" + min + "}";
    }
}
