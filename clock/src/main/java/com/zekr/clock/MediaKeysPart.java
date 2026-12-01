package com.zekr.clock;

import android.content.Context;
import android.content.Intent;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.view.KeyEvent;

import com.zekr.core.Prefs;

/**
 * بديل اختصارات الريموت من غير خدمة إمكانية الوصول: جلسة وسائط (MediaSession) بتستقبل أزرار الميديا
 * (تشغيل/إيقاف، التالي، السابق، ...) لما ما يكونش في مشغّل صوت شغّال. نفس منطق «ضغطات سريعة متكررة» ونفس خانات الاختصارات.
 * حدود: بتوصل أزرار الميديا بس (مش أزرار الصوت ولا الألوان)، وبتختفي لو مشغّل تاني أخد الجلسة. بتشتغل لما keysOn شغّال ومفيش KeyService.
 */
final class MediaKeysPart implements Part {
    private final Context c;
    private MediaSession ms;
    private int lastKey = -1, count = 0;
    private long lastT = 0;

    MediaKeysPart(Context c) { this.c = c; }

    @Override public boolean start() { return true; }

    private boolean wanted() { return Prefs.b(c, "keysOn") && !KeyService.alive && Prefs.b(c, "enabled"); }

    private void open() {
        try {
            ms = new MediaSession(c, "zekr-keys");
            ms.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            ms.setCallback(new MediaSession.Callback() {
                @Override public boolean onMediaButtonEvent(Intent i) {
                    KeyEvent e = i == null ? null : (KeyEvent) i.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                    if (e != null && key(e)) return true;
                    return super.onMediaButtonEvent(i);
                }
            });
            ms.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_STOP).setState(PlaybackState.STATE_PAUSED, 0, 1f).build());
            ms.setActive(true);
        } catch (Exception e) {
            close();
        }
    }

    private void close() {
        if (ms != null) {
            try { ms.setActive(false); ms.release(); } catch (Exception ignored) {}
            ms = null;
        }
    }

    /** نفس منطق KeyService: true = الضغطة اتستهلكت */
    private boolean key(KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (SaverPart.showing) { KeyService.lastKeyAt = System.currentTimeMillis(); return true; }
        int kc = e.getKeyCode(), slot = 0;
        for (int i = 1; i <= 4; i++) if (Prefs.g(c, "k" + i) == kc) slot = i;
        if (slot == 0 || e.getRepeatCount() > 0) { count = 0; lastKey = -1; return false; }
        long now = SystemClock.uptimeMillis();
        if (kc == lastKey && now - lastT <= KeyService.WIN[Prefs.g(c, "keyWin")]) count++; else count = 1;
        lastKey = kc;
        lastT = now;
        if (count >= Prefs.g(c, "keyN")) {
            count = 0;
            lastKey = -1;
            int a = Prefs.g(c, "a" + slot);
            if (a > 0 && a < KeyService.ACT_A.length) OverlayService.launch(c, KeyService.ACT_A[a]);
            return true;
        }
        return false;
    }

    @Override public void tick(long now) {
        boolean w = wanted();
        if (w && ms == null) open();
        else if (!w && ms != null) close();
    }

    @Override public void stop() { close(); }
}
