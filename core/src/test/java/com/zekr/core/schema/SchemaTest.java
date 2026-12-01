package com.zekr.core.schema;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;

import javax.xml.parsers.DocumentBuilderFactory;

public class SchemaTest {
    /** كل مفاتيح الساعة القديمة (6.7.0): لازم تفضل موجودة عشان النسخ الاحتياطية القديمة تشتغل */
    static final String[] NEW_KEYS = {"lang", "face", "faceRing", "clockFrame", "cresW", "cresH", "cresRot", "islandMode", "islandPos", "islandSize", "neonLevel", "islandW", "islandH", "islandFrame", "islandBg", "islandBgColor", "seasonTint", "cuR", "cuG", "cuB", "zWhere", "zFrame", "ssPhotoFit", "ssClock", "ssOnline", "ssPause", "cresOn", "cresColor", "cresColor2", "cresGlow", "cresThick", "cresSize", "style", "flip", "pingOn"};
    static final String[] OLD_KEYS = {
            "a1",
            "a2",
            "a3",
            "a4",
            "anim",
            "arDigits",
            "autoAz",
            "autoHide",
            "autoUpd",
            "bgalpha",
            "bgcolor",
            "bgcolor2",
            "boot",
            "city",
            "dayTheme",
            "dur",
            "enabled",
            "fanim",
            "fcolor",
            "fglow",
            "font",
            "friday",
            "gShape",
            "gShapeSize",
            "gbgalpha",
            "gbgcolor",
            "gdir",
            "gdur",
            "gframe",
            "grad",
            "gsize",
            "gtcolor",
            "gtsize",
            "gx",
            "gy",
            "h",
            "h24",
            "hSize",
            "hideFor",
            "hijriAdj",
            "infoGreg",
            "infoHijri",
            "infoNext",
            "infoOcc",
            "infoRam",
            "infoSec",
            "infoWeather",
            "interval",
            "iqama",
            "k1",
            "k2",
            "k3",
            "k4",
            "keyN",
            "keyWin",
            "keysOn",
            "ledClock",
            "ledColor",
            "ledColor2",
            "ledGreet",
            "ledLen",
            "ledMode",
            "ledPrayer",
            "ledSpeed",
            "ledStrip",
            "ledThick",
            "mSize",
            "neonBox",
            "neonColor",
            "neonTxt",
            "night",
            "nightLvl",
            "occEvery",
            "occOn",
            "only",
            "pImg",
            "pShape",
            "pShapeSide",
            "pShapeSize",
            "padj",
            "pbgalpha",
            "pbgcolor",
            "pdur",
            "perf",
            "pframe",
            "pmethod",
            "prayOn",
            "psize",
            "ptcolor",
            "pulse",
            "px",
            "pxShift",
            "pxShiftAmt",
            "py",
            "rcOn",
            "ringColor",
            "ringOn",
            "ringThick",
            "rnd",
            "round",
            "sSize",
            "seasonOn",
            "seasonTest",
            "secs",
            "showDate",
            "showMonth",
            "simple",
            "simpleDate",
            "simpleLed",
            "ssAlpha",
            "ssDhikr",
            "ssIdle",
            "ssOn",
            "ssPhotoClock",
            "ssPhotoDim",
            "ssPhotoFx",
            "ssPhotoRnd",
            "ssPhotoSec",
            "ssPhotos",
            "tcolor",
            "theme",
            "tsize",
            "updNote",
            "w",
            "wifiBad",
            "wifiEye",
            "wifiName",
            "wifiNameSide",
            "wifiNameSize",
            "wifiOk",
            "wifiOn",
            "wifiPulse",
            "wifiSide",
            "wifiSize",
            "wifiStyle",
            "wifiX",
            "wifiY",
            "x",
            "y",
            "zGap",
            "zMode",
            "zSide",
            "zSize",
            "zStay",
            "zW",
            "zdx",
            "zdy",
            "zekrOn",
            "zfAnim",
            "zfh",
            "zfw",
            "zfx",
            "zfy",
            "zhPct"};

    private static HashMap<String, String> strings(String dir) throws Exception {
        File f = new File("src/main/res/" + dir + "/settings.xml");
        Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f);
        NodeList n = d.getElementsByTagName("string");
        HashMap<String, String> m = new HashMap<>();
        for (int i = 0; i < n.getLength(); i++)
            m.put(n.item(i).getAttributes().getNamedItem("name").getNodeValue(), n.item(i).getTextContent());
        return m;
    }

    @Test public void allOldKeysStillExist() {
        for (String k : OLD_KEYS) assertTrue("missing " + k, Schema.has(k));
        // مفاتيح اتضافت في 7.0 (مش في القديم): اللغة
        for (String k : NEW_KEYS) assertTrue("missing " + k, Schema.has(k));
        assertEquals(OLD_KEYS.length + NEW_KEYS.length, Schema.all().size());
    }

    @Test public void defaultsInsideRanges() {
        for (Setting s : Schema.all()) {
            assertTrue(s.key + " default", s.def >= s.min && s.def <= s.max);
            assertTrue(s.key + " ui", s.uiMin >= s.min && s.uiMax <= s.max || s.type != Setting.INT);
            assertTrue(s.key + " step", s.step >= 1);
        }
    }

    @Test public void choiceRangesMatchLists() {
        for (Setting s : Schema.all()) {
            if (s.type != Setting.CHOICE && s.type != Setting.COLOR) continue;
            assertNotNull(s.key + " list", s.list);
            int n = Lists.size(s.list);
            assertTrue(s.key + " list exists " + s.list, n != -2);
            if (n > 0) { assertEquals(s.key, 0, s.min); assertEquals(s.key, n - 1, s.max); }
        }
    }

    @Test public void boolsAreZeroOne() {
        for (Setting s : Schema.all()) if (s.type == Setting.BOOL) { assertEquals(0, s.min); assertEquals(1, s.max); }
    }

    @Test public void clampWorks() {
        assertEquals(300, Schema.clamp("tsize", 9999));
        assertEquals(30, Schema.clamp("tsize", -5));
        assertEquals(1, Schema.clamp("h24", 7));
        assertEquals(0, Schema.clamp("city", -3));
        assertEquals(28, Schema.clamp("city", 99));
        assertEquals(42, Schema.clamp("noSuchKey", 42));
    }

    @Test public void clockOnlyForcesValues() {
        assertEquals(0, Schema.resolve("zekrOn", 1, null, true));
        assertEquals(1, Schema.resolve("simple", 0, null, true));
        assertEquals(1, Schema.resolve("zekrOn", 1, null, false));
        // الإعدادات الحرة مش بتتفرض
        assertEquals(24, Schema.resolve("x", 24, null, true));
        assertNull(Schema.forced("tsize"));
    }

    @Test public void overrideBeatsStoredButNotClockOnly() {
        assertEquals(5, Schema.resolve("neonColor", 4, 5, false));
        assertEquals(0, Schema.resolve("neonBox", 1, 1, true));
        // التغطية بتتقصّ برضه
        assertEquals(300, Schema.resolve("tsize", 100, 5000, false));
    }

    @Test public void forcedKeysAreValid() {
        for (String k : Schema.forcedKeys()) {
            assertTrue(k, Schema.has(k));
            int v = Schema.forced(k);
            assertEquals(k, v, Schema.clamp(k, v));
        }
        assertEquals(24, Schema.forcedKeys().size());
    }

    @Test public void sectionsAreKnownAndNonEmpty() {
        HashSet<String> secs = new HashSet<>(java.util.Arrays.asList(Schema.SECTIONS));
        HashSet<String> used = new HashSet<>();
        for (Setting s : Schema.all()) { assertTrue(s.key + " section " + s.section, secs.contains(s.section)); used.add(s.section); }
        assertEquals(secs, used);
    }

    @Test public void quickIsSmallerThanAdvanced() {
        int q = Schema.all().stream().filter(s -> s.level == Setting.QUICK && !s.hidden).mapToInt(s -> 1).sum();
        int total = Schema.all().stream().filter(s -> !s.hidden).mapToInt(s -> 1).sum();
        assertTrue("quick=" + q, q >= 20 && q <= 70);
        assertTrue(q < total / 2);
        for (String sec : Schema.SECTIONS) assertTrue(sec, Schema.inSection(sec, true).size() >= Schema.inSection(sec, false).size());
    }

    @Test public void labelNamesAreUnique() {
        HashSet<String> names = new HashSet<>();
        for (Setting s : Schema.all()) assertTrue(s.key, names.add(s.labelRes()));
    }

    @Test public void arabicAndEnglishStringsMatch() throws Exception {
        HashMap<String, String> ar = strings("values"), en = strings("values-en");
        assertEquals(ar.keySet(), en.keySet());
        for (Setting s : Schema.all()) {
            assertTrue("label " + s.key, ar.containsKey(s.labelRes()));
            if (s.unit != null) assertTrue("unit " + s.unit, ar.containsKey(s.unit));
            if (s.list != null) {
                String[] names = Lists.names(s.list);
                if (names != null) for (String n : names) assertTrue("option " + n, ar.containsKey(n));
                if (Lists.unitRes(s.list) != null) assertTrue(Lists.unitRes(s.list), ar.containsKey(Lists.unitRes(s.list)));
            }
        }
        for (String sec : Schema.SECTIONS) { assertTrue(sec, ar.containsKey("sec_" + sec)); assertTrue(sec, ar.containsKey("secd_" + sec)); }
        for (String k : ar.keySet()) {
            assertFalse("empty ar " + k, ar.get(k).trim().isEmpty());
            assertFalse("empty en " + k, en.get(k).trim().isEmpty());
            // نفس عدد متغيرات الأرقام في العربي والإنجليزي
            assertEquals(k, ar.get(k).split("%1\\$d", -1).length, en.get(k).split("%1\\$d", -1).length);
        }
    }

    @Test public void numericListsAreSorted() {
        for (String id : new String[]{"infosec", "interval", "dur", "pdur", "gdur", "hidefor", "ssidle", "ssalpha"}) {
            int[] v = Lists.nums(id);
            assertNotNull(id, v);
            for (int i = 1; i < v.length; i++) assertTrue(id, v[i] > v[i - 1]);
        }
    }
}
