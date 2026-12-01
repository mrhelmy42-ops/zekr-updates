package com.zekr.clock;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.zekr.core.Updater;
import com.zekr.core.draw.QrView;
import android.widget.TextView;
import android.widget.Toast;

import com.zekr.core.Lang;
import com.zekr.core.Ui;

/** PIN الريموت: عرضه بأرقام إنجليزي، توليد واحد جديد، أو كتابة واحد بإيدك */
public class PinActivity extends Activity {
    private TextView shown;
    private EditText input;
    private QrView pairQr, apkQr;
    private TextView apkStatus, apkLabel;

    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFF0B1220);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24));
        root.addView(Ui.text(this, getString(R.string.pin_title), 24, 0xFFFFD700));
        shown = Ui.text(this, "", 44, 0xFFFFFFFF);
        shown.setGravity(Gravity.CENTER);
        shown.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        root.addView(shown);
        root.addView(Ui.button(this, getString(R.string.pin_regen), () -> {
            RemoteServer.newPin(this);
            refresh();
        }));
        input = new EditText(this);
        input.setHint(R.string.pin_hint);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setTextColor(0xFFFFFFFF);
        input.setHintTextColor(0xFF64748B);
        input.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        root.addView(input, new LinearLayout.LayoutParams(Ui.dp(this, 260), -2));
        root.addView(Ui.button(this, getString(R.string.pin_save), () -> {
            if (RemoteServer.setPin(this, input.getText().toString())) { input.setText(""); refresh(); }
            else Toast.makeText(this, R.string.pin_bad, Toast.LENGTH_LONG).show();
        }));
        root.addView(Ui.text(this, getString(R.string.link_pair), 16, 0xFF94A3B8));
        pairQr = new QrView(this);
        root.addView(pairQr, new LinearLayout.LayoutParams(Ui.dp(this, 240), Ui.dp(this, 240)));
        apkLabel = Ui.text(this, getString(R.string.link_apk), 16, 0xFF94A3B8);
        root.addView(apkLabel);
        apkQr = new QrView(this);
        root.addView(apkQr, new LinearLayout.LayoutParams(Ui.dp(this, 240), Ui.dp(this, 240)));
        apkStatus = Ui.text(this, "", 14, 0xFF94A3B8);
        root.addView(Ui.button(this, getString(R.string.link_fetch), () -> {
            apkStatus.setText(R.string.link_fetching);
            Updater.fetchRemoteApk(this, pct -> apkStatus.setText(getString(R.string.link_fetching) + " " + pct + "%"),
                    err -> { apkStatus.setText(err == null ? getString(R.string.link_done) : err); refresh(); });
        }));
        root.addView(apkStatus);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        sv.addView(root);
        setContentView(sv);
        refresh();
    }

    private void refresh() {
        String pin = RemoteServer.pin(this), ip = RemoteServer.ip(this);
        shown.setText(pin);
        pairQr.setText("zekr://pair?h=" + ip + ":" + RemoteServer.PORT + "&p=" + pin);
        boolean have = Updater.remoteApk(this).exists();
        apkQr.setVisibility(have ? android.view.View.VISIBLE : android.view.View.GONE);
        apkLabel.setVisibility(have ? android.view.View.VISIBLE : android.view.View.GONE);
        if (have) apkQr.setText("http://" + ip + ":" + RemoteServer.PORT + "/remote.apk");
    }
}
