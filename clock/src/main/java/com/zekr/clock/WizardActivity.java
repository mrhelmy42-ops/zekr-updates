package com.zekr.clock;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Prefs;
import com.zekr.core.Scenes;
import com.zekr.core.Style;
import com.zekr.core.Ui;

/** معالج التشغيل الأول (٣٠ ثانية): ١) نمط المحتوى ٢) مشهد جاهز اختياري. بيشتغل مرة واحدة (أو لمستخدم 6.7.1 بيتخطّى) */
public class WizardActivity extends Activity {
    private LinearLayout root;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(com.zekr.core.Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 24);
        root.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFF000000);
        sv.addView(root);
        setContentView(sv);
        stepStyle();
    }

    private void head(String title, String sub) {
        root.removeAllViews();
        TextView t = Ui.text(this, title, 28, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        TextView s = Ui.text(this, sub, 17, 0xFF94A3B8);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, 0, 0, Ui.dp(this, 12));
        root.addView(s);
    }

    private void stepStyle() {
        head(getString(com.zekr.core.R.string.wz_title), getString(com.zekr.core.R.string.wz_sub));
        root.addView(Ui.card(this, "\u262A", getString(com.zekr.core.R.string.wz_islamic), getString(com.zekr.core.R.string.wz_islamic_d), () -> pick(Style.ISLAMIC)));
        root.addView(Ui.card(this, "\u271D", getString(com.zekr.core.R.string.wz_christian), getString(com.zekr.core.R.string.wz_christian_d), () -> pick(Style.CHRISTIAN)));
        root.addView(Ui.card(this, "\uD83C\uDF1F", getString(com.zekr.core.R.string.wz_general), getString(com.zekr.core.R.string.wz_general_d), () -> pick(Style.GENERAL)));
    }

    private void pick(int style) {
        Prefs.s(this, "style", style);
        if (style == Style.CHRISTIAN) Style.sync(this);
        stepScene();
    }

    private void stepScene() {
        head(getString(com.zekr.core.R.string.sc_title), getString(com.zekr.core.R.string.wz_scene));
        for (final String id : Scenes.IDS)
            root.addView(Ui.card(this, Scenes.name(this, id), Scenes.hint(this, id), () -> { Scenes.apply(this, id); finishWizard(); }));
        root.addView(Ui.button(this, getString(com.zekr.core.R.string.wz_skip), this::finishWizard));
    }

    private void finishWizard() {
        Prefs.sp(this).edit().putInt("setupDone", 1).commit();
        finish();
    }

    @Override public void onBackPressed() {
        // الرجوع بيتخطّى المعالج بالإعدادات الافتراضية (إسلامي)
        finishWizard();
    }
}
