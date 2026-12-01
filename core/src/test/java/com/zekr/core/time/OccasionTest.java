package com.zekr.core.time;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;

public class OccasionTest {
    @Test public void gregorianMatchesByMonthAndDay() {
        Occasion o = new Occasion();
        o.type = 0; o.month = 2; o.day = 14;   // 14 مارس
        Calendar c = Calendar.getInstance();
        c.clear(); c.set(2026, Calendar.MARCH, 14);
        assertTrue(o.matches(c, new int[]{1447, 0, 1}));
        c.set(2026, Calendar.MARCH, 15);
        assertFalse(o.matches(c, new int[]{1447, 0, 1}));
    }

    @Test public void hijriMatchesByMonthAndDay() {
        Occasion o = new Occasion();
        o.type = 1; o.month = 8; o.day = 27;
        Calendar c = Calendar.getInstance();
        assertTrue(o.matches(c, new int[]{1448, 8, 27}));
        assertTrue(o.matches(c, new int[]{1449, 8, 27}));   // أي سنة
        assertFalse(o.matches(c, new int[]{1448, 8, 26}));
        assertFalse(o.matches(c, new int[]{1448, 7, 27}));
    }
}
