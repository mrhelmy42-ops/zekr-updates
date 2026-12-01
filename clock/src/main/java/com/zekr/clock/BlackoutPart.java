package com.zekr.clock;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * «إغلاق وكتم الشاشة»: نافذة سودا بملء الشاشة فوق كل حاجة + كتم الصوت + إيقاف الميديا. أي زر أو لمسة من الريموت الحقيقي بتقفلها.
 * ملحوظة: أندرويد ما بيسمحش لتطبيق عادي يبعت أمر HDMI-CEC، فمفيش إيقاف حقيقي للتلفزيون.
 */
final class BlackoutPart implements Part {
    private final Context c;
    private final WindowManager wm;
    private View v;
    private boolean muted;
    private long nextTop = 0;

    BlackoutPart(Context c, WindowManager wm) {
        this.c = c;
        this.wm = wm;
    }

    @Override public boolean start() { return true; }

    private WindowManager.LayoutParams lp() {
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1, type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.OPAQUE);
        p.screenBrightness = 0.01f;
        return p;
    }

    void set(boolean on) {
        if (on) show(); else hide();
    }

    private void show() {
        if (v != null) return;
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(Color.BLACK);
        f.setFocusable(true);
        f.setFocusableInTouchMode(true);
        f.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { hide(); } });
        f.setOnKeyListener(new View.OnKeyListener() {
            @Override public boolean onKey(View x, int code, KeyEvent e) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) { hide(); return true; }
                return false;
            }
        });
        try {
            wm.addView(f, lp());
            v = f;
            f.requestFocus();
            mute(true);
        } catch (Throwable t) {
            com.zekr.core.CrashLog.log(c, "blackout", t);
        }
    }

    private void hide() {
        if (v != null) { try { wm.removeView(v); } catch (Throwable ignored) {} }
        v = null;
        mute(false);
    }

    @SuppressWarnings("deprecation")
    private void mute(boolean on) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (on == muted) return;
            muted = on;
            if (on) {
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
            }
            if (Build.VERSION.SDK_INT >= 23) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, on ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
            else am.setStreamMute(AudioManager.STREAM_MUSIC, on);
        } catch (Throwable ignored) {}
    }

    @Override public void tick(long now) {
        // نفضل فوق أي نافذة اتضافت بعدنا (كارت أذان/مؤقت بيظهر فوقنا عادي لأنه أحدث)
        if (v != null && now >= nextTop) {
            nextTop = now + 15000L;
            try { wm.updateViewLayout(v, lp()); } catch (Throwable ignored) {}
        }
    }

    @Override public void stop() { hide(); }
}
