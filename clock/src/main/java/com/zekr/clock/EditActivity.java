package com.zekr.clock;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.zekr.core.Lang;
import com.zekr.core.Prefs;
import com.zekr.core.SettingsActivity;

/**
 * تحريك/تغيير حجم الساعة أو مؤشر الشبكة بأسهم الريموت مباشرة فوق الشاشة (الخلفية شفافة والساعة الحقيقية بتتحرك قدامك).
 * الأسهم: تحريك أو تغيير حجم (الضغط المطوّل بيسرّع) • OK: تبديل الوضع • رجوع: خروج (التغيير بيتحفظ لحظيًا).
 * الـ extra "mode": clock (تحريك الساعة) / size (حجم الساعة) / wifi (مؤشر الشبكة).
 */
public class EditActivity extends Activity {
    private static final int CLOCK_MOVE = 0, CLOCK_SIZE = 1, WIFI_MOVE = 2, WIFI_SIZE = 3;
    private int mode;
    private TextView hint;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String m = getIntent().getStringExtra("mode");
        mode = "size".equals(m) ? CLOCK_SIZE : "wifi".equals(m) ? WIFI_MOVE : CLOCK_MOVE;
        hint = new TextView(this);
        hint.setTextColor(Color.WHITE);
        hint.setBackgroundColor(0xCC000000);
        hint.setGravity(Gravity.CENTER);
        hint.setTextSize(20);
        hint.setPadding(40, 24, 40, 24);
        hint.setLayoutDirection(Lang.direction(this));
        FrameLayout f = new FrameLayout(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = 50;
        f.addView(hint, lp);
        setContentView(f);
        // لازم الساعة (ومؤشر الشبكة لو بنحرّكه) تكون ظاهرة علشان نشوف التغيير قدامنا
        Prefs.s(this, "enabled", 1);
        if (mode >= WIFI_MOVE) Prefs.s(this, "wifiOn", 1);
        OverlayService.launch(this, null);
        updateHint();
    }

    private void updateHint() {
        String name;
        String pos;
        switch (mode) {
            case CLOCK_SIZE: name = getString(R.string.edit_mode_size); break;
            case WIFI_MOVE: name = getString(R.string.edit_mode_wifi); break;
            case WIFI_SIZE: name = getString(R.string.edit_mode_wifi_size); break;
            default: name = getString(R.string.edit_mode_move);
        }
        if (mode >= WIFI_MOVE) {
            pos = Prefs.raw(this, "wifiX") + " , " + Prefs.raw(this, "wifiY") + "   ⬚ " + Prefs.raw(this, "wifiSize");
        } else {
            pos = Prefs.raw(this, "x") + " , " + Prefs.raw(this, "y") + "   ⬚ " + Prefs.raw(this, "w") + " × " + Prefs.raw(this, "h");
        }
        hint.setText(name + "\n" + pos + "\n" + getString(R.string.edit_keys));
    }

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        int step = 15 + Math.min(e.getRepeatCount(), 20) * 5;
        int dx = 0, dy = 0;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_LEFT: dx = -step; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: dx = step; break;
            case KeyEvent.KEYCODE_DPAD_UP: dy = -step; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: dy = step; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (e.getRepeatCount() == 0) {
                    mode = mode == CLOCK_MOVE ? CLOCK_SIZE : mode == CLOCK_SIZE ? CLOCK_MOVE : mode == WIFI_MOVE ? WIFI_SIZE : WIFI_MOVE;
                    updateHint();
                }
                return true;
            default:
                return super.onKeyDown(k, e);
        }
        switch (mode) {
            case CLOCK_MOVE:
                Prefs.s(this, "x", Prefs.raw(this, "x") + dx);
                Prefs.s(this, "y", Prefs.raw(this, "y") + dy);
                break;
            case CLOCK_SIZE:
                Prefs.s(this, "w", Prefs.raw(this, "w") + dx);
                Prefs.s(this, "h", Prefs.raw(this, "h") + dy);
                break;
            case WIFI_MOVE:
                Prefs.s(this, "wifiX", Prefs.raw(this, "wifiX") + dx);
                Prefs.s(this, "wifiY", Prefs.raw(this, "wifiY") + dy);
                break;
            default: // حجم المؤشر: فوق/تحت
                Prefs.s(this, "wifiSize", Prefs.raw(this, "wifiSize") - dy / 2 + dx / 2);
        }
        updateHint();
        return true;
    }
}
