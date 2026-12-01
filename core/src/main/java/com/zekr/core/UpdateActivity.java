package com.zekr.core;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** شاشة التحديثات: بتفحص update JSON وتنزّل وتثبّت. مشتركة بين الساعة والريموت */
public class UpdateActivity extends Activity {
    private TextView status, notes, bCheck, bGet, bInstall;
    private Updater.App avail;
    private File apk;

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

        TextView title = Ui.text(this, getString(R.string.upd_title), 24, 0xFFFFD700);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView cur = Ui.text(this, getString(R.string.upd_current, Ui.ltr(Updater.myName(this)), Updater.myCode(this)), 18, Color.WHITE);
        cur.setGravity(Gravity.CENTER);
        root.addView(cur);
        status = Ui.text(this, "", 18, 0xFF39FF14);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        notes = Ui.text(this, "", 16, 0xFFCCCCCC);
        notes.setGravity(Gravity.CENTER);
        root.addView(notes);

        bCheck = Ui.button(this, getString(R.string.upd_check_btn), this::check);
        bGet = Ui.button(this, getString(R.string.upd_download_install), this::download);
        bInstall = Ui.button(this, getString(R.string.upd_install), () -> Updater.install(this, apk));
        for (TextView t : new TextView[]{bCheck, bGet, bInstall}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 12);
            root.addView(t, lp);
        }
        bGet.setVisibility(View.GONE);
        bInstall.setVisibility(View.GONE);
        setContentView(sv);
        check();
    }

    private void check() {
        status.setTextColor(0xFF39FF14);
        status.setText(R.string.upd_checking);
        notes.setText("");
        bGet.setVisibility(View.GONE);
        bInstall.setVisibility(View.GONE);
        Updater.check(this, r -> {
            if (r.error != null) { error(r.error); return; }
            if (r.mine == null) { status.setText(R.string.upd_no_entry); return; }
            if (!Updater.isNewer(this, r.mine)) { status.setText(R.string.upd_latest); return; }
            avail = r.mine;
            status.setText(getString(R.string.upd_available, Ui.ltr(avail.name), avail.code));
            notes.setText(avail.notes);
            bGet.setVisibility(View.VISIBLE);
            bGet.requestFocus();
        });
    }

    private void download() {
        if (avail == null) return;
        bGet.setVisibility(View.GONE);
        status.setTextColor(0xFF39FF14);
        status.setText(getString(R.string.upd_downloading, 0));
        Updater.download(this, avail, pct -> status.setText(getString(R.string.upd_downloading, pct)), err -> {
            if (err != null) { error(err); bGet.setVisibility(View.VISIBLE); return; }
            apk = Updater.apkFile(this, avail.code);
            status.setText(R.string.upd_ready);
            bInstall.setVisibility(View.VISIBLE);
            bInstall.requestFocus();
        });
    }

    private void error(String s) {
        status.setTextColor(0xFFFF5252);
        status.setText(s);
    }
}
