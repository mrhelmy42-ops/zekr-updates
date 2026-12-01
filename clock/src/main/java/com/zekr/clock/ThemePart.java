package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.schema.AutoTheme;
import com.zekr.core.time.Hijri;
import com.zekr.core.time.IcuHijri;

import java.util.Map;
import java.util.TreeMap;

/** الثيمات التلقائية: رمضان/العيد (حسب الهجري) وألوان حسب وقت اليوم. بتحط «تغطيات» مؤقتة فوق إعداداتك كل ٣٠ ثانية */
final class ThemePart implements Part {
    private final Context c;
    private final ClockSource src;
    private final ClockPart clock;
    private final IcuHijri cv = new IcuHijri();
    private long nextAt = 0;
    private String sig = "";

    ThemePart(Context c, ClockSource src, ClockPart clock) {
        this.c = c;
        this.src = src;
        this.clock = clock;
    }

    @Override public boolean start() { return true; }

    @Override public void tick(long now) {
        if (now < nextAt) return;
        nextAt = now + 30000L;
        int[] hj = Hijri.of(cv, now, Prefs.raw(c, "hijriAdj"));
        Map<String, Integer> m = AutoTheme.compute(now, src.times(now), hj[1], hj[2],
                Prefs.raw(c, "dayTheme") != 0, Prefs.raw(c, "seasonOn") != 0,
                Prefs.raw(c, "seasonTest"), Prefs.raw(c, "fanim"));
        String s = new TreeMap<>(m).toString();
        if (s.equals(sig)) return;
        sig = s;
        Prefs.setOverrides(m);
        clock.reapply();
    }

    @Override public void stop() {
        Prefs.setOverrides(new java.util.HashMap<String, Integer>());
    }
}
