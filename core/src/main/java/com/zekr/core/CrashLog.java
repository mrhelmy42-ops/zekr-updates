package com.zekr.core;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** سجل أخطاء بسيط في ملف داخل التطبيق (zekr_log.txt). بيمنع تكرار نفس الخطأ كل نص ثانية */
public class CrashLog {
    private static long last = 0;

    public static synchronized void log(Context c, String where, Throwable t) {
        try {
            long now = System.currentTimeMillis();
            if (now - last < 10000) return;
            last = now;
            File f = new File(c.getFilesDir(), "zekr_log.txt");
            if (f.length() > 100000) f.delete();
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            String line = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(now))
                    + "  [" + where + "]  " + sw + "\n";
            FileOutputStream o = new FileOutputStream(f, true);
            o.write(line.getBytes("UTF-8"));
            o.close();
        } catch (Throwable ignored) {}
    }
}
