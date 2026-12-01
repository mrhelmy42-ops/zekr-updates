package com.zekr.core;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.time.AdhkarStore;
import com.zekr.core.time.Dates;
import com.zekr.core.time.HijriText;
import com.zekr.core.time.IcuHijri;
import com.zekr.core.time.Prayers;

import java.util.Calendar;
import java.util.List;

/** شاشة «معلومات اليوم»: بتعرض التاريخ والمواقيت والمناسبة والأذكار بنفس المنطق اللي هتستعمله الساعة (للتأكد على الجهاز) */
public class InfoActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setLayoutDirection(Lang.direction(this));
        root.setPadding(Ui.dp(this, 32), Ui.dp(this, 20), Ui.dp(this, 32), Ui.dp(this, 24));
        sv.addView(root);
        root.addView(line(getString(R.string.info_today), 24, 0xFFFFD700));

        Calendar now = Calendar.getInstance();
        long ms = System.currentTimeMillis();
        root.addView(line(Dates.weekday(this, now) + "  " + now.get(Calendar.DAY_OF_MONTH) + " " + Dates.month(this, now.get(Calendar.MONTH))
                + " " + now.get(Calendar.YEAR), 22, 0xFFFFFFFF));
        String hijri = getString(R.string.info_unavailable), occ = getString(R.string.info_none);
        if (Build.VERSION.SDK_INT >= 24) {
            IcuHijri cv = new IcuHijri();
            int adj = Prefs.g(this, "hijriAdj");
            hijri = HijriText.date(this, cv, ms, adj);
            String o = HijriText.occasion(this, cv, ms, adj);
            if (o != null) occ = o;
        }
        root.addView(line(hijri, 22, 0xFFFFFFFF));
        root.addView(line(occ, 18, 0xFF39FF14));
        root.addView(line(Prayers.todayText(this), 20, 0xFFCCCCCC));

        List<String> pool = AdhkarStore.pool(this, Prayers.today(this, now), ms);
        if (!pool.isEmpty()) root.addView(line(pool.get((int) (ms / 1000 % pool.size())), 20, 0xFFFFD700));
        setContentView(sv);
    }

    private TextView line(String s, int sp, int color) {
        TextView t = Ui.text(this, s, sp, color);
        t.setGravity(Gravity.CENTER);
        return t;
    }
}
