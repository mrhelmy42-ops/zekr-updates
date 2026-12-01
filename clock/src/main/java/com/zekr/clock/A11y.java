package com.zekr.clock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.widget.Toast;

/**
 * تفعيل خدمة إمكانية الوصول (لحافظ الشاشة واختصارات الريموت) بأكتر من طريقة، لأن بعض الرسيفرات بتخفي قايمتها:
 * ١) لو الصلاحية WRITE_SECURE_SETTINGS اتمنحت (أمر adb مرة واحدة) التطبيق بيفعّلها بنفسه بضغطة.
 * ٢) فتح شاشة النظام بأكتر من مسار (عادي + مسارات الرسيفرات المعروفة).
 * ٣) لو كله فشل: نافذة بتشرح أمر adb اللي بيفعّلها مرة واحدة.
 */
final class A11y {
    private A11y() {}

    private static String component(Context c) {
        return c.getPackageName() + "/" + KeyService.class.getName();
    }

    static boolean isOn(Context c) {
        try {
            String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(component(c));
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean canWriteSecure(Context c) {
        return c.getPackageManager().checkPermission("android.permission.WRITE_SECURE_SETTINGS", c.getPackageName()) == PackageManager.PERMISSION_GRANTED;
    }

    private static boolean enableDirect(Context c) {
        try {
            String cur = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            String comp = component(c);
            if (cur == null || cur.isEmpty()) cur = comp; else if (!cur.contains(comp)) cur = cur + ":" + comp;
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, cur);
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean tryStart(Activity a, Intent i) {
        try {
            a.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** بيرجّع true لو فتح حاجة أو فعّل الخدمة، وإلا بيعرض شرح adb */
    static void enable(final Activity a) {
        if (isOn(a)) {
            Toast.makeText(a, R.string.a11y_already, Toast.LENGTH_SHORT).show();
            return;
        }
        if (canWriteSecure(a) && enableDirect(a)) {
            Toast.makeText(a, R.string.a11y_enabled, Toast.LENGTH_LONG).show();
            return;
        }
        Intent[] tries = {
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                new Intent().setComponent(new ComponentName("com.android.settings", "com.android.settings.accessibility.AccessibilitySettings")),
                new Intent().setComponent(new ComponentName("com.android.settings", "com.android.settings.Settings$AccessibilitySettingsActivity")),
                new Intent().setComponent(new ComponentName("com.android.tv.settings", "com.android.tv.settings.accessibility.AccessibilityActivity")),
                new Intent().setComponent(new ComponentName("com.android.tv.settings", "com.android.tv.settings.system.AccessibilityActivity")),
                new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS").putExtra("android.intent.extra.COMPONENT_NAME", component(a)),
        };
        for (Intent i : tries) if (tryStart(a, i)) return;
        showAdb(a);
    }

    static void showAdb(Activity a) {
        String pkg = a.getPackageName();
        String msg = a.getString(R.string.a11y_adb_body, pkg, component(a));
        new AlertDialog.Builder(a).setTitle(R.string.a11y_adb_title).setMessage(msg)
                .setPositiveButton(android.R.string.ok, null).show();
    }
}
