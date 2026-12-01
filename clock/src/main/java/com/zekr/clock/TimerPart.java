package com.zekr.clock;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zekr.core.Prefs;
import com.zekr.core.R;
import com.zekr.core.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/**
 * مساعد ست البيت: مؤقتات المطبخ والغسالة. بتتخزّن (مفتاح "timers") فتفضل شغّالة لو الخدمة اتعمل لها restart.
 * لما يخلص مؤقت بيظهر تنبيه في نص الشاشة + صوت متكرر، ومبيختفيش إلا بالضغط على OK (أو لمس الشاشة).
 */
final class TimerPart implements Part {
    private static final String KEY = "timers";
    private final Context c;
    private final WindowManager wm;
    private View alert;
    private TextView body;
    private ToneGenerator tone;
    private long nextToneAt = 0, nextCheck = 0;
    private final ArrayList<String> ringing = new ArrayList<>();

    TimerPart(Context c, WindowManager wm) {
        this.c = c;
        this.wm = wm;
    }

    // ---- التخزين (متزامن علشان الريموت والخدمة) ----
    static synchronized void add(Context c, String name, int min) {
        try {
            String n = name == null ? "" : name.trim();
            if (n.length() > 40) n = n.substring(0, 40);
            if (n.isEmpty()) n = "\u23F0";
            JSONArray a = new JSONArray(Prefs.sp(c).getString(KEY, "[]"));
            if (a.length() >= 12) return;
            long now = System.currentTimeMillis();
            a.put(new JSONObject().put("id", now).put("n", n).put("e", now + Math.max(1, Math.min(600, min)) * 60000L));
            Prefs.sp(c).edit().putString(KEY, a.toString()).commit();
        } catch (Exception ignored) {}
    }

    static synchronized void clearAll(Context c) { Prefs.sp(c).edit().remove(KEY).commit(); }

    static synchronized String json(Context c) {
        StringBuilder sb = new StringBuilder("[");
        try {
            JSONArray a = new JSONArray(Prefs.sp(c).getString(KEY, "[]"));
            long now = System.currentTimeMillis();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (i > 0) sb.append(',');
                sb.append("{\"id\":").append(o.getLong("id")).append(",\"n\":").append(com.zekr.core.net.SchemaJson.esc(o.getString("n")))
                        .append(",\"left\":").append(Math.max(0, (o.getLong("e") - now) / 1000)).append('}');
            }
        } catch (Exception ignored) {}
        return sb.append(']').toString();
    }

    private static synchronized ArrayList<String> takeExpired(Context c, long now) {
        ArrayList<String> done = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Prefs.sp(c).getString(KEY, "[]"));
            JSONArray keep = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (o.getLong("e") <= now) done.add(o.getString("n")); else keep.put(o);
            }
            if (!done.isEmpty()) Prefs.sp(c).edit().putString(KEY, keep.toString()).commit();
        } catch (Exception ignored) {}
        return done;
    }

    @Override public boolean start() { return true; }

    @Override public void tick(long now) {
        if (now >= nextCheck) {
            nextCheck = now + 1000L;
            ArrayList<String> d = takeExpired(c, now);
            if (!d.isEmpty()) {
                ringing.addAll(d);
                show();
            }
        }
        if (alert != null && now >= nextToneAt) {
            nextToneAt = now + 2000L;
            try {
                if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
                tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 700);
            } catch (Throwable ignored) {}
        }
    }

    private String text() {
        StringBuilder sb = new StringBuilder();
        for (String n : ringing) { if (sb.length() > 0) sb.append('\n'); sb.append(c.getString(R.string.tm_done, n)); }
        return sb.toString();
    }

    private void show() {
        if (alert != null) { body.setText(text()); return; }
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int pad = Ui.dp(c, 32);
        box.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2101828);
        bg.setCornerRadius(Ui.dp(c, 24));
        bg.setStroke(Ui.dp(c, 3), 0xFFFFD700);
        box.setBackground(bg);
        TextView ic = new TextView(c);
        ic.setText("\u23F0");
        ic.setTextSize(56);
        ic.setGravity(Gravity.CENTER);
        box.addView(ic);
        body = new TextView(c);
        body.setTextColor(0xFFFFFFFF);
        body.setTextSize(34);
        body.setTypeface(Typeface.DEFAULT_BOLD);
        body.setGravity(Gravity.CENTER);
        body.setText(text());
        box.addView(body);
        TextView hint = new TextView(c);
        hint.setTextColor(0xFFFFD700);
        hint.setTextSize(22);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(c, 16), 0, 0);
        hint.setText(R.string.tm_ok);
        box.addView(hint);
        box.setFocusable(true);
        box.setFocusableInTouchMode(true);
        box.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismiss(); } });
        box.setOnKeyListener(new View.OnKeyListener() {
            @Override public boolean onKey(View v, int code, KeyEvent e) {
                if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
                if (code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER
                        || code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BACK) { dismiss(); return true; }
                return false;
            }
        });
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        int sw = c.getResources().getDisplayMetrics().widthPixels;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(Math.min(sw - Ui.dp(c, 32), (int) (sw * 0.75f)), -2, type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        try {
            wm.addView(box, lp);
            alert = box;
            box.requestFocus();
            nextToneAt = 0;
        } catch (Throwable t) {
            com.zekr.core.CrashLog.log(c, "timer alert", t);
        }
    }

    private void dismiss() {
        ringing.clear();
        if (alert != null) { try { wm.removeView(alert); } catch (Throwable ignored) {} }
        alert = null;
        body = null;
        if (tone != null) { try { tone.release(); } catch (Throwable ignored) {} tone = null; }
    }

    @Override public void stop() { dismiss(); }
}
