package com.zekr.clock;

import android.app.Application;

import com.zekr.core.Boot;
import com.zekr.core.CrashLog;
import com.zekr.core.Safe;

/** بيراقب الأعطال (للوضع الآمن) وبيسجّل وقت بدء العملية */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try { CrashLog.log(App.this, "fatal", e); Safe.onCrash(App.this); } catch (Throwable ignored) {}
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
        com.zekr.core.Safe.onProcessStart(this);
        com.zekr.core.Migrate671.run(this);
        migrateZWhere();
        Boot.mark(this, "proc");
    }

    /** مرة واحدة: zWhere القديم كان ٤ اختيارات (٢ الاتنين، ٣ إيقاف)؛ دلوقتي ٥ (٢ دائري، ٣ الاتنين، ٤ إيقاف) */
    private void migrateZWhere() {
        try {
            android.content.SharedPreferences sp = com.zekr.core.Prefs.sp(this);
            if (sp.getBoolean("zwMig5", false)) return;
            android.content.SharedPreferences.Editor e = sp.edit().putBoolean("zwMig5", true);
            if (sp.contains("zWhere")) {
                int v = sp.getInt("zWhere", 1);
                if (v == 2) e.putInt("zWhere", 3); else if (v == 3) e.putInt("zWhere", 4);
            }
            e.apply();
        } catch (Throwable ignored) {}
    }
}
