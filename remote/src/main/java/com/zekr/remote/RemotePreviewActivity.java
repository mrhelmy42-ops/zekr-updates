package com.zekr.remote;

import android.app.Activity;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.widget.LinearLayout;

import com.zekr.core.Lang;
import com.zekr.core.Ui;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.schema.Schema;
import com.zekr.core.time.HijriText;
import com.zekr.core.time.IcuHijri;

/** معاينة حيّة: نفس رسم الساعة (TvPreview) بقيم إعدادات الساعة الحالية، وبتتحدّث كل ثانيتين */
public class RemotePreviewActivity extends Activity {
    private TvPreview pv;
    private final android.os.Handler h = new android.os.Handler();
    private int lastHash = 0;

    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final DisplayMetrics dm = getResources().getDisplayMetrics();
        final String hijri = hijri();
        TvPreview.Source src = new TvPreview.Source() {
            @Override public int pi(String k) {
                Integer v = Store.values.get(k);
                return v != null ? v : Schema.def(k);
            }
            @Override public int screenW() { return 960; }
            @Override public int screenH() { return 540; }
            @Override public String info(String k) {
                if ("hijri".equals(k)) return hijri;
                if ("next".equals(k)) return getString(R.string.rm_sample_next);
                if ("adhan".equals(k)) return getString(R.string.rm_sample_prayer);
                return "";
            }
            @Override public float ring() { return 0.5f; }
            @Override public String dhikr() { return getString(R.string.rm_sample_dhikr); }
            @Override public boolean hidden() { return false; }
            @Override public Bitmap prayerImage() { return null; }
            @Override public Bitmap photo(long id) { return null; }
            @Override public Bitmap saverFirst() { return null; }
        };
        pv = new TvPreview(this, src);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B1220);
        root.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        LinearLayout bar = new LinearLayout(this);
        bar.setWeightSum(5);
        int[] names = {com.zekr.core.R.string.pv_clock, com.zekr.core.R.string.pv_prayer, com.zekr.core.R.string.pv_greet,
                com.zekr.core.R.string.pv_saver, com.zekr.core.R.string.pv_dhikr};
        for (int i = 0; i < 5; i++) {
            final int m = i;
            android.widget.TextView t = Ui.button(this, getString(names[i]), () -> {
                if (m == 4) { pv.setMode(TvPreview.CLOCK); pv.setDhikr(!pv.isDhikr()); } else pv.setMode(m);
            });
            t.setTextSize(13);
            t.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4));
            t.setLayoutParams(lp);
            bar.addView(t);
        }
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        root.addView(Ui.button(this, "\uD83D\uDCE4  " + getString(com.zekr.core.R.string.share_design), this::shareDesign));
        root.addView(pv, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        h.postDelayed(poll, 2000);
    }

    /** بيرسم لقطة الساعة PNG ويشاركها مع رابط القناة */
    private void shareDesign() {
        try {
            int w = pv.getWidth(), hh = pv.getHeight();
            if (w <= 0 || hh <= 0) return;
            Bitmap bm = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(bm);
            cv.drawColor(0xFF000000);
            pv.draw(cv);
            java.io.File dir = new java.io.File(getCacheDir(), "upd");
            if (!dir.exists()) dir.mkdirs();
            java.io.File f = new java.io.File(dir, "clock_design.png");
            java.io.FileOutputStream o = new java.io.FileOutputStream(f);
            bm.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            android.net.Uri u = new android.net.Uri.Builder().scheme("content").authority(com.zekr.core.ApkProvider.authority(this)).appendPath("clock_design.png").build();
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND).setType("image/png")
                    .putExtra(android.content.Intent.EXTRA_STREAM, u)
                    .putExtra(android.content.Intent.EXTRA_TEXT, getString(com.zekr.core.R.string.share_text))
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(android.content.Intent.createChooser(i, getString(com.zekr.core.R.string.share_design)));
        } catch (Throwable t) {
            android.widget.Toast.makeText(this, String.valueOf(t.getMessage()), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private String hijri() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 24) return HijriText.date(this, new IcuHijri(), System.currentTimeMillis(), 0);
        } catch (Exception ignored) {}
        return "";
    }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            int hh = Store.values.hashCode();
            if (hh != lastHash) { lastHash = hh; pv.refresh(); }
            h.postDelayed(this, 2000);
        }
    };

    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
