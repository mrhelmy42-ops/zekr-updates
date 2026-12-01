package com.zekr.clock;

import android.content.Context;

import com.zekr.core.Prefs;
import com.zekr.core.draw.TvPreview;
import com.zekr.core.time.Hijri;
import com.zekr.core.time.IcuHijri;
import com.zekr.core.time.Occasion;
import com.zekr.core.time.OccasionStore;

import java.io.File;
import java.util.Calendar;
import java.util.List;

/** تهاني المناسبات: لما تيجي مناسبة مسجّلة (ميلادي/هجري) في ساعتها بتظهر التهنئة بالإطار والصورة، وكل مناسبة مرة (أو كل ٢/٤ ساعات حسب الإعداد) */
final class GreetPart implements Part {
    static final int[] GDUR = {10, 20, 30, 60, 120};
    private final Context c;
    private final PopupPart popup;
    private final IcuHijri cv = new IcuHijri();
    private String raw = "";
    private List<Occasion> list;

    GreetPart(Context c, PopupPart popup) {
        this.c = c;
        this.popup = popup;
    }

    @Override public boolean start() { return true; }

    static TvPreview.Greet toGreet(Context c, Occasion o) {
        TvPreview.Greet g = new TvPreview.Greet();
        g.name = o.name; g.msg = o.msg; g.type = o.type; g.month = o.month; g.frame = o.frame; g.id = o.id;
        g.photo = new File(OccasionStore.photoPath(c, o.id)).exists();
        return g;
    }

    /** تجربة مناسبة: id > 0 = مناسبة محفوظة (بصورتها)، وإلا مناسبة مؤقتة بالاسم والنص («الآن فورًا» من غير حفظ) */
    void testOccasion(long id, String name, String msg) {
        Occasion o = null;
        if (id > 0) for (Occasion it : OccasionStore.load(c)) if (it.id == id) o = it;
        if (o == null) {
            if (name == null || name.trim().isEmpty()) { test(); return; }
            o = new Occasion();
            o.name = name.trim();
            o.msg = msg == null ? "" : msg.trim();
        }
        popup.show(TvPreview.GREET, toGreet(c, o), GDUR[Prefs.g(c, "gdur")] * 1000L);
    }

    /** تجربة يدوية: التهنئة الافتراضية */
    void test() {
        popup.show(TvPreview.GREET, null, GDUR[Prefs.g(c, "gdur")] * 1000L);
    }

    /** اختصار الريموت: أول مناسبة النهارده لو فيه، وإلا التهنئة الافتراضية */
    void showNow() {
        long now = System.currentTimeMillis();
        List<Occasion> l = OccasionStore.load(c);
        Calendar cal = Calendar.getInstance();
        int[] hj = Hijri.of(cv, now, Prefs.g(c, "hijriAdj"));
        for (Occasion it : l) {
            if (it.on && it.matches(cal, hj)) {
                popup.show(TvPreview.GREET, toGreet(c, it), GDUR[Prefs.g(c, "gdur")] * 1000L);
                return;
            }
        }
        test();
    }

    private boolean isDone(String key) { return ("," + Prefs.sp(c).getString("greetDone", "") + ",").contains("," + key + ","); }

    private void markDone(String key) {
        String old = Prefs.sp(c).getString("greetDone", "");
        String[] a = old.isEmpty() ? new String[0] : old.split(",");
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, a.length - 40); i < a.length; i++) sb.append(a[i]).append(',');
        sb.append(key);
        Prefs.sp(c).edit().putString("greetDone", sb.toString()).apply();
    }

    @Override public void tick(long now) {
        if (!Prefs.b(c, "occOn") || popup.isShowing()) return;
        String r = OccasionStore.raw(c);
        if (list == null || !r.equals(raw)) { raw = r; list = OccasionStore.load(c); }
        if (list.isEmpty()) return;
        Calendar cal = Calendar.getInstance();
        int[] hj = Hijri.of(cv, now, Prefs.g(c, "hijriAdj"));
        int every = Prefs.g(c, "occEvery"); // 0 مرة واحدة، 1 كل ساعتين، 2 كل ٤ ساعات
        for (Occasion it : list) {
            if (!it.on || !it.matches(cal, hj)) continue;
            Calendar st = Calendar.getInstance();
            st.set(Calendar.HOUR_OF_DAY, it.hour);
            st.set(Calendar.MINUTE, it.minute);
            st.set(Calendar.SECOND, 0);
            st.set(Calendar.MILLISECOND, 0);
            long start = st.getTimeInMillis();
            if (now < start) continue;
            long step = every == 0 ? 0 : (every == 1 ? 2 : 4) * 3600000L;
            if (step > 0 && cal.get(Calendar.HOUR_OF_DAY) >= 22) continue;
            long k = step == 0 ? 0 : (now - start) / step;
            String key = it.id + "-" + cal.get(Calendar.YEAR) + "-" + cal.get(Calendar.DAY_OF_YEAR) + "-" + k;
            if (isDone(key)) continue;
            markDone(key);
            popup.show(TvPreview.GREET, toGreet(c, it), GDUR[Prefs.g(c, "gdur")] * 1000L);
            return;
        }
    }

    @Override public void stop() {}
}
