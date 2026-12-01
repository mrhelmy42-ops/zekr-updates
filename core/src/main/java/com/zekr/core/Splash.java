package com.zekr.core;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** شاشة تجربة المرحلة 1 (مشتركة بين التطبيقين): بترسم نفس الشكل من غير تكرار كود */
public final class Splash {
    private Splash() {}

    public static LinearLayout show(Activity a, String appName, String versionName, int versionCode) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.BLACK);
        l.addView(line(a, appName, 34, Color.WHITE));
        l.addView(line(a, a.getString(R.string.brand), 22, 0xFFFFD700));
        l.addView(line(a, a.getString(R.string.version_fmt, android.text.BidiFormatter.getInstance().unicodeWrap(versionName), versionCode), 18, 0xFFCCCCCC));
        l.addView(line(a, a.getString(R.string.core_ok), 18, 0xFF39FF14));
        l.addView(line(a, a.getString(R.string.phase1_ok), 18, 0xFF39FF14));
        a.setContentView(l);
        return l;
    }

    /** زرار بسيط قابل للتركيز بالريموت (DPAD): كل زرار ليه تركيزه وشكله الواضح */
    public static TextView button(Activity a, String s, Runnable onClick) {
        TextView t = line(a, s, 20, Color.BLACK);
        Ui.styleButton(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 380), -2);
        lp.setMargins(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> onClick.run());
        return t;
    }

    private static TextView line(Activity a, String s, int sp, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 12, 0, 12);
        return t;
    }
}
