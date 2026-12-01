package com.zekr.core;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** شاشة اشتراك Pro على الساعة: كود الجهاز + حالة الترخيص + إدخال كود التفعيل (الكود بيتولّد برّه التطبيق بأداة الناشر) */
public class ProActivity extends Activity {
    private TextView status;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 24);
        root.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF000000);
        sv.addView(root);
        setContentView(sv);
        TextView t = Ui.text(this, getString(R.string.pro_title), 26, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        status = Ui.text(this, "", 18, 0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        final String code = Pro.deviceCode(this);
        root.addView(Ui.text(this, getString(R.string.pro_code), 16, 0xFF94A3B8));
        TextView c = Ui.text(this, code, 20, 0xFF39FF14);
        c.setTextIsSelectable(true);
        c.setGravity(Gravity.CENTER);
        root.addView(c);
        root.addView(Ui.button(this, "\uD83D\uDCCB  " + getString(R.string.pro_code), new Runnable() {
            @Override public void run() {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("code", code));
                Toast.makeText(ProActivity.this, code, Toast.LENGTH_SHORT).show();
            }
        }));
        if (Pro.enforced()) root.addView(Ui.button(this, getString(R.string.pro_enter), new Runnable() { @Override public void run() { ask(); } }));
        refresh();
    }

    private void refresh() {
        String s;
        if (!Pro.enforced()) s = getString(R.string.pro_free);
        else if (!Pro.licensed(this)) s = getString(R.string.pro_inactive);
        else s = Pro.expiry(this).isEmpty() ? getString(R.string.pro_life) : getString(R.string.pro_active, Pro.expiry(this));
        status.setText(s);
    }

    private void ask() {
        final EditText e = new EditText(this);
        e.setHint(R.string.pro_hint);
        e.setSingleLine(true);
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(R.string.pro_enter).setView(e)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    int r = Pro.activate(this, e.getText().toString());
                    Toast.makeText(this, r == ProLogic.OK ? R.string.pro_ok : r == ProLogic.EXPIRED ? R.string.pro_expired : R.string.pro_bad, Toast.LENGTH_LONG).show();
                    refresh();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }
}
