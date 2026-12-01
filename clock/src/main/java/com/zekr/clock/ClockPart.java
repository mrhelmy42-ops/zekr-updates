package com.zekr.clock;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import com.zekr.core.Boot;
import com.zekr.core.Prefs;
import com.zekr.core.draw.TvPreview;

import java.util.Calendar;

/**
 * جزء الساعة: نافذة صغيرة فوق الشاشة (حجم صندوق الساعة + التاريخ بس) بترسم بنفس TvPreview بتاع المعاينة.
 * لو الشريط المنفصل للأذكار شغّال بتبقى النافذة بحجم الشاشة.
 * أي إعداد يتغيّر بيتطبّق في مكانه (تحريك النافذة / إعادة رسم) من غير ما النافذة تتشال، وفيه حراسة إن النافذة واحدة بس.
 */
final class ClockPart implements Part {
    static final int[] AUTOHIDE = {0, 5, 10, 15, 30};
    static final int[] HIDEFOR = {10, 20, 30, 60};
    private static final int[][] SHIFT = {{0, 0}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

    /** النافذة الوحيدة الحيّة في العملية (علشان ما يبقاش في نافذتين فوق بعض أبدًا) */
    private static TvPreview live;
    private static WindowManager liveWm;

    /** الساعة ظاهرة فعلًا دلوقتي (للفحص الصحي) */
    static boolean isLive() { return live != null; }
    /** الجزء الشغّال حاليًا (محرّر التحريك بيستعمله علشان التغيير يظهر لحظيًا) */
    static ClockPart current;
    /** الشفافية الحالية للساعة (مؤشر الشبكة بيتبعها) */
    static volatile float shownAlpha = 1f;
    /** إخفاء يدوي (من اختصار الريموت أو الريموت) */
    static volatile boolean manualHide = false;

    private static final class Geo {
        int W, H, winX, winY, ox, oy, wDp, hDp;
        int[] xywh;
        boolean full;
        boolean same(Geo o) {
            return o != null && W == o.W && H == o.H && winX == o.winX && winY == o.winY && ox == o.ox && oy == o.oy
                    && full == o.full;
        }
    }

    private final Context c;
    private final WindowManager wm;
    private final ClockSource src;
    private TvPreview pv;
    private WindowManager.LayoutParams lp;
    private Geo geo;
    private String sig = "";
    private long nextSigAt = 0, nextShiftAt = 0, nextRingAt = 0, nextHealAt = 0;
    private int shiftIdx = 0, shiftX = 0, shiftY = 0;
    /** إزاحة حماية الشاشة الحالية بالبكسل (الجزيرة العائمة بتتبعها) */
    static volatile int shX = 0, shY = 0;
    private float curAlpha = 1f;
    private boolean dhikrOn = false;

    ClockPart(Context c, WindowManager wm, ClockSource src) {
        this.c = c;
        this.wm = wm;
        this.src = src;
    }

    private static int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** الهندسة (مكان وحجم النافذة) من الإعدادات، والمكان بيتقصّ علشان الساعة ما تخرجش برّه الشاشة */
    private Geo geo() {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        float d = dm.density;
        Geo g = new Geo();
        g.full = Prefs.g(c, "zMode") >= 1;
        int sw = Math.max(1, Math.round(dm.widthPixels / d)), sh = Math.max(1, Math.round(dm.heightPixels / d));
        int w = clamp(Prefs.g(c, "w"), 100, sw), h = clamp(Prefs.g(c, "h"), 40, sh);
        int x = clamp(Prefs.g(c, "x"), 0, Math.max(0, sw - w)), y = clamp(Prefs.g(c, "y"), 0, Math.max(0, sh - h));
        g.xywh = new int[]{x, y, w, h};
        if (g.full) {
            g.W = dm.widthPixels; g.H = dm.heightPixels;
            g.wDp = sw; g.hDp = sh;
        } else {
            float sc = Prefs.g(c, "tsize") / 100f;
            int gap = 14, gapX = gap, gapY = gap, bottom;
            int dateH = Math.round(h * 0.30f * sc * 1.6f) + 8;
            bottom = gapY + 4 + dateH;
            if (Prefs.g(c, "face") == 0 && Prefs.b(c, "cresOn")) {
                // إطار الهلال أكبر من الصندوق: نوسّع النافذة بنفس معادلة TvPreview.cresRadius، وشريط المعلومات تحت الهلال
                float Rb = Math.max(h, w * 0.35f) * 1.2f * Prefs.g(c, "cresSize") / 100f;
                float ext = Math.max(1f, Math.max(Prefs.g(c, "cresW"), Prefs.g(c, "cresH")) / 100f);
                float R = Rb * 1.15f * ext;
                gapX = Math.max(gap, (int) Math.ceil(R + 0.10f * Rb - w / 2f) + 4);
                gapY = Math.max(gap, (int) Math.ceil(R + 0.04f * Rb - h / 2f) + 4);
                bottom = Math.max(gapY + 4 + dateH, (int) Math.ceil(R + 0.04f * Rb - h / 2f) + 8 + dateH + 8);
            }
            if (seasonKind() > 0) { gapY = Math.max(gapY, 36); bottom = Math.max(bottom, gapY + 4 + dateH); }
            g.wDp = w + 2 * gapX;
            g.hDp = h + gapY + bottom;
            g.W = Math.round(g.wDp * d);
            g.H = Math.round(g.hDp * d);
            float s = g.W / (float) g.wDp;
            g.ox = Math.round(x * s) - Math.round(gapX * s);
            g.oy = Math.round(y * s) - Math.round(gapY * s);
            g.winX = g.ox;
            g.winY = g.oy;
        }
        return g;
    }

    private final com.zekr.core.time.IcuHijri hcv = new com.zekr.core.time.IcuHijri();
    private int seasonCached = 0, seasonMode = -1;
    private long seasonAt = 0;

    /** إطار المناسبة الحالي (بيتخزّن ٥ دقايق علشان ما نحسبش الهجري كل مرة) */
    private int seasonKind() {
        long now = System.currentTimeMillis();
        int mode0 = Prefs.g(c, "clockFrame");
        if (now - seasonAt > 300000L || seasonAt == 0 || mode0 != seasonMode) {
            seasonAt = now;
            seasonMode = mode0;
            try {
                int mode = Prefs.g(c, "clockFrame");
                int stl = Prefs.raw(c, "style");
                if (stl != 0) seasonCached = com.zekr.core.time.Season.kindFor(stl, mode, 0, 0, Calendar.getInstance());
                else if (mode == 1) {
                    int[] hj = com.zekr.core.time.Hijri.of(hcv, now, Prefs.g(c, "hijriAdj"));
                    seasonCached = com.zekr.core.time.Season.kind(1, hj[1], hj[2], Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
                } else seasonCached = com.zekr.core.time.Season.kind(mode, 0, 0, 0);
            } catch (Throwable t) { seasonCached = 0; }
        }
        return seasonCached;
    }

    private String signature() {
        return Prefs.all(c).toString() + "|" + Prefs.clockOnly(c) + "|" + seasonKind();
    }

    @Override public boolean start() {
        current = this;
        return build();
    }

    private void removeLive() {
        if (live != null && liveWm != null) {
            try { liveWm.removeViewImmediate(live); } catch (Exception ignored) {}
        }
        live = null;
        liveWm = null;
        pv = null;
    }

    private boolean build() {
        removeLive();
        geo = geo();
        src.refresh(System.currentTimeMillis());
        pv = new TvPreview(c, src.sized(geo.wDp, geo.hDp, geo.xywh));
        pv.setTransparent(true);
        pv.setMode(TvPreview.CLOCK);
        pv.setOrigin(geo.ox, geo.oy);
        pv.setDhikr(dhikrOn);
        pv.setUserAlpha(curAlpha);
        lp = new WindowManager.LayoutParams(geo.W, geo.H, overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = geo.winX + shiftX;
        lp.y = geo.winY + shiftY;
        try {
            wm.addView(pv, lp);
            live = pv;
            liveWm = wm;
        } catch (Exception e) {
            pv = null;
            Boot.note(c, "clock window add failed: " + e);
            return false;
        }
        sig = signature();
        Boot.note(c, "clock win " + geo.xywh[0] + "," + geo.xywh[1] + " " + geo.xywh[2] + "x" + geo.xywh[3]
                + " px " + lp.x + "," + lp.y + " " + geo.W + "x" + geo.H + (geo.full ? " full" : ""));
        return true;
    }

    /** تطبيق أي تغيير في الإعدادات في مكانه: لو الهندسة اتغيّرت نحرّك النافذة، ولو شكل بس نعيد الرسم */
    void applyNow() {
        if (pv == null) return;
        Geo ng = geo();
        sig = signature();
        if (!ng.same(geo)) {
            geo = ng;
            pv.setSource(src.sized(ng.wDp, ng.hDp, ng.xywh));
            pv.setOrigin(ng.ox, ng.oy);
            lp.width = ng.W;
            lp.height = ng.H;
            lp.x = ng.winX + shiftX;
            lp.y = ng.winY + shiftY;
            try { wm.updateViewLayout(pv, lp); } catch (Exception ignored) {}
        } else {
            geo = ng;
            pv.setSource(src.sized(ng.wDp, ng.hDp, ng.xywh));
        }
        pv.refresh();
    }

    /** تطبيق فوري (ثيم/إعداد اتغيّر من جوه الخدمة) */
    void reapply() { applyNow(); }

    /** الذكر بيظهر مكان الساعة (أو في الشريط المنفصل) أو يختفي، بحركة حسب إعداد anim */
    void setDhikr(boolean on) {
        dhikrOn = on;
        if (pv != null) pv.animateDhikr(on);
    }

    private boolean isNight(long now) {
        int mode = Prefs.g(c, "night");
        if (mode == 1) {
            long[] pt = src.times(now);
            return now >= pt[4] + 30 * 60000L || now < pt[0];
        }
        if (mode == 2) {
            int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            return hr >= 23 || hr < 5;
        }
        return false;
    }

    /** الإخفاء التلقائي (كل فترة) والوضع الليلي (تعتيم) بتلاشي ناعم */
    private void updateAlpha(long now) {
        boolean hidden = false;
        int ah = AUTOHIDE[Prefs.g(c, "autoHide")];
        if (ah > 0) {
            long per = ah * 60L;
            hidden = ((now / 1000) % per) >= per - HIDEFOR[Prefs.g(c, "hideFor")];
        }
        float tgt = (hidden || manualHide) ? 0f : (isNight(now) ? Prefs.g(c, "nightLvl") / 100f : 1f);
        if (Math.abs(tgt - curAlpha) > 0.01f) {
            curAlpha = tgt;
            shownAlpha = tgt;
            pv.fadeTo(tgt, 800);
        }
    }

    /** تحريك البكسلات (حماية الشاشة): إزاحة صغيرة كل دقيقة */
    private void pixelShift(long now) {
        int nx = 0, ny = 0;
        if (Prefs.b(c, "pxShift")) {
            if (now >= nextShiftAt) {
                nextShiftAt = now + 60000L;
                shiftIdx = (shiftIdx + 1) % SHIFT.length;
            }
            float d = c.getResources().getDisplayMetrics().density;
            int a = Math.round(Prefs.g(c, "pxShiftAmt") * d);
            nx = SHIFT[shiftIdx][0] * a;
            ny = SHIFT[shiftIdx][1] * a;
        }
        if (nx != shiftX || ny != shiftY) {
            shiftX = nx;
            shiftY = ny;
            shX = nx;
            shY = ny;
            lp.x = geo.winX + shiftX;
            lp.y = geo.winY + shiftY;
            try { wm.updateViewLayout(pv, lp); } catch (Exception ignored) {}
        }
    }

    @Override public void tick(long now) {
        if (pv == null || !pv.isAttachedToWindow()) {
            // النافذة وقعت (النظام شالها أو فشلت): نحاول نرجّعها كل ٣ ثواني
            if (now >= nextHealAt) {
                nextHealAt = now + 3000L;
                build();
            }
            return;
        }
        src.refresh(now);
        if (now >= nextSigAt) {
            nextSigAt = now + 700L;
            if (!signature().equals(sig)) applyNow();
        }
        updateAlpha(now);
        pixelShift(now);
        if (now >= nextRingAt) {
            nextRingAt = now + 60000L;
            if (Prefs.b(c, "ringOn")) pv.refresh();
        }
        pv.tickClock();
    }

    @Override public void stop() {
        if (current == this) current = null;
        removeLive();
    }
}
