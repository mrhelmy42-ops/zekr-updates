package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zekr.core.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * محاكاة للشاشة الكبيرة على الموبايل: بترسم الساعة والأذكار والأذان والتهنئة وحافظ الشاشة
 * بنفس المعادلات اللي في ZEKR CLOCK، فأي تعديل بيظهر فورًا قبل ما تبص على التلفزيون.
 */
public class TvPreview extends FrameLayout {
    public static final int CLOCK = 0, PRAYER = 1, GREET = 2, SAVER = 3;
    /** مصدر البيانات: الريموت بيملّيه من اللي جاي من الساعة، والساعة من إعداداتها. كده الرسم واحد في الاتنين */
    public interface Source {
        int pi(String key);
        int screenW();
        int screenH();
        /** hijri / next / occasion / weather */
        String info(String key);
        float ring();
        String dhikr();
        boolean hidden();
        Bitmap prayerImage();
        Bitmap photo(long id);
        Bitmap saverFirst();
    }

    /** تهنئة للمعاينة */
    public static final class Greet {
        public String name = "", msg = "";
        public int type, month, frame;
        public boolean photo = true;
        public long id;
    }

    static final String[] SYS_F = {"sans-serif", "sans-serif-light", "sans-serif-condensed", "sans-serif-black",
            "serif", "monospace", "casual", "cursive"};
    static final int[] SS_ALPHA = {60, 80, 90, 100};

    private int mode = CLOCK;
    private boolean dhikrOn = false;
    private Greet greetItem = null;
    private Source src;
    private float s = 0.3f;
    private int tick = 0;
    private boolean transparent = false;
    private int saverDx = 0, saverDy = 0;
    private float userAlpha = 1f;
    // للتحديث الخفيف كل ثانية من غير إعادة بناء (الخدمة)
    private TextView clockTv, dhTv;
    private AnalogFace faceView;
    private float dkBase;
    private int dkAvail;
    private String lastClockKey = "";
    private float ckBase, ckH;
    private int ckAvail, offX = 0, offY = 0;
    private TextView dateTv;
    private float baseDate;
    private int dateAvail;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Runnable typeR;
    private int typeIdx;
    private final Runnable rot = new Runnable() {
        @Override public void run() {
            tick++;
            if (mode == CLOCK && dateTv != null) updateInfo();
            h.postDelayed(this, 3000);
        }
    };

    public TvPreview(Context c, Source src) {
        super(c);
        this.src = src;
        // لوحة الرسم دايمًا من اليسار لليمين: من غير كده في الجهاز العربي (RTL) الصندوق بيلزق في اليمين ويتجاهل x
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setClipChildren(true);
        setClipToPadding(true);
    }

    /** يغيّر مصدر البيانات (حجم النافذة اتغيّر) من غير ما نعمل View جديد */
    public void setSource(Source s) { src = s; }

    /** إعادة رسم في مكانه (بعد تغيير إعداد) من غير ما النافذة تتشال */
    public void refresh() { render(); }

    /** إزاحة بالبكسل: بتخلّي نافذة صغيرة تعرض جزء من الشاشة (الساعة بس) من غير نافذة كاملة */
    public void setOrigin(int px, int py) { offX = px; offY = py; }

    /** بيحدّث نص الساعة بس لو اتغيّر (آمن ينادى كل نص ثانية) */
    public void tickClock() {
        if (mode == CLOCK && faceView != null && src != null) {
            String[] fp = timeParts(false);
            faceView.digital = fp[0] + fp[1];
            faceView.invalidate();
            return;
        }
        if (mode != CLOCK || clockTv == null || src == null) return;
        String[] tp = timeParts(false);
        String key = tp[0] + tp[1];
        if (key.equals(lastClockKey)) return;
        final boolean first = lastClockKey.isEmpty();
        lastClockKey = key;
        if (first || !pb("flip") || pb("secs") || getWindowVisibility() != VISIBLE) {
            setClockText(clockTv, tp[0], tp[1], ckBase, ckH, ckAvail);
            return;
        }
        // قلبة ثلاثية الأبعاد كل دقيقة (زي النسخة القديمة)
        final TextView tvc = clockTv;
        final String m = tp[0], sfx = tp[1];
        tvc.animate().rotationX(90f).setDuration(220).withEndAction(new Runnable() {
            @Override public void run() {
                setClockText(tvc, m, sfx, ckBase, ckH, ckAvail);
                tvc.setRotationX(-90f);
                tvc.animate().rotationX(0f).setDuration(220).start();
            }
        }).start();
    }

    /** خلفية شفافة (للنافذة الحقيقية فوق الشاشة) بدل خلفية المعاينة */
    public void setTransparent(boolean t) { transparent = t; }

    /** شفافية النافذة كلها (الوضع الليلي / الإخفاء التلقائي) وبتفضل بعد إعادة الرسم */
    public void setUserAlpha(float a) { userAlpha = a; setAlpha(a); }

    /** نفس الدالة بتدرّج ناعم (للوضع الليلي/الإخفاء) */
    public void fadeTo(float a, long ms) {
        userAlpha = a;
        animate().alpha(a).setDuration(ms).start();
    }

    /** الخط حسب إعداد font (٠..٧ خطوط النظام) */
    public static Typeface fontOf(int i) {
        if (i >= 0 && i < SYS_F.length) return Typeface.create(SYS_F[i], i == 1 ? Typeface.NORMAL : Typeface.BOLD);
        return Typeface.DEFAULT_BOLD;
    }

    public void setMode(int m) { mode = m; render(); }
    public int getMode() { return mode; }
    /**
     * يظهر/يخفي الذكر مكان الساعة بحركة (إعداد anim: ٠ انزلاق، ١ قلبة، ٢ تلاشي، ٣ كتابة) من غير إعادة بناء.
     * لو الشريط المنفصل شغّال أو الوضع مش «ساعة» بيبني من جديد عادي.
     */
    public void animateDhikr(boolean on) {
        dhikrOn = on;
        if (mode != CLOCK || clockTv == null || dhTv == null || pi("zMode") >= 1 || !pb("zFrame") || pb("cresOn")) { render(); return; }
        final TextView ck = clockTv, dh = dhTv;
        ck.animate().cancel();
        dh.animate().cancel();
        if (typeR != null) h.removeCallbacks(typeR);
        ck.setVisibility(VISIBLE);
        dh.setVisibility(VISIBLE);
        ck.setRotationX(0f);
        dh.setRotationX(0f);
        final float hh = Math.max(1f, getHeight() * 0.25f);
        int anim = pi("anim");
        if (!on) {
            dh.animate().alpha(0f).translationY(anim == 0 ? hh : 0f).setDuration(350).start();
            ck.setTranslationY(anim == 0 ? -hh : 0f);
            ck.animate().alpha(1f).translationY(0f).setDuration(350).start();
            return;
        }
        final String s = src.dhikr();
        fit(dh, s, dkBase, dkAvail);
        dh.setText(s);
        dh.setTranslationY(0f);
        switch (anim) {
            case 1:
                ck.animate().rotationX(90f).setDuration(250).withEndAction(new Runnable() {
                    @Override public void run() {
                        ck.setAlpha(0f);
                        ck.setRotationX(0f);
                        dh.setRotationX(-90f);
                        dh.setAlpha(1f);
                        dh.animate().rotationX(0f).setDuration(250).start();
                    }
                }).start();
                break;
            case 2:
                ck.animate().alpha(0f).setDuration(500).start();
                dh.setAlpha(0f);
                dh.animate().alpha(1f).setDuration(500).start();
                break;
            case 3:
                ck.animate().alpha(0f).setDuration(300).start();
                dh.setAlpha(1f);
                dh.setText("");
                typeIdx = 0;
                typeR = new Runnable() {
                    @Override public void run() {
                        typeIdx++;
                        dh.setText(s.substring(0, Math.min(typeIdx, s.length())));
                        if (typeIdx < s.length()) h.postDelayed(this, 70);
                    }
                };
                h.postDelayed(typeR, 300);
                break;
            default:
                ck.animate().translationY(-hh).alpha(0f).setDuration(500).start();
                dh.setTranslationY(hh);
                dh.setAlpha(0f);
                dh.animate().translationY(0f).alpha(1f).setDuration(500).start();
        }
    }

    public void setDhikr(boolean on) { dhikrOn = on; render(); }
    public boolean isDhikr() { return dhikrOn; }
    public void setGreetItem(Greet o) { greetItem = o; if (mode == GREET) render(); }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); h.postDelayed(rot, 3000); }
    @Override protected void onDetachedFromWindow() { h.removeCallbacks(rot); super.onDetachedFromWindow(); }

    /** حارس الرسم: أي استثناء أثناء الرسم/التوزيع بيتسجّل بدل ما يقتل العملية (ومنه يتفعّل الوضع الآمن غلط) */
    public interface OnFail { void on(Throwable t); }
    private OnFail onFail;
    private boolean failed;
    public void setOnFail(OnFail f) { onFail = f; }

    private void fail(Throwable t) {
        if (failed) return;
        failed = true;
        com.zekr.core.CrashLog.log(getContext(), "draw", t);
        if (onFail != null) post(new Runnable() { @Override public void run() { onFail.on(t); } });
        else postDelayed(new Runnable() { @Override public void run() { failed = false; invalidate(); } }, 5000L);
    }

    @Override protected void dispatchDraw(Canvas cv) {
        if (failed) return;
        try { super.dispatchDraw(cv); } catch (Throwable t) { fail(t); }
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        try { super.onLayout(ch, l, t, r, b); } catch (Throwable e) { fail(e); }
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int hh = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec)
                : Math.round(w * (float) src.screenH() / Math.max(1, src.screenW()));
        super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(hh, MeasureSpec.EXACTLY));
    }

    @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
        super.onSizeChanged(w, hh, ow, oh);
        if (w > 0) render();
    }

    // ---------------- أدوات ----------------
    private int pi(String k) { return src.pi(k); }
    private boolean pb(String k) { return src.pi(k) != 0; }
    private int pal(String k) {
        int i = pi(k);
        if (i >= 20) return 0xFF000000 | (pi("cuR") & 255) << 16 | (pi("cuG") & 255) << 8 | (pi("cuB") & 255); // لون مخصص
        return Palette.at(i);
    }

    /** لون من قايمة «تلقائي + الباقة + مخصص»: 0 = def */
    private int tint(String k, int def) {
        int i = pi(k);
        if (i <= 0) return def;
        if (i >= 21) return pal2custom();
        return Palette.at(i - 1);
    }

    private int pal2custom() { return 0xFF000000 | (pi("cuR") & 255) << 16 | (pi("cuG") & 255) << 8 | (pi("cuB") & 255); }

    /** النيون شغّال؟ (شدة > ٠) ومعامل قوته (٦٠ = ١×) */
    private boolean nb(String k) { return pb(k) && pi("neonLevel") > 0; }

    private float neonK() { return pi("neonLevel") / 60f; }
    private String[] days() { return getResources().getStringArray(R.array.weekdays); }
    private String[] months() { return getResources().getStringArray(R.array.greg_months); }
    private int px(float tvDp) { return Math.round(tvDp * s); }

    private Typeface tf() {
        int i = pi("font");
        if (i >= 0 && i < SYS_F.length) return Typeface.create(SYS_F[i], i == 1 ? Typeface.NORMAL : Typeface.BOLD);
        return Typeface.DEFAULT_BOLD;
    }

    private String num(String t) {
        if (!pb("arDigits")) return t;
        StringBuilder b = new StringBuilder();
        for (char c : t.toCharArray()) b.append(c >= '0' && c <= '9' ? (char) ('\u0660' + (c - '0')) : c);
        return b.toString();
    }

    private float scaleOf(String k) { return Math.max(30, Math.min(300, pi(k))) / 100f; }

    private TextView tv(float sizePx, int color) {
        TextView t = new TextView(getContext());
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx);
        t.setTextColor(color);
        t.setTypeface(tf());
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void shadow(TextView t, boolean simple, boolean isDate) {
        int neon = pal("neonColor");
        if (simple) t.setShadowLayer(px(4), 0f, px(1), 0xCC000000);
        else if (nb("neonTxt")) t.setShadowLayer(px(9) * neonK(), 0f, 0f, neon);
        else if (isDate) t.setShadowLayer(px(6), 0f, px(2), 0xFF000000);
    }

    private void styleBox(NeonBox b, int hhPx, boolean simple, int g) {
        int neonC = pal("neonColor");
        if (simple) {
            float rr = simpleLedOn() ? Math.min(px(pi("round")), hhPx / 2f) : 0f;
            b.style(0, 0, false, 0, rr, false, neonC, g * 0.7f, px(2), 0);
            return;
        }
        int a = pi("bgalpha") * 255 / 100;
        int c1 = (pal("bgcolor") & 0x00FFFFFF) | (a << 24), c2 = (pal("bgcolor2") & 0x00FFFFFF) | (a << 24);
        float rad = Math.min(px(pi("round")), hhPx / 2f);
        b.style(c1, c2, pb("grad"), pi("gdir"), rad, nb("neonBox"), neonC, g * 0.7f, Math.max(1, px(2)), pi("pulse"));
    }

    private boolean ledOn(String target) { return pi("ledMode") != 0 && pb(target); }

    /** الوضع البسيط + شريط LED متحرك (PRO) */
    private boolean simpleLedOn() { return pb("simple") && pb("simpleLed"); }

    private void cfgLed(LedRing led, boolean target, boolean simple) {
        boolean sl = simple && simpleLedOn();
        int lm = pi("ledMode");
        if (sl && lm == 0) lm = 1;
        led.mode = (sl || (target && !simple)) ? lm : 0;
        led.c1 = Palette.at(pi("ledColor"));
        led.c2 = Palette.at(pi("ledColor2"));
        led.speed = pi("ledSpeed");
        led.thickPx = Math.max(1f, px(pi("ledThick")));
        led.lenPct = pi("ledLen");
        led.perf = pb("perf");
    }

    private void fit(TextView t, String text, float max, int avail) {
        Paint p = new Paint();
        p.setTypeface(t.getTypeface());
        float sz = max;
        p.setTextSize(sz);
        while (p.measureText(text) > avail && sz > 6) { sz -= 1; p.setTextSize(sz); }
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sz);
    }

    // ---------------- الساعة ----------------
    private SpannableString clockSpan(String main, String suffix, float suf) {
        SpannableString sp = new SpannableString(main + suffix);
        float rh = scaleOf("hSize"), rm = scaleOf("mSize"), rs = scaleOf("sSize");
        int a = main.indexOf(':');
        if (a > 0 && (rh != 1f || rm != 1f || rs != 1f)) {
            int b = main.indexOf(':', a + 1);
            int endM = b > 0 ? b : main.length();
            if (rh != 1f) sp.setSpan(new RelativeSizeSpan(rh), 0, a, 0);
            float c1 = (rh + rm) / 2f;
            if (c1 != 1f) sp.setSpan(new RelativeSizeSpan(c1), a, a + 1, 0);
            if (rm != 1f) sp.setSpan(new RelativeSizeSpan(rm), a + 1, endM, 0);
            if (b > 0) {
                float c2 = (rm + rs) / 2f;
                if (c2 != 1f) sp.setSpan(new RelativeSizeSpan(c2), b, b + 1, 0);
                if (rs != 1f) sp.setSpan(new RelativeSizeSpan(rs), b + 1, main.length(), 0);
            }
        }
        if (!suffix.isEmpty()) sp.setSpan(new RelativeSizeSpan(suf), main.length(), sp.length(), 0);
        return sp;
    }

    private float seg(Paint p, String t, float size) { p.setTextSize(size); return p.measureText(t); }

    private float clockWidth(Paint p, String main, String suffix, float sz) {
        float rh = scaleOf("hSize"), rm = scaleOf("mSize"), rs = scaleOf("sSize");
        int a = main.indexOf(':');
        if (a <= 0) return seg(p, main + suffix, sz);
        int b = main.indexOf(':', a + 1);
        int endM = b > 0 ? b : main.length();
        float w = seg(p, main.substring(0, a), sz * rh) + seg(p, ":", sz * (rh + rm) / 2f)
                + seg(p, main.substring(a + 1, endM), sz * rm);
        if (b > 0) w += seg(p, ":", sz * (rm + rs) / 2f) + seg(p, main.substring(b + 1), sz * rs);
        if (!suffix.isEmpty()) w += seg(p, suffix, sz * 0.45f);
        return w;
    }

    private void setClockText(TextView clock, String main, String suffix, float base, float innerH, int avail) {
        boolean custom = scaleOf("hSize") != 1f || scaleOf("mSize") != 1f || scaleOf("sSize") != 1f;
        float sz = base;
        Paint p = new Paint();
        p.setTypeface(clock.getTypeface());
        if (!custom) {
            p.setTextSize(sz);
            while (p.measureText(main + suffix) > avail && sz > 6) { sz -= 1; p.setTextSize(sz); }
        } else {
            float mx = Math.max(scaleOf("hSize"), scaleOf("mSize"));
            if (main.indexOf(':', main.indexOf(':') + 1) > 0) mx = Math.max(mx, scaleOf("sSize"));
            sz = Math.min(sz, innerH * 0.95f / mx);
            while (sz > 6 && clockWidth(p, main, suffix, sz) > avail) sz -= 1;
        }
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, sz);
        clock.setText(clockSpan(main, suffix, 0.45f));
    }

    private String[] timeParts(boolean forSaver) {
        Calendar c = Calendar.getInstance();
        boolean h24 = pb("h24"), secs = pb("secs") && !forSaver;
        int hr = c.get(h24 ? Calendar.HOUR_OF_DAY : Calendar.HOUR);
        if (!h24 && hr == 0) hr = 12;
        int mi = c.get(Calendar.MINUTE), se = c.get(Calendar.SECOND);
        String main = secs ? String.format(Locale.US, "%02d:%02d:%02d", hr, mi, se) : String.format(Locale.US, "%02d:%02d", hr, mi);
        String suffix = h24 ? "" : " " + getContext().getString(c.get(Calendar.AM_PM) == Calendar.AM ? R.string.prayer_am : R.string.prayer_pm);
        return new String[]{num(main), suffix};
    }

    private boolean infoOn() { return pb("showDate") && (!pb("simple") || pb("simpleDate")); }

    private String infoText() {
        ArrayList<String> l = new ArrayList<>();
        Calendar c = Calendar.getInstance();
        if (pb("infoGreg")) {
            String d = days()[c.get(Calendar.DAY_OF_WEEK) - 1];
            l.add(pb("showMonth") ? d + "  " + c.get(Calendar.DAY_OF_MONTH) + " " + months()[c.get(Calendar.MONTH)]
                    : d + "  " + c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1));
        }
        if (pb("infoHijri") && !src.info("hijri").isEmpty()) l.add(src.info("hijri"));
        if (pb("infoNext") && pb("prayOn") && !src.info("next").isEmpty()) l.add(src.info("next"));
        if (pb("infoOcc") && !src.info("occasion").isEmpty()) l.add(src.info("occasion"));
        if (pb("infoWeather") && !src.info("weather").isEmpty()) l.add(src.info("weather"));
        if (l.isEmpty()) return "";
        return num(l.get(tick % l.size()));
    }

    private void updateInfo() {
        if (dateTv == null) return;
        String t = infoText();
        fit(dateTv, t, baseDate, dateAvail);
        dateTv.setText(t);
    }

    private com.zekr.core.time.IcuHijri hcv;

    /** نوع إطار المناسبة الحالي للساعة (0 = من غير) حسب إعداد «إطار الساعة والمناسبات» والتاريخ الهجري */
    int seasonKind() {
        int mode = pi("clockFrame");
        if (mode <= 0) return 0;
        int stl = pi("style");
        if (stl != 0) return com.zekr.core.time.Season.kindFor(stl, mode, 0, 0, Calendar.getInstance());
        if (mode >= 2) return com.zekr.core.time.Season.kind(mode, 0, 0, 0);
        try {
            if (hcv == null) hcv = new com.zekr.core.time.IcuHijri();
            long now = System.currentTimeMillis();
            int[] hj = com.zekr.core.time.Hijri.of(hcv, now, pi("hijriAdj"));
            return com.zekr.core.time.Season.kind(1, hj[1], hj[2], Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
        } catch (Throwable t) {
            return 0;
        }
    }

    private void addClock() {
        int g = px(14);
        int w = px(pi("w")), hh = px(pi("h")), x = px(pi("x")), y = px(pi("y"));
        boolean simple = pb("simple");
        float sc = pi("tsize") / 100f;
        float baseClock = hh * 0.55f * sc, baseDhikr = hh * 0.42f * sc;
        baseDate = hh * 0.30f * sc;
        int tc = pal("tcolor");
        boolean strip = pi("zMode") >= 1;
        boolean free = pi("zMode") == 2;
        boolean stay = pb("zStay");

        int sk = seasonKind();
        if (sk > 0) {
            int tm = px(34), g2 = px(14);
            SeasonFrameView sv = new SeasonFrameView(getContext(), sk);
            sv.tint = tint("seasonTint", 0);
            LayoutParams sl = new LayoutParams(w + 2 * g2, hh + tm + g2);
            sl.leftMargin = x - g2 - offX;
            sl.topMargin = y - tm - offY;
            addView(sv, sl);
        }
        String dz = src.dhikr();
        boolean face = faceStyle() > 0;
        if (face) {
            addFace(x, y, w, hh, strip);
        } else {
            boolean cres = pb("cresOn"); // حتى لو الذكر على شريط منفصل (zMode ≥ 1)
            if (cres) addCrescent(x, y, w, hh);
            NeonBox box = new NeonBox(getContext());
            box.setPadding(g, g, g, g);
            styleBox(box, hh, simple, g);
            cfgLed(box.led(), pb("ledClock"), simple);
            if (cres || (dhikrOn && !pb("zFrame"))) { // الهلال هو الإطار / الذكر من غير إطار: نشيل الصندوق المستطيل
                box.style(0, 0, false, 0, 0f, false, 0, 1f, 1f, 0);
                box.led().mode = 0;
            }
            box.led().ringColor = pal("ringColor");
            box.led().ringThickPx = Math.max(1f, px(pi("ringThick")));
            box.led().progress = pb("ringOn") ? src.ring() : -1f;
            TextView clock = tv(baseClock, tc);
            clock.setSingleLine(true);
            shadow(clock, simple, false);
            String[] tp = timeParts(false);
            setClockText(clock, tp[0], tp[1], baseClock, hh, w - px(10));
            clockTv = clock;
            lastClockKey = tp[0] + tp[1];
            ckBase = baseClock;
            ckH = hh;
            ckAvail = w - px(10);
            TextView dh = tv(baseDhikr, tc);
            dh.setSingleLine(true);
            shadow(dh, simple, false);
            fit(dh, dz, baseDhikr, w - px(10));
            dh.setText(dz);
            dhTv = dh;
            dkBase = baseDhikr;
            dkAvail = w - px(10);
            boolean dhInside = dhikrOn && !strip;
            clock.setVisibility(dhInside ? INVISIBLE : VISIBLE);
            dh.setVisibility(dhInside ? VISIBLE : INVISIBLE);
            box.addView(clock, new LayoutParams(-1, -1));
            box.addView(dh, new LayoutParams(-1, -1));
            LayoutParams bl = new LayoutParams(w + 2 * g, hh + 2 * g);
            bl.leftMargin = x - g - offX;
            bl.topMargin = y - g - offY;
            addView(box, bl);

        }

        dateTv = null;
        boolean info = infoOn();
        if (info) {
            dateTv = tv(baseDate, tc);
            dateTv.setSingleLine(true);
            shadow(dateTv, simple, true);
            dateAvail = w - px(10);
            LayoutParams dl = new LayoutParams(w + 2 * g, -2);
            dl.leftMargin = x - g - offX;
            dl.topMargin = y + hh + px(4) - offY;
            if (pb("cresOn")) { // شريط المعلومات ينزل تحت نهاية قوس الهلال بمسافة أمان
                float R = cresRadius(w, hh);
                dl.topMargin = Math.round(y + hh / 2f + 0.04f * R + R * CrescentView.MARGIN * pi("cresH") / 100f) + px(8) - offY;
            }
            addView(dateTv, dl);
            updateInfo();
        }

        if (strip && (dhikrOn || stay) && !(face && circRing())) {
            int zw = px(pi(free ? "zfw" : "zW")), zh = free ? Math.max(px(24), px(pi("zfh"))) : Math.max(px(24), hh * pi("zhPct") / 100);
            int gap = px(pi("zGap")), side = pi("zSide");
            int zx, zy;
            if (free) {
                zx = px(pi("zfx"));
                zy = px(pi("zfy"));
            } else if (side == 2) {
                int dateH = info ? Math.round(baseDate * 1.3f) : 0;
                zx = Math.max(0, x + (w - zw) / 2);
                zy = y + hh + px(4) + dateH + gap;
            } else {
                zy = y + (hh - zh) / 2;
                if (side == 1) { zx = x - zw - gap; if (zx < 0) zx = x + w + gap; }
                else zx = x + w + gap;
            }
            NeonBox zb = new NeonBox(getContext());
            zb.setPadding(g, g, g, g);
            styleBox(zb, zh, simple, g);
            cfgLed(zb.led(), pb("ledStrip"), simple);
            float zbase = zh * 0.42f * sc * (pi("zSize") / 100f);
            TextView zt = tv(zbase, tc);
            shadow(zt, simple, false);
            int avail = zw - px(20);
            Paint p = new Paint();
            p.setTypeface(zt.getTypeface());
            p.setTextSize(zbase);
            if (p.measureText(dz) <= avail) {
                zt.setSingleLine(true);
                fit(zt, dz, zbase, avail);
            } else {
                float sz = zbase;
                float min1 = zbase * 0.62f;
                while (p.measureText(dz) > avail && sz > min1) { sz -= 1; p.setTextSize(sz); }
                if (p.measureText(dz) <= avail) { zt.setSingleLine(true); zt.setTextSize(TypedValue.COMPLEX_UNIT_PX, sz); }
                else { zt.setSingleLine(false); zt.setMaxLines(2); zt.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.min(zbase * 0.8f, zh / 2.4f)); }
            }
            zt.setText(dz);
            zb.addView(zt, new LayoutParams(-1, -1));
            LayoutParams zl = new LayoutParams(zw + 2 * g, zh + 2 * g);
            zl.leftMargin = zx + (free ? 0 : px(pi("zdx"))) - g - offX;
            zl.topMargin = zy + (free ? 0 : px(pi("zdy"))) - g - offY;
            addView(zb, zl);
        }
        if (src.hidden()) setAlpha(0.35f); else setAlpha(userAlpha);
    }

    /** نصف قطر الهلال بنفس وحدات الصندوق (بالبكسل): نفس المعادلة في ClockPart.geo علشان النافذة تكبر معاه */
    private float cresRadius(int w, int hh) {
        return Math.max(hh, w * 0.35f) * 1.2f * pi("cresSize") / 100f;
    }

    /** أكبر تمدد للهلال (للتدوير الآمن) */
    private float cresExt() { return Math.max(1f, Math.max(pi("cresW"), pi("cresH")) / 100f); }

    /** إطار الهلال النيون: تجويفه حوالين نص الساعة */
    private void addCrescent(int x, int y, int w, int hh) {
        float R = cresRadius(w, hh);
        CrescentView cv = new CrescentView(getContext());
        cv.outer = pal("cresColor");
        cv.inner = pal("cresColor2");
        cv.glow = pal("cresGlow");
        cv.thickPx = Math.max(1f, px(pi("cresThick")) * 2f);
        cv.scaleW = pi("cresW") / 100f;
        cv.scaleH = pi("cresH") / 100f;
        cv.rot = pi("cresRot");
        cv.glowK = pi("neonLevel") / 100f;
        int side = Math.round(2f * R * CrescentView.MARGIN * cresExt());
        float ocx = x + w / 2f - 0.10f * R, ocy = y + hh / 2f + 0.04f * R; // التجويف بيتزحزح يمين شوية عن مركز الدايرة
        LayoutParams l = new LayoutParams(side, side);
        l.leftMargin = Math.round(ocx - side / 2f) - offX;
        l.topMargin = Math.round(ocy - side / 2f) - offY;
        addView(cv, l);
    }

    /** ساعة العقارب الهجينة: مربع بمركز صندوق الساعة (الحجم من w/h زي الرقمية) */
    /** خيار «دائري حول الساعة» (zWhere=2): الذكر بيلف حوالين وش تناظري (لو الوش رقمي بنستعمل أول وش عقارب) */
    private boolean circRing() { return pb("faceRing") || pi("zWhere") == 2; }
    private int faceStyle() { int f = pi("face"); return f > 0 ? f : (pi("zWhere") == 2 ? 1 : 0); }

    private void addFace(int x, int y, int w, int hh, boolean strip) {
        int d = Math.max(px(40), Math.min(w, hh));
        if (circRing()) d += px(24); // الذكر الدائري محتاج مساحة: بنوسّع الوش لهامش النافذة (14dp من كل ناحية)
        AnalogFace f = new AnalogFace(getContext());
        f.style = faceStyle();
        f.accent = pal("neonColor");
        f.secs = pb("secs");
        f.ringDhikr = circRing();
        f.tf = tf();
        String[] tp = timeParts(false);
        f.digital = tp[0] + tp[1];
        f.setNumerals(num("12"), num("3"), num("6"), num("9"));
        if (dhikrOn && (!strip || circRing())) f.dhikr = src.dhikr(); // الدائري بيتجاهل وضع الشريط المنفصل
        faceView = f;
        LayoutParams fl = new LayoutParams(d, d);
        fl.leftMargin = x + (w - d) / 2 - offX;
        fl.topMargin = y + (hh - d) / 2 - offY;
        addView(f, fl);
    }

    // ---------------- الإطارات والأشكال ----------------
    private int accent(int preset) {
        int f = pi("fcolor");
        if (f > 0 && f <= Palette.COLORS.length) return Palette.COLORS[f - 1];
        return Frames.defaultAccent(preset);
    }

    private ShapeView shape(int kind, int accent, boolean mirror) {
        ShapeView v = new ShapeView(getContext());
        v.set(kind, accent, Frames.lighter(accent), pb("fglow"));
        if (mirror) v.setScaleX(-1f);
        return v;
    }

    private View icon(int kind, int accent, boolean mirror, boolean png) {
        if (png) {
            android.widget.ImageView iv = new android.widget.ImageView(getContext());
            iv.setImageBitmap(src.prayerImage());
            iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            if (mirror) iv.setScaleX(-1f);
            return iv;
        }
        return shape(kind, accent, mirror);
    }

    private LinearLayout.LayoutParams slp(int sz, int l, int r) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.leftMargin = l;
        lp.rightMargin = r;
        return lp;
    }

    private void addPrayer() {
        String nm = src.info("adhan");
        if (nm.isEmpty()) nm = src.info("next");
        String pr = nm.isEmpty() ? getContext().getString(R.string.tv_default_prayer) : nm.split(" ")[0];
        String msgText = src.info("msg");
        String text = msgText.isEmpty() ? getContext().getString(R.string.tv_adhan_fmt, pr) : msgText;
        int preset = pi("pframe"), kind = pi("pShape");
        boolean png = pb("pImg") && src.prayerImage() != null;
        boolean fancyP = preset != 0 || kind != 0 || png || ledOn("ledPrayer");
        int neon = pal("neonColor");
        int al = pi("pbgalpha") * 255 / 100;
        int fill = (pal("pbgcolor") & 0x00FFFFFF) | (al << 24);
        TextView t = tv(px(pi("psize")), pal("ptcolor"));
        t.setText(text);
        if (nb("neonTxt")) t.setShadowLayer(px(9) * neonK(), 0f, 0f, neon);
        View win;
        int maxW = Math.round(getWidth() * 0.92f);
        if (!fancyP) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(fill);
            bg.setCornerRadius(px(18));
            if (nb("neonBox")) bg.setStroke(Math.max(1, px(3)), neon);
            t.setBackground(bg);
            t.setPadding(px(24), px(14), px(24), px(14));
            t.setMaxWidth(maxW);
            win = t;
        } else {
            int acc = accent(preset);
            int m = px(preset == 0 ? 8 + (ledOn("ledPrayer") ? pi("ledThick") : 0) : Frames.marginDp(preset));
            int[] cp = preset == 0 ? new int[]{24, 14, 14} : Frames.contentDp(preset);
            FrameBox fb = new FrameBox(getContext());
            fb.style(preset, fill, px(18), acc, pb("fglow"), m, s);
            fb.setFx(pi("fanim"), pb("perf"));
            cfgLed(fb.led(), pb("ledPrayer"), false);
            if (preset == 0 && nb("neonBox")) fb.setPlainStroke(neon, Math.max(1, px(3)));
            fb.setPadding(m + px(cp[0]), m + px(cp[1]), m + px(cp[0]), m + px(cp[2]));
            int sz = px(pi("pShapeSize")), side = pi("pShapeSide");
            boolean hasIcon = png || kind != 0;
            boolean left = hasIcon && (side == 0 || side == 2), right = hasIcon && (side == 0 || side == 1);
            LinearLayout row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (left) row.addView(icon(kind, acc, false, png), slp(sz, 0, px(14)));
            t.setMaxWidth(Math.max(px(160), maxW - 2 * (m + px(cp[0])) - ((left ? 1 : 0) + (right ? 1 : 0)) * (sz + px(14))));
            row.addView(t, new LinearLayout.LayoutParams(-2, -2));
            if (right) row.addView(icon(kind, acc, true, png), slp(sz, px(14), 0));
            fb.addView(row, new LayoutParams(-2, -2, Gravity.CENTER));
            win = fb;
        }
        LayoutParams lp = new LayoutParams(-2, -2, Gravity.CENTER);
        win.setTranslationX(px(pi("px")));
        win.setTranslationY(px(pi("py")));
        addView(win, lp);
    }

    private void addGreet() {
        Greet it = greetItem;
        String name = it == null ? getContext().getString(R.string.tv_greet_name) : it.name;
        String msg = it == null ? getContext().getString(R.string.tv_greet_msg) : it.msg;
        if (msg.isEmpty()) msg = name;
        int type = it == null ? 0 : it.type, month = it == null ? 0 : it.month;
        int preset = Frames.resolveGreeting(pi("gframe"), it == null ? 0 : it.frame, name, msg, type, month);
        int gsel = pi("gShape");
        int kind = gsel == 0 ? Frames.defaultShape(preset) : gsel - 1;
        boolean fancy = preset != 0 || kind != 0 || ledOn("ledGreet");
        int neon = pal("neonColor"), acc = accent(preset);
        int al = pi("gbgalpha") * 255 / 100;
        int fill = (pal("gbgcolor") & 0x00FFFFFF) | (al << 24);

        LinearLayout v = new LinearLayout(getContext());
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        View win;
        int fm = 0, fh = 0;
        if (!fancy) {
            v.setPadding(px(28), px(20), px(28), px(22));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(fill);
            bg.setCornerRadius(px(24));
            if (nb("neonBox")) bg.setStroke(Math.max(1, px(3)), neon);
            v.setBackground(bg);
            win = v;
        } else {
            FrameBox fb = new FrameBox(getContext());
            fm = px(preset == 0 ? 10 + (ledOn("ledGreet") ? pi("ledThick") : 0) : Frames.marginDp(preset));
            int[] cp = preset == 0 ? new int[]{28, 20, 22} : Frames.contentDp(preset);
            fh = px(cp[0]);
            fb.style(preset, fill, px(24), acc, pb("fglow"), fm, s);
            fb.setFx(pi("fanim"), pb("perf"));
            cfgLed(fb.led(), pb("ledGreet"), false);
            if (preset == 0 && nb("neonBox")) fb.setPlainStroke(neon, Math.max(1, px(3)));
            fb.setPadding(fm + fh, fm + px(cp[1]), fm + fh, fm + px(cp[2]));
            fb.addView(v, new LayoutParams(-2, -2));
            win = fb;
        }
        boolean hasPhoto = it == null || it.photo;
        if (hasPhoto) {
            int sz = px(pi("gsize"));
            FrameLayout ph = new FrameLayout(getContext());
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(0x00000000);
            ring.setStroke(Math.max(1, px(4)), neon);
            ph.setBackground(ring);
            android.widget.ImageView iv = new android.widget.ImageView(getContext());
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            android.graphics.Bitmap bm = it == null ? null : src.photo(it.id);
            if (bm != null) iv.setImageBitmap(bm); else iv.setBackgroundColor(0xFF455A64);
            iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline o) { o.setOval(0, 0, view.getWidth(), view.getHeight()); }
            });
            iv.setClipToOutline(true);
            LayoutParams ip = new LayoutParams(sz, sz);
            ip.setMargins(px(5), px(5), px(5), px(5));
            ph.addView(iv, ip);
            v.addView(ph, new LinearLayout.LayoutParams(sz + px(10), sz + px(10)));
        }
        boolean withShapes = fancy && kind != 0;
        int ssz = px(pi("gShapeSize"));
        TextView t = tv(px(pi("gtsize")), pal("gtcolor"));
        t.setText(msg);
        if (nb("neonTxt")) t.setShadowLayer(px(9) * neonK(), 0f, 0f, neon);
        int sw = getWidth();
        t.setMaxWidth(fancy ? Math.max(px(160), Math.round(sw * 0.9f) - 2 * (fm + fh) - (withShapes ? 2 * (ssz + px(12)) : 0))
                : Math.round(sw * 0.8f));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.topMargin = hasPhoto ? px(14) : 0;
        if (withShapes) {
            LinearLayout row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(shape(kind, acc, false), slp(ssz, 0, px(12)));
            row.addView(t, new LinearLayout.LayoutParams(-2, -2));
            row.addView(shape(kind, acc, true), slp(ssz, px(12), 0));
            v.addView(row, tl);
        } else {
            v.addView(t, tl);
        }
        win.setTranslationX(px(pi("gx")));
        win.setTranslationY(px(pi("gy")));
        addView(win, new LayoutParams(-2, -2, Gravity.CENTER));
    }

    private void addSaver() {
        int H = getHeight();
        float sc = pi("tsize") / 100f;
        boolean photos = (pb("ssPhotos") || pb("ssOnline")) && src.saverFirst() != null;
        if (photos) {
            android.widget.ImageView bg = new android.widget.ImageView(getContext());
            bg.setScaleType(pi("ssPhotoFit") == 0 ? android.widget.ImageView.ScaleType.FIT_CENTER : android.widget.ImageView.ScaleType.CENTER_CROP);
            bg.setImageBitmap(src.saverFirst());
            addView(bg, new LayoutParams(-1, -1));
        }
        View dim = new View(getContext());
        dim.setBackgroundColor(photos ? Color.argb(Math.min(90, pi("ssPhotoDim")) * 255 / 100, 0, 0, 0)
                : Color.argb(SS_ALPHA[Math.max(0, Math.min(3, pi("ssAlpha")))] * 255 / 100, 0, 0, 0));
        addView(dim, new LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(getContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int tc = pal("tcolor");
        String[] tp = timeParts(true);
        boolean bigClock = pb("ssClock");
        if (bigClock) {
            TextView c = tv(H * 0.22f * sc, tc);
            c.setText(clockSpan(tp[0], tp[1], 0.4f));
            if (nb("neonTxt")) c.setShadowLayer(px(12) * neonK(), 0f, 0f, pal("neonColor"));
            col.addView(c);
        }
        TextView d = tv(H * 0.055f * sc, tc);
        Calendar cal = Calendar.getInstance();
        String ds = days()[cal.get(Calendar.DAY_OF_WEEK) - 1] + "  " + cal.get(Calendar.DAY_OF_MONTH) + " " + months()[cal.get(Calendar.MONTH)];
        if (pb("infoHijri") && !src.info("hijri").isEmpty()) ds += "\n" + src.info("hijri");
        if (!bigClock) ds = tp[0] + tp[1] + "   |   " + ds; // من غير الساعة الكبيرة: الوقت صغير مع التاريخ
        d.setText(num(ds));
        col.addView(d);
        if (pb("ssDhikr")) {
            TextView z = tv(H * 0.065f * sc, tc);
            z.setText(src.dhikr());
            LinearLayout.LayoutParams zl = new LinearLayout.LayoutParams(-2, -2);
            zl.topMargin = px(24);
            col.addView(z, zl);
        }
        if (photos && !pb("ssPhotoClock")) col.setVisibility(GONE);
        LayoutParams cl = new LayoutParams(-2, -2, Gravity.CENTER);
        col.setTranslationX(saverDx); // إزاحة حماية الشاشة بالترجمة مش بالهوامش (الهوامش كانت بتضيّق العرض وتكسّر النص)
        col.setTranslationY(saverDy);
        addView(col, cl);
    }

    /** إزاحة محتوى حافظ الشاشة (بالبكسل) لحماية الشاشة من الحرق */
    public void setSaverShift(int dx, int dy) { saverDx = dx; saverDy = dy; }

    public void render() {
        removeAllViews();
        dateTv = null;
        clockTv = null;
        dhTv = null;
        faceView = null;
        if (getWidth() <= 0) return;
        s = getWidth() / (float) Math.max(1, src.screenW());
        GradientDrawable scene = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1E3358, 0xFF0C1124, 0xFF33204A});
        setBackground(transparent ? null : scene);
        setAlpha(userAlpha);
        try {
            switch (mode) {
                case PRAYER: addPrayer(); break;
                case GREET: addGreet(); break;
                case SAVER: addSaver(); break;
                default: addClock();
            }
        } catch (Exception e) {
            com.zekr.core.CrashLog.log(getContext(), "render", e);
        }
    }
}
