package com.zekr.clock;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.WindowManager;

import com.zekr.core.Boot;
import com.zekr.core.Prefs;

import java.util.ArrayList;

/**
 * الجزيرة العائمة (Dynamic Island): نافذة صغيرة شفافة أعلى منتصف الشاشة بتعرض بالأولوية:
 * ٣ رسالة الريموت، ٢ إشعار الصلاة، ١ الأذكار القصيرة. الإشعار الأعلى بيقاطع الأقل (والأقل بيرجع لو لسه فاضل وقته).
 * الأوضاع: ١ كبسولة دايمة زي فتحة الكاميرا، ٢ مخفية (نقطة تظهر وقت الإشعار). بتتبع إزاحة حماية الشاشة (pixel shift) في الوضع الدايم.
 */
final class IslandPart implements Part {
    static final int P_DHIKR = 1, P_PRAYER = 2, P_MSG = 3;

    private static final class Item {
        int prio, icon;
        String text;
        long ms, until;
    }

    private static IslandPart inst;

    private final Context c;
    private final WindowManager wm;
    private IslandView v;
    private WindowManager.LayoutParams lp;
    private boolean added = false;
    private Item cur;
    private final ArrayList<Item> pending = new ArrayList<>();
    private int lastMode = -1, lastPos = -1, lastSize = -1, lastSx = 0, lastSy = 0;
    private String lastLook = "";

    IslandPart(Context c, WindowManager wm) {
        this.c = c;
        this.wm = wm;
        inst = this;
    }

    /** الجزيرة شغّالة (الوضع ≠ مقفول)؟ */
    static boolean active(Context c) { return Prefs.g(c, "islandMode") > 0; }

    /** إرسال إشعار للجزيرة من أي مكان (على الـ main thread) */
    static void post(int prio, int icon, String text, long ms) {
        if (inst != null) inst.add(prio, icon, text, ms);
    }

    private void add(int prio, int icon, String text, long ms) {
        if (!active(c) || text == null || text.trim().isEmpty()) return;
        long now = System.currentTimeMillis();
        Item it = new Item();
        it.prio = prio; it.icon = icon; it.text = text.trim(); it.ms = Math.max(2500L, ms); it.until = 0;
        if (cur != null && cur.until > now + 1500L && cur.prio < prio) {
            pending.add(cur); // المقاطَع يرجع لو لسه فاضل وقته (بعد تعويض)
            cur.ms = Math.max(2500L, cur.until - now);
            cur = null;
        }
        if (prio == P_DHIKR) { // أذكار: واحد بس في الانتظار
            for (int i = pending.size() - 1; i >= 0; i--) if (pending.get(i).prio == P_DHIKR) pending.remove(i);
            if (cur != null) { if (cur.prio == P_DHIKR) return; if (pending.size() < 3) pending.add(it); return; }
        } else if (cur != null && cur.prio >= prio) {
            pending.add(it);
            return;
        }
        pending.add(it);
        next(now);
    }

    @Override public boolean start() { return true; }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void build() {
        remove();
        v = new IslandView(c);
        v.setScale(Prefs.g(c, "islandSize") / 100f);
        applyLook(v);
        v.setDot(Prefs.g(c, "islandMode") == 2);
        v.setContent(IslandView.ICON_MSG, "");
        lp = new WindowManager.LayoutParams(v.maxW(), v.maxH(), overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        place();
        try {
            wm.addView(v, lp);
            added = true;
        } catch (Exception e) {
            added = false;
            v = null;
            Boot.note(c, "island add failed: " + e);
        }
    }

    private int pal(int i) {
        if (i >= 20) return 0xFF000000 | (Prefs.g(c, "cuR") & 255) << 16 | (Prefs.g(c, "cuG") & 255) << 8 | (Prefs.g(c, "cuB") & 255);
        return com.zekr.core.draw.Palette.at(i);
    }

    /** المقاسات والألوان من الإعدادات (لون الإطار + الخلفية: داكن/زجاجي/شفاف/مخصص) */
    private void applyLook(IslandView iv) {
        int bg;
        switch (Prefs.g(c, "islandBg")) {
            case 1: bg = 0xB33A4150; break;
            case 2: bg = 0x00000000; break;
            case 3: bg = (pal(Prefs.g(c, "islandBgColor")) & 0x00FFFFFF) | 0xE6000000; break;
            default: bg = 0xE60A0C10;
        }
        iv.setLook(Prefs.g(c, "islandW") / 100f, Prefs.g(c, "islandH") / 100f, pal(Prefs.g(c, "islandFrame")), bg);
    }

    private void place() {
        boolean center = Prefs.g(c, "islandPos") == 1;
        lp.gravity = center ? Gravity.CENTER : Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        float d = c.getResources().getDisplayMetrics().density;
        boolean keep = Prefs.g(c, "islandMode") == 1;
        lp.x = keep ? ClockPart.shX : 0;
        lp.y = (center ? 0 : Math.round(10 * d)) + (keep ? ClockPart.shY : 0);
        lastSx = ClockPart.shX;
        lastSy = ClockPart.shY;
    }

    private void remove() {
        if (v != null) {
            v.stopAnims();
            if (added) try { wm.removeViewImmediate(v); } catch (Exception ignored) {}
        }
        v = null;
        added = false;
    }

    private void next(long now) {
        if (v == null || !added) return;
        Item best = null;
        for (int i = pending.size() - 1; i >= 0; i--) {
            Item it = pending.get(i);
            if (best == null || it.prio > best.prio) best = it;
        }
        if (best == null) return;
        pending.remove(best);
        cur = best;
        cur.until = now + cur.ms;
        v.setContent(cur.icon, cur.text);
        v.expand();
    }

    @Override public void tick(long now) {
        int mode = Prefs.g(c, "islandMode"), pos = Prefs.g(c, "islandPos"), size = Prefs.g(c, "islandSize");
        if (mode == 0) {
            if (added) { remove(); cur = null; pending.clear(); }
            lastMode = 0;
            return;
        }
        String look = Prefs.g(c, "islandW") + "," + Prefs.g(c, "islandH") + "," + Prefs.g(c, "islandFrame") + "," + Prefs.g(c, "islandBg")
                + "," + Prefs.g(c, "islandBgColor") + "," + Prefs.g(c, "cuR") + Prefs.g(c, "cuG") + Prefs.g(c, "cuB");
        if (!added || mode != lastMode || pos != lastPos || size != lastSize || !look.equals(lastLook)) {
            lastMode = mode; lastPos = pos; lastSize = size; lastLook = look;
            build();
            if (cur != null) { cur.until = Math.max(cur.until, now + 1500L); v.setContent(cur.icon, cur.text); v.expand(); }
            return;
        }
        if (mode == 1 && (ClockPart.shX != lastSx || ClockPart.shY != lastSy)) { // حماية الشاشة
            place();
            try { wm.updateViewLayout(v, lp); } catch (Exception ignored) {}
        }
        if (cur != null && now >= cur.until) {
            cur = null;
            if (pending.isEmpty()) v.collapse(null);
            else next(now);
        } else if (cur == null && !pending.isEmpty()) next(now);
    }

    @Override public void stop() {
        remove();
        if (inst == this) inst = null;
    }
}
