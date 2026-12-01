package com.zekr.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VersionsTest {
    @Test public void newerIsBigger() {
        assertTrue(Versions.compare("7.0.0", "6.7.0") > 0);
        assertTrue(Versions.compare("6.7.0", "6.10.0") < 0);
        assertTrue(Versions.compare("6.7.1", "6.7.0") > 0);
    }
    @Test public void equalAndPadding() {
        assertEquals(0, Versions.compare("7.0", "7.0.0"));
        assertEquals(0, Versions.compare("7.0.0-dev1", "7.0.0"));
    }
    @Test public void badInputDoesNotCrash() {
        assertEquals(0, Versions.compare(null, ""));
        assertTrue(Versions.compare("abc", "1.0") < 0);
    }
}
