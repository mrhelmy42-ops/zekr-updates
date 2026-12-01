package com.zekr.clock;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.zekr.core.Boot;
import com.zekr.core.InfoActivity;
import com.zekr.core.Prefs;
import com.zekr.core.PreviewActivity;
import com.zekr.core.SettingsActivity;
import com.zekr.core.Splash;
import com.zekr.core.Ui;
import com.zekr.core.UpdateActivity;

public class MainActivity extends Activity {
    private TextView toggle, diag;
    private LinearLayout permCard, langCard;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(com.zekr.core.Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Prefs.sp(this).contains("setupDone")) startActivity(new Intent(this, WizardActivity.class));
        LinearLayout root = Splash.show(this, getString(R.string.app_name), BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE);
        // نلفّ الشاشة في ScrollView علشان الأزرار الكتير تتحرّك بالريموت
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(0xFF000000);
        setContentView(sv);
        sv.addView(root, new ViewGroup.LayoutParams(-1, -2));

        toggle = Splash.button(this, "", new Runnable() { @Override public void run() { toggleClock(); } });
        root.addView(toggle);
        root.addView(Splash.button(this, getString(com.zekr.core.R.string.open_settings),
                () -> startActivity(new Intent(this, SettingsActivity.class))));

        root.addView(Splash.button(this, "\uD83C\uDF89  " + getString(com.zekr.core.R.string.oc_title),
                () -> startActivity(new Intent(this, OccasionsActivity.class))));

        // كروت أفقية: أيقونة + عنوان + وصف مختصر
        java.util.ArrayList<android.view.View> cards = new java.util.ArrayList<>();
        cards.add(Ui.card(this, "\u2699", getString(com.zekr.core.R.string.open_settings), getString(R.string.mc_settings_d),
                () -> startActivity(new Intent(this, SettingsActivity.class))));
        cards.add(Ui.card(this, "\uD83D\uDD0D", getString(R.string.hc_title), getString(R.string.mc_health_d),
                () -> startActivity(new Intent(this, HealthActivity.class))));
        permCard = Ui.card(this, "\uD83D\uDD12", getString(R.string.mc_perm), "", this::nextPermission);
        cards.add(permCard);
        cards.add(Ui.card(this, "\uD83D\uDCF1", getString(R.string.pin_title), getString(R.string.mc_link_d),
                () -> startActivity(new Intent(this, PinActivity.class))));
        cards.add(Ui.card(this, "\uD83C\uDF89", getString(com.zekr.core.R.string.oc_title), "",
                () -> startActivity(new Intent(this, OccasionsActivity.class))));
        cards.add(Ui.card(this, "\uD83C\uDFAD", getString(com.zekr.core.R.string.sc_title), "", this::showScenes));
        cards.add(Ui.card(this, "\u2B50", getString(com.zekr.core.R.string.pro_title), "",
                () -> startActivity(new Intent(this, com.zekr.core.ProActivity.class))));
        cards.add(Ui.card(this, "\uD83D\uDD04", getString(com.zekr.core.R.string.upd_title), getString(R.string.mc_upd_d),
                () -> startActivity(new Intent(this, UpdateActivity.class))));
        cards.add(Ui.card(this, "\uD83C\uDFAC", getString(R.string.mc_tests), getString(R.string.mc_tests_d), this::showTests));
        cards.add(Ui.card(this, "\uD83D\uDCC5", getString(com.zekr.core.R.string.info_today), getString(R.string.mc_info_d),
                () -> startActivity(new Intent(this, InfoActivity.class))));
        cards.add(Ui.card(this, "\uD83D\uDDBC", getString(com.zekr.core.R.string.pv_title), getString(R.string.mc_prev_d),
                () -> startActivity(new Intent(this, PreviewActivity.class))));
        langCard = Ui.card(this, "\uD83C\uDF10", getString(R.string.mc_lang), "", this::cycleLang);
        cards.add(langCard);
        Ui.grid(this, root, cards, getResources().getConfiguration().screenWidthDp >= 700 ? 3 : 2);

        diag = Ui.text(this, "", 14, 0xFF94A3B8);
        diag.setGravity(Gravity.CENTER);
        diag.setPadding(Ui.dp(this, 24), Ui.dp(this, 12), Ui.dp(this, 24), Ui.dp(this, 12));
        root.addView(diag);
        toggle.requestFocus();
    }

    @Override protected void onResume() {
        super.onResume();
        // لو كانت شغّالة ورجعنا من شاشة الإذن/الإعدادات: نطبّق فورًا
        if (Prefs.b(this, "enabled") && canDraw()) OverlayService.launch(this, null);
        refresh();
        updateNotice();
    }

    private static boolean noticed = false;

    /** أول ما التطبيق يتفتح: نفحص التحديث (لو آخر فحص أقدم من ١٠ دقايق) ونظهر إشعار على الشاشة لو فيه نسخة أحدث */
    private void updateNotice() {
        if (com.zekr.core.Updater.due(this, 10 * 60000L)) {
            com.zekr.core.Updater.check(this, r -> runOnUiThread(() -> { noticed = false; showAvail(); }));
        } else showAvail();
    }

    private void showAvail() {
        String av = com.zekr.core.Updater.availName(this);
        if (av == null || noticed || isFinishing()) return;
        noticed = true;
        Toast.makeText(this, getString(R.string.notice_update, av), Toast.LENGTH_LONG).show();
    }

    private boolean canDraw() { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this); }

    private boolean batteryFree() {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private String sec(long ms) { return ms < 0 ? "—" : (ms / 1000) + "s"; }

    private void refresh() {
        toggle.setText(getString(Prefs.b(this, "enabled") ? R.string.clock_stop : R.string.clock_start));
        String[] ln = getResources().getStringArray(R.array.lang_names);
        ((TextView) langCard.getTag()).setText(ln[Math.max(0, Math.min(2, Prefs.raw(this, "lang")))]);
        String ok0 = "\u2714 ", bad0 = "\u2716 ";
        ((TextView) permCard.getTag()).setText((canDraw() ? ok0 : bad0) + getString(R.string.mc_p_overlay) + "  "
                + (batteryFree() ? ok0 : bad0) + getString(R.string.mc_p_battery));
        String yes = getString(com.zekr.core.R.string.yes), no = getString(com.zekr.core.R.string.no);
        diag.setText(getString(R.string.diag_fmt, canDraw() ? yes : no, batteryFree() ? yes : no,
                sec(Boot.get(this, "recv")), sec(Boot.get(this, "svc")), sec(Boot.get(this, "first")),
                Boot.lastNote(this)) + "\n" + getString(R.string.pin_fmt, RemoteServer.pin(this), ip()) + "\n" + com.zekr.core.time.Prayers.oneLine(this));
    }

    private String ip() { return RemoteServer.ip(this); }

    private void cycleLang() {
        Prefs.s(this, "lang", (Prefs.raw(this, "lang") + 1) % 3);
        recreate();
    }

    /** كارت الأذونات: بيفتح أول إذن ناقص (الظهور ← البطارية) */
    private void nextPermission() {
        if (!canDraw()) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) { Toast.makeText(this, R.string.clock_test_need, Toast.LENGTH_LONG).show(); }
        } else if (!batteryFree()) askBattery();
        else Toast.makeText(this, R.string.mc_perm_ok, Toast.LENGTH_SHORT).show();
    }

    private void showScenes() {
        final String[] ids = com.zekr.core.Scenes.IDS;
        final String[] names = new String[ids.length];
        for (int i = 0; i < ids.length; i++) names[i] = com.zekr.core.Scenes.name(this, ids[i]) + " - " + com.zekr.core.Scenes.hint(this, ids[i]);
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(com.zekr.core.R.string.sc_title)
                .setItems(names, (d, i) -> {
                    com.zekr.core.Scenes.apply(this, ids[i]);
                    Toast.makeText(this, getString(com.zekr.core.R.string.sc_applied, com.zekr.core.Scenes.name(this, ids[i])), Toast.LENGTH_SHORT).show();
                }).show();
    }

    private void showTests() {
        final String[] names = {getString(R.string.clock_test_dhikr), getString(R.string.clock_test_adhan), getString(R.string.clock_test_greet), getString(R.string.clock_test_saver)};
        final String[] acts = {OverlayService.A_TEST_DHIKR, OverlayService.A_TEST_ADHAN, OverlayService.A_TEST_GREET, OverlayService.A_TEST_SAVER};
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(R.string.mc_tests)
                .setItems(names, (d, i) -> sendTest(acts[i])).show();
    }

    private void sendTest(String action) {
        if (!Prefs.b(this, "enabled") || !canDraw()) {
            Toast.makeText(this, R.string.clock_test_need, Toast.LENGTH_LONG).show();
            return;
        }
        OverlayService.launch(this, action);
    }

    private void askBattery() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
                Toast.makeText(this, R.string.clock_battery_help, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void toggleClock() {
        if (Prefs.b(this, "enabled")) {
            Prefs.s(this, "enabled", 0);
            Watchdog.cancel(this);
            stopService(new Intent(this, OverlayService.class));
        } else {
            if (!canDraw()) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    Toast.makeText(this, R.string.clock_perm_help, Toast.LENGTH_LONG).show();
                }
                Toast.makeText(this, R.string.clock_perm_needed, Toast.LENGTH_LONG).show();
                Prefs.s(this, "enabled", 1); // هيبدأ لوحده أول ما نرجع بعد منح الإذن
                refresh();
                return;
            }
            Prefs.s(this, "enabled", 1);
            OverlayService.launch(this, null);
        }
        refresh();
    }
}
