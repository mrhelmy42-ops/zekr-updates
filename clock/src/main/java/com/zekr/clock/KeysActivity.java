package com.zekr.clock;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.zekr.core.Prefs;
import com.zekr.core.R;
import com.zekr.core.Texts;
import com.zekr.core.Ui;
import com.zekr.core.schema.Schema;
import com.zekr.core.schema.Setting;

/**
 * اختصارات أزرار الريموت الحقيقي (ريموت التلفزيون/الرسيفر): بتختار زر بالضغط عليه («اتعلّم الزر»)
 * وبتختار له مهمة (حافظ الشاشة فورًا / إظهار-إخفاء الساعة / ذكر عشوائي / ثيم / مواقيت / تهنئة).
 * الالتقاط بيشتغل بطريقتين: أزرار الميديا من غير أي إذن (MediaKeysPart)، وكل الأزرار والضغطات المتكررة
 * لو فعّلت خدمة إمكانية الوصول (KeyService) من الصف الأول.
 */
public class KeysActivity extends Activity {
    private LinearLayout root;
    private int learnSlot = 0;
    private TextView learnHint;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(com.zekr.core.Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20));
        root.setLayoutDirection(com.zekr.core.Lang.direction(this));
        sv.addView(root);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        root.removeAllViews();
        TextView t = Ui.text(this, getString(R.string.keys_title), 26, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        root.addView(Ui.text(this, getString(R.string.keys_tip), 14, 0xFF94A3B8));
        learnHint = Ui.text(this, "", 16, 0xFF9AE6B4);
        learnHint.setGravity(Gravity.CENTER);
        root.addView(learnHint);

        // ١) إمكانية الوصول (اختيارية: للضغطات المتكررة على أي زر)
        root.addView(Ui.stepRow(this, getString(R.string.keys_a11y), new Ui.Step() {
            @Override public String value() { return getString(A11y.isOn(KeysActivity.this) ? R.string.keys_a11y_on : R.string.keys_a11y_off); }
            @Override public void step(int dir) { if (!A11y.isOn(KeysActivity.this)) A11y.enable(KeysActivity.this); }
        }));
        // ٢) تشغيل + عدد الضغطات + سرعتها
        for (String k : new String[]{"keysOn", "keyN", "keyWin"}) addSetting(Schema.get(k));
        // ٣) أربع خانات: الزر + المهمة
        for (int i = 1; i <= 4; i++) {
            final int n = i;
            root.addView(Ui.stepRow(this, getString(R.string.keys_slot, n), new Ui.Step() {
                @Override public String value() { return keyName(Prefs.raw(KeysActivity.this, "k" + n)); }
                @Override public void step(int dir) { startLearn(n); }
            }));
            addSetting(Schema.get("a" + i));
        }
        root.addView(Ui.button(this, getString(R.string.row_start_saver), () -> OverlayService.launch(this, OverlayService.A_SAVER)));
    }

    private void addSetting(final Setting s) {
        if (s == null) return;
        root.addView(Ui.stepRow(this, Texts.label(this, s), new Ui.Step() {
            @Override public String value() { return Texts.value(KeysActivity.this, s, Prefs.raw(KeysActivity.this, s.key)); }
            @Override public void step(int dir) {
                if (s.pro && !com.zekr.core.Pro.on(KeysActivity.this)) return;
                int cur = Prefs.raw(KeysActivity.this, s.key), nv;
                if (s.type == Setting.BOOL) nv = cur == 0 ? 1 : 0;
                else if (s.type == Setting.INT) nv = Math.max(s.uiMin, Math.min(s.uiMax, cur + dir * s.step));
                else { int n = com.zekr.core.schema.Lists.size(s.list); nv = n > 0 ? (cur + dir + n) % n : cur; }
                Prefs.s(KeysActivity.this, s.key, nv);
            }
        }));
    }

    private void startLearn(int slot) {
        learnSlot = slot;
        if (learnHint != null) learnHint.setText(getString(R.string.keys_learning, slot));
    }

    /** dispatchKeyEvent (مش onKeyDown) علشان نلتقط الزر قبل ما الصف المركّز ياخد الأسهم */
    @Override public boolean dispatchKeyEvent(KeyEvent ev) {
        if (learnSlot > 0 && ev.getAction() == KeyEvent.ACTION_DOWN) {
            int kc = ev.getKeyCode();
            if (kc == KeyEvent.KEYCODE_BACK) { learnSlot = 0; if (learnHint != null) learnHint.setText(""); return true; }
            if (ev.getRepeatCount() > 0) return true;
            Prefs.s(this, "k" + learnSlot, kc);
            Prefs.s(this, "keysOn", 1);
            Toast.makeText(this, getString(R.string.keys_saved, keyName(kc)), Toast.LENGTH_LONG).show();
            learnSlot = 0;
            draw();
            return true;
        }
        return super.dispatchKeyEvent(ev);
    }

    private String keyName(int kc) {
        switch (kc) {
            case KeyEvent.KEYCODE_PROG_RED: return getString(R.string.key_red);
            case KeyEvent.KEYCODE_PROG_GREEN: return getString(R.string.key_green);
            case KeyEvent.KEYCODE_PROG_YELLOW: return getString(R.string.key_yellow);
            case KeyEvent.KEYCODE_PROG_BLUE: return getString(R.string.key_blue);
            default: return KeyEvent.keyCodeToString(kc).replace("KEYCODE_", "");
        }
    }
}
