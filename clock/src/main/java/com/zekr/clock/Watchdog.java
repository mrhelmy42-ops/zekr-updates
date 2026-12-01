package com.zekr.clock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import com.zekr.core.Boot;
import com.zekr.core.Prefs;

/** حارس: منبّه كل ١٥ دقيقة بيرجّع الساعة لو النظام قفل الخدمة في الخلفية */
public class Watchdog extends BroadcastReceiver {
    private static PendingIntent pi(Context c) {
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, 77, new Intent(c, Watchdog.class), fl);
    }

    static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 5 * 60000L,
                    AlarmManager.INTERVAL_FIFTEEN_MINUTES, pi(c));
        } catch (Exception ignored) {}
    }

    static void cancel(Context c) {
        try {
            ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c));
        } catch (Exception ignored) {}
    }

    @Override public void onReceive(Context c, Intent i) {
        try {
            if (!Prefs.b(c, "enabled")) return;
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(c)) return;
            OverlayService.launch(c, null);
        } catch (Throwable t) {
            Boot.note(c, "watchdog: " + t);
        }
    }
}
