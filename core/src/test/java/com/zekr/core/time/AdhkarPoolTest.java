package com.zekr.core.time;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class AdhkarPoolTest {
    static List<AdhkarItem> items() {
        return new ArrayList<>(Arrays.asList(
                new AdhkarItem("g1", true, 0), new AdhkarItem("g2", true, 0), new AdhkarItem("g-off", false, 0),
                new AdhkarItem("m1", true, 1), new AdhkarItem("e1", true, 2), new AdhkarItem("f1", true, 3)));
    }

    static long[] times() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT+02:00"));
        c.clear();
        c.set(2026, 0, 15, 15, 0, 0);
        return PrayerTimes.compute(0, 0, 0, c);
    }

    @Test public void morningBetweenFajrAndDhuhr() {
        long[] t = times();
        List<String> p = AdhkarPool.pool(items(), true, false, t, t[PrayerTimes.FAJR] + 60000, Calendar.MONDAY);
        assertEquals(Arrays.asList("m1"), p);
    }

    @Test public void eveningBetweenAsrAndIsha() {
        long[] t = times();
        List<String> p = AdhkarPool.pool(items(), true, false, t, t[PrayerTimes.ASR] + 60000, Calendar.MONDAY);
        assertEquals(Arrays.asList("e1"), p);
    }

    @Test public void middayAndNightAreGeneral() {
        long[] t = times();
        assertEquals(Arrays.asList("g1", "g2"), AdhkarPool.pool(items(), true, false, t, t[PrayerTimes.DHUHR] + 60000, Calendar.MONDAY));
        assertEquals(Arrays.asList("g1", "g2"), AdhkarPool.pool(items(), true, false, t, t[PrayerTimes.ISHA] + 60000, Calendar.MONDAY));
    }

    @Test public void autoOffOrNoTimesIsGeneral() {
        long[] t = times();
        assertEquals(Arrays.asList("g1", "g2"), AdhkarPool.pool(items(), false, false, t, t[PrayerTimes.FAJR] + 60000, Calendar.MONDAY));
        assertEquals(Arrays.asList("g1", "g2"), AdhkarPool.pool(items(), true, true, null, 0, Calendar.FRIDAY));
    }

    @Test public void fridayAddsFridayItemsUntilMaghrib() {
        long[] t = times();
        List<String> morning = AdhkarPool.pool(items(), true, true, t, t[PrayerTimes.FAJR] + 60000, Calendar.FRIDAY);
        assertTrue(morning.contains("m1") && morning.contains("f1"));
        List<String> night = AdhkarPool.pool(items(), true, true, t, t[PrayerTimes.MAGHRIB] + 60000, Calendar.FRIDAY);
        assertFalse(night.contains("f1"));
        List<String> notFriday = AdhkarPool.pool(items(), true, true, t, t[PrayerTimes.FAJR] + 60000, Calendar.THURSDAY);
        assertFalse(notFriday.contains("f1"));
    }

    @Test public void emptyKindFallsBackToGeneral() {
        long[] t = times();
        List<AdhkarItem> l = items();
        l.get(3).on = false;   // أطفينا ذكر الصباح الوحيد
        assertEquals(Arrays.asList("g1", "g2"), AdhkarPool.pool(l, true, false, t, t[PrayerTimes.FAJR] + 60000, Calendar.MONDAY));
    }

    @Test public void disabledItemsAreSkipped() {
        long[] t = times();
        assertFalse(AdhkarPool.pool(items(), false, false, t, 0, Calendar.MONDAY).contains("g-off"));
    }
}
