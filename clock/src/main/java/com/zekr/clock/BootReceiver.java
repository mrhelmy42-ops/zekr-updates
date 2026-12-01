package com.zekr.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import com.zekr.core.Boot;
import com.zekr.core.Prefs;

/** بعد الإقلاع أو بعد تحديث التطبيق: يشغّل الساعة لو كانت شغّالة. وبيسجّل اللي حصل علشان التشخيص */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i == null ? "" : String.valueOf(i.getAction());
        boolean boot = !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a);
        if (boot) Boot.mark(c, "recv");
        try {
            boolean en = Prefs.b(c, "enabled"), bt = Prefs.b(c, "boot");
            boolean draw = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
            Boot.note(c, a + " enabled=" + en + " boot=" + bt + " overlay=" + draw);
            if (!en || (boot && !bt) || !draw) return;
            OverlayService.launch(c, null);
        } catch (Throwable t) {
            Boot.note(c, a + " ERR " + t);
        }
    }
}
