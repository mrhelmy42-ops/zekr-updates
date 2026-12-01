package com.zekr.clock;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import com.zekr.core.Prefs;

/**
 * خدمة إمكانية الوصول (لازم المستخدم يفعّلها): بتخلّي حافظ الشاشة يعرف آخر مرة اتضغط فيها زر،
 * وبتدعم اختصارات الريموت (ضغطات سريعة متكررة على زر تشغّل وظيفة). الضغط العادي والمطوّل بيعدّوا للرسيفر زي ما هما.
 */
public class KeyService extends AccessibilityService {
    static final String[] ACT_A = {null, OverlayService.A_TOGGLE, OverlayService.A_THEME, OverlayService.A_DHIKR,
            OverlayService.A_TIMES, OverlayService.A_GREET, OverlayService.A_SAVER, OverlayService.A_SAVER_OFF};
    static final long[] WIN = {1000, 1500, 2000};

    public static volatile boolean alive = false;
    static volatile long lastKeyAt = System.currentTimeMillis();
    private int lastKey = -1, count = 0, consumeUp = -1;
    private long lastT = 0;

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        alive = true;
        lastKeyAt = System.currentTimeMillis();
    }

    @Override public boolean onUnbind(Intent i) {
        alive = false;
        return super.onUnbind(i);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}

    @Override public void onInterrupt() {}

    @Override protected boolean onKeyEvent(KeyEvent e) {
        lastKeyAt = System.currentTimeMillis();
        int kc = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_UP) {
            if (kc == consumeUp) { consumeUp = -1; return true; }
            return SaverPart.showing; // أثناء حافظ الشاشة: الضغطة اللي بتصحّيه ماتوصلش للرسيفر
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (SaverPart.showing) { consumeUp = kc; return true; }
        if (!Prefs.b(this, "keysOn")) return false;
        int slot = 0;
        for (int i = 1; i <= 4; i++) if (Prefs.g(this, "k" + i) == kc) slot = i;
        if (slot == 0) { count = 0; lastKey = -1; return false; }
        if (e.getRepeatCount() > 0) { count = 0; lastKey = -1; return false; } // ضغط مطوّل: يعدّي للرسيفر
        long now = SystemClock.uptimeMillis();
        if (kc == lastKey && now - lastT <= WIN[Prefs.g(this, "keyWin")]) count++; else count = 1;
        lastKey = kc;
        lastT = now;
        if (count >= Prefs.g(this, "keyN")) {
            count = 0;
            lastKey = -1;
            consumeUp = kc;
            fire(Prefs.g(this, "a" + slot));
            return true;
        }
        return false;
    }

    private void fire(int action) {
        if (action <= 0 || action >= ACT_A.length || !Prefs.b(this, "enabled")) return;
        OverlayService.launch(this, ACT_A[action]);
    }
}
