package com.zekr.core.time;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.util.TimeZone;

public class HijriTest {
    static final String ZONE = "+02:00";
    static final TimeZone TZ = TimeZone.getTimeZone("GMT+02:00");
    static final long H = 3600000L;

    /** تحويل أم القرى بمكتبة JDK (للاختبار بس؛ على أندرويد بنستعمل ICU) */
    static final Hijri.Converter CV = new Hijri.Converter() {
        final ZoneId z = ZoneId.of(ZONE);
        @Override public int[] of(long ms) {
            HijrahDate h = HijrahDate.from(Instant.ofEpochMilli(ms).atZone(z).toLocalDate());
            return new int[]{h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR) - 1, h.get(ChronoField.DAY_OF_MONTH)};
        }
        @Override public long toMillis(int y, int m, int d) {
            return LocalDate.from(HijrahDate.of(y, m + 1, d)).atStartOfDay(z).toInstant().toEpochMilli();
        }
    };

    @Test public void eventOnTheDayIsZeroDays() {
        long ms = CV.toMillis(1448, 8, 1) + 10 * H;
        Hijri.Next n = Hijri.next(CV, ms, 0, TZ);
        assertNotNull(n);
        assertEquals(0, n.event);   // رمضان
        assertEquals(0, n.days);
    }

    @Test public void dayBeforeIsOneDayAndCountsDown() {
        long ms = CV.toMillis(1448, 8, 1) - Hijri.DAY + 10 * H;
        Hijri.Next n = Hijri.next(CV, ms, 0, TZ);
        assertEquals(0, n.event);
        assertEquals(1, n.days);
        Hijri.Next n30 = Hijri.next(CV, CV.toMillis(1448, 8, 1) - 30 * Hijri.DAY + 10 * H, 0, TZ);
        assertEquals(30, n30.days);
    }

    @Test public void eidAlAdhaIsDay10OfDhulHijjah() {
        Hijri.Next n = Hijri.next(CV, CV.toMillis(1448, 11, 10) + 9 * H, 0, TZ);
        assertEquals(3, n.event);
        assertEquals(0, n.days);
    }

    @Test public void noEventWithin60DaysGivesNull() {
        // 3 محرم: أقرب مناسبة المولد (12 ربيع الأول) بعد حوالي 68 يوم
        assertNull(Hijri.next(CV, CV.toMillis(1448, 0, 3) + 10 * H, 0, TZ));
    }

    @Test public void adjustmentShiftsTheHijriDate() {
        long ms = CV.toMillis(1448, 8, 1) - Hijri.DAY + 10 * H;
        int[] plain = Hijri.of(CV, ms, 0), adj = Hijri.of(CV, ms, 1);
        assertEquals(8, adj[1]); assertEquals(1, adj[2]);
        assertEquals(7, plain[1]);
        // مع تعديل +1 يوم، يوم قبل رمضان بيعتبر رمضان النهارده
        Hijri.Next n = Hijri.next(CV, ms, 1, TZ);
        assertEquals(0, n.event);
        assertEquals(0, n.days);
    }

    @Test public void yearRollsOverToNextYearEvents() {
        // آخر يوم في السنة: أقرب مناسبة رأس السنة الجاية
        long ms = CV.toMillis(1448, 11, 28) + 10 * H;
        Hijri.Next n = Hijri.next(CV, ms, 0, TZ);
        assertNotNull(n);
        assertEquals(4, n.event);
    }

    @Test public void eventsTablesHaveSameLength() {
        assertEquals(Hijri.EVENTS, Hijri.EV_M.length);
        assertEquals(Hijri.EVENTS, Hijri.EV_D.length);
    }
}
