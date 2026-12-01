package com.zekr.clock;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.zekr.core.Ui;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;

/** متصفح ملفات بسيط للصور – بيشوف الفلاشة (USB) والذاكرة */
public class FilePickerActivity extends Activity {
    private LinearLayout list;
    private TextView path;
    private File cur = null; // null = قايمة الأماكن
    private ScrollView sv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(60, 20, 60, 20);
        l.setBackgroundColor(0xFF0B1220);

        path = new TextView(this);
        path.setTextColor(0xFF9AE6B4);
        path.setTextSize(16);
        path.setGravity(Gravity.CENTER);
        l.addView(path);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        l.addView(list);

        sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(l);
        setContentView(sv);

        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 33
                && checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 9);
        } else {
            build();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) build();
        else { Toast.makeText(this, "لازم توافق على إذن التخزين عشان أشوف الفلاشة", Toast.LENGTH_LONG).show(); finish(); }
    }

    private static boolean isImage(String n) {
        String s = n.toLowerCase();
        return s.endsWith(".jpg") || s.endsWith(".jpeg") || s.endsWith(".png") || s.endsWith(".webp") || s.endsWith(".bmp");
    }

    private ArrayList<File> roots() {
        LinkedHashSet<File> set = new LinkedHashSet<>();
        set.add(Environment.getExternalStorageDirectory());
        String[] bases = {"/storage", "/mnt/media_rw", "/mnt/usb", "/mnt/usbhost", "/mnt/sdcard", "/mnt/external_sd", "/mnt"};
        for (String bs : bases) {
            File f = new File(bs);
            File[] kids = f.listFiles();
            if (kids == null) continue;
            for (File k : kids) {
                String n = k.getName();
                if (k.isDirectory() && !n.equals("self") && !n.equals("emulated") && !n.equals("runtime")
                        && !n.equals("asec") && !n.equals("obb") && !n.equals("secure")) set.add(k);
            }
        }
        ArrayList<File> out = new ArrayList<>();
        for (File f : set) if (f.exists() && f.isDirectory()) out.add(f);
        return out;
    }

    private TextView item(String t, final Runnable r) {
        TextView b = Ui.button(this, t, r);
        b.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        list.addView(b);
        return b;
    }

    private void build() {
        list.removeAllViews();
        TextView first = null;
        if (cur == null) {
            path.setText("اختار مكان (فلاشة أو ذاكرة)");
            for (final File f : roots()) {
                TextView b = item("📁  " + f.getAbsolutePath(), () -> { cur = f; build(); });
                if (first == null) first = b;
            }
            if (first == null) {
                TextView t = new TextView(this);
                t.setText("مش لاقي أماكن تخزين. تأكد إن الفلاشة متوصّلة.");
                t.setTextColor(Color.WHITE);
                t.setTextSize(18);
                t.setGravity(Gravity.CENTER);
                list.addView(t);
            }
        } else {
            path.setText(cur.getAbsolutePath());
            first = item("⬆  رجوع", () -> {
                File p = cur.getParentFile();
                cur = (p == null || p.getAbsolutePath().equals("/")) ? null : p;
                build();
            });
            File[] kids = cur.listFiles();
            if (kids == null) kids = new File[0];
            Arrays.sort(kids, new Comparator<File>() {
                @Override public int compare(File a, File b) {
                    if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
            int shown = 0;
            for (final File k : kids) {
                if (k.getName().startsWith(".")) continue;
                if (k.isDirectory()) {
                    item("📁  " + k.getName(), () -> { cur = k; build(); });
                } else if (isImage(k.getName())) {
                    item("🖼  " + k.getName(), () -> {
                        setResult(RESULT_OK, new Intent().putExtra("path", k.getAbsolutePath()));
                        finish();
                    });
                } else continue;
                if (++shown >= 400) break;
            }
            if (shown == 0) {
                TextView t = new TextView(this);
                t.setText("مفيش صور أو مجلدات هنا");
                t.setTextColor(Color.WHITE);
                t.setTextSize(18);
                t.setGravity(Gravity.CENTER);
                list.addView(t);
            }
        }
        if (first != null) first.requestFocus();
        sv.scrollTo(0, 0);
    }

    @Override public void onBackPressed() {
        if (cur != null) {
            File p = cur.getParentFile();
            cur = (p == null || p.getAbsolutePath().equals("/")) ? null : p;
            build();
        } else {
            super.onBackPressed();
        }
    }
}
