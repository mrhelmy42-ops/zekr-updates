package com.zekr.core.schema;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
  * مخطط الإعدادات الواحد: الاسم (في settings.xml) والنوع والحدود والقسم وسريع/متقدم وPRO.
  * مولَّد من جرد الكود القديم (154 مفتاح). الساعة بتستعمله للقيم الافتراضية والتقصّ، والريموت بيبني الشاشات منه.
  */
public final class Schema {
    private Schema() {}

    public static final String[] SECTIONS = {"basics", "look", "clock", "info", "adhkar", "prayer", "frames", "occasions", "island", "network", "shortcuts", "updates"};

    /** مفاتيح بتتفرض قيمتها لما «ساعة فقط» شغّال (لازم تتطابق في الساعة والريموت: دلوقتي مصدر واحد) */
    private static final String[] ONLY_ZERO = {"showDate", "simpleDate", "simpleLed", "cresOn", "clockFrame", "islandMode", "ssOnline", "wifiOn", "wifiName", "zekrOn", "prayOn", "occOn", "neonBox", "neonTxt", "ledMode", "ringOn", "anim", "pulse", "seasonOn", "dayTheme", "infoRam", "ssPhotos", "infoWeather"};

    private static final ArrayList<Setting> ALL = new ArrayList<>();
    private static final HashMap<String, Setting> BY_KEY = new HashMap<>();
    private static final String[] SAFE_ZERO = {"cresOn", "clockFrame", "neonBox", "neonTxt", "ledMode", "ringOn", "pulse", "seasonOn", "dayTheme", "infoRam", "ssOnline", "infoWeather"};
    private static final HashMap<String, Integer> SAFE = new HashMap<>();
    /** النمط المسيحي/العام: الأذان والهجري ومواقيت الصلاة بتتخفي */
    private static final String[] STYLE_ZERO = {"prayOn", "infoHijri", "infoNext", "infoRam"};
    private static final HashMap<String, Integer> FORCED = new HashMap<>();

    private static void add(Setting s) { ALL.add(s); BY_KEY.put(s.key, s); }

    static {
        // ---- basics
        add(new Setting("lang", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "lang", "basics", Setting.QUICK, false, false));
        add(new Setting("h24", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("secs", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("arDigits", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("only", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("simple", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, true, false));
        add(new Setting("simpleDate", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.ADVANCED, true, false));
        add(new Setting("boot", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("x", Setting.INT, 24, 0, 4000, 0, 1600, 4, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("y", Setting.INT, 40, 0, 4000, 0, 900, 4, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("w", Setting.INT, 260, 100, 2400, 100, 700, 4, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("h", Setting.INT, 80, 40, 900, 40, 250, 4, null, null, "basics", Setting.QUICK, false, false));
        add(new Setting("enabled", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "basics", Setting.QUICK, false, true));
        // ---- look
        add(new Setting("seasonOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "look", Setting.QUICK, true, false));
        add(new Setting("seasonTest", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "seasontest", "look", Setting.ADVANCED, true, false));
        add(new Setting("infoRam", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "look", Setting.ADVANCED, true, false));
        add(new Setting("style", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "style", "basics", Setting.QUICK, false, false));
        add(new Setting("flip", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "clock", Setting.ADVANCED, false, false));
        add(new Setting("pingOn", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, false, false));
        add(new Setting("dayTheme", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "look", Setting.ADVANCED, true, false));
        add(new Setting("tsize", Setting.INT, 100, 30, 300, 50, 200, 5, "u_pct", null, "clock", Setting.QUICK, false, false));
        add(new Setting("font", Setting.CHOICE, 0, 0, 99, 0, 99, 1, null, "fonts", "clock", Setting.QUICK, false, false));
        add(new Setting("tcolor", Setting.COLOR, 0, 0, 19, 0, 19, 1, null, "palette", "clock", Setting.QUICK, false, false));
        add(new Setting("bgcolor", Setting.COLOR, 2, 0, 19, 0, 19, 1, null, "palette", "look", Setting.QUICK, true, false));
        add(new Setting("bgalpha", Setting.INT, 92, 0, 100, 0, 100, 10, "u_pct", null, "look", Setting.QUICK, true, false));
        add(new Setting("grad", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "look", Setting.ADVANCED, true, false));
        add(new Setting("bgcolor2", Setting.COLOR, 15, 0, 19, 0, 19, 1, null, "palette", "look", Setting.ADVANCED, true, false));
        add(new Setting("gdir", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "gdir", "look", Setting.ADVANCED, true, false));
        add(new Setting("round", Setting.INT, 6, 0, 50, 0, 50, 5, null, null, "look", Setting.ADVANCED, true, false));
        add(new Setting("neonBox", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "frames", Setting.QUICK, true, false));
        add(new Setting("neonTxt", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("neonColor", Setting.COLOR, 4, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.ADVANCED, true, false));
        add(new Setting("neonLevel", Setting.INT, 60, 0, 100, 0, 100, 10, "u_pct", null, "frames", Setting.QUICK, true, false));
        add(new Setting("pulse", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "pulse", "look", Setting.ADVANCED, true, false));
        add(new Setting("theme", Setting.CHOICE, 0, 0, 8, 0, 8, 1, null, "themes", "look", Setting.QUICK, true, true));
        // ---- clock
        add(new Setting("face", Setting.CHOICE, 0, 0, 3, 0, 3, 1, null, "faces", "clock", Setting.QUICK, true, false));
        add(new Setting("faceRing", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresColor", Setting.COLOR, 4, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.QUICK, true, false));
        add(new Setting("cresColor2", Setting.COLOR, 16, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.QUICK, true, false));
        add(new Setting("cresGlow", Setting.COLOR, 4, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.QUICK, true, false));
        add(new Setting("cresW", Setting.INT, 100, 50, 200, 50, 200, 5, "u_pct", null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresH", Setting.INT, 100, 50, 200, 50, 200, 5, "u_pct", null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresRot", Setting.INT, 0, 0, 360, 0, 360, 5, "u_deg", null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresThick", Setting.INT, 3, 1, 12, 1, 12, 1, null, null, "clock", Setting.QUICK, true, false));
        add(new Setting("cresSize", Setting.INT, 100, 50, 200, 50, 200, 5, "u_pct", null, "clock", Setting.QUICK, true, false));
        add(new Setting("clockFrame", Setting.CHOICE, 1, 0, 6, 0, 6, 1, null, "cframes", "clock", Setting.QUICK, true, false));
        add(new Setting("simpleLed", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("hSize", Setting.INT, 100, 30, 300, 30, 300, 5, "u_pct", null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("mSize", Setting.INT, 100, 30, 300, 30, 300, 5, "u_pct", null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("sSize", Setting.INT, 100, 30, 300, 30, 300, 5, "u_pct", null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("ringOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "clock", Setting.QUICK, true, false));
        add(new Setting("ringColor", Setting.COLOR, 11, 0, 19, 0, 19, 1, null, "palette", "clock", Setting.ADVANCED, true, false));
        add(new Setting("ringThick", Setting.INT, 3, 1, 12, 1, 10, 1, null, null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("pxShift", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "clock", Setting.ADVANCED, true, false));
        add(new Setting("pxShiftAmt", Setting.INT, 3, 1, 8, 1, 8, 1, null, null, "clock", Setting.ADVANCED, true, false));
        // ---- info
        add(new Setting("showDate", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.QUICK, true, false));
        add(new Setting("infoGreg", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.ADVANCED, true, false));
        add(new Setting("showMonth", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.ADVANCED, true, false));
        add(new Setting("infoHijri", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.QUICK, true, false));
        add(new Setting("infoNext", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.QUICK, true, false));
        add(new Setting("infoOcc", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.ADVANCED, true, false));
        add(new Setting("infoWeather", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "info", Setting.ADVANCED, true, false));
        add(new Setting("infoSec", Setting.CHOICE, 1, 0, 2, 0, 2, 1, null, "infosec", "info", Setting.ADVANCED, true, false));
        add(new Setting("hijriAdj", Setting.INT, 0, -5, 5, -2, 2, 1, "u_day", null, "info", Setting.ADVANCED, true, false));
        add(new Setting("iqama", Setting.INT, 10, 0, 60, 0, 30, 5, "u_min", null, "info", Setting.ADVANCED, true, false));
        // ---- adhkar
        add(new Setting("zWhere", Setting.CHOICE, 1, 0, 4, 0, 4, 1, null, "zwhere", "adhkar", Setting.QUICK, true, false));
        add(new Setting("zekrOn", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.QUICK, true, false));
        add(new Setting("zFrame", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.QUICK, true, false));
        add(new Setting("interval", Setting.CHOICE, 2, 0, 5, 0, 5, 1, null, "interval", "adhkar", Setting.QUICK, true, false));
        add(new Setting("dur", Setting.CHOICE, 1, 0, 3, 0, 3, 1, null, "dur", "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("anim", Setting.CHOICE, 0, 0, 3, 0, 3, 1, null, "anim", "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("rnd", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("autoAz", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("friday", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zMode", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "zmode", "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zSide", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "zside", "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zW", Setting.INT, 300, 60, 2000, 120, 900, 20, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zhPct", Setting.INT, 100, 20, 200, 40, 160, 10, "u_pct", null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zGap", Setting.INT, 10, 0, 80, 0, 80, 2, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zSize", Setting.INT, 100, 50, 200, 50, 200, 5, "u_pct", null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zStay", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zdx", Setting.INT, 0, -2000, 2000, -400, 400, 4, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zdy", Setting.INT, 0, -2000, 2000, -300, 300, 4, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zfx", Setting.INT, 600, 0, 4000, 0, 1800, 4, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zfy", Setting.INT, 40, 0, 4000, 0, 1000, 4, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zfw", Setting.INT, 520, 60, 2000, 120, 1400, 10, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zfh", Setting.INT, 80, 20, 800, 30, 400, 4, null, null, "adhkar", Setting.ADVANCED, true, false));
        add(new Setting("zfAnim", Setting.CHOICE, 0, 0, 5, 0, 5, 1, null, "zfanim", "adhkar", Setting.ADVANCED, true, false));
        // ---- prayer
        add(new Setting("prayOn", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "prayer", Setting.QUICK, true, false));
        add(new Setting("city", Setting.CHOICE, 0, 0, 28, 0, 28, 1, null, "city", "prayer", Setting.QUICK, true, false));
        add(new Setting("pmethod", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "method", "prayer", Setting.QUICK, true, false));
        add(new Setting("padj", Setting.INT, 0, -60, 60, -15, 15, 1, "u_min", null, "prayer", Setting.QUICK, true, false));
        add(new Setting("pdur", Setting.CHOICE, 1, 0, 4, 0, 4, 1, null, "pdur", "prayer", Setting.ADVANCED, true, false));
        add(new Setting("psize", Setting.INT, 40, 14, 120, 14, 120, 2, null, null, "prayer", Setting.ADVANCED, true, false));
        add(new Setting("ptcolor", Setting.COLOR, 0, 0, 19, 0, 19, 1, null, "palette", "prayer", Setting.ADVANCED, true, false));
        add(new Setting("pbgcolor", Setting.COLOR, 1, 0, 19, 0, 19, 1, null, "palette", "prayer", Setting.ADVANCED, true, false));
        add(new Setting("pbgalpha", Setting.INT, 80, 0, 100, 0, 100, 10, "u_pct", null, "prayer", Setting.ADVANCED, true, false));
        add(new Setting("px", Setting.INT, 0, -2000, 2000, -800, 800, 4, null, null, "prayer", Setting.ADVANCED, true, true));
        add(new Setting("py", Setting.INT, 0, -2000, 2000, -450, 450, 4, null, null, "prayer", Setting.ADVANCED, true, true));
        // ---- frames
        add(new Setting("ledMode", Setting.CHOICE, 0, 0, 3, 0, 3, 1, null, "ledmode", "frames", Setting.QUICK, true, false));
        add(new Setting("ledColor", Setting.COLOR, 4, 0, 19, 0, 19, 1, null, "palette", "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledColor2", Setting.COLOR, 7, 0, 19, 0, 19, 1, null, "palette", "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledSpeed", Setting.INT, 5, 1, 10, 1, 10, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledThick", Setting.INT, 3, 1, 12, 1, 12, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledLen", Setting.INT, 35, 10, 95, 10, 90, 5, "u_pct", null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("pframe", Setting.CHOICE, 0, 0, 8, 0, 8, 1, null, "frames", "frames", Setting.ADVANCED, true, false));
        add(new Setting("pShape", Setting.CHOICE, 0, 0, 12, 0, 12, 1, null, "shapes", "frames", Setting.ADVANCED, true, false));
        add(new Setting("pShapeSide", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "shapeside", "frames", Setting.ADVANCED, true, false));
        add(new Setting("pShapeSize", Setting.INT, 56, 16, 300, 24, 160, 4, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("gframe", Setting.CHOICE, 0, 0, 9, 0, 9, 1, null, "gframe", "frames", Setting.ADVANCED, true, false));
        add(new Setting("gShape", Setting.CHOICE, 0, 0, 13, 0, 13, 1, null, "gshape", "frames", Setting.ADVANCED, true, false));
        add(new Setting("gShapeSize", Setting.INT, 56, 16, 300, 24, 160, 4, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("fcolor", Setting.CHOICE, 0, 0, 20, 0, 20, 1, null, "fcolor", "frames", Setting.ADVANCED, true, false));
        add(new Setting("fglow", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("fanim", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "fanim", "frames", Setting.ADVANCED, true, false));
        add(new Setting("perf", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("pImg", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledClock", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledStrip", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledPrayer", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ledGreet", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "frames", Setting.ADVANCED, true, false));
        // ---- occasions
        add(new Setting("occOn", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "occasions", Setting.QUICK, true, false));
        add(new Setting("occEvery", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "occevery", "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gdur", Setting.CHOICE, 2, 0, 4, 0, 4, 1, null, "gdur", "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gsize", Setting.INT, 160, 60, 500, 80, 400, 10, null, null, "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gtsize", Setting.INT, 32, 10, 120, 14, 100, 2, null, null, "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gtcolor", Setting.COLOR, 0, 0, 19, 0, 19, 1, null, "palette", "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gbgcolor", Setting.COLOR, 1, 0, 19, 0, 19, 1, null, "palette", "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gbgalpha", Setting.INT, 80, 0, 100, 0, 100, 10, "u_pct", null, "occasions", Setting.ADVANCED, true, false));
        add(new Setting("gx", Setting.INT, 0, -2000, 2000, -800, 800, 4, null, null, "occasions", Setting.ADVANCED, true, true));
        add(new Setting("gy", Setting.INT, 0, -2000, 2000, -450, 450, 4, null, null, "occasions", Setting.ADVANCED, true, true));
        // ---- network
        add(new Setting("wifiOn", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "network", Setting.QUICK, true, false));
        add(new Setting("wifiStyle", Setting.CHOICE, 0, 0, 11, 0, 11, 1, null, "wifistyle", "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiPulse", Setting.INT, 5, 0, 10, 0, 10, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiEye", Setting.COLOR, 8, 0, 19, 0, 19, 1, null, "palette", "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiSize", Setting.INT, 36, 12, 200, 12, 200, 4, null, null, "network", Setting.QUICK, true, false));
        add(new Setting("wifiOk", Setting.COLOR, 9, 0, 19, 0, 19, 1, null, "palette", "network", Setting.QUICK, true, false));
        add(new Setting("wifiBad", Setting.COLOR, 8, 0, 19, 0, 19, 1, null, "palette", "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiName", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiNameSide", Setting.CHOICE, 0, 0, 1, 0, 1, 1, null, "wifinameside", "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiNameSize", Setting.INT, 20, 8, 80, 10, 60, 2, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("night", Setting.CHOICE, 0, 0, 2, 0, 2, 1, null, "night", "network", Setting.QUICK, true, false));
        add(new Setting("nightLvl", Setting.INT, 55, 10, 100, 20, 90, 10, "u_pct", null, "network", Setting.ADVANCED, true, false));
        add(new Setting("autoHide", Setting.CHOICE, 0, 0, 4, 0, 4, 1, null, "autohide", "network", Setting.ADVANCED, true, false));
        add(new Setting("hideFor", Setting.CHOICE, 1, 0, 3, 0, 3, 1, null, "hidefor", "network", Setting.ADVANCED, true, false));
        add(new Setting("islandMode", Setting.CHOICE, 2, 0, 2, 0, 2, 1, null, "islandmode", "island", Setting.QUICK, true, false));
        add(new Setting("islandPos", Setting.CHOICE, 0, 0, 1, 0, 1, 1, null, "islandpos", "island", Setting.QUICK, true, false));
        add(new Setting("islandSize", Setting.INT, 100, 60, 160, 60, 160, 10, "u_pct", null, "island", Setting.QUICK, true, false));
        add(new Setting("islandW", Setting.INT, 100, 60, 200, 60, 200, 10, "u_pct", null, "island", Setting.QUICK, true, false));
        add(new Setting("islandH", Setting.INT, 100, 60, 200, 60, 200, 10, "u_pct", null, "island", Setting.QUICK, true, false));
        add(new Setting("islandFrame", Setting.COLOR, 4, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.QUICK, true, false));
        add(new Setting("islandBg", Setting.CHOICE, 0, 0, 3, 0, 3, 1, null, "islandbg", "frames", Setting.QUICK, true, false));
        add(new Setting("islandBgColor", Setting.COLOR, 2, 0, 20, 0, 20, 1, null, "palette2", "frames", Setting.ADVANCED, true, false));
        add(new Setting("seasonTint", Setting.CHOICE, 0, 0, 21, 0, 21, 1, null, "tint", "frames", Setting.QUICK, true, false));
        add(new Setting("cuR", Setting.INT, 255, 0, 255, 0, 255, 15, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("cuG", Setting.INT, 140, 0, 255, 0, 255, 15, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("cuB", Setting.INT, 0, 0, 255, 0, 255, 15, null, null, "frames", Setting.ADVANCED, true, false));
        add(new Setting("ssOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.QUICK, true, false));
        add(new Setting("ssIdle", Setting.CHOICE, 2, 0, 5, 0, 5, 1, null, "ssidle", "network", Setting.QUICK, true, false));
        add(new Setting("ssAlpha", Setting.CHOICE, 2, 0, 3, 0, 3, 1, null, "ssalpha", "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotos", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotoSec", Setting.CHOICE, 1, 0, 3, 0, 3, 1, null, "photosec", "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotoFit", Setting.CHOICE, 0, 0, 1, 0, 1, 1, null, "photofit", "network", Setting.QUICK, true, false));
        add(new Setting("ssPhotoFx", Setting.CHOICE, 1, 0, 1, 0, 1, 1, null, "photofx", "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotoDim", Setting.INT, 35, 0, 90, 0, 90, 5, "u_pct", null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotoClock", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPhotoRnd", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssClock", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssOnline", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssPause", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("ssDhikr", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("rcOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, false, false));
        add(new Setting("wifiSide", Setting.INT, 0, 0, 1, 0, 1, 1, null, null, "network", Setting.ADVANCED, true, true));
        add(new Setting("wifiX", Setting.INT, 300, 0, 4000, 0, 1600, 4, null, null, "network", Setting.ADVANCED, true, false));
        add(new Setting("wifiY", Setting.INT, 62, 0, 4000, 0, 900, 4, null, null, "network", Setting.ADVANCED, true, false));
        // ---- shortcuts
        add(new Setting("keysOn", Setting.BOOL, 0, 0, 1, 0, 1, 1, null, null, "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("keyN", Setting.INT, 3, 2, 5, 2, 5, 1, "u_press", null, "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("keyWin", Setting.CHOICE, 1, 0, 2, 0, 2, 1, null, "keywin", "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("k1", Setting.INT, 183, 0, 1000, 0, 1000, 1, null, null, "shortcuts", Setting.ADVANCED, true, true));
        add(new Setting("k2", Setting.INT, 184, 0, 1000, 0, 1000, 1, null, null, "shortcuts", Setting.ADVANCED, true, true));
        add(new Setting("k3", Setting.INT, 185, 0, 1000, 0, 1000, 1, null, null, "shortcuts", Setting.ADVANCED, true, true));
        add(new Setting("k4", Setting.INT, 186, 0, 1000, 0, 1000, 1, null, null, "shortcuts", Setting.ADVANCED, true, true));
        add(new Setting("a1", Setting.CHOICE, 1, 0, 7, 0, 7, 1, null, "keyact", "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("a2", Setting.CHOICE, 2, 0, 7, 0, 7, 1, null, "keyact", "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("a3", Setting.CHOICE, 3, 0, 7, 0, 7, 1, null, "keyact", "shortcuts", Setting.ADVANCED, true, false));
        add(new Setting("a4", Setting.CHOICE, 4, 0, 7, 0, 7, 1, null, "keyact", "shortcuts", Setting.ADVANCED, true, false));
        // ---- updates
        add(new Setting("autoUpd", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "updates", Setting.ADVANCED, false, false));
        add(new Setting("updNote", Setting.BOOL, 1, 0, 1, 0, 1, 1, null, null, "updates", Setting.ADVANCED, false, false));
        for (String k : ONLY_ZERO) FORCED.put(k, 0);
        FORCED.put("simple", 1);
        for (String k : SAFE_ZERO) SAFE.put(k, 0);
    }

    /**
     * الشاشة الرئيسية للإعدادات: ٦ مجموعات نظيفة فقط، في كل واحدة أهم ٤–٥ إعدادات بالترتيب ده.
     * كل باقي الإعدادات (الأقسام الـ ١٢ بتاعة المحترفين) ورا زرار «إعدادات متقدمة».
     * أول مجموعة الأذكار/الجزيرة بتبدأ بخيار مكان عرض الأذكار (zWhere) الصريح.
     */
    public static final String[] GROUPS = {"g_clock", "g_adhkar", "g_prayer", "g_occasions", "g_screen", "g_general"};
    private static final String[][] GROUP_KEYS = {
            {"h24", "tsize", "font", "tcolor", "bgcolor"},
            {"zWhere", "zekrOn", "interval", "dur", "islandMode"},
            {"prayOn", "city", "pmethod", "pdur", "iqama"},
            {"occOn", "occEvery", "gdur", "gsize"},
            {"wifiOn", "ssOn", "ssIdle", "ssPhotos", "night"},
            {"style", "lang", "boot", "keysOn", "autoUpd"}
    };

    public static List<Setting> group(String id) {
        ArrayList<Setting> r = new ArrayList<>();
        for (int i = 0; i < GROUPS.length; i++) {
            if (!GROUPS[i].equals(id)) continue;
            for (String k : GROUP_KEYS[i]) { Setting s = BY_KEY.get(k); if (s != null && !s.hidden) r.add(s); }
        }
        return r;
    }

    public static List<Setting> all() { return Collections.unmodifiableList(ALL); }
    public static Setting get(String key) { return BY_KEY.get(key); }
    public static boolean has(String key) { return BY_KEY.containsKey(key); }
    public static Set<String> keys() { return Collections.unmodifiableSet(BY_KEY.keySet()); }

    /** الإعدادات اللي ليها صف في الشاشات (من غير المخفي)، حسب القسم. advanced=false بيرجّع السريع بس */
    /** بنود بتتعرض في أول قسمها بالترتيب ده (الساعة: الحجم واللون والخط — الشبكة: الأيقونة وحجمها ولونها) */
    private static final String[] TOP = {"tsize", "tcolor", "font", "wifiOn", "wifiSize", "wifiOk"};

    public static boolean isTop(String key) {
        for (String t : TOP) if (t.equals(key)) return true;
        return false;
    }

    public static List<Setting> inSection(String section, boolean includeAdvanced) {
        ArrayList<Setting> r = new ArrayList<>();
        for (String t : TOP) {
            Setting s = BY_KEY.get(t);
            if (s != null && s.section.equals(section) && !s.hidden && (includeAdvanced || s.level == Setting.QUICK)) r.add(s);
        }
        for (Setting s : ALL) if (s.section.equals(section) && !s.hidden && (includeAdvanced || s.level == Setting.QUICK) && !isTop(s.key)) r.add(s);
        return r;
    }

    public static int def(String key) { Setting s = BY_KEY.get(key); return s == null ? 0 : s.def; }

    /** تقصّ القيمة لحدودها (مفتاح مش معروف بيرجع زي ما هو) */
    public static int clamp(String key, int v) {
        Setting s = BY_KEY.get(key);
        return s == null ? v : s.clamp(v);
    }

    /** القيمة اللي بتتفرض في وضع «ساعة فقط»، أو null لو المفتاح مش مفروض */
    public static Integer forced(String key) { return FORCED.get(key); }

    /** المفاتيح المفروضة في «ساعة فقط» */
    public static Set<String> forcedKeys() { return Collections.unmodifiableSet(FORCED.keySet()); }

    /**
     * القيمة الفعلية: في «ساعة فقط» المفروض يكسب، وبعده تعديل الثيم المؤقت (override)، وبعده القيمة المحفوظة.
     * دالة صافية (من غير أندرويد) عشان تتختبر.
     */
    public static int resolve(String key, int stored, Integer override, boolean clockOnly) {
        return resolve(key, stored, override, clockOnly, false);
    }

    /** safe = الوضع الآمن: بيصفّر الزخارف التقيلة بس (SAFE_ZERO)، مش الأذان ولا المناسبات */
    public static int resolve(String key, int stored, Integer override, boolean clockOnly, boolean safe) {
        return resolve(key, stored, override, clockOnly, safe, 0);
    }

    public static int resolve(String key, int stored, Integer override, boolean clockOnly, boolean safe, int style) {
        if (style != 0 && !clockOnly) for (String k : STYLE_ZERO) if (k.equals(key)) return 0;
        if (safe && !clockOnly && SAFE.containsKey(key)) return SAFE.get(key);
        if (clockOnly) { Integer f = FORCED.get(key); if (f != null) return f; }
        return clamp(key, override != null ? override : stored);
    }
}
