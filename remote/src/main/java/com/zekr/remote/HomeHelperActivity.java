package com.zekr.remote;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Cloud;
import com.zekr.core.Lang;
import com.zekr.core.Ui;

import java.util.ArrayList;

/** مساعد ست البيت: مؤقتات المطبخ والغسالة. التنبيه على الشاشة مبيختفيش إلا بالضغط على OK. بيبعت على الشبكة، ولو مفيش اتصال بيستخدم السحابة */
public class HomeHelperActivity extends Activity {
    private TextView status;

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
        TextView t = Ui.text(this, getString(com.zekr.core.R.string.tm_title), 24, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        status = Ui.text(this, "", 14, 0xFF94A3B8);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        ArrayList<View> cards = new ArrayList<>();
        int[] names = {com.zekr.core.R.string.tm_food, com.zekr.core.R.string.tm_wash, com.zekr.core.R.string.tm_oven, com.zekr.core.R.string.tm_milk};
        final int[] mins = {20, 45, 35, 3};
        String[] icons = {"\uD83C\uDF73", "\uD83E\uDDFA", "\uD83D\uDD25", "\u2615"};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            cards.add(Ui.card(this, icons[i], getString(names[i]), mins[i] + " \u23F1", () -> start(getString(names[k]), mins[k])));
        }
        cards.add(Ui.card(this, "\u2795", getString(com.zekr.core.R.string.tm_custom), "", this::custom));
        cards.add(Ui.card(this, "\u274C", getString(com.zekr.core.R.string.tm_clear), "", this::clearAll));
        Ui.grid(this, root, cards, 2);
    }

    private void say(final String s) { runOnUiThread(() -> status.setText(s)); }

    private void start(final String name, final int min) {
        new Thread(() -> {
            try {
                Client.get("/api/timer", "name", name, "min", String.valueOf(min));
            } catch (Exception lan) {
                try {
                    if (!Cloud.on(this)) throw lan;
                    Cloud.send(this, Cloud.cmd("timer", name, 0, min));
                } catch (Exception e) {
                    say(getString(com.zekr.core.R.string.cl_fail, String.valueOf(e.getMessage())));
                    return;
                }
            }
            say(getString(com.zekr.core.R.string.tm_started, name, min));
        }).start();
    }

    private void clearAll() {
        new Thread(() -> {
            try { Client.get("/api/timer/clear"); say(getString(com.zekr.core.R.string.cl_sent)); }
            catch (Exception e) { say(getString(com.zekr.core.R.string.cl_fail, String.valueOf(e.getMessage()))); }
        }).start();
    }

    private void custom() {
        final EditText n = new EditText(this), m = new EditText(this);
        n.setHint(com.zekr.core.R.string.tm_name);
        m.setHint(com.zekr.core.R.string.tm_minutes);
        m.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);
        box.addView(n);
        box.addView(m);
        new android.app.AlertDialog.Builder(this).setTitle(com.zekr.core.R.string.tm_custom).setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    int min = 0;
                    try { min = Integer.parseInt(m.getText().toString().trim()); } catch (Exception ignored) {}
                    if (min >= 1 && min <= 600) start(n.getText().toString().trim(), min);
                }).setNegativeButton(android.R.string.cancel, null).show();
    }
}
