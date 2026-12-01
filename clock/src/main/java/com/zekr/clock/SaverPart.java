package com.zekr.clock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.view.View;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import com.zekr.core.Prefs;
import com.zekr.core.SsPhotos;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.AdhkarStore;

import java.io.File;
import java.util.List;
import java.util.Random;

/**
 * حافظ الشاشة: لما ما حدش يضغط زرار فترة (بدون إمكانية الوصول: الخمول = مفيش صوت شغّال، وأي زرار بيقفلها؛ ومعاها بتعتمد على آخر ضغطة) بتتغطّى الشاشة بتعتيم +
 * ساعة وتاريخ (+ ذكر + صور من الموبايل). أي ضغطة زرار بتشيله. نفس رسم المعاينة (TvPreview وضع SAVER).
 */
final class SaverPart implements Part {
    static final int[] IDLE = {1, 2, 5, 10, 15, 30};
    static final int[] PHOTO_SEC = {10, 20, 30, 60};
    static volatile boolean showing = false;

    private final Context c;
    private final WindowManager wm;
    private final ClockSource src;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private TvPreview pv;
    private boolean added = false, test = false;
    private long shownAt, testEnd, photoAt, dhikrAt, moveAt, minAt;
    private int photoIdx = 0, dhikrIdx = 0, moveIdx = 0;
    /** من غير خدمة إمكانية الوصول: «الخمول» = مفيش صوت شغّال، والإغلاق بأي زرار/لمسة على نافذة بتاخد الفوكس */
    private long lastActive = System.currentTimeMillis();
    private boolean dismissed = false;
    private boolean viaKeys = true, wasPlaying = false;
    private final AudioManager.OnAudioFocusChangeListener focusL = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int i) {}
    };

    SaverPart(Context c, WindowManager wm, ClockSource src) {
        this.c = c;
        this.wm = wm;
        this.src = src;
    }

    @Override public boolean start() { return true; }

    /** تجربة يدوية ١٥ ثانية (من غير ما نحتاج خدمة إمكانية الوصول) */
    private boolean forced = false;

    /** تشغيل فوري (اختصار/أمر من الريموت) حتى لو الحافظ مقفول؛ بيتقفل بأي زرار أو لمسة */
    void forceShow() {
        if (pv != null) return;
        forced = true;
        show(System.currentTimeMillis());
    }

    /** إحياء الشاشة: يقفل الحافظ فورًا (اختصار/أمر من الريموت) */
    void dismiss() { if (pv != null) hide(); }

    void test() {
        if (pv != null) return;
        test = true;
        testEnd = System.currentTimeMillis() + 15000L;
        show(System.currentTimeMillis());
    }

    private void mediaKey(int code) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        } catch (Exception ignored) {}
    }

    /** إيقاف الميديا مؤقتًا (زر pause + طلب فوكس الصوت) لو في حاجة شغّالة، ونفتكر نكمّلها بعد كده */
    private void pauseMedia() {
        wasPlaying = false;
        if (!Prefs.b(c, "ssPause")) return;
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null || !am.isMusicActive()) return;
            wasPlaying = true;
            mediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE);
            am.requestAudioFocus(focusL, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        } catch (Exception ignored) {}
    }

    private void resumeMedia() {
        if (!wasPlaying) return;
        wasPlaying = false;
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) am.abandonAudioFocus(focusL);
        } catch (Exception ignored) {}
        mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY);
    }

    private void show(long now) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int W = dm.widthPixels, H = dm.heightPixels;
        shownAt = now;
        photoAt = 0;
        dhikrAt = now;
        moveAt = now + 45000L;
        minAt = now + 60000L;
        src.saverBmp = null;
        pv = new TvPreview(c, src.sized(Math.max(1, Math.round(W / dm.density)), Math.max(1, Math.round(H / dm.density))));
        pv.setTransparent(true);
        pv.setMode(TvPreview.SAVER);
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        viaKeys = KeyService.alive;
        dismissed = false;
        int fl = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (viaKeys || test) fl |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(W, H, type, fl, PixelFormat.TRANSLUCENT);
        if (!viaKeys && !test) {
            pv.setFocusable(true);
            pv.setFocusableInTouchMode(true);
            pv.setOnKeyListener(new View.OnKeyListener() {
                @Override public boolean onKey(View v, int code, KeyEvent e) { dismissed = true; return true; }
            });
            pv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { dismissed = true; }
            });
        }
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        try {
            wm.addView(pv, lp);
            if (!test) pauseMedia();
            if (!viaKeys && !test) pv.requestFocus();
            added = true;
            showing = true;
            pv.setAlpha(0f);
            pv.animate().alpha(1f).setDuration(600).start();
        } catch (Exception e) {
            pv = null;
            test = false;
        }
    }

    private void hide() {
        forced = false;
        final TvPreview v = pv;
        pv = null;
        showing = false;
        test = false;
        src.saverBmp = null;
        resumeMedia();
        KeyService.lastKeyAt = System.currentTimeMillis();
        lastActive = KeyService.lastKeyAt;
        if (v != null && added) {
            added = false;
            v.animate().alpha(0f).setDuration(400).withEndAction(new Runnable() {
                @Override public void run() { try { wm.removeView(v); } catch (Exception ignored) {} }
            }).start();
        }
    }

    private boolean fetching = false;

    private void nextPhoto(long now) {
        final boolean online = Prefs.b(c, "ssOnline");
        final boolean mine = Prefs.b(c, "ssPhotos");
        String[] l = mine ? SsPhotos.list(c) : new String[0];
        File[] cached = online ? SsPhotos.onlineList(c) : new File[0];
        if (l.length == 0 && cached.length == 0 && !online) return;
        photoAt = now + PHOTO_SEC[Math.max(0, Math.min(3, Prefs.g(c, "ssPhotoSec")))] * 1000L;
        final boolean rnd2 = Prefs.b(c, "ssPhotoRnd");
        final int total = l.length + cached.length;
        final int pick = total == 0 ? -1 : (rnd2 ? rnd.nextInt(total) : (photoIdx++) % total);
        final File f = pick < 0 ? null : (pick < l.length ? new File(SsPhotos.dir(c), l[pick]) : cached[pick - l.length]);
        final boolean fetchNew = online && !fetching;
        final DisplayMetrics dm = c.getResources().getDisplayMetrics();
        if (fetchNew) fetching = true;
        new Thread(new Runnable() {
            @Override public void run() {
                File use = f;
                if (fetchNew) {
                    try {
                        // picsum.photos: صور مجانية عالية الدقة (عشوائية، أغلبها مناظر طبيعية) بنفس الاتصال الآمن بشهادات مضمّنة
                        byte[] b = com.zekr.core.Updater.fetchSecure(c, "https://picsum.photos/1280/720?random=" + System.currentTimeMillis(), 3000000);
                        File nf = SsPhotos.addOnline(c, b);
                        if (nf != null) use = nf;
                    } catch (Exception e) {
                        com.zekr.core.Boot.note(c, "saver online photo failed: " + e);
                    }
                    fetching = false;
                }
                if (use == null) return;
                final Bitmap bm = SsPhotos.decode(use, dm.widthPixels, dm.heightPixels);
                h.post(new Runnable() {
                    @Override public void run() {
                        if (pv == null || bm == null) return;
                        src.saverBmp = bm;
                        pv.refresh();
                    }
                });
            }
        }).start();
    }

    private void update(long now) {
        boolean photos = (Prefs.b(c, "ssPhotos") && SsPhotos.list(c).length > 0) || Prefs.b(c, "ssOnline");
        boolean redraw = false;
        if (photos && now >= photoAt) nextPhoto(now);
        if (Prefs.b(c, "ssDhikr") && now >= dhikrAt) {
            dhikrAt = now + 20000L;
            List<String> az = AdhkarStore.pool(c, src.times(now), now);
            if (!az.isEmpty()) {
                src.dhikrText = az.get((dhikrIdx++) % az.size());
                redraw = true;
            }
        }
        if (now >= moveAt) { // إزاحة بسيطة علشان الشاشة ماتحرقش
            moveAt = now + 45000L;
            DisplayMetrics dm = c.getResources().getDisplayMetrics();
            moveIdx++;
            pv.setSaverShift(Math.round((rnd.nextFloat() - 0.5f) * dm.widthPixels * 0.25f),
                    Math.round((rnd.nextFloat() - 0.5f) * dm.heightPixels * 0.2f));
            redraw = true;
        }
        if (now >= minAt) { minAt = now + 60000L; redraw = true; } // الدقيقة اتغيّرت
        if (redraw) pv.refresh();
    }

    private boolean musicActive() {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            return am != null && am.isMusicActive();
        } catch (Exception e) { return false; }
    }

    @Override public void tick(long now) {
        if (pv == null) {
            if (!Prefs.b(c, "ssOn")) return;
            long idleSince;
            if (KeyService.alive) idleSince = KeyService.lastKeyAt;
            else {
                if (musicActive()) lastActive = now;
                idleSince = lastActive;
            }
            if (now - idleSince >= IDLE[Prefs.g(c, "ssIdle")] * 60000L) show(now);
            return;
        }
        if ((!Prefs.b(c, "ssOn") && !test && !forced) || (viaKeys && KeyService.lastKeyAt > shownAt) || dismissed || (test && now >= testEnd)) {
            hide();
            return;
        }
        update(now);
    }

    @Override public void stop() {
        resumeMedia();
        if (pv != null && added) {
            try { wm.removeView(pv); } catch (Exception ignored) {}
        }
        pv = null;
        added = false;
        showing = false;
    }
}
