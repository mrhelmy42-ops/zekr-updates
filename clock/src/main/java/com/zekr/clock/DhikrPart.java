package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.time.AdhkarStore;

import java.util.List;
import java.util.Random;

/** الأذكار: كل فترة بيظهر ذكر مكان الساعة (أو في الشريط المنفصل) لمدة وبعدين يرجع للساعة */
final class DhikrPart implements Part {
    static final int[] INTERVALS = {10, 15, 30, 60, 120, 300};
    static final int[] DURATIONS = {4, 6, 8, 12};
    private final Context c;
    private final ClockSource src;
    private final ClockPart clock;
    private final Random rnd = new Random();
    private boolean showing = false, onClock = false;
    private long nextAt, hideAt;
    private int idx = 0;
    /** تجربة يدوية: بتشتغل حتى لو «ساعة فقط» أو الأذكار مقفولة */
    private boolean testing = false;

    DhikrPart(Context c, ClockSource src, ClockPart clock) {
        this.c = c;
        this.src = src;
        this.clock = clock;
    }

    @Override public boolean start() {
        nextAt = System.currentTimeMillis() + INTERVALS[Prefs.g(c, "interval")] * 1000L;
        return true;
    }

    /** تجربة يدوية: يظهر ذكر فورًا */
    void test() {
        testing = true;
        show(System.currentTimeMillis());
    }

    private boolean show(long now) {
        List<String> a = AdhkarStore.pool(c, src.times(now), now);
        if (a.isEmpty()) return false;
        src.dhikrText = Prefs.b(c, "rnd") ? a.get(rnd.nextInt(a.size())) : a.get((idx++) % a.size());
        // مكان العرض: ٠ الجزيرة فقط، ١ بجانب الساعة فقط، ٢ دائري حول الساعة، ٣ الاتنين (الجزيرة + جنب الساعة)، ٤ إيقاف
        // «الجزيرة فقط» بتخفي أذكار الساعة تمامًا (حتى لو الجزيرة مقفولة). التجربة اليدوية بس بتظهر على الساعة لو مفيش مكان تاني.
        int where = Prefs.g(c, "zWhere");
        boolean island = (where == 0 || where == 3) && IslandPart.active(c);
        onClock = where == 1 || where == 2 || where == 3 || (testing && (where == 4 || (where == 0 && !island)));
        if (onClock) clock.setDhikr(true);
        if (island) IslandPart.post(IslandPart.P_DHIKR, IslandView.ICON_BEADS, src.dhikrText, DURATIONS[Prefs.g(c, "dur")] * 1000L);
        showing = true;
        hideAt = now + DURATIONS[Prefs.g(c, "dur")] * 1000L;
        return true;
    }

    private void hide() {
        showing = false;
        if (onClock) clock.setDhikr(false);
        onClock = false;
    }

    @Override public void tick(long now) {
        if (testing) {
            if (showing && now >= hideAt) { hide(); testing = false; }
            else if (!showing) testing = false;
            return;
        }
        if (!Prefs.b(c, "zekrOn") || Prefs.g(c, "zWhere") == 4) {
            if (showing) hide();
            return;
        }
        int gap = INTERVALS[Prefs.g(c, "interval")] * 1000;
        if (!showing && now >= nextAt) {
            if (!show(now)) nextAt = now + gap;
        } else if (showing && now >= hideAt) {
            hide();
            nextAt = now + gap;
        }
    }

    @Override public void stop() {
        if (showing) hide();
    }
}
