package com.zekr.core;

import android.content.Context;

import com.zekr.core.schema.Schema;

/** المشاهد الجاهزة: كل مشهد = مجموعة قيم إعدادات بتتطبّق بضغطة واحدة */
public final class Scenes {
    private Scenes() {}

    public static final String[] IDS = {"cinema", "ramadan", "home", "mosque"};

    private static final String[][] CINEMA = {{"zekrOn", "0"}, {"islandMode", "0"}, {"ssOn", "0"}, {"occOn", "0"}, {"night", "2"}, {"wifiOn", "0"}};
    private static final String[][] RAMADAN = {{"zekrOn", "1"}, {"prayOn", "1"}, {"infoHijri", "1"}, {"infoNext", "1"}, {"infoRam", "1"}, {"clockFrame", "1"}, {"interval", "1"}, {"occOn", "1"}};
    private static final String[][] HOME = {{"zekrOn", "1"}, {"interval", "3"}, {"prayOn", "1"}, {"occOn", "1"}, {"wifiOn", "1"}, {"night", "0"}, {"ssOn", "1"}};
    private static final String[][] MOSQUE = {{"prayOn", "1"}, {"infoNext", "1"}, {"infoHijri", "1"}, {"pdur", "3"}, {"zekrOn", "1"}, {"interval", "2"}, {"night", "0"}, {"ssOn", "0"}, {"wifiOn", "0"}, {"occOn", "0"}};

    public static String[][] of(String id) {
        if ("cinema".equals(id)) return CINEMA;
        if ("ramadan".equals(id)) return RAMADAN;
        if ("home".equals(id)) return HOME;
        if ("mosque".equals(id)) return MOSQUE;
        return null;
    }

    public static boolean apply(Context c, String id) {
        String[][] s = of(id);
        if (s == null) return false;
        for (String[] kv : s) if (Schema.has(kv[0])) Prefs.s(c, kv[0], Integer.parseInt(kv[1]));
        return true;
    }

    public static String name(Context c, String id) {
        int r = c.getResources().getIdentifier("sc_" + id, "string", c.getPackageName());
        return r == 0 ? id : c.getString(r);
    }

    public static String hint(Context c, String id) {
        int r = c.getResources().getIdentifier("sc_" + id + "_d", "string", c.getPackageName());
        return r == 0 ? "" : c.getString(r);
    }
}
