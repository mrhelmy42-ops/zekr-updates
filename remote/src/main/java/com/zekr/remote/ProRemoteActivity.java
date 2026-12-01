package com.zekr.remote;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Lang;
import com.zekr.core.Ui;

import org.json.JSONObject;

/** تفعيل Pro من الموبايل: بنقرا كود جهاز الساعة، وبعد ما الناشر يبعتلك كود التفعيل بتلصقه هنا وبيتبعت للساعة وهي اللي بتتحقق من التوقيع */
public class ProRemoteActivity extends Activity {
    private TextView status, code;
    private EditText token;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        sv.addView(root);
        setContentView(sv);
        TextView t = Ui.text(this, getString(com.zekr.core.R.string.pro_title), 24, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        status = Ui.text(this, "", 16, 0xFFFFFFFF);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        root.addView(Ui.text(this, getString(com.zekr.core.R.string.pro_code), 15, 0xFF94A3B8));
        code = Ui.text(this, "...", 18, 0xFF39FF14);
        code.setTextIsSelectable(true);
        code.setGravity(Gravity.CENTER);
        root.addView(code);
        token = new EditText(this);
        token.setSingleLine(true);
        token.setHint(com.zekr.core.R.string.pro_hint);
        token.setTextColor(0xFFFFFFFF);
        token.setHintTextColor(0xFF64748B);
        root.addView(token);
        root.addView(Ui.button(this, getString(com.zekr.core.R.string.pro_enter), this::activate));
        load();
    }

    private void load() {
        new Thread(() -> {
            try {
                final JSONObject o = new JSONObject(Client.get("/api/pro"));
                final String s;
                if (o.getInt("enforced") == 0) s = getString(com.zekr.core.R.string.pro_free);
                else if (o.getInt("on") == 0) s = getString(com.zekr.core.R.string.pro_inactive);
                else s = o.getString("exp").isEmpty() ? getString(com.zekr.core.R.string.pro_life) : getString(com.zekr.core.R.string.pro_active, o.getString("exp"));
                final String c = o.getString("code");
                runOnUiThread(() -> { status.setText(s); code.setText(c); });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText(getString(R.string.rm_fail, String.valueOf(e.getMessage()))));
            }
        }).start();
    }

    private void activate() {
        final String tk = token.getText().toString().trim();
        if (tk.isEmpty()) return;
        new Thread(() -> {
            String msg;
            try {
                Client.get("/api/pro/activate", "token", tk);
                msg = getString(com.zekr.core.R.string.pro_ok);
            } catch (Exception e) {
                msg = getString(com.zekr.core.R.string.pro_bad);
            }
            final String m = msg;
            runOnUiThread(() -> status.setText(m));
            load();
        }).start();
    }
}
