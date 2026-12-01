package com.zekr.remote;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Ui;

/** ربط الريموت بالساعة: بحث تلقائي (NSD) أو عنوان يدوي + PIN اللي ظاهر على شاشة الساعة */
public class ConnectActivity extends Activity {
    private EditText host, pin;
    private TextView status;
    private LinearLayout found;
    private NsdManager nsd;
    private NsdManager.DiscoveryListener dl;
    /** اتصال تلقائي بالـ IP والـ PIN المحفوظين: محاولة واحدة بس في كل فتح (علشان ما نقفلش الساعة بمحاولات PIN غلط) */
    private boolean auto = false, retriedByNsd = false, failedOnce = false;
    private String lastFound = null;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24));
        sv.addView(root);
        setContentView(sv);
        root.addView(Ui.text(this, getString(R.string.rm_connect_title), 24, 0xFFFFD700));
        root.addView(Ui.text(this, getString(R.string.rm_connect_hint), 15, 0xFF94A3B8));
        found = new LinearLayout(this);
        found.setOrientation(LinearLayout.VERTICAL);
        root.addView(found);
        host = field(root, getString(R.string.rm_host), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        pin = field(root, getString(R.string.rm_pin), InputType.TYPE_CLASS_NUMBER);
        android.content.SharedPreferences sp = getSharedPreferences("remote", MODE_PRIVATE);
        host.setText(sp.getString("host", ""));
        pin.setText(sp.getString("pin", ""));
        status = Ui.text(this, "", 16, 0xFF94A3B8);
        root.addView(Ui.button(this, getString(R.string.rm_connect), this::connect));
        root.addView(status);
        android.net.Uri d = getIntent().getData();
        if (d != null && "zekr".equals(d.getScheme())) {
            String hh = d.getQueryParameter("h"), pp = d.getQueryParameter("p");
            if (hh != null && pp != null) { host.setText(hh); pin.setText(pp); connect(); }
        } else if (!host.getText().toString().trim().isEmpty() && !pin.getText().toString().trim().isEmpty()) {
            auto = true;
            connect();
        }
        discover();
    }

    private EditText field(LinearLayout root, String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0xFF64748B);
        e.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        root.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return e;
    }

    private void connect() {
        final String h = host.getText().toString().trim(), p = com.zekr.core.net.PinGuard.normalize(pin.getText().toString());
        if (h.isEmpty() || p.isEmpty()) { status.setText(R.string.rm_need_both); return; }
        status.setText(R.string.rm_connecting);
        Client.host = h;
        Client.pin = p;
        new Thread(() -> {
            String res = null, err = null;
            try { res = Client.get("/api/schema"); } catch (Exception e) { err = e.getMessage(); }
            final String r = res, er = err;
            runOnUiThread(() -> {
                if (r == null) {
                    if (auto && "PIN".equals(er)) {
                        // الكود اتغيّر على الساعة: نمسح الـ PIN المحفوظ (ما نعيدش المحاولة) ونطلب الجديد
                        auto = false;
                        getSharedPreferences("remote", MODE_PRIVATE).edit().remove("pin").apply();
                        pin.setText("");
                        pin.requestFocus();
                        status.setText(R.string.rm_pin_changed);
                        return;
                    }
                    failedOnce = true;
                    if (auto && !retriedByNsd && lastFound != null && !lastFound.equals(h)) {
                        retriedByNsd = true;
                        host.setText(lastFound);
                        connect();
                        return;
                    }
                    status.setText("PIN".equals(er) ? getString(R.string.rm_bad_pin) : "LOCK".equals(er) ? getString(R.string.rm_locked)
                            : getString(R.string.rm_fail, String.valueOf(er)));
                    return;
                }
                getSharedPreferences("remote", MODE_PRIVATE).edit().putString("host", h).putString("pin", p).apply();
                RemoteSettingsActivity.json = r;
                startActivity(new Intent(this, RemoteSettingsActivity.class));
                finish();
            });
        }).start();
    }

    private void discover() {
        try {
            nsd = (NsdManager) getSystemService(Context.NSD_SERVICE);
            dl = new NsdManager.DiscoveryListener() {
                @Override public void onStartDiscoveryFailed(String t, int e) {}
                @Override public void onStopDiscoveryFailed(String t, int e) {}
                @Override public void onDiscoveryStarted(String t) {}
                @Override public void onDiscoveryStopped(String t) {}
                @Override public void onServiceLost(NsdServiceInfo s) {}
                @Override public void onServiceFound(NsdServiceInfo s) {
                    nsd.resolveService(s, new NsdManager.ResolveListener() {
                        @Override public void onResolveFailed(NsdServiceInfo i, int e) {}
                        @Override public void onServiceResolved(final NsdServiceInfo i) {
                            if (i.getHost() == null) return;
                            final String addr = i.getHost().getHostAddress() + ":" + i.getPort();
                            runOnUiThread(() -> {
                                lastFound = addr;
                                found.addView(Ui.button(ConnectActivity.this, i.getServiceName() + "  " + addr, () -> host.setText(addr)));
                                // الـ IP اتغيّر (DHCP) والاتصال التلقائي فشل: نجرّب العنوان المكتشف بنفس الـ PIN مرة واحدة
                                String saved = host.getText().toString().trim();
                                if (auto && !retriedByNsd && !addr.equals(saved) && !saved.equals(i.getHost().getHostAddress())
                                        && !pin.getText().toString().trim().isEmpty() && failedOnce) {
                                    retriedByNsd = true;
                                    host.setText(addr);
                                    connect();
                                }
                            });
                        }
                    });
                }
            };
            nsd.discoverServices("_zekrclock._tcp.", NsdManager.PROTOCOL_DNS_SD, dl);
        } catch (Throwable ignored) {}
    }

    @Override protected void onDestroy() {
        try { if (nsd != null && dl != null) nsd.stopServiceDiscovery(dl); } catch (Throwable ignored) {}
        super.onDestroy();
    }
}
