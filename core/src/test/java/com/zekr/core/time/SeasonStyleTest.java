package com.zekr.core.time;

import static org.junit.Assert.*;
import org.junit.Test;

import java.util.Calendar;
import java.util.GregorianCalendar;

public class SeasonStyleTest {
    private static Calendar d(int y, int m, int day) { return new GregorianCalendar(y, m, day); }

    @Test public void easterDates() {
        assertArrayEquals(new int[]{3, 20}, ChristianDates.easterOrthodox(2025));
        assertArrayEquals(new int[]{3, 12}, ChristianDates.easterOrthodox(2026));
        assertArrayEquals(new int[]{4, 2}, ChristianDates.easterOrthodox(2027));
    }

    @Test public void christianFrames() {
        assertEquals(Season.XMAS, Season.kindFor(1, 1, 0, 0, d(2026, Calendar.DECEMBER, 25)));
        assertEquals(Season.XMAS, Season.kindFor(1, 1, 0, 0, d(2027, Calendar.JANUARY, 7)));
        assertEquals(Season.EASTER, Season.kindFor(1, 1, 0, 0, d(2026, Calendar.APRIL, 12)));
        assertEquals(Season.SUN, Season.kindFor(1, 1, 0, 0, d(2026, Calendar.NOVEMBER, 29)));
        assertEquals(Season.NONE, Season.kindFor(1, 1, 0, 0, d(2026, Calendar.NOVEMBER, 30)));
        assertEquals(Season.NONE, Season.kindFor(1, 0, 0, 0, d(2026, Calendar.DECEMBER, 25)));
    }

    @Test public void generalHasNoReligiousFramesAndIslamicIsUnchanged() {
        assertEquals(Season.NONE, Season.kindFor(2, 1, 8, 1, d(2026, Calendar.DECEMBER, 25)));
        assertEquals(Season.RAMADAN, Season.kindFor(0, 1, 8, 5, d(2026, Calendar.MARCH, 1)));
    }
}
