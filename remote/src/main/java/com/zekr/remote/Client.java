package com.zekr.remote;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** اتصال بسيط بسيرفر الساعة (HTTP على الشبكة المحلية). الدوال بتتنادى من thread خلفي */
final class Client {
    private Client() {}

    static String host = "", pin = "";

    static String get(String path, String... kv) throws Exception {
        StringBuilder u = new StringBuilder("http://").append(host.contains(":") ? host : host + ":8765").append(path)
                .append("?pin=").append(URLEncoder.encode(pin, "UTF-8"));
        for (int i = 0; i + 1 < kv.length; i += 2) u.append('&').append(URLEncoder.encode(kv[i], "UTF-8")).append('=').append(URLEncoder.encode(kv[i + 1], "UTF-8"));
        HttpURLConnection c = (HttpURLConnection) new URL(u.toString()).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(6000);
        int code = c.getResponseCode();
        if (code == 401) throw new Exception("PIN");
        if (code == 429) throw new Exception("LOCK");
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while (in != null && (n = in.read(b)) > 0) o.write(b, 0, n);
        c.disconnect();
        if (code >= 400) throw new Exception("HTTP " + code);
        return o.toString("UTF-8");
    }

    static String post(String path, byte[] data) throws Exception {
        String u = "http://" + (host.contains(":") ? host : host + ":8765") + path + (path.contains("?") ? "&pin=" : "?pin=") + URLEncoder.encode(pin, "UTF-8");
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(30000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setFixedLengthStreamingMode(data.length);
        c.getOutputStream().write(data);
        int code = c.getResponseCode();
        if (code == 401) throw new Exception("PIN");
        if (code >= 400) throw new Exception("HTTP " + code);
        c.disconnect();
        return "ok";
    }
}
