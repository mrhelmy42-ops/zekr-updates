package com.zekr.core;

import android.content.Context;
import android.content.SharedPreferences;

import com.zekr.core.schema.Schema;
import com.zekr.core.schema.Setting;

import org.json.JSONArray;

import java.util.Map;

/**
 * هجرة 6.7.1: الملف ("p") والمفاتيح وصيغة JSON للمناسبات والأذكار نفسها، فالإعدادات بتتنقل لوحدها. بنعمل مرة واحدة بس:
 * ننضّف أي قيمة بنوع غلط، وأي JSON تالف، ونتخطّى معالج التشغيل الأول لمستخدم قديم.
 */
public final class Migrate671 {
    private Migrate671() {}

    public static void run(Context c) {
        try {
            SharedPreferences sp = Prefs.sp(c);
            if (sp.getBoolean("mig671", false)) return;
            Map<String, ?> all = sp.getAll();
            SharedPreferences.Editor e = sp.edit().putBoolean("mig671", true);
            int fixed = 0;
            boolean old = !all.isEmpty();
            if (old) {
                for (Setting s : Schema.all()) {
                    Object v = all.get(s.key);
                    if (v != null && !(v instanceof Integer)) { e.remove(s.key); fixed++; }
                }
                for (String k : new String[]{"occ", "adhkar"}) {
                    Object v = all.get(k);
                    if (v == null) continue;
                    boolean ok = v instanceof String;
                    if (ok) try { new JSONArray((String) v); } catch (Exception x) { ok = false; }
                    if (!ok) { e.remove(k); fixed++; }
                }
                e.putInt("setupDone", 1);
            }
            e.apply();
            if (old) Boot.note(c, "migrated 6.7.1 settings, fixed " + fixed);
        } catch (Throwable t) {
            CrashLog.log(c, "migrate671", t);
        }
    }
}
