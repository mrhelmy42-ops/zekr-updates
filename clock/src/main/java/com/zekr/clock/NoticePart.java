package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.Safe;
import com.zekr.core.Updater;
import com.zekr.core.draw.TvPreview;

/** إشعارات على الشاشة: «الوضع الآمن شغّال» (مرة)، و«في تحديث جديد» (مرة لكل نسخة) + فحص أول ما الخدمة تشتغل (لو آخر فحص أقدم من ١٠ دقايق) ثم كل 12 ساعة */
final class NoticePart implements Part {
    private final Context c;
    private final ClockSource src;
    private final PopupPart popup;
    private long nextAt = 0;
    private boolean safeShown = false, checking = false, first = true;

    NoticePart(Context c, ClockSource src, PopupPart popup) {
        this.c = c;
        this.src = src;
        this.popup = popup;
    }

    @Override public boolean start() {
        nextAt = System.currentTimeMillis() + 15000L; // نسيب الإقلاع يهدا ثم نفحص فورًا لو مفيش نتيجة حديثة
        return true;
    }

    private void show(String text) {
        src.adhanName = "";
        src.msgText = text;
        popup.show(TvPreview.PRAYER, null, 12000L);
    }

    @Override public void tick(long now) {
        if (now < nextAt) return;
        nextAt = now + 20000L;
        if (popup.isShowing()) return;
        if (Safe.on(c) && !safeShown) {
            safeShown = true;
            show(c.getString(R.string.notice_safe));
            return;
        }
        if (Prefs.b(c, "autoUpd") && !checking && Updater.due(c, first ? 10 * 60000L : 12L * 3600000L)) {
            first = false;
            checking = true;
            Updater.check(c, r -> checking = false);
        }
        String av = Updater.availName(c);
        if (av != null && Prefs.b(c, "updNote")) {
            android.content.SharedPreferences sp = c.getSharedPreferences("upd", Context.MODE_PRIVATE);
            if (!av.equals(sp.getString("notedName", ""))) {
                sp.edit().putString("notedName", av).apply();
                show(c.getString(R.string.notice_update, av));
            }
        }
    }

    @Override public void stop() {}
}
