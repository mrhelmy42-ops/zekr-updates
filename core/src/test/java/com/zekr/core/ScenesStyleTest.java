package com.zekr.core;

import static org.junit.Assert.*;
import org.junit.Test;

import com.zekr.core.schema.Schema;

public class ScenesStyleTest {
    @Test public void sceneKeysExistAndValuesAreInRange() {
        for (String id : Scenes.IDS) {
            String[][] s = Scenes.of(id);
            assertNotNull(id, s);
            for (String[] kv : s) {
                assertTrue(id + " " + kv[0], Schema.has(kv[0]));
                int v = Integer.parseInt(kv[1]);
                assertEquals(id + " " + kv[0], v, Schema.clamp(kv[0], v));
            }
        }
        assertNull(Scenes.of("nope"));
    }

    @Test public void nonIslamicStylesHidePrayerAndHijri() {
        for (String k : new String[]{"prayOn", "infoHijri", "infoNext", "infoRam"}) {
            assertEquals(0, Schema.resolve(k, 1, null, false, false, 1));
            assertEquals(0, Schema.resolve(k, 1, null, false, false, 2));
            assertEquals(1, Schema.resolve("prayOn", 1, null, false, false, 0));
        }
        assertEquals(1, Schema.resolve("zekrOn", 1, null, false, false, 1));
    }

    @Test public void safeModeNeverTouchesPopupsAndKeys() {
        for (String k : new String[]{"prayOn", "occOn", "zekrOn", "islandMode", "keysOn"})
            assertEquals(k, 1, Schema.resolve(k, 1, null, false, true, 0));
    }
}
