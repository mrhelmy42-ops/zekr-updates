package com.zekr.core;

import android.app.Activity;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.AdhkarStore;
import com.zekr.core.time.HijriText;
import com.zekr.core.time.IcuHijri;
import com.zekr.core.time.Prayers;

import java.util.Calendar;
import java.util.List;

/** معاينة الرسم المشترك (ساعة / أذان / تهنئة / حافظ شاشة) بإعدادات الجهاز الحالية. نفس الكلاس اللي هيستعمله الريموت */
public class PreviewActivity extends Activity {
    private TvPreview pv;

    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        final DisplayMetrics dm = getResources().getDisplayMetrics();
        com.zekr.core.time.Weather.refresh(this);
        final String dhikr = firstDhikr();
        final String[] info = infoStrings();
        TvPreview.Source src = new TvPreview.Source() {
            @Override public int pi(String k) { return Prefs.g(PreviewActivity.this, k); }
            @Override public int screenW() { return Math.round(Math.max(dm.widthPixels, dm.heightPixels) / dm.density); }
            @Override public int screenH() { return Math.round(Math.min(dm.widthPixels, dm.heightPixels) / dm.density); }
            @Override public String info(String k) {
                if ("hijri".equals(k)) return info[0];
                if ("occasion".equals(k)) return info[1];
                if ("next".equals(k)) return info[2];
                if ("weather".equals(k)) return com.zekr.core.time.Weather.text;
                if ("adhan".equals(k)) return Prayers.nextName(PreviewActivity.this, System.currentTimeMillis());
                return "";
            }
            @Override public float ring() { return 0.5f; }
            @Override public String dhikr() { return dhikr; }
            @Override public boolean hidden() { return false; }
            @Override public Bitmap prayerImage() { return null; }
            @Override public Bitmap photo(long id) { return null; }
            @Override public Bitmap saverFirst() { return null; }
        };
        pv = new TvPreview(this, src);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B1220);
        root.setLayoutDirection(Lang.direction(this));
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        int[] names = {R.string.pv_clock, R.string.pv_prayer, R.string.pv_greet, R.string.pv_saver};
        for (int i = 0; i < names.length; i++) {
            final int mode = i;
            bar.addView(Ui.button(this, getString(names[i]), new Runnable() {
                @Override public void run() { pv.setMode(mode); }
            }));
        }
        bar.addView(Ui.button(this, getString(R.string.pv_dhikr), new Runnable() {
            @Override public void run() { pv.setMode(TvPreview.CLOCK); pv.setDhikr(!pv.isDhikr()); }
        }));
        root.addView(bar);
        root.addView(pv, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private String firstDhikr() {
        try {
            Calendar now = Calendar.getInstance();
            List<String> pool = AdhkarStore.pool(this, Prayers.today(this, now), System.currentTimeMillis());
            if (!pool.isEmpty()) return pool.get(0);
        } catch (Exception ignored) {}
        return getString(R.string.pv_default_dhikr);
    }

    /** {هجري، مناسبة، الصلاة الجاية} */
    private String[] infoStrings() {
        String[] r = {"", "", Prayers.nextText(this, System.currentTimeMillis())};
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                IcuHijri cv = new IcuHijri();
                long ms = System.currentTimeMillis();
                int adj = Prefs.g(this, "hijriAdj");
                r[0] = HijriText.date(this, cv, ms, adj);
                String o = HijriText.occasion(this, cv, ms, adj);
                if (o != null) r[1] = o;
            } catch (Exception ignored) {}
        }
        return r;
    }
}
