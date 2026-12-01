package com.zekr.core.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.zekr.core.schema.Schema;

import java.util.TreeMap;

import org.junit.Test;

public class NetTest {
    @Test public void schemaJsonHasEverySetting() {
        TreeMap<String, Integer> v = new TreeMap<>();
        v.put("x", 5);
        String j = SchemaJson.schema("7.0.0", v);
        assertTrue(j.startsWith("{\"v\":1,"));
        int n = j.split("\"k\":", -1).length - 1;
        assertEquals(Schema.all().size(), n);
        assertTrue(j.contains("\"values\":{\"x\":5}"));
    }

    @Test public void escapes() {
        assertEquals("\"a\\\"b\\\\c\"", SchemaJson.esc("a\"b\\c"));
    }

    @Test public void pinLocksAfterFiveFails() {
        PinGuard g = new PinGuard("1234");
        assertTrue(g.check("1234", 0));
        for (int i = 0; i < 5; i++) assertFalse(g.check("0000", 10));
        assertFalse(g.check("1234", 20));
        assertTrue(g.locked(20));
        assertTrue(g.check("1234", 61000));
    }

    @Test public void pinAcceptsArabicDigits() {
        assertEquals("9570", PinGuard.normalize("\u0669\u0665\u0667\u0660"));
        assertEquals("1234", PinGuard.normalize(" 1\u0662\u06F3 4"));
        PinGuard g = new PinGuard("9570");
        assertTrue(g.check("\u0669\u0665\u0667\u0660", 0));
    }

    @Test public void qrSizes() {
        assertEquals(21, Qr.encode("hi").length);
        boolean[][] m = Qr.encode("zekr://pair?h=192.168.1.6:8765&p=1234");
        assertEquals(29, m.length); // نسخة 3
        assertTrue(m[0][0] && m[0][6] && !m[1][1]);
        assertEquals(null, Qr.encode(new String(new char[400]).replace('\0', 'x')));
    }
}
