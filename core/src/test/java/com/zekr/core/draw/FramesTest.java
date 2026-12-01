package com.zekr.core.draw;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.zekr.core.time.Occasion;

import org.junit.Test;

public class FramesTest {
    private static Occasion occ(String name, String msg, int type, int month) {
        Occasion o = new Occasion();
        o.name = name; o.msg = msg; o.type = type; o.month = month;
        return o;
    }

    @Test public void autoFromWords() {
        assertEquals(Frames.RAMADAN, Frames.auto(occ("رمضان كريم", "", 0, 0)));
        assertEquals(Frames.EID, Frames.auto(occ("عيد الفطر", "", 0, 0)));
        assertEquals(Frames.JOY, Frames.auto(occ("عيد ميلاد", "", 0, 0)));
        assertEquals(Frames.JUMA, Frames.auto(occ("الجمعة", "", 0, 0)));
        assertEquals(Frames.ROYAL, Frames.auto(occ("شيء", "", 0, 0)));
    }

    @Test public void autoFromHijriMonth() {
        assertEquals(Frames.RAMADAN, Frames.auto(occ("x", "", 1, 8)));
        assertEquals(Frames.EID, Frames.auto(occ("x", "", 1, 9)));
        assertEquals(Frames.CLASSIC, Frames.auto(occ("x", "", 1, 0)));
    }

    @Test public void resolveGreeting() {
        // عام ٠ = بدون ، ١ = تلقائي ، ٢.. = الإطارات ١..
        assertEquals(Frames.NONE, Frames.resolveGreeting(0, 0, "a", "b", 0, 0));
        assertEquals(Frames.RAMADAN, Frames.resolveGreeting(1, 0, "رمضان", "", 0, 0));
        assertEquals(Frames.JUMA, Frames.resolveGreeting(4, 0, "a", "b", 0, 0));
        // إطار المناسبة يتغلب على العام: v=3 → code 2 → إطار ١
        assertEquals(Frames.RAMADAN, Frames.resolveGreeting(0, 3, "a", "b", 0, 0));
    }

    @Test public void everyPresetHasValues() {
        for (int p = 0; p <= Frames.NIGHT; p++) {
            assertTrue(Frames.marginDp(p) > 0);
            assertEquals(3, Frames.contentDp(p).length);
            Frames.defaultAccent(p);
            Frames.defaultShape(p);
        }
    }

    @Test public void palette() {
        assertEquals(20, Palette.COLORS.length);
        assertEquals(Palette.COLORS[0], Palette.at(-5));
        assertEquals(Palette.COLORS[19], Palette.at(99));
    }
}
