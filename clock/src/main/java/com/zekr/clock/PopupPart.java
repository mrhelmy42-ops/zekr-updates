package com.zekr.clock;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.zekr.core.draw.TvPreview;

/**
 * نافذة مستقلة (طبقة عليا فوق كل حاجة، في منتصف الشاشة دايمًا) بتعرض كارت الأذان/التهنئة/الرسائل
 * بنفس رسم المعاينة (الإطارات + أشكال المؤذن والمصلي). مستقلة تمامًا عن الجزيرة العائمة (شغّالة أو مقفولة).
 * لو الرسم الغني فشل لأي سبب (ولا عنصر اترسم) بتنزل تلقائيًا لكارت بسيط في النص زي v6.7.1 علشان الكارت ما يختفيش أبدًا.
 */
final class PopupPart implements Part {
    private final Context c;
    private final WindowManager wm;
    private final ClockSource src;
    private TvPreview pv;
    private TextView fallback;
    private View current;
    private long hideAt;
    private TvPreview.Greet greetRef;

    PopupPart(Context c, WindowManager wm, ClockSource src) {
        this.c = c;
        this.wm = wm;
        this.src = src;
    }

    boolean isShowing() { return current != null; }

    @Override public boolean start() { return true; }

    /** أنواع النافذة بالترتيب: الأعلى أولًا (أندرويد ٧ وأقل: SYSTEM_ALERT فوق PHONE؛ ٨+: APPLICATION_OVERLAY) */
    private static int[] overlayTypes() {
        if (Build.VERSION.SDK_INT >= 26) return new int[]{WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY};
        return new int[]{WindowManager.LayoutParams.TYPE_SYSTEM_ALERT, WindowManager.LayoutParams.TYPE_PHONE};
    }

    /** نفس أعلام النوافذ التانية اللي بتظهر فعليًا (الساعة/الجزيرة): من غير تسريع عتاد ولا NO_LIMITS */
    private static final int FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;

    /** بيضيف الـ View في منتصف الشاشة بأعلى نوع نافذة متاح. بيرجّع true لو نجح */
    private boolean addCentered(View v, int w, int h) {
        for (int type : overlayTypes()) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, h, type, FLAGS, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER;
            lp.x = 0;
            lp.y = 0;
            try {
                wm.addView(v, lp);
                com.zekr.core.Boot.note(c, "popup window type=" + type + " size=" + w + "x" + h);
                return true;
            } catch (Throwable e) {
                com.zekr.core.Boot.note(c, "popup add failed type=" + type + ": " + e);
            }
        }
        return false;
    }

    void show(int mode, TvPreview.Greet g, long durMs) {
        hide();
        greetRef = g;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int W = dm.widthPixels, H = dm.heightPixels;
        final TvPreview v;
        try {
            v = new TvPreview(c, src.sized(Math.max(1, Math.round(W / dm.density)), Math.max(1, Math.round(H / dm.density))));
            v.setTransparent(true);
            v.setGreetItem(g);
            v.setMode(mode);
        } catch (Throwable t) {
            com.zekr.core.CrashLog.log(c, "popup build", t);
            showFallback(mode, durMs);
            return;
        }
        final int fm = mode;
        final long fd = durMs;
        v.setOnFail(new TvPreview.OnFail() {
            @Override public void on(Throwable t) {
                com.zekr.core.Boot.note(c, "popup draw failed -> fallback card: " + t);
                if (pv == v) { hide(); try { showFallback(fm, fd); } catch (Throwable ignored) {} }
            }
        });
        if (!addCentered(v, W, H)) {
            showFallback(mode, durMs);
            return;
        }
        pv = v;
        current = v;
        hideAt = System.currentTimeMillis() + Math.max(3000L, durMs);
        // تحقق: بعد ٠٫٩ ثانية لازم الكارت يكون اترسم فعلًا (له مقاس وفيه عناصر وظاهر)، وإلا ننزل للكارت البسيط في النص
        v.postDelayed(new Runnable() {
            @Override public void run() {
                if (pv != v) return;
                boolean ok = v.isAttachedToWindow() && v.getWidth() > 0 && v.getHeight() > 0 && v.getChildCount() > 0 && v.isShown();
                if (ok) {
                    com.zekr.core.Boot.note(c, "popup shown ok mode=" + fm + " children=" + v.getChildCount());
                } else {
                    com.zekr.core.Boot.note(c, "popup rich render not visible -> fallback card (attached=" + v.isAttachedToWindow()
                            + " size=" + v.getWidth() + "x" + v.getHeight() + " children=" + v.getChildCount() + ")");
                    hide();
                    try { showFallback(fm, fd); } catch (Throwable ignored) {}
                }
            }
        }, 900);
    }

    /** كارت بسيط في النص (نفس فكرة v6.7.1): نص كبير على خلفية مدوّرة */
    private void showFallback(int mode, long durMs) {
        String msg = src.info("msg");
        String text;
        if (mode == TvPreview.GREET) {
            String gm = greetRef == null ? "" : (greetRef.msg == null || greetRef.msg.isEmpty() ? greetRef.name : greetRef.msg);
            text = gm == null || gm.isEmpty() ? c.getString(com.zekr.core.R.string.tv_greet_msg) : gm;
        } else if (msg != null && !msg.isEmpty()) text = msg;
        else {
            String nm = src.info("adhan");
            String pr = (nm == null || nm.isEmpty()) ? c.getString(com.zekr.core.R.string.tv_default_prayer) : nm.split(" ")[0];
            text = c.getString(com.zekr.core.R.string.tv_adhan_fmt, pr);
        }
        TextView t = new TextView(c);
        t.setText(text);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(Color.WHITE);
        t.setTextSize(Math.max(18, src.pi("psize")));
        t.setPadding(60, 34, 60, 34);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6102030);
        bg.setCornerRadius(40);
        bg.setStroke(4, 0xFFFFD54F);
        t.setBackground(bg);
        if (!addCentered(t, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)) {
            throw new RuntimeException("popup fallback add failed");
        }
        fallback = t;
        current = t;
        hideAt = System.currentTimeMillis() + Math.max(3000L, durMs);
    }

    void hide() {
        if (pv != null) { try { wm.removeView(pv); } catch (Exception ignored) {} }
        if (fallback != null) { try { wm.removeView(fallback); } catch (Exception ignored) {} }
        pv = null;
        fallback = null;
        current = null;
    }

    @Override public void tick(long now) {
        if (current != null && now >= hideAt) hide();
    }

    @Override public void stop() { hide(); }
}
