package com.zekr.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/**
 * التحديث الأونلاين (منقول من الساعة القديمة ومشترك بين الساعة والريموت): بيقرا ملف update JSON من GitHub،
 * بينزّل الـ APK، بيتأكد منه (الاسم + رقم النسخة + المفتاح + sha256)، وبيفتح شاشة التثبيت.
 * عنوان الملف بيجي من مورد النص update_url (بيتحدد في build.gradle لكل قناة: تجربة / نهائي).
 * الاتصال بشهادات جذرية مضمّنة (assets/cacerts.pem) لأن رسيفرات أندرويد 7 القديمة مش بتثق في شهادة GitHub.
 */
public final class Updater {
    private Updater() {}

    public static final String DEFAULT_URL = "https://raw.githubusercontent.com/mrhelmy42-ops/zekr-updates/main/update-next.json";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService EX = Executors.newSingleThreadExecutor();
    private static volatile boolean busy = false;

    public static class App {
        public int code;
        public String name = "", url = "", sha = "", notes = "";
    }

    public static class Result {
        public App clock, remote;
        public String error;
        /** تحديث تطبيقنا إحنا (حسب اسم الحزمة) */
        public App mine;
    }

    public interface Done { void on(Result r); }
    public interface Prog { void on(int pct); }
    public interface Fin { void on(String error); }

    /** "clock" أو "remote" حسب اسم الحزمة */
    public static String moduleKey(Context c) { return c.getPackageName().contains("remote") ? "remote" : "clock"; }

    public static String updateUrl(Context c) {
        int id = c.getResources().getIdentifier("update_url", "string", c.getPackageName());
        return id == 0 ? DEFAULT_URL : c.getString(id);
    }

    // ---------- فحص ----------
    public static void check(final Context c, final Done d) {
        EX.execute(() -> {
            final Result r = new Result();
            try {
                String txt = new String(fetch(c, updateUrl(c) + "?t=" + System.currentTimeMillis(), 200000), "UTF-8");
                JSONObject o = new JSONObject(txt);
                r.clock = app(o.optJSONObject("clock"));
                r.remote = app(o.optJSONObject("remote"));
                r.mine = "remote".equals(moduleKey(c)) ? r.remote : r.clock;
                c.getSharedPreferences("upd", Context.MODE_PRIVATE).edit()
                        .putLong("last", System.currentTimeMillis())
                        .putInt("availCode", r.mine != null ? r.mine.code : 0)
                        .putString("availName", r.mine != null ? r.mine.name : "").apply();
            } catch (Exception e) {
                r.error = c.getString(R.string.upd_err_check, e.getClass().getSimpleName() + " - " + e.getMessage());
            }
            MAIN.post(() -> d.on(r));
        });
    }

    private static App app(JSONObject o) {
        if (o == null) return null;
        App a = new App();
        a.code = o.optInt("versionCode", 0);
        a.name = o.optString("versionName", "");
        a.url = o.optString("url", o.optString("apkUrl", ""));
        a.sha = o.optString("sha256", "").trim().toLowerCase();
        a.notes = o.optString("notes", "");
        return a.code > 0 && a.url.startsWith("https://") ? a : null;
    }

    public static int myCode(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; }
        catch (Exception e) { return 0; }
    }

    public static String myName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }

    public static boolean isNewer(Context c, App a) { return a != null && a.code > myCode(c); }

    public static boolean due(Context c) { return due(c, 12L * 3600000L); }

    public static boolean due(Context c, long ms) {
        long last = c.getSharedPreferences("upd", Context.MODE_PRIVATE).getLong("last", 0);
        return System.currentTimeMillis() - last > ms;
    }

    /** اسم النسخة الأحدث لو فيه تحديث (من آخر فحص ناجح)، أو null */
    public static String availName(Context c) {
        SharedPreferences s = c.getSharedPreferences("upd", Context.MODE_PRIVATE);
        return s.getInt("availCode", 0) > myCode(c) ? s.getString("availName", "") : null;
    }

    // ---------- اتصال آمن بشهادات مضمّنة ----------
    private static SSLSocketFactory sslf;

    private static synchronized SSLSocketFactory factory(Context c) throws Exception {
        if (sslf != null) return sslf;
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        InputStream in = c.getAssets().open("cacerts.pem");
        try {
            int i = 0;
            java.util.Collection<? extends java.security.cert.Certificate> all = cf.generateCertificates(in);
            for (java.security.cert.Certificate ce : all) ks.setCertificateEntry("c" + (i++), (X509Certificate) ce);
        } finally { in.close(); }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(null, tmf.getTrustManagers(), null);
        sslf = sc.getSocketFactory();
        return sslf;
    }

    /** بيفتح الاتصال وبيتبع التحويلات (https بس) بنفس الشهادات */
    private static HttpURLConnection open(Context c, String u, int readMs) throws Exception {
        String cur = u;
        for (int hop = 0; hop < 6; hop++) {
            if (!cur.startsWith("https://")) throw new Exception(c.getString(R.string.upd_err_insecure));
            HttpURLConnection h = (HttpURLConnection) new URL(cur).openConnection();
            if (h instanceof HttpsURLConnection) ((HttpsURLConnection) h).setSSLSocketFactory(factory(c));
            h.setConnectTimeout(10000);
            h.setReadTimeout(readMs);
            h.setUseCaches(false);
            h.setInstanceFollowRedirects(false);
            int rc = h.getResponseCode();
            if (rc == 301 || rc == 302 || rc == 303 || rc == 307 || rc == 308) {
                String loc = h.getHeaderField("Location");
                h.disconnect();
                if (loc == null) throw new Exception("redirect");
                cur = new URL(new URL(cur), loc).toString();
                continue;
            }
            return h;
        }
        throw new Exception("redirects");
    }

    /** تنزيل نص/بيانات https بنفس الشهادات المضمّنة (للطقس والفحص). بيشتغل على أندرويد 7 اللي شهاداته قديمة */
    public static byte[] fetchSecure(Context c, String u, int max) throws Exception { return fetch(c, u, max); }

    /** طلب https بأي أسلوب (GET/PUT/DELETE) بنفس الشهادات المضمّنة. بيرجّع نص الرد */
    public static String request(Context c, String method, String url, String body, int readMs) throws Exception {
        if (!url.startsWith("https://")) throw new Exception("insecure");
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        if (h instanceof HttpsURLConnection) ((HttpsURLConnection) h).setSSLSocketFactory(factory(c));
        h.setConnectTimeout(8000);
        h.setReadTimeout(readMs);
        h.setUseCaches(false);
        h.setRequestMethod(method);
        if (body != null) {
            byte[] b = body.getBytes("UTF-8");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            h.setFixedLengthStreamingMode(b.length);
            h.getOutputStream().write(b);
        }
        int rc = h.getResponseCode();
        InputStream in = rc >= 400 ? h.getErrorStream() : h.getInputStream();
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while (in != null && (n = in.read(buf)) > 0) { o.write(buf, 0, n); if (o.size() > 200000) break; }
        h.disconnect();
        if (rc >= 400) throw new Exception("http " + rc);
        return o.toString("UTF-8");
    }

    private static byte[] fetch(Context c, String u, int max) throws Exception {
        HttpURLConnection h = open(c, u, 15000);
        int rc = h.getResponseCode();
        if (rc != 200) throw new Exception("http " + rc);
        InputStream in = h.getInputStream();
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            o.write(b, 0, n);
            if (o.size() > max) throw new Exception("big");
        }
        in.close();
        return o.toByteArray();
    }

    /** تنزيل ملف لـ dest (بيتكتب في ملف مؤقت وبعدين بيتسمّى). بيرجّع null لو نجح أو رسالة الخطأ */
    static String download(Context c, String u, File dest, String sha, final Prog p) {
        File tmp = new File(dest.getPath() + ".part");
        try {
            File dir = dest.getParentFile();
            if (!dir.exists()) dir.mkdirs();
            HttpURLConnection h = open(c, u, 20000);
            if (h.getResponseCode() != 200) return c.getString(R.string.upd_err_server, h.getResponseCode());
            final long total = h.getContentLength();
            InputStream in = h.getInputStream();
            FileOutputStream fo = new FileOutputStream(tmp);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[16384];
            long got = 0;
            int n, last = -1;
            while ((n = in.read(b)) > 0) {
                fo.write(b, 0, n);
                md.update(b, 0, n);
                got += n;
                if (got > 150L * 1024 * 1024) { fo.close(); tmp.delete(); return c.getString(R.string.upd_err_big); }
                if (total > 0 && p != null) {
                    final int pct = (int) (got * 100 / total);
                    if (pct != last) { last = pct; MAIN.post(() -> p.on(pct)); }
                }
            }
            fo.close();
            in.close();
            if (!sha.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (byte x : md.digest()) sb.append(String.format("%02x", x));
                if (!sb.toString().equals(sha)) { tmp.delete(); return c.getString(R.string.upd_err_sha); }
            }
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) return c.getString(R.string.upd_err_save);
            return null;
        } catch (Exception e) {
            tmp.delete();
            return c.getString(R.string.upd_err_download, e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    /** بيتأكد إن الملف تطبيق بالاسم والنسخة المطلوبين (ولو sameSig: بنفس مفتاح التوقيع المثبّت) */
    @SuppressWarnings("deprecation")
    static String verify(Context c, File f, String pkg, int code, boolean sameSig) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo pi = pm.getPackageArchiveInfo(f.getAbsolutePath(), PackageManager.GET_SIGNATURES);
            if (pi == null) return c.getString(R.string.upd_err_notapp);
            if (!pkg.equals(pi.packageName)) return c.getString(R.string.upd_err_otherapp);
            if (pi.versionCode != code) return c.getString(R.string.upd_err_code);
            if (sameSig) {
                PackageInfo mine = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
                if (pi.signatures != null && pi.signatures.length > 0 && mine.signatures != null
                        && mine.signatures.length > 0 && !pi.signatures[0].equals(mine.signatures[0]))
                    return c.getString(R.string.upd_err_key);
            }
            return null;
        } catch (Exception e) {
            return c.getString(R.string.upd_err_verify);
        }
    }

    public static File apkFile(Context c, int code) {
        return new File(new File(c.getCacheDir(), "upd"), "zekr_" + moduleKey(c) + "_" + code + ".apk");
    }

    /** تنزيل تحديث التطبيق نفسه في cache/upd/ والتحقق منه */
    public static void download(final Context c, final App a, final Prog p, final Fin fin) {
        if (busy) { fin.on(c.getString(R.string.upd_err_busy)); return; }
        busy = true;
        EX.execute(() -> {
            File dir = new File(c.getCacheDir(), "upd");
            File[] old = dir.listFiles();
            if (old != null) for (File x : old) x.delete();
            File dest = apkFile(c, a.code);
            String err = download(c, a.url, dest, a.sha, p);
            if (err == null) err = verify(c, dest, c.getPackageName(), a.code, true);
            if (err != null) dest.delete();
            final String fe = err;
            busy = false;
            MAIN.post(() -> fin.on(fe));
        });
    }

    // ---------- تنزيل APK الريموت (الساعة بتخدمه للموبايل على /remote.apk) ----------
    public static File remoteApk(Context c) { return new File(new File(c.getFilesDir(), "remote"), "ZEKR_REMOTE.apk"); }

    public static String remoteApkName(Context c) { return c.getSharedPreferences("upd", Context.MODE_PRIVATE).getString("remoteApkName", ""); }

    public static void fetchRemoteApk(final Context c, final Prog p, final Fin fin) {
        check(c, new Done() {
            @Override public void on(Result r) {
                if (r.error != null) { fin.on(r.error); return; }
                if (r.remote == null) { fin.on(c.getString(R.string.upd_err_check, "no remote entry")); return; }
                final App a = r.remote;
                EX.execute(() -> {
                    File dest = remoteApk(c);
                    String err = download(c, a.url, dest, a.sha, p);
                    if (err == null) err = verify(c, dest, c.getPackageName().replace("clock", "remote"), a.code, false);
                    if (err != null) dest.delete();
                    else c.getSharedPreferences("upd", Context.MODE_PRIVATE).edit().putString("remoteApkName", a.name).apply();
                    final String fe = err;
                    MAIN.post(() -> fin.on(fe));
                });
            }
        });
    }

    // ---------- التثبيت ----------
    /** بيفتح شاشة تثبيت أندرويد. لو "مصادر غير معروفة" مقفولة بيودّي صاحب الجهاز يفتحها الأول */
    public static void install(Activity a, File f) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
                android.widget.Toast.makeText(a, R.string.upd_allow_install, android.widget.Toast.LENGTH_LONG).show();
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())));
                return;
            }
            Uri u = Uri.parse("content://" + ApkProvider.authority(a) + "/" + f.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            android.widget.Toast.makeText(a, R.string.upd_err_installer, android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
