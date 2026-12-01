package com.zekr.clock;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;

import com.zekr.core.Boot;
import com.zekr.core.Prefs;
import com.zekr.core.SsPhotos;
import com.zekr.core.net.PinGuard;
import com.zekr.core.net.SchemaJson;
import com.zekr.core.schema.Schema;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** سيرفر الريموت: HTTP بسيط على بورت 8765 + إعلان NSD. كل طلب (غير ping) لازم PIN. */
final class RemoteServer implements Part {
    static final int PORT = 8765;
    static final String NSD_TYPE = "_zekrclock._tcp.";
    private final Context c;
    private ServerSocket ss;
    private volatile boolean run;
    private NsdManager nsd;
    private NsdManager.RegistrationListener reg;

    RemoteServer(Context c) {
        this.c = c;
        guardRef = new PinGuard(pin(c));
    }

    /** الـPIN: ٤ أرقام بتتولّد مرة وتتحفظ، وبتظهر في الشاشة الرئيسية للساعة */
    static String pin(Context c) {
        String p = PinGuard.normalize(Prefs.sp(c).getString("pinCode", ""));
        if (p.length() < 4) p = newPin(c);
        return p;
    }

    /** بيولّد PIN جديد (٤ أرقام إنجليزي) ويحفظه */
    static String newPin(Context c) {
        String p = String.format(java.util.Locale.US, "%04d", new Random().nextInt(10000));
        setPin(c, p);
        return p;
    }

    /** PIN بإيدك (٤ لـ ٨ أرقام). بيرجّع false لو مش مقبول */
    static boolean setPin(Context c, String raw) {
        String p = PinGuard.normalize(raw);
        if (p.length() < 4 || p.length() > 8) return false;
        Prefs.sp(c).edit().putString("pinCode", p).apply();
        guardRef = new PinGuard(p);
        return true;
    }

    private static volatile PinGuard guardRef;

    static String ip(Context c) {
        try {
            int a = ((android.net.wifi.WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).getConnectionInfo().getIpAddress();
            return (a & 255) + "." + ((a >> 8) & 255) + "." + ((a >> 16) & 255) + "." + ((a >> 24) & 255);
        } catch (Throwable t) { return "?"; }
    }

    private void sendApk(Socket s) throws java.io.IOException {
        java.io.File f = com.zekr.core.Updater.remoteApk(c);
        OutputStream o = s.getOutputStream();
        if (!f.exists()) {
            byte[] b = "APK not downloaded yet on the clock".getBytes("UTF-8");
            o.write(("HTTP/1.1 404 X\r\nContent-Type: text/plain\r\nContent-Length: " + b.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            o.write(b);
        } else {
            o.write(("HTTP/1.1 200 OK\r\nContent-Type: application/vnd.android.package-archive\r\nContent-Disposition: attachment; filename=\"ZEKR_REMOTE.apk\"\r\nContent-Length: "
                    + f.length() + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            in.close();
        }
        o.flush();
    }

    @Override public boolean start() {
        if (run) return true;
        try {
            ss = new ServerSocket();
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress(PORT));
        } catch (Throwable t) {
            Boot.note(c, "remote server bind failed: " + t);
            return true; // ما نوقفش الساعة بسبب السيرفر
        }
        run = true;
        Thread th = new Thread(this::loop, "zekr-remote");
        th.setDaemon(true);
        th.start();
        advertise();
        Boot.note(c, "remote server on " + PORT);
        return true;
    }

    private void advertise() {
        try {
            nsd = (NsdManager) c.getSystemService(Context.NSD_SERVICE);
            NsdServiceInfo i = new NsdServiceInfo();
            i.setServiceName("ZEKR-" + android.os.Build.MODEL);
            i.setServiceType(NSD_TYPE);
            i.setPort(PORT);
            reg = new NsdManager.RegistrationListener() {
                @Override public void onRegistrationFailed(NsdServiceInfo s, int e) { Boot.note(c, "nsd reg failed " + e); }
                @Override public void onUnregistrationFailed(NsdServiceInfo s, int e) {}
                @Override public void onServiceRegistered(NsdServiceInfo s) {}
                @Override public void onServiceUnregistered(NsdServiceInfo s) {}
            };
            nsd.registerService(i, NsdManager.PROTOCOL_DNS_SD, reg);
        } catch (Throwable t) { Boot.note(c, "nsd: " + t); }
    }

    private void loop() {
        while (run) {
            try {
                final Socket s = ss.accept();
                Thread t = new Thread(() -> serve(s), "zekr-remote-req");
                t.setDaemon(true);
                t.start();
            } catch (Throwable t) { if (run) Boot.note(c, "accept: " + t); }
        }
    }

    private static String line(java.io.InputStream in) throws java.io.IOException {
        StringBuilder b = new StringBuilder();
        int ch;
        while ((ch = in.read()) != -1) {
            if (ch == '\n') break;
            if (ch != '\r') b.append((char) ch);
            if (b.length() > 8192) break;
        }
        return ch == -1 && b.length() == 0 ? null : b.toString();
    }

    private void serve(Socket s) {
        try {
            s.setSoTimeout(15000);
            java.io.InputStream in = new java.io.BufferedInputStream(s.getInputStream());
            String line = line(in);
            String h;
            int len = 0;
            while ((h = line(in)) != null && !h.isEmpty()) {
                if (h.toLowerCase(java.util.Locale.US).startsWith("content-length:")) {
                    try { len = Integer.parseInt(h.substring(15).trim()); } catch (NumberFormatException ignored) {}
                }
            }
            int code = 200;
            String body;
            boolean post = line != null && line.startsWith("POST ");
            if (line == null || !(post || line.startsWith("GET "))) { code = 400; body = "{\"err\":\"bad\"}"; }
            else {
                String target = line.split(" ")[1];
                int qi = target.indexOf('?');
                String path = qi < 0 ? target : target.substring(0, qi);
                Map<String, String> q = parse(qi < 0 ? "" : target.substring(qi + 1));
                if ("/remote.apk".equals(path)) {
                    sendApk(s);
                    return;
                }
                if ("/api/ping".equals(path)) {
                    body = "{\"ok\":1,\"name\":" + SchemaJson.esc(android.os.Build.MODEL) + ",\"ver\":" + SchemaJson.esc(BuildConfig.VERSION_NAME) + "}";
                } else if (!guardRef.check(q.get("pin"), System.currentTimeMillis())) {
                    code = guardRef.locked(System.currentTimeMillis()) ? 429 : 401;
                    body = "{\"err\":\"pin\"}";
                } else if (post && "/api/photo".equals(path)) {
                    if (len <= 0 || len > 12 * 1024 * 1024) { code = 413; body = "{\"err\":\"size\"}"; }
                    else {
                        byte[] data = new byte[len];
                        int off = 0, n;
                        while (off < len && (n = in.read(data, off, len - off)) > 0) off += n;
                        String name = off == len ? SsPhotos.add(c, data) : null;
                        body = name == null ? "{\"err\":\"photo\"}" : "{\"ok\":1,\"name\":" + SchemaJson.esc(name) + "}";
                        if (name == null) code = 422;
                    }
                } else if (post && "/api/occphoto".equals(path)) {
                    long id = 0;
                    try { id = Long.parseLong(q.get("id")); } catch (Exception ignored) {}
                    if (id <= 0 || len <= 0 || len > 12 * 1024 * 1024) { code = 413; body = "{\"err\":\"size\"}"; }
                    else {
                        byte[] data = new byte[len];
                        int off = 0, n;
                        while (off < len && (n = in.read(data, off, len - off)) > 0) off += n;
                        boolean ok = off == len && com.zekr.core.time.OccasionStore.importBytes(c, data, id);
                        data = null;
                        body = ok ? "{\"ok\":1}" : "{\"err\":\"photo\"}";
                        if (!ok) code = 422;
                    }
                } else body = route(path, q);
                if (body == null) { code = 404; body = "{\"err\":\"not found\"}"; }
            }
            byte[] b = body.getBytes("UTF-8");
            OutputStream o = s.getOutputStream();
            o.write(("HTTP/1.1 " + code + " X\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: " + b.length
                    + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            o.write(b);
            o.flush();
        } catch (Throwable t) {
            Boot.note(c, "serve: " + t);
        } finally {
            try { s.close(); } catch (Throwable ignored) {}
        }
    }

    private String route(String path, Map<String, String> q) {
        if ("/api/schema".equals(path)) return SchemaJson.schema(BuildConfig.VERSION_NAME, Prefs.all(c));
        if ("/api/values".equals(path)) return SchemaJson.values(Prefs.all(c));
        if ("/api/set".equals(path)) {
            int n = 0;
            for (Map.Entry<String, String> e : q.entrySet()) {
                if (!Schema.has(e.getKey())) continue;
                try { Prefs.s(c, e.getKey(), Integer.parseInt(e.getValue())); n++; } catch (NumberFormatException ignored) {}
            }
            return "{\"ok\":1,\"n\":" + n + "}";
        }
        if ("/api/photos".equals(path)) return "{\"n\":" + SsPhotos.list(c).length + ",\"max\":" + SsPhotos.MAX + "}";
        if ("/api/msg".equals(path)) {
            String t = q.get("text");
            if (t == null || t.trim().isEmpty() || t.length() > 200) return "{\"err\":\"text\"}";
            int sec = 10;
            try { sec = Math.max(3, Math.min(60, Integer.parseInt(q.get("sec")))); } catch (Exception ignored) {}
            android.content.Intent i = new android.content.Intent(c, OverlayService.class).setAction(OverlayService.A_MSG)
                    .putExtra("text", t.trim()).putExtra("sec", sec);
            if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            return "{\"ok\":1}";
        }
        if ("/api/scene".equals(path)) return com.zekr.core.Scenes.apply(c, String.valueOf(q.get("id"))) ? "{\"ok\":1}" : "{\"err\":\"scene\"}";
        if ("/api/timer".equals(path)) {
            long m = iv(q, "min", 0);
            if (m < 1 || m > 600) return "{\"err\":\"min\"}";
            TimerPart.add(c, q.get("name"), (int) m);
            return "{\"ok\":1}";
        }
        if ("/api/timers".equals(path)) return TimerPart.json(c);
        if ("/api/timer/clear".equals(path)) { TimerPart.clearAll(c); return "{\"ok\":1}"; }
        if ("/api/pro".equals(path)) return "{\"enforced\":" + (com.zekr.core.Pro.enforced() ? 1 : 0) + ",\"on\":" + (com.zekr.core.Pro.on(c) ? 1 : 0)
                + ",\"code\":" + SchemaJson.esc(com.zekr.core.Pro.deviceCode(c)) + ",\"exp\":" + SchemaJson.esc(com.zekr.core.Pro.expiry(c)) + "}";
        if ("/api/pro/activate".equals(path)) {
            String tk = q.get("token");
            return com.zekr.core.Pro.activate(c, tk == null ? "" : tk) == com.zekr.core.ProLogic.OK ? "{\"ok\":1}" : "{\"err\":\"token\"}";
        }
        // الرابط والغرفة مخفيين: بنرجّع بس هل هو مربوط ولا لأ (الرابط ما بيطلعش من الساعة)
        if ("/api/cloud".equals(path)) return "{\"linked\":" + (com.zekr.core.Cloud.validUrl(com.zekr.core.Cloud.url(c)) && com.zekr.core.Cloud.validRoom(com.zekr.core.Cloud.room(c)) ? 1 : 0)
                + ",\"on\":" + (com.zekr.core.Cloud.on(c) ? 1 : 0) + "}";
        if ("/api/cloudset".equals(path)) {
            String u = q.get("u"), r = q.get("r");
            if (!com.zekr.core.Cloud.validUrl(u)) return "{\"err\":\"url\"}";
            if (!com.zekr.core.Cloud.validRoom(r)) r = com.zekr.core.Cloud.validRoom(com.zekr.core.Cloud.room(c)) ? com.zekr.core.Cloud.room(c) : com.zekr.core.Cloud.newRoom();
            com.zekr.core.Cloud.set(c, u, r, iv(q, "on", 1) != 0);
            return "{\"ok\":1,\"r\":" + SchemaJson.esc(r) + "}";
        }
        if ("/api/occ".equals(path)) return com.zekr.core.time.OccasionStore.json(c);
        if ("/api/occ/save".equals(path)) {
            com.zekr.core.time.Occasion o = new com.zekr.core.time.Occasion();
            String nm = q.get("name");
            if (nm == null || nm.trim().isEmpty() || nm.length() > 80) return "{\"err\":\"name\"}";
            o.name = nm.trim();
            String m = q.get("msg");
            o.msg = m == null ? "" : m.trim().substring(0, Math.min(200, m.trim().length()));
            o.id = iv(q, "id", 0);
            o.type = iv(q, "type", 0) == 1 ? 1 : 0;
            o.month = (int) Math.max(0, Math.min(11, iv(q, "month", 0)));
            o.day = (int) Math.max(1, Math.min(31, iv(q, "day", 1)));
            o.hour = (int) Math.max(0, Math.min(23, iv(q, "hour", 9)));
            o.minute = (int) Math.max(0, Math.min(59, iv(q, "minute", 0)));
            o.frame = (int) Math.max(0, iv(q, "frame", 0));
            o.on = iv(q, "on", 1) != 0;
            return "{\"ok\":1,\"id\":" + com.zekr.core.time.OccasionStore.upsert(c, o) + "}";
        }
        if ("/api/occ/del".equals(path)) {
            long id = iv(q, "id", 0);
            if (id <= 0) return "{\"err\":\"id\"}";
            com.zekr.core.time.OccasionStore.delete(c, id);
            return "{\"ok\":1}";
        }
        if ("/api/occ/test".equals(path)) {
            android.content.Intent i = new android.content.Intent(c, OverlayService.class).setAction(OverlayService.A_TEST_OCC)
                    .putExtra("id", iv(q, "id", 0)).putExtra("name", q.get("name")).putExtra("msg", q.get("msg"));
            if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            return "{\"ok\":1}";
        }
        if ("/api/action".equals(path)) {
            String a = q.get("a");
            if (a == null || !a.matches("[a-z_]{3,20}")) return "{\"err\":\"action\"}";
            OverlayService.launch(c, a);
            return "{\"ok\":1}";
        }
        return null;
    }

    private static long iv(Map<String, String> q, String k, long d) {
        try { return Long.parseLong(q.get(k)); } catch (Exception e) { return d; }
    }

    static Map<String, String> parse(String qs) {
        HashMap<String, String> m = new HashMap<>();
        for (String kv : qs.split("&")) {
            if (kv.isEmpty()) continue;
            int i = kv.indexOf('=');
            try {
                String k = URLDecoder.decode(i < 0 ? kv : kv.substring(0, i), "UTF-8");
                String v = i < 0 ? "" : URLDecoder.decode(kv.substring(i + 1), "UTF-8");
                m.put(k, v);
            } catch (Exception ignored) {}
        }
        return m;
    }

    @Override public void tick(long now) {}

    @Override public void stop() {
        run = false;
        try { if (ss != null) ss.close(); } catch (Throwable ignored) {}
        try { if (nsd != null && reg != null) nsd.unregisterService(reg); } catch (Throwable ignored) {}
        ss = null;
    }
}
