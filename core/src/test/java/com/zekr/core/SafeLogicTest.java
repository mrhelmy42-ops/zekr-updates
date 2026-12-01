package com.zekr.core;

import static org.junit.Assert.*;
import org.junit.Test;

public class SafeLogicTest {
    @Test public void threeCrashesIn30sTrip() {
        String l = SafeLogic.addCrash(SafeLogic.addCrash("", 1000), 10000);
        assertFalse(SafeLogic.trips(l));
        assertTrue(SafeLogic.trips(SafeLogic.addCrash(l, 20000)));
    }
    @Test public void spreadCrashesDoNotTrip() {
        String m = SafeLogic.addCrash(SafeLogic.addCrash(SafeLogic.addCrash("", 0), 20000), 40000);
        assertFalse(SafeLogic.trips(m));
        assertEquals(2, SafeLogic.count(m));
    }
    @Test public void staleSafeModeClearsAtStart() {
        String loop = SafeLogic.addCrash(SafeLogic.addCrash(SafeLogic.addCrash("", 1000), 5000), 9000);
        assertTrue(SafeLogic.trips(loop));
        assertFalse(SafeLogic.staleAtStart(loop, 15000));   // حلقة أعطال شغّالة: يفضل
        assertTrue(SafeLogic.staleAtStart(loop, 120000));   // بعد وقت/إقلاع: يتشال
        assertTrue(SafeLogic.staleAtStart("", 5));
    }
    @Test public void graceBlocksOnlyWithinWindow() {
        long now = 1000000L;
        assertTrue(SafeLogic.inGrace(now + SafeLogic.GRACE_MS, now));
        assertFalse(SafeLogic.inGrace(now - 1, now));
        assertFalse(SafeLogic.inGrace(0, now));
        assertEquals(9000, SafeLogic.lastCrash("1000,9000,5000"));
    }
}
