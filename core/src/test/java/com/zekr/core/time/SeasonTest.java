package com.zekr.core.time;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import org.junit.Test;

public class SeasonTest {
    @Test public void autoSeasons() {
        assertEquals(Season.RAMADAN, Season.kind(1, 8, 15, Calendar.MONDAY));
        assertEquals(Season.FITR, Season.kind(1, 9, 2, Calendar.MONDAY));
        assertEquals(Season.NONE, Season.kind(1, 9, 4, Calendar.MONDAY));
        assertEquals(Season.ADHA, Season.kind(1, 11, 9, Calendar.MONDAY));
        assertEquals(Season.ADHA, Season.kind(1, 11, 13, Calendar.MONDAY));
        assertEquals(Season.NONE, Season.kind(1, 11, 14, Calendar.MONDAY));
        assertEquals(Season.MAWLID, Season.kind(1, 2, 12, Calendar.MONDAY));
        assertEquals(Season.MAWLID, Season.kind(1, 0, 1, Calendar.MONDAY));
        assertEquals(Season.JUMUA, Season.kind(1, 4, 5, Calendar.FRIDAY));
        assertEquals(Season.NONE, Season.kind(1, 4, 5, Calendar.SATURDAY));
    }

    @Test public void majorOccasionBeatsFriday() {
        assertEquals(Season.RAMADAN, Season.kind(1, 8, 5, Calendar.FRIDAY));
        assertEquals(Season.ADHA, Season.kind(1, 11, 10, Calendar.FRIDAY));
    }

    @Test public void manualAndOff() {
        assertEquals(Season.NONE, Season.kind(0, 8, 5, Calendar.FRIDAY));
        assertEquals(Season.RAMADAN, Season.kind(2, 4, 5, Calendar.MONDAY));
        assertEquals(Season.JUMUA, Season.kind(6, 4, 5, Calendar.MONDAY));
    }
}
