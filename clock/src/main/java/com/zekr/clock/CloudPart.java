package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Boot;
import com.zekr.core.Cloud;
import com.zekr.core.Prefs;
import com.zekr.core.Style;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * التحكم من خارج البيت: بنسأل Firebase REST كل ٦ ثواني (لو الميزة مفعّلة) وننفّذ أوامر الريموت: رسالة طوارئ، إغلاق/تشغيل الشاشة،
 * حافظ الشاشة، مؤقت. الأمر بيتمسح بعد ما نقراه، والأوامر الأقدم من ١٠ دقايق بتتجاهل علشان ما تتنفّذش متأخر.
 * (كمان بنحدّث مناسبات النمط المسيحي كل ٦ ساعات لأن تاريخ القيامة بيتغيّر.)
 */
final class CloudPart implements Part {
    private final Context c;
    private final ExecutorService ex = Executors.newSingleThreadExecutor();
    private volatile boolean busy;
    private long nextAt = 0, hbAt = 0, syncAt = 0;
    private long lastId;

    CloudPart(Context c) {
        this.c = c;
        lastId = Prefs.sp(c).getLong("cloudLast", 0);
    }

    @Override public boolean start() { return true; }

    @Override public void tick(long now) {
        if (now >= syncAt) { syncAt = now + 6 * 3600000L; try { Style.sync(c); } catch (Throwable ignored) {} }
        if (busy || now < nextAt || !Cloud.on(c)) return;
        nextAt = now + 6000L;
        busy = true;
        final boolean hb = now >= hbAt;
        if (hb) hbAt = now + 30000L;
        ex.execute(new Runnable() {
            @Override public void run() {
                try {
                    poll();
                    if (hb) Cloud.heartbeat(c);
                } catch (Throwable t) {
                    Boot.note(c, "cloud: " + t.getClass().getSimpleName()); // من غير نص الخطأ علشان الرابط ما يتسرّبش
                } finally {
                    busy = false;
                }
            }
        });
    }

    private void poll() throws Exception {
        String txt = Cloud.peek(c);
        if (txt == null || txt.length() < 3 || "null".equals(txt.trim())) return;
        try {
            JSONObject o = new JSONObject(txt);
            long id = o.optLong("id", 0), t = o.optLong("t", 0);
            if (id != 0 && id != lastId) {
                lastId = id;
                Prefs.sp(c).edit().putLong("cloudLast", id).commit();
                if (t != 0 && Math.abs(System.currentTimeMillis() - t) < 10 * 60000L) exec(o);
                else Boot.note(c, "cloud: stale command ignored");
            }
        } finally {
            Cloud.clear(c);
        }
    }

    private void exec(JSONObject o) {
        String a = o.optString("a", "");
        if ("msg".equals(a)) {
            String text = o.optString("text", "").trim();
            if (text.isEmpty() || text.length() > 200) return;
            OverlayService.sendMsg(c, text, Math.max(3, Math.min(60, o.optInt("sec", 15))));
        } else if ("screen_off".equals(a)) OverlayService.launch(c, OverlayService.A_SCR_OFF);
        else if ("screen_on".equals(a)) OverlayService.launch(c, OverlayService.A_SCR_ON);
        else if ("saver".equals(a)) OverlayService.launch(c, OverlayService.A_SAVER);
        else if ("saver_off".equals(a)) OverlayService.launch(c, OverlayService.A_SAVER_OFF);
        else if ("timer".equals(a)) TimerPart.add(c, o.optString("text", ""), o.optInt("min", 5));
    }

    @Override public void stop() { ex.shutdownNow(); }
}
