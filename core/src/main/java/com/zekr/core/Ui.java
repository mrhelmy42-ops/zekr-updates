package com.zekr.core;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.text.BidiFormatter;
import android.widget.TextView;

/** أدوات واجهة صغيرة مشتركة */
public final class Ui {
    private Ui() {}

    public static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** الساعة بتجبر الوضع الأفقي (مورد bool اسمه zekr_landscape بيتحدد في build.gradle) */
    public static void orient(Activity a) {
        int id = a.getResources().getIdentifier("zekr_landscape", "bool", a.getPackageName());
        if (id != 0 && a.getResources().getBoolean(id)) a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    /** يمنع انعكاس ترتيب الأرقام/الإنجليزي جوه النص العربي (مثل 7.0.0-dev1) */
    public static String ltr(String s) { return BidiFormatter.getInstance().unicodeWrap(s); }

    public static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(c, 6), 0, dp(c, 6));
        return t;
    }

    /** شكل الزرار: داكن عادي، وذهبي بإطار أبيض ومكبّر شوية لما ياخد التركيز (واضح من بعيد بالريموت) */
    public static void styleButton(final TextView t) {
        Context c = t.getContext();
        android.graphics.drawable.GradientDrawable normal = new android.graphics.drawable.GradientDrawable();
        normal.setColor(0xFF1E293B);
        normal.setCornerRadius(dp(c, 12));
        normal.setStroke(dp(c, 2), 0xFF334155);
        android.graphics.drawable.GradientDrawable focused = new android.graphics.drawable.GradientDrawable();
        focused.setColor(0xFFFFD700);
        focused.setCornerRadius(dp(c, 12));
        focused.setStroke(dp(c, 3), Color.WHITE);
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_focused}, focused);
        sl.addState(new int[]{android.R.attr.state_pressed}, focused);
        sl.addState(new int[]{}, normal);
        t.setBackground(sl);
        t.setTextColor(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
                new int[]{0xFF000000, 0xFF000000, 0xFFFFD700}));
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(c, 24), dp(c, 12), dp(c, 24), dp(c, 12));
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnFocusChangeListener(new android.view.View.OnFocusChangeListener() {
            @Override public void onFocusChange(android.view.View v, boolean has) {
                t.animate().scaleX(has ? 1.06f : 1f).scaleY(has ? 1.06f : 1f).setDuration(120).start();
            }
        });
    }

    /** زرار قابل للتركيز بالريموت */
    public static TextView button(Context c, String s, final Runnable onClick) {
        TextView t = text(c, s, 20, Color.BLACK);
        styleButton(t);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> onClick.run());
        return t;
    }

    // ================= كروت وصفوف موحّدة (الساعة والريموت) =================

    private static android.graphics.drawable.Drawable cardBg(Context c) {
        android.graphics.drawable.GradientDrawable f = new android.graphics.drawable.GradientDrawable();
        f.setColor(0xFF22304F);
        f.setStroke(dp(c, 2), 0xFFFFD700);
        f.setCornerRadius(dp(c, 12));
        android.graphics.drawable.GradientDrawable n = new android.graphics.drawable.GradientDrawable();
        n.setColor(0xFF16213A);
        n.setStroke(dp(c, 1), 0xFF263552);
        n.setCornerRadius(dp(c, 12));
        android.graphics.drawable.StateListDrawable sl = new android.graphics.drawable.StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_focused}, f);
        sl.addState(new int[]{android.R.attr.state_pressed}, f);
        sl.addState(new int[]{}, n);
        return sl;
    }

    /** كارت بعرض كامل داخل مكانه: عنوان + سطر فرعي (عدد / وصف) */
    public static android.widget.LinearLayout card(Context c, String title, String sub, final Runnable onClick) {
        return card(c, null, title, sub, onClick);
    }

    /** كارت بأيقونة (إيموجي) فوق العنوان؛ الـtag بيرجّع TextView السطر الفرعي علشان يتحدّث */
    public static android.widget.LinearLayout card(Context c, String icon, String title, String sub, final Runnable onClick) {
        android.widget.LinearLayout k = new android.widget.LinearLayout(c);
        k.setOrientation(android.widget.LinearLayout.VERTICAL);
        k.setGravity(android.view.Gravity.CENTER);
        k.setPadding(dp(c, 12), dp(c, 14), dp(c, 12), dp(c, 14));
        k.setBackground(cardBg(c));
        k.setFocusable(true);
        k.setClickable(true);
        if (icon != null) {
            TextView ic = new TextView(c);
            ic.setText(icon);
            ic.setTextSize(30);
            ic.setGravity(android.view.Gravity.CENTER);
            k.addView(ic);
        }
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(18);
        t.setTextColor(0xFFFFD700);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        k.addView(t);
        {
            TextView u = new TextView(c);
            k.setTag(u);
            u.setText(sub);
            u.setTextSize(13);
            u.setTextColor(0xFF94A3B8);
            u.setGravity(android.view.Gravity.CENTER);
            k.addView(u);
        }
        k.setOnClickListener(v -> onClick.run());
        return k;
    }

    /** بيرص العناصر في شبكة أعمدة متساوية العرض (weight=1) */
    public static void grid(Context c, android.widget.LinearLayout parent, java.util.List<? extends android.view.View> items, int cols) {
        for (int i = 0; i < items.size(); i += cols) {
            android.widget.LinearLayout r = new android.widget.LinearLayout(c);
            r.setWeightSum(cols);
            for (int j = 0; j < cols; j++) {
                android.view.View v = i + j < items.size() ? items.get(i + j) : new android.view.View(c);
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, -2, 1f);
                lp.setMargins(dp(c, 5), dp(c, 5), dp(c, 5), dp(c, 5));
                if (i + j >= items.size()) v.setFocusable(false);
                r.addView(v, lp);
            }
            parent.addView(r, new android.widget.LinearLayout.LayoutParams(-1, -2));
        }
    }

    public interface Step {
        String value();
        void step(int dir);
    }

    private static TextView stepBtn(Context c, String s, final Runnable r) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(22);
        t.setTextColor(0xFFFFD700);
        t.setGravity(android.view.Gravity.CENTER);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF1E293B);
        g.setCornerRadius(dp(c, 8));
        t.setBackground(g);
        t.setClickable(true);
        t.setFocusable(false); // بالريموت الصف نفسه بياخد ← →
        t.setOnClickListener(v -> r.run());
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(dp(c, 44), dp(c, 40));
        lp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
        t.setLayoutParams(lp);
        return t;
    }

    /** صف إعداد: الاسم، ثم [−] القيمة [+]. بالريموت: ← → تغيّر، OK = التالي */
    public static android.widget.LinearLayout stepRow(Context c, String label, final Step st) {
        final android.widget.LinearLayout r = new android.widget.LinearLayout(c);
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 14), dp(c, 8), dp(c, 10), dp(c, 8));
        r.setBackground(cardBg(c));
        r.setFocusable(true);
        r.setClickable(true);
        TextView name = new TextView(c);
        name.setText(label);
        name.setTextSize(17);
        name.setTextColor(Color.WHITE);
        r.addView(name, new android.widget.LinearLayout.LayoutParams(0, -2, 1f));
        final TextView val = new TextView(c);
        val.setTextSize(16);
        val.setTextColor(0xFFFFD700);
        val.setGravity(android.view.Gravity.CENTER);
        val.setMinWidth(dp(c, 110));
        final Runnable refresh = () -> val.setText(st.value());
        r.addView(stepBtn(c, "\u2212", () -> { st.step(-1); refresh.run(); }));
        r.addView(val);
        r.addView(stepBtn(c, "+", () -> { st.step(1); refresh.run(); }));
        refresh.run();
        r.setOnClickListener(v -> { st.step(1); refresh.run(); });
        r.setOnKeyListener((v, code, e) -> {
            if (e.getAction() != android.view.KeyEvent.ACTION_DOWN) return false;
            if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) { st.step(-1); refresh.run(); return true; }
            if (code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) { st.step(1); refresh.run(); return true; }
            return false;
        });
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(c, 6);
        r.setLayoutParams(lp);
        return r;
    }
}
