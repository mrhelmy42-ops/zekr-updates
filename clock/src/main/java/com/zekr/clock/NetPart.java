package com.zekr.clock;

import android.content.Context;
import android.graphics.PixelFormat;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.zekr.core.Prefs;
import com.zekr.core.R;
import com.zekr.core.Ui;
import com.zekr.core.draw.Palette;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.draw.WifiView;

import java.net.InetSocketAddress;
import java.net.Socket;

/** مؤشر الشبكة: نافذة صغيرة مستقلة (أيقونة + اسم الشبكة اختياري). بتفحص الاتصال كل ٨ ثواني وبتتحدّث من الإعدادات */
final class NetPart implements Part {
    private static final String[] KEYS = {"wifiOn", "wifiStyle", "wifiPulse", "wifiEye", "wifiSize", "wifiOk", "wifiBad",
            "pingOn", "wifiName", "wifiNameSide", "wifiNameSize", "wifiX", "wifiY", "tcolor", "neonTxt", "neonColor", "font"};
    private final Context c;
    private final WindowManager wm;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout wv;
    private WifiView icon;
    private TextView name, pingTv;
    private volatile int pingMs = -1;
    private WindowManager.LayoutParams lp;
    private volatile int net = 2; // 0 مفيش شبكة، 1 شبكة بدون إنترنت، 2 تمام
    private volatile String netName = "";
    private long nextNetAt = 0, nextSigAt = 0;
    private String sig = "";
    private float alpha = 1f;

    NetPart(Context c, WindowManager wm) {
        this.c = c;
        this.wm = wm;
    }

    @Override public boolean start() { return true; }

    private String signature() {
        StringBuilder sb = new StringBuilder();
        for (String k : KEYS) sb.append(Prefs.g(c, k)).append(',');
        return sb.toString();
    }

    private void applyState() {
        if (icon == null) return;
        int col = net == 2 ? Palette.at(Prefs.g(c, "wifiOk")) : Palette.at(Prefs.g(c, "wifiBad"));
        icon.setFx(Prefs.g(c, "wifiPulse"), Palette.at(Prefs.g(c, "wifiEye")));
        icon.set(col, net == 0, Prefs.b(c, "neonTxt"), Prefs.g(c, "wifiStyle"));
        String n = netName;
        if (pingTv != null) {
            boolean show = Prefs.b(c, "pingOn") && net == 2 && pingMs >= 0;
            pingTv.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) {
                pingTv.setText(c.getString(R.string.ping_ms, pingMs));
                pingTv.setTextColor(pingMs < 80 ? 0xFF39FF14 : pingMs < 200 ? 0xFFFFEB3B : 0xFFFF5252);
            }
        }
        if (net == 0) name.setText(R.string.net_offline);
        else name.setText(net == 1 ? c.getString(R.string.net_no_internet, n) : n);
    }

    private void applyWindow() {
        if (!Prefs.b(c, "wifiOn")) { remove(); return; }
        boolean fresh = wv == null;
        if (fresh) {
            wv = new LinearLayout(c);
            wv.setOrientation(LinearLayout.HORIZONTAL);
            wv.setGravity(Gravity.CENTER_VERTICAL);
            icon = new WifiView(c);
            name = new TextView(c);
            name.setSingleLine(true);
            pingTv = new TextView(c);
            pingTv.setSingleLine(true);
            pingTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            lp = new WindowManager.LayoutParams(-2, -2, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
        }
        int sz = Ui.dp(c, Prefs.g(c, "wifiSize"));
        wv.removeAllViews();
        boolean showName = Prefs.b(c, "wifiName");
        boolean nameLeft = Prefs.g(c, "wifiNameSide") == 1;
        name.setVisibility(showName ? View.VISIBLE : View.GONE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(c, Prefs.g(c, "wifiNameSize")));
        name.setTypeface(TvPreview.fontOf(Prefs.g(c, "font")));
        name.setTextColor(Palette.at(Prefs.g(c, "tcolor")));
        if (Prefs.b(c, "neonTxt")) name.setShadowLayer(Ui.dp(c, 8), 0f, 0f, Palette.at(Prefs.g(c, "neonColor")));
        else name.setShadowLayer(6f, 0f, 2f, 0xFF000000);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(sz, sz);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-2, -2);
        nl.leftMargin = Ui.dp(c, 8);
        nl.rightMargin = Ui.dp(c, 8);
        pingTv.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(c, Prefs.g(c, "wifiNameSize")));
        pingTv.setShadowLayer(6f, 0f, 2f, 0xFF000000);
        if (nameLeft) { wv.addView(name, nl); wv.addView(icon, il); wv.addView(pingTv, nl); }
        else { wv.addView(icon, il); wv.addView(name, nl); wv.addView(pingTv, nl); }
        lp.x = Ui.dp(c, Prefs.g(c, "wifiX"));
        lp.y = Ui.dp(c, Prefs.g(c, "wifiY"));
        applyState();
        try {
            if (fresh) wm.addView(wv, lp); else wm.updateViewLayout(wv, lp);
        } catch (Exception e) {
            if (fresh) { wv = null; icon = null; name = null; pingTv = null; }
        }
    }

    @SuppressWarnings("deprecation")
    private int probe() {
        String n;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo ni = cm.getActiveNetworkInfo();
            if (ni == null || !ni.isConnected()) { netName = ""; return 0; }
            if (ni.getType() == ConnectivityManager.TYPE_WIFI) {
                WifiManager wmgr = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                String ssid = wmgr.getConnectionInfo().getSSID();
                n = (ssid == null || ssid.contains("unknown")) ? "Wi-Fi" : ssid.replace("\"", "");
            } else if (ni.getType() == ConnectivityManager.TYPE_ETHERNET) {
                n = "Ethernet";
            } else {
                n = ni.getTypeName();
            }
        } catch (Exception e) {
            netName = "";
            return 0;
        }
        netName = n;
        String[] hosts = {"8.8.8.8", "1.1.1.1", "8.8.4.4"};
        for (String host : hosts) {
            try (Socket s = new Socket()) {
                long t0 = android.os.SystemClock.elapsedRealtime();
                s.connect(new InetSocketAddress(host, 53), 1500);
                pingMs = (int) (android.os.SystemClock.elapsedRealtime() - t0);
                return 2;
            } catch (Exception ignored) {}
        }
        return 1;
    }

    @Override public void tick(long now) {
        if (now >= nextSigAt) {
            nextSigAt = now + 1000L;
            String s = signature();
            if (!s.equals(sig)) { sig = s; applyWindow(); }
        }
        if (wv == null) return;
        if (now >= nextNetAt) {
            nextNetAt = now + 8000L;
            new Thread(new Runnable() {
                @Override public void run() {
                    net = probe();
                    h.post(new Runnable() { @Override public void run() { applyState(); } });
                }
            }).start();
        }
        float a = ClockPart.shownAlpha;
        if (Math.abs(a - alpha) > 0.01f) {
            alpha = a;
            wv.animate().alpha(a).setDuration(800).start();
        }
    }

    private void remove() {
        if (wv != null) {
            try { wm.removeView(wv); } catch (Exception ignored) {}
        }
        wv = null;
        icon = null;
        name = null;
        pingTv = null;
    }

    @Override public void stop() {
        h.removeCallbacksAndMessages(null);
        remove();
    }
}
