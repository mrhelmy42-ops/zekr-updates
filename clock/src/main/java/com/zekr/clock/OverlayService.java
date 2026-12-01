package com.zekr.clock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.WindowManager;

import com.zekr.core.Boot;
import com.zekr.core.CrashLog;
import com.zekr.core.Prefs;
import com.zekr.core.Safe;
import com.zekr.core.Themes;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.Prayers;

import java.util.ArrayList;
import java.util.List;

/**
 * خدمة الساعة: بس بتنسّق الأجزاء (Part). كل جزء كلاس لوحده: ClockPart (الساعة) • DhikrPart (الأذكار) •
 * AdhanPart (الأذان) • GreetPart (التهاني) • PopupPart (نافذة الأذان/التهنئة). تتشغّل كخدمة foreground
 * علشان النظام ما يقفلهاش، ولو اتقفلت المنبّه (Watchdog) بيرجّعها.
 */
public class OverlayService extends Service {
    static final String A_TEST_ADHAN = "test_adhan", A_TEST_GREET = "test_greet", A_TEST_DHIKR = "test_dhikr",
            A_TEST_SAVER = "test_saver", A_TOGGLE = "act_toggle", A_THEME = "act_theme", A_DHIKR = "act_dhikr",
            A_TIMES = "act_times", A_GREET = "act_greet", A_HIDE = "act_hide", A_SHOW = "act_show", A_MSG = "remote_msg", A_SAVER = "act_saver", A_TEST_OCC = "test_occ", A_SAVER_OFF = "act_saver_off", A_SCR_OFF = "act_scr_off", A_SCR_ON = "act_scr_on";
    private static final int NOTIF_ID = 7;
    private static final String CHANNEL = "zekr_clock";

    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Part> parts = new ArrayList<>();
    private AdhanPart adhan;
    private GreetPart greet;
    private DhikrPart dhikr;
    private SaverPart saver;
    private BlackoutPart blackout;
    private PopupPart popupRef;
    private ClockSource srcRef;
    private long startedAt;
    private int langAtStart = -1;
    private int attempts = 0;
    private boolean started = false, stableDone = false, firstMarked = false, svcMarked = false;

    /** تشغيل الخدمة صح على كل إصدارات أندرويد (foreground من الخلفية في ٨+) */
    static void launch(Context c, String action) {
        Intent i = new Intent(c, OverlayService.class);
        if (action != null) i.setAction(action);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    /** رسالة على الشاشة (الجزيرة + نص الشاشة) من الريموت أو السحابة */
    static void sendMsg(Context c, String text, int sec) {
        Intent i = new Intent(c, OverlayService.class).setAction(A_MSG).putExtra("text", text).putExtra("sec", sec);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    /** إعادة تشغيل الخدمة في الوضع الطبيعي (بعد الخروج من الوضع الآمن) */
    static void restart(final Context c) {
        c.stopService(new Intent(c, OverlayService.class));
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { @Override public void run() { launch(c, null); } }, 600L);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            for (Part p : parts) {
                try { p.tick(now); } catch (Throwable t) { CrashLog.log(OverlayService.this, p.getClass().getSimpleName(), t); }
            }
            if (langAtStart >= 0 && Prefs.raw(OverlayService.this, "lang") != langAtStart) {
                // اللغة اتغيّرت: نعيد تشغيل الخدمة علشان كل النصوص تتبني بالغة الجديدة
                stopSelf();
                launch(OverlayService.this, null);
                return;
            }
            if (!firstMarked) { firstMarked = true; Boot.mark(OverlayService.this, "first"); }
            if (!stableDone && now - startedAt > com.zekr.core.SafeLogic.STABLE_MS) { stableDone = true; Safe.stable(OverlayService.this); }
            h.postDelayed(this, 500);
        }
    };

    private final Runnable retry = new Runnable() {
        @Override public void run() { startParts(); }
    };

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(com.zekr.core.Lang.wrap(b)); }

    @Override public IBinder onBind(Intent i) { return null; }

    private boolean canDraw(Context c) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
    }

    private Notification notif() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.app_name), NotificationManager.IMPORTANCE_MIN));
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
            b.setPriority(Notification.PRIORITY_MIN);
        }
        b.setSmallIcon(getApplicationInfo().icon)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.clock_notif_text))
                .setOngoing(true);
        return b.build();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        // لازم أول حاجة (أندرويد ٨+ بيقفل الخدمة لو ما بقتش foreground خلال ٥ ثواني)
        try { startForeground(NOTIF_ID, notif()); } catch (Throwable t) { Boot.note(this, "fg: " + t); }
        if (!svcMarked) { svcMarked = true; Boot.mark(this, "svc"); }
        if (!Prefs.b(this, "enabled") || !canDraw(this)) {
            Boot.note(this, "svc stop: enabled=" + Prefs.b(this, "enabled") + " overlay=" + canDraw(this));
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        Watchdog.schedule(this);
        if (langAtStart < 0) langAtStart = Prefs.raw(this, "lang");
        if (parts.isEmpty()) {
            WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            ClockSource src = new ClockSource(this);
            ClockPart clock = new ClockPart(this, wm, src);
            PopupPart popup = new PopupPart(this, wm, src);
            adhan = new AdhanPart(this, src, popup);
            greet = new GreetPart(this, popup);
            dhikr = new DhikrPart(this, src, clock);
            saver = new SaverPart(this, wm, src);
            popupRef = popup;
            srcRef = src;
            parts.add(clock);
            parts.add(new NetPart(this, wm));
            parts.add(new ThemePart(this, src, clock));
            parts.add(saver);
            parts.add(popup);
            parts.add(new IslandPart(this, wm));
            parts.add(dhikr);
            parts.add(adhan);
            parts.add(greet);
            parts.add(new RemoteServer(this));
            parts.add(new MediaKeysPart(this));
            parts.add(new NoticePart(this, src, popup));
            blackout = new BlackoutPart(this, wm);
            parts.add(blackout);
            parts.add(new TimerPart(this, wm));
            parts.add(new CloudPart(this));
            startedAt = System.currentTimeMillis();
            startParts();
        }
        String a = i == null ? null : i.getAction();
        if (a != null && !started) Boot.note(this, "action " + a + " ignored: parts not started yet");
        if (started && a != null) try {
            if (A_TEST_ADHAN.equals(a)) adhan.test();
            else if (A_TEST_GREET.equals(a)) greet.test();
            else if (A_TEST_DHIKR.equals(a) || A_DHIKR.equals(a)) dhikr.test();
            else if (A_TEST_SAVER.equals(a)) saver.test();
            else if (A_SAVER.equals(a)) saver.forceShow();
            else if (A_SAVER_OFF.equals(a)) saver.dismiss();
            else if (A_SCR_OFF.equals(a)) blackout.set(true);
            else if (A_SCR_ON.equals(a)) blackout.set(false);
            else if (A_TEST_OCC.equals(a)) greet.testOccasion(i.getLongExtra("id", 0), i.getStringExtra("name"), i.getStringExtra("msg"));
            else if (A_TOGGLE.equals(a)) ClockPart.manualHide = !ClockPart.manualHide;
            else if (A_HIDE.equals(a)) ClockPart.manualHide = true;
            else if (A_SHOW.equals(a)) ClockPart.manualHide = false;
            else if (A_THEME.equals(a)) Themes.apply(this, Themes.next(Prefs.g(this, "theme")));
            else if (A_GREET.equals(a)) greet.showNow();
            else if (A_TIMES.equals(a)) {
                srcRef.msgText = Prayers.todayText(this);
                srcRef.adhanName = "";
                popupRef.show(TvPreview.PRAYER, null, 12000L);
            } else if (A_MSG.equals(a)) {
                final String text = i.getStringExtra("text") == null ? "" : i.getStringExtra("text");
                final int sec = Math.max(3, i.getIntExtra("sec", 10));
                Boot.note(this, "remote msg len=" + text.length() + " island=" + IslandPart.active(this));
                srcRef.msgText = text;
                // الكارت في منتصف الشاشة دايمًا، والجزيرة كمان لو شغّالة
                srcRef.adhanName = "";
                popupRef.show(TvPreview.PRAYER, null, sec * 1000L);
                IslandPart.post(IslandPart.P_MSG, IslandView.ICON_MSG, text, sec * 1000L);
            }
        } catch (Throwable t) {
            CrashLog.log(this, "action " + a, t);
            Boot.note(this, "action " + a + " failed: " + t);
            android.widget.Toast.makeText(this, "⚠ " + t, android.widget.Toast.LENGTH_LONG).show();
        }
        return START_STICKY;
    }

    /** بيشغّل الأجزاء. لو النظام لسه مش جاهز بعد الإقلاع (مفيش نافذة) بيحاول تاني كل ٥ ثواني لحد دقيقتين */
    private void startParts() {
        boolean ok = true;
        for (Part p : parts) {
            try { ok &= p.start(); } catch (Throwable t) { CrashLog.log(this, "start", t); ok = false; }
        }
        if (ok) {
            started = true;
            Boot.note(this, "running after " + attempts + " retries");
            h.post(tick);
        } else if (++attempts <= 24) {
            Boot.note(this, "window add failed, retry " + attempts);
            h.postDelayed(retry, 5000L);
        } else {
            Boot.note(this, "gave up: window add failed");
            stopForeground(true);
            stopSelf();
        }
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        // لو اتشالت من الأخيرة: المنبّه يرجّعها (الخدمة نفسها بتفضل شغالة عادة)
        if (Prefs.b(this, "enabled")) Watchdog.schedule(this);
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        for (Part p : parts) {
            try { p.stop(); } catch (Throwable ignored) {}
        }
        parts.clear();
        super.onDestroy();
    }
}
