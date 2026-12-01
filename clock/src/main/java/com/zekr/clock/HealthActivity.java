package com.zekr.clock;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Boot;
import com.zekr.core.Lang;
import com.zekr.core.Prefs;
import com.zekr.core.Safe;
import com.zekr.core.SsPhotos;
import com.zekr.core.Ui;
import com.zekr.core.Updater;
import com.zekr.core.time.PrayerTimes;
import com.zekr.core.time.Prayers;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;

/** الفحص الصحي: كل حاجة لازم تشتغل عشان الساعة تشتغل (✔ تمام، ⚠ تنبيه، ✖ مشكلة) مع سبب وحل لكل واحدة */
public class HealthActivity extends Activity {
    private static final int OK = 0, WARN = 1, BAD = 2;
    private LinearLayout list;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 20));
        sv.addView(root);
        TextView t = Ui.text(this, getString(R.string.hc_title), 24, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        root.addView(Ui.button(this, getString(R.string.hc_rerun), this::run));
        root.addView(Ui.button(this, getString(R.string.hc_safe_off), () -> { Safe.exit(this); OverlayService.restart(this); android.widget.Toast.makeText(this, "OK", android.widget.Toast.LENGTH_SHORT).show(); run(); }));
        setContentView(sv);
        run();
    }

    private void add(int label, int state, String detail) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF16213A);
        g.setCornerRadius(Ui.dp(this, 10));
        r.setBackground(g);
        String icon = state == OK ? "\u2714 " : state == WARN ? "\u26A0 " : "\u2716 ";
        int col = state == OK ? 0xFF4ADE80 : state == WARN ? 0xFFFBBF24 : 0xFFF87171;
        r.addView(Ui.text(this, icon + getString(label), 17, col));
        if (detail != null && !detail.isEmpty()) {
            TextView d = Ui.text(this, detail, 13, 0xFF94A3B8);
            r.addView(d);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 6);
        list.addView(r, lp);
    }

    private void run() {
        list.removeAllViews();
        boolean draw = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        add(R.string.hc_overlay, draw ? OK : BAD, draw ? "" : getString(R.string.hc_overlay_fix));
        boolean en = Prefs.raw(this, "enabled") != 0;
        add(R.string.hc_enabled, en ? OK : WARN, en ? "" : getString(R.string.hc_enabled_fix));
        boolean live = ClockPart.isLive();
        add(R.string.hc_live, live ? OK : (en && draw ? BAD : WARN), live ? "" : getString(R.string.hc_live_fix));
        boolean bat = true;
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            bat = pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
        }
        add(R.string.hc_battery, bat ? OK : WARN, bat ? "" : getString(R.string.hc_battery_fix));
        boolean safe = Safe.on(this);
        add(R.string.hc_safe, safe ? BAD : OK, safe ? getString(R.string.hc_safe_fix) : "");
        // مواقيت الصلاة
        try {
            long[] t = Prayers.today(this, Calendar.getInstance());
            boolean sane = t[PrayerTimes.FAJR] > 0 && t[PrayerTimes.FAJR] < t[PrayerTimes.DHUHR] && t[PrayerTimes.DHUHR] < t[PrayerTimes.ASR]
                    && t[PrayerTimes.ASR] < t[PrayerTimes.MAGHRIB] && t[PrayerTimes.MAGHRIB] < t[PrayerTimes.ISHA];
            add(R.string.hc_prayer, sane ? OK : BAD, Prayers.oneLine(this));
        } catch (Throwable e) {
            add(R.string.hc_prayer, BAD, String.valueOf(e));
        }
        add(R.string.hc_photos, OK, SsPhotos.list(this).length + " / " + SsPhotos.MAX);
        add(R.string.hc_boot, OK, "recv " + sec(Boot.get(this, "recv")) + " \u2022 svc " + sec(Boot.get(this, "svc")) + " \u2022 clock " + sec(Boot.get(this, "first"))
                + "\n" + Boot.lastNote(this));
        add(R.string.hc_log, OK, logTail());
        // الشبكة (في thread)
        final String ip = RemoteServer.ip(this);
        add(R.string.hc_ip, "?".equals(ip) || ip.startsWith("0.") ? WARN : OK, ip + ":" + RemoteServer.PORT + "   PIN " + RemoteServer.pin(this));
        new Thread(() -> {
            final boolean srv = ping();
            final String upd = updateCheck();
            runOnUiThread(() -> {
                if (isFinishing()) return;
                add(R.string.hc_server, srv ? OK : (en ? BAD : WARN), srv ? "" : getString(R.string.hc_server_fix));
                add(R.string.hc_internet, upd == null ? OK : WARN, upd == null ? "" : upd);
            });
        }).start();
    }

    private String sec(long ms) { return ms < 0 ? "\u2014" : (ms / 1000) + "s"; }

    private boolean ping() {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL("http://127.0.0.1:" + RemoteServer.PORT + "/api/ping").openConnection();
            h.setConnectTimeout(2000);
            h.setReadTimeout(2000);
            return h.getResponseCode() == 200;
        } catch (Exception e) { return false; }
    }

    /** null = تمام، غير كده نص المشكلة (بنفس شهادات شاشة التحديثات المضمّنة، فبيشتغل على أندرويد 7) */
    private String updateCheck() {
        try {
            Updater.fetchSecure(this, Updater.updateUrl(this) + "?t=" + System.currentTimeMillis(), 200000);
            return null;
        } catch (Exception e) { return e.getClass().getSimpleName() + ": " + e.getMessage(); }
    }

    private String logTail() {
        File f = new File(getFilesDir(), "zekr_log.txt");
        if (!f.exists()) return getString(R.string.hc_log_none);
        try {
            BufferedReader r = new BufferedReader(new FileReader(f));
            String l, last = "";
            int n = 0;
            while ((l = r.readLine()) != null) if (l.length() > 12 && Character.isDigit(l.charAt(0))) { last = l; n++; }
            r.close();
            return n + " \u2022 " + (last.length() > 160 ? last.substring(0, 160) : last);
        } catch (Exception e) { return String.valueOf(e); }
    }
}
