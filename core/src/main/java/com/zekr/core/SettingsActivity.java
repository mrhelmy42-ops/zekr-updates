package com.zekr.core;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.schema.Lists;
import com.zekr.core.schema.Schema;
import com.zekr.core.schema.Setting;

/**
 * شاشة إعدادات واحدة بتتبني كلها من Schema (أقسام ← صفوف). مشتركة بين الساعة والريموت.
 * الأقسام أولًا، وجوه كل قسم: «سريع» بس أو «متقدم» كمان. ←→ تغيير القيمة، OK تغيير/فتح.
 */
public class SettingsActivity extends Activity {
    public static final String EXTRA_SECTION = "section";
    /** مجموعة من الـ ٦ الرئيسية (g_clock…) / قايمة الأقسام المتقدمة */
    public static final String EXTRA_GROUP = "group", EXTRA_ADV_MENU = "adv_menu";
    private static final int GOLD = 0xFFFFD700, BG = 0xFF0B1220, ROW = 0xFF16213A;

    private String section, group;
    private boolean advanced, advMenu;

    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        section = getIntent().getStringExtra(EXTRA_SECTION);
        group = getIntent().getStringExtra(EXTRA_GROUP);
        advMenu = getIntent().getBooleanExtra(EXTRA_ADV_MENU, false);
        advanced = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("adv", true);
        build();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(16), dp(24), dp(24));
        root.setLayoutDirection(Lang.direction(this));
        sv.addView(root);

        String ttl = section != null ? Texts.section(this, section) : group != null ? Texts.section(this, group)
                : advMenu ? getString(R.string.adv_title) : getString(R.string.settings_title);
        TextView title = text(ttl, 24, GOLD);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        root.addView(text(getString(R.string.settings_hint), 12, 0xFF8C9BB8));

        if (section != null) buildSection(root);
        else if (group != null) buildGroup(root);
        else if (advMenu) buildSections(root);
        else buildHome(root);
        setContentView(sv);
    }

    /** الشاشة الرئيسية: ٦ مجموعات نظيفة + زرار واحد للإعدادات المتقدمة (كل الأقسام التفصيلية) */
    private void buildHome(LinearLayout root) {
        java.util.ArrayList<View> cards = new java.util.ArrayList<>();
        for (final String g : Schema.GROUPS) {
            cards.add(Ui.card(this, Texts.section(this, g), String.valueOf(Schema.group(g).size()),
                    () -> startActivity(new Intent(this, SettingsActivity.class).putExtra(EXTRA_GROUP, g))));
        }
        Ui.grid(this, root, cards, getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2);
        TextView adv = row(getString(R.string.adv_title), "");
        adv.setOnClickListener(x -> startActivity(new Intent(this, SettingsActivity.class).putExtra(EXTRA_ADV_MENU, true)));
        root.addView(adv, lp());
        final Intent pin = new Intent("com.zekr.action.PIN").setPackage(getPackageName());
        if (getPackageManager().resolveActivity(pin, 0) != null) {
            TextView p = row(getString(R.string.pin_row), "");
            p.setOnClickListener(x -> startActivity(pin));
            root.addView(p, lp());
        }
    }

    /** صفحة مجموعة: أهم ٤–٥ إعدادات + صفوف الإجراءات الخاصة بيها */
    private void buildGroup(final LinearLayout root) {
        addGroupRows(root);
        for (final Setting s : Schema.group(group)) {
            root.addView(Ui.stepRow(this, Texts.label(this, s), new Ui.Step() {
                @Override public String value() {
                    return s.pro && !Pro.on(SettingsActivity.this) ? getString(R.string.locked_pro) : Texts.value(SettingsActivity.this, s, Prefs.raw(SettingsActivity.this, s.key));
                }
                @Override public void step(int dir) { change(s, dir); }
            }));
        }
    }

    private void addGroupRows(LinearLayout root) {
        if ("g_clock".equals(group)) addEditRows(root);
        else if ("g_prayer".equals(group)) addServiceRow(root, R.string.row_test_adhan, "test_adhan");
        else if ("g_occasions".equals(group)) addOccasionRows(root);
        else if ("g_screen".equals(group)) {
            root.addView(text(getString(R.string.row_saver_tip), 13, 0xFF8C9BB8));
            addServiceRow(root, R.string.row_start_saver, "act_saver");
        } else if ("g_general".equals(group)) addShortcutRows(root);
    }

    private void addOccasionRows(LinearLayout root) {
        Intent occ = new Intent("com.zekr.action.OCC").setPackage(getPackageName());
        if (getPackageManager().resolveActivity(occ, 0) != null) {
            TextView r = row(getString(R.string.oc_title), "");
            r.setOnClickListener(x -> startActivity(occ));
            root.addView(r, lp());
        }
    }

    /** اختصارات أزرار الريموت الحقيقي (الشاشة موجودة في تطبيق الساعة بس) */
    private void addShortcutRows(LinearLayout root) {
        Intent ks = new Intent("com.zekr.action.KEYS").setPackage(getPackageName());
        if (getPackageManager().resolveActivity(ks, 0) != null) {
            TextView r = row(getString(R.string.keys_title), "");
            r.setOnClickListener(x -> startActivity(ks));
            root.addView(r, lp());
        }
    }

    private void buildSections(LinearLayout root) {
        java.util.ArrayList<View> cards = new java.util.ArrayList<>();
        for (final String sec : Schema.SECTIONS) {
            int quick = Schema.inSection(sec, false).size(), all = Schema.inSection(sec, true).size();
            if (all == 0) continue;
            cards.add(Ui.card(this, Texts.section(this, sec), (advanced ? all : quick) + " / " + all,
                    () -> startActivity(new Intent(this, SettingsActivity.class).putExtra(EXTRA_SECTION, sec))));
        }
        final Intent pin = new Intent("com.zekr.action.PIN").setPackage(getPackageName());
        if (getPackageManager().resolveActivity(pin, 0) != null) {
            cards.add(Ui.card(this, getString(R.string.pin_row), "", () -> startActivity(pin)));
        }
        Ui.grid(this, root, cards, getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2);
    }

    private void buildSection(final LinearLayout root) {
        final TextView adv = row(getString(advanced ? R.string.hide_advanced : R.string.show_advanced), "");
        adv.setOnClickListener(x -> {
            advanced = !advanced;
            getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("adv", advanced).apply();
            build();
        });
        root.addView(adv, lp());
        if ("updates".equals(section)) {
            TextView u = row(getString(R.string.check_updates), "");
            u.setOnClickListener(x -> startActivity(new Intent(this, UpdateActivity.class)));
            root.addView(u, lp());
        }
        addEditRows(root);
        addActionRows(root);
        int top = 0, idx = 0;
        for (Setting t : Schema.inSection(section, advanced)) if (Schema.isTop(t.key)) top++;
        if (top == 0) afterTop(root);
        for (final Setting s : Schema.inSection(section, advanced)) {
            root.addView(Ui.stepRow(this, Texts.label(this, s), new Ui.Step() {
                @Override public String value() {
                    return s.pro && !Pro.on(SettingsActivity.this) ? getString(R.string.locked_pro) : Texts.value(SettingsActivity.this, s, Prefs.raw(SettingsActivity.this, s.key));
                }
                @Override public void step(int dir) { change(s, dir); }
            }));
            if (Schema.isTop(s.key) && ++idx == top) afterTop(root);
        }
    }

    /** صفوف إجراءات خاصة (مناسبات / تجربة الأذان / حافظ الشاشة) — بتتعرض بس لو التطبيق بيدعمها */
    private void addActionRows(LinearLayout root) {
        if ("occasions".equals(section)) {
            Intent occ = new Intent("com.zekr.action.OCC").setPackage(getPackageName());
            if (getPackageManager().resolveActivity(occ, 0) != null) {
                TextView r = row(getString(R.string.oc_title), "");
                r.setOnClickListener(x -> startActivity(occ));
                root.addView(r, lp());
            }
        } else if ("prayer".equals(section)) {
            addServiceRow(root, R.string.row_test_adhan, "test_adhan");
        } else if ("shortcuts".equals(section)) {
            root.addView(text(getString(R.string.row_saver_tip), 13, 0xFF8C9BB8));
            addServiceRow(root, R.string.row_start_saver, "act_saver");
            addShortcutRows(root);
        }
    }

    private void addServiceRow(LinearLayout root, int label, final String action) {
        final Intent probe = new Intent().setClassName(getPackageName(), "com.zekr.clock.OverlayService");
        if (getPackageManager().resolveService(probe, 0) == null) return;
        TextView r = row(getString(label), "");
        r.setOnClickListener(x -> {
            try {
                Intent i = new Intent().setClassName(getPackageName(), "com.zekr.clock.OverlayService").setAction(action);
                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            } catch (Exception e) {
                android.widget.Toast.makeText(this, R.string.oc_need_service, android.widget.Toast.LENGTH_LONG).show();
            }
        });
        root.addView(r, lp());
    }

    /** بعد أول البنود المهمة (الحجم/اللون/الخط في الساعة، الأيقونة/الحجم/اللون في الشبكة): صف التحريك بالأسهم */
    private void afterTop(LinearLayout root) {
        if (!canEditPos()) return;
        if ("clock".equals(section)) editRow(root, R.string.edit_clock_move, "clock");
        else if ("network".equals(section)) editRow(root, R.string.edit_wifi, "wifi");
    }

    /** اتفاق بين core والتطبيق: أي تطبيق عنده شاشة تحريك بالأسهم بيعلن الـ action ده (الساعة بس) */
    public static final String ACTION_EDIT_POS = "com.zekr.action.EDIT_POS";
    private static final int[][] PRESETS = {{200, 64}, {260, 80}, {340, 104}, {460, 140}, {600, 180}};

    private boolean canEditPos() {
        return getPackageManager().resolveActivity(new Intent(ACTION_EDIT_POS).setPackage(getPackageName()), 0) != null;
    }

    private void editRow(final LinearLayout root, int labelRes, final String mode) {
        TextView r = row(getString(labelRes), "");
        r.setOnClickListener(x -> startActivity(new Intent(ACTION_EDIT_POS).setPackage(getPackageName()).putExtra("mode", mode)));
        root.addView(r, lp());
    }

    /** صفوف التحريك بالأسهم (لو التطبيق بيدعمها) + الأحجام الجاهزة */
    private void addEditRows(final LinearLayout root) {
        if (!canEditPos()) return;
        if ("basics".equals(section) || "g_clock".equals(group)) {
            editRow(root, R.string.edit_clock_move, "clock");
            editRow(root, R.string.edit_clock_size, "size");
            final TextView p = row("", "");
            final String[] names = getResources().getStringArray(R.array.clock_presets);
            final Runnable refresh = () -> {
                int w = Prefs.raw(this, "w"), h = Prefs.raw(this, "h"), cur = -1;
                for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i][0] == w && PRESETS[i][1] == h) cur = i;
                p.setText(getString(R.string.edit_preset) + "     ◀  " + (cur < 0 ? getString(R.string.edit_preset_custom) : names[cur]) + "  ▶");
            };
            final int[] dirHolder = {1};
            final Runnable step = () -> {
                int w = Prefs.raw(this, "w"), h = Prefs.raw(this, "h"), cur = -1;
                for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i][0] == w && PRESETS[i][1] == h) cur = i;
                int n = cur < 0 ? (dirHolder[0] > 0 ? 0 : PRESETS.length - 1) : (cur + dirHolder[0] + PRESETS.length) % PRESETS.length;
                Prefs.s(this, "w", PRESETS[n][0]);
                Prefs.s(this, "h", PRESETS[n][1]);
                refresh.run();
            };
            refresh.run();
            p.setOnClickListener(x -> { dirHolder[0] = 1; step.run(); });
            p.setOnKeyListener((x, code, e) -> {
                if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
                if (code == KeyEvent.KEYCODE_DPAD_LEFT) { dirHolder[0] = -1; step.run(); return true; }
                if (code == KeyEvent.KEYCODE_DPAD_RIGHT) { dirHolder[0] = 1; step.run(); return true; }
                return false;
            });
            root.addView(p, lp());
        }
    }

    /** كل صف TextView واحد: العنوان والقيمة في نفس النص (أبسط في التركيز بالريموت) */
    private void bind(final TextView v, final Setting s) {
        final String label = Texts.label(this, s);
        final Runnable refresh = () -> {
            boolean locked = s.pro && !Pro.on(this);
            v.setText(label + "     ◀  " + (locked ? getString(R.string.locked_pro) : Texts.value(this, s, Prefs.raw(this, s.key))) + "  ▶");
        };
        refresh.run();
        v.setOnClickListener(x -> { change(s, 1); refresh.run(); });
        v.setOnKeyListener((x, code, e) -> {
            if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (code == KeyEvent.KEYCODE_DPAD_LEFT) { change(s, -1); refresh.run(); return true; }
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT) { change(s, 1); refresh.run(); return true; }
            return false;
        });
    }

    private void change(Setting s, int dir) {
        if (s.pro && !Pro.on(this)) return;
        int cur = Prefs.raw(this, s.key), nv;
        switch (s.type) {
            case Setting.BOOL:
                nv = cur == 0 ? 1 : 0;
                break;
            case Setting.INT:
                nv = Math.max(s.uiMin, Math.min(s.uiMax, cur + dir * s.step));
                break;
            default: {
                int n = Lists.size(s.list);
                nv = n > 0 ? (cur + dir + n) % n : cur + dir;
            }
        }
        Prefs.s(this, s.key, nv);
        if ("lang".equals(s.key)) recreate(); // اللغة تتطبّق فورًا على الشاشة دي
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private TextView row(String label, String value) {
        TextView t = text(value.isEmpty() ? label : label + "     " + value, 18, Color.WHITE);
        t.setPadding(dp(16), dp(12), dp(16), dp(12));
        t.setFocusable(true);
        t.setClickable(true);
        StateListDrawable sl = new StateListDrawable();
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0xFF22304F);
        focused.setStroke(dp(2), GOLD);
        focused.setCornerRadius(dp(8));
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(ROW);
        normal.setCornerRadius(dp(8));
        sl.addState(new int[]{android.R.attr.state_focused}, focused);
        sl.addState(new int[]{}, normal);
        t.setBackground(sl);
        return t;
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(6);
        return p;
    }
}
