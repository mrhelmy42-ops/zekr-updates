package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.R;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.PrayerTimes;

import java.util.Calendar;

/** الأذان: لما يدخل وقت صلاة (خلال ٥ دقايق منها) بتظهر رسالة «حان الآن موعد أذان…» مرة واحدة */
final class AdhanPart implements Part {
    static final int[] PDUR = {30, 60, 120, 180, 300};
    private final Context c;
    private final ClockSource src;
    private final PopupPart popup;
    private String last;

    AdhanPart(Context c, ClockSource src, PopupPart popup) {
        this.c = c;
        this.src = src;
        this.popup = popup;
        last = Prefs.sp(c).getString("lastPray", "");
    }

    @Override public boolean start() { return true; }

    private String nameOf(int i) {
        String[] names = c.getResources().getStringArray(R.array.prayer_names6);
        return names[new int[]{0, 2, 3, 4, 5}[i]];
    }

    /** تجربة يدوية (من الشاشة الرئيسية) */
    void test() {
        src.msgText = "";
        src.adhanName = nameOf(1);
        popup.show(TvPreview.PRAYER, null, PDUR[Prefs.g(c, "pdur")] * 1000L);
        IslandPart.post(IslandPart.P_PRAYER, IslandView.ICON_MOSQUE, c.getString(com.zekr.clock.R.string.island_prayer, nameOf(1)), PDUR[Prefs.g(c, "pdur")] * 1000L);
    }

    private long noteAt = 0;

    /**
     * فحص مرن: أي وقت من لحظة دخول الصلاة لحد ٥ دقايق بعدها (يغطّي ثانية فايتة أو إقلاع متأخر)، ومرة واحدة لكل صلاة (lastPray).
     * الأذان بيقاطع أي نافذة ظاهرة (رسالة/تهنئة) علشان ما يتأجلش، وبيتحدّث الجزيرة العائمة كمان.
     */
    @Override public void tick(long now) {
        long[] pt = src.times(now);
        if (pt == null) return;
        if (!Prefs.b(c, "prayOn")) {
            if (now - noteAt > 600000L) { noteAt = now; com.zekr.core.Boot.note(c, "adhan skipped: prayOn off"); }
            return;
        }
        for (int i = 0; i < 5; i++) {
            if (now >= pt[i] && now < pt[i] + 5 * 60000L) {
                Calendar cc = Calendar.getInstance();
                String k = cc.get(Calendar.YEAR) + "-" + cc.get(Calendar.DAY_OF_YEAR) + "#" + i;
                if (k.equals(last)) return;
                try {
                    src.msgText = "";
                    src.adhanName = nameOf(i);
                    long dur = PDUR[Prefs.g(c, "pdur")] * 1000L;
                    popup.show(TvPreview.PRAYER, null, dur);
                    IslandPart.post(IslandPart.P_PRAYER, IslandView.ICON_MOSQUE, c.getString(com.zekr.clock.R.string.island_prayer, nameOf(i)), dur);
                    last = k;
                    Prefs.sp(c).edit().putString("lastPray", k).apply();
                    com.zekr.core.Boot.note(c, "adhan " + i + " shown at " + now + " (late " + (now - pt[i]) / 1000 + "s)");
                } catch (Throwable t) {
                    // ما نسجّلش الصلاة كمتعرضة: نحاول تاني في الدورة الجاية
                    com.zekr.core.Boot.note(c, "adhan show failed: " + t);
                }
                return;
            }
        }
    }

    @Override public void stop() {}
}
