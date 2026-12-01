package com.zekr.core.schema;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Map;

import org.junit.Test;

public class AutoThemeTest {
    private static final long H = 3600000L;
    private static final long[] PT = {5 * H, 12 * H, 15 * H, 18 * H, 19 * H + H / 2};

    @Test public void seasonFromHijri() {
        assertEquals(AutoTheme.RAMADAN, AutoTheme.season(0, 8, 15));
        assertEquals(AutoTheme.EID, AutoTheme.season(0, 9, 2));
        assertEquals(AutoTheme.NONE, AutoTheme.season(0, 9, 4));
        assertEquals(AutoTheme.EID, AutoTheme.season(0, 11, 10));
        assertEquals(AutoTheme.NONE, AutoTheme.season(0, 11, 14));
        assertEquals(AutoTheme.RAMADAN, AutoTheme.season(1, 3, 3));
        assertEquals(AutoTheme.EID, AutoTheme.season(2, 3, 3));
    }

    @Test public void offByDefault() {
        assertTrue(AutoTheme.compute(10 * H, PT, 8, 5, false, false, 0, 0).isEmpty());
    }

    @Test public void dayThemePeriods() {
        Map<String, Integer> night = AutoTheme.compute(2 * H, PT, 1, 1, true, false, 0, 0);
        assertEquals(15, (int) night.get("bgcolor"));
        Map<String, Integer> morning = AutoTheme.compute(8 * H, PT, 1, 1, true, false, 0, 0);
        assertEquals(13, (int) morning.get("bgcolor"));
        Map<String, Integer> dusk = AutoTheme.compute(18 * H + 1, PT, 1, 1, true, false, 0, 0);
        assertEquals(14, (int) dusk.get("bgcolor"));
        Map<String, Integer> late = AutoTheme.compute(21 * H, PT, 1, 1, true, false, 0, 0);
        assertEquals(15, (int) late.get("bgcolor"));
    }

    @Test public void ramadanOverridesDayTheme() {
        Map<String, Integer> m = AutoTheme.compute(8 * H, PT, 8, 5, true, true, 0, 0);
        assertEquals(1, (int) m.get("pframe"));
        assertEquals(15, (int) m.get("bgcolor"));
        assertEquals(16, (int) m.get("tcolor"));
        assertEquals(1, (int) m.get("fanim"));
        assertFalse(m.containsKey("nothing"));
    }

    @Test public void eid() {
        Map<String, Integer> m = AutoTheme.compute(8 * H, PT, 9, 1, false, true, 0, 0);
        assertEquals(2, (int) m.get("pframe"));
        assertEquals(9, (int) m.get("pShape"));
    }
}
