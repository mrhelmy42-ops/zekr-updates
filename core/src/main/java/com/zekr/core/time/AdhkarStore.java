package com.zekr.core.time;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** تخزين قايمة الأذكار (نفس صيغة القديم: مفتاح "adhkar" في ملف الإعدادات) + الأذكار الافتراضية من الموارد */
public final class AdhkarStore {
    private AdhkarStore() {}

    private static void addDefaults(Context c, List<AdhkarItem> l) {
        for (String s : c.getResources().getStringArray(R.array.adhkar_morning)) l.add(new AdhkarItem(s, true, AdhkarItem.MORNING));
        for (String s : c.getResources().getStringArray(R.array.adhkar_evening)) l.add(new AdhkarItem(s, true, AdhkarItem.EVENING));
        for (String s : c.getResources().getStringArray(R.array.adhkar_friday)) l.add(new AdhkarItem(s, true, AdhkarItem.FRIDAY));
    }

    private static void addAll(Context c, List<AdhkarItem> l, int arr, int kind) {
        for (String s : c.getResources().getStringArray(arr)) l.add(new AdhkarItem(s, true, kind));
    }

    public static List<AdhkarItem> load(Context c) {
        ArrayList<AdhkarItem> l = new ArrayList<>();
        String s = Prefs.sp(c).getString("adhkar", null);
        if (s != null) {
            try {
                JSONArray a = new JSONArray(s);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    l.add(new AdhkarItem(o.getString("t"), o.optBoolean("on", true), o.optInt("k", 0)));
                }
                if (Prefs.sp(c).getInt("azver", 1) < 2) { // ترقية: إضافة أذكار الصباح والمساء والجمعة
                    addDefaults(c, l);
                    Prefs.sp(c).edit().putInt("azver", 2).apply();
                    save(c, l);
                }
                return l;
            } catch (Exception ignored) { l.clear(); }
        }
        int st = Prefs.raw(c, "style");
        if (st == 1) {
            addAll(c, l, R.array.adhkar_christian, AdhkarItem.GENERAL);
            addAll(c, l, R.array.adhkar_christian_morning, AdhkarItem.MORNING);
            addAll(c, l, R.array.adhkar_christian_evening, AdhkarItem.EVENING);
        } else if (st == 2) {
            addAll(c, l, R.array.adhkar_general_wisdom, AdhkarItem.GENERAL);
            addAll(c, l, R.array.adhkar_wisdom_morning, AdhkarItem.MORNING);
            addAll(c, l, R.array.adhkar_wisdom_evening, AdhkarItem.EVENING);
        } else {
            for (String d : c.getResources().getStringArray(R.array.adhkar_general)) l.add(new AdhkarItem(d, true, AdhkarItem.GENERAL));
            addDefaults(c, l);
        }
        Prefs.sp(c).edit().putInt("azver", 2).apply();
        return l;
    }

    public static void save(Context c, List<AdhkarItem> l) {
        try {
            JSONArray a = new JSONArray();
            for (AdhkarItem i : l) a.put(new JSONObject().put("t", i.t).put("on", i.on).put("k", i.k));
            Prefs.sp(c).edit().putString("adhkar", a.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** الأذكار المناسبة للوقت الحالي حسب إعدادات المستخدم */
    public static List<String> pool(Context c, long[] pt, long now) {
        return AdhkarPool.pool(load(c), Prefs.b(c, "autoAz"), Prefs.b(c, "friday"), pt, now,
                java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK));
    }
}
