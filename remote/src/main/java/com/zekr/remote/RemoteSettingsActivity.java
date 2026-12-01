package com.zekr.remote;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Texts;
import com.zekr.core.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

/** شاشات الإعدادات مبنية من مخطط الساعة (/api/schema): الأقسام ← الصفوف، وكل تغيير بيتبعت فورًا للساعة */
public class RemoteSettingsActivity extends Activity {
    static String json = "";
    private final LinkedHashMap<String, ArrayList<JSONObject>> sections = new LinkedHashMap<>();
    private final HashMap<String, Integer> values = new HashMap<>();
    private LinearLayout root;
    private String open = null;
    private boolean advanced = true;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        try {
            JSONObject o = new JSONObject(json);
            JSONArray a = o.getJSONArray("settings");
            for (int i = 0; i < a.length(); i++) {
                JSONObject s = a.getJSONObject(i);
                if (s.getInt("h") != 0) continue;
                String sec = s.getString("s");
                if (!sections.containsKey(sec)) sections.put(sec, new ArrayList<JSONObject>());
                sections.get(sec).add(s);
            }
            JSONObject v = o.getJSONObject("values");
            java.util.Iterator<String> it = v.keys();
            while (it.hasNext()) { String k = it.next(); values.put(k, v.getInt(k)); }
            Store.values.clear();
            Store.values.putAll(values);
        } catch (Exception e) {
            finish();
            return;
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20));
        sv.addView(root);
        setContentView(sv);
        showSections();
    }

    private void showSections() {
        open = null;
        root.removeAllViews();
        TextView title = Ui.text(this, getString(R.string.rm_settings_title), 24, 0xFFFFD700);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        status = Ui.text(this, "", 14, 0xFF94A3B8);
        status.setGravity(Gravity.CENTER);
        // أزرار التجربة: 3 بعرض متساوي في سطر واحد
        LinearLayout tests = new LinearLayout(this);
        tests.setWeightSum(3);
        String[] tn = {getString(R.string.rm_t_dhikr), getString(R.string.rm_t_adhan), getString(R.string.rm_t_greet)};
        final String[] acts = {"test_dhikr", "test_adhan", "test_greet"};
        for (int i = 0; i < 3; i++) {
            final String a = acts[i];
            TextView b = Ui.button(this, tn[i], () -> act(a));
            b.setTextSize(15);
            b.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
            b.setLayoutParams(lp);
            tests.addView(b);
        }
        root.addView(tests, new LinearLayout.LayoutParams(-1, -2));
        java.util.ArrayList<View> tools = new java.util.ArrayList<>();
        tools.add(Ui.card(this, getString(R.string.rm_preview), "", () -> startActivity(new android.content.Intent(this, RemotePreviewActivity.class))));
        tools.add(Ui.card(this, getString(R.string.rm_upload), "", () -> {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(android.content.Intent.createChooser(i, getString(R.string.rm_upload)), 7);
        }));
        tools.add(Ui.card(this, getString(R.string.rm_msg), "", () -> askMessage()));
        tools.add(Ui.card(this, getString(R.string.rm_occ), "", () -> startActivity(new android.content.Intent(this, OccasionsActivity.class))));
        tools.add(Ui.card(this, getString(R.string.rm_saver_now), getString(R.string.rm_saver_hint), () -> act("act_saver")));
        tools.add(Ui.card(this, getString(com.zekr.core.R.string.sc_title), "", () -> askScene()));
        tools.add(Ui.card(this, getString(com.zekr.core.R.string.tm_title), "", () -> startActivity(new android.content.Intent(this, HomeHelperActivity.class))));
        tools.add(Ui.card(this, getString(com.zekr.core.R.string.cl_title), "", () -> startActivity(new android.content.Intent(this, CloudActivity.class))));
        tools.add(Ui.card(this, getString(com.zekr.core.R.string.pro_title), "", () -> startActivity(new android.content.Intent(this, ProRemoteActivity.class))));
        tools.add(Ui.card(this, getString(R.string.rm_saver_off), getString(R.string.rm_saver_off_hint), () -> act("act_saver_off")));
        tools.add(Ui.card(this, getString(advanced ? R.string.rm_adv_on : R.string.rm_adv_off), "", () -> { advanced = !advanced; showSections(); }));
        tools.add(Ui.card(this, getString(com.zekr.core.R.string.upd_title), "", () -> startActivity(new android.content.Intent(this, com.zekr.core.UpdateActivity.class))));
        Ui.grid(this, root, tools, 2);
        // الأقسام: كروت بعرض متساوي (عمودين) مع عدد الإعدادات
        java.util.ArrayList<View> cards = new java.util.ArrayList<>();
        for (final String sec : sections.keySet()) {
            int all = sections.get(sec).size(), quick = 0;
            for (JSONObject o : sections.get(sec)) try { if (o.getInt("lv") == 0) quick++; } catch (Exception ignored) {}
            cards.add(Ui.card(this, Texts.section(this, sec), (advanced ? all : quick) + " / " + all, () -> showSection(sec)));
        }
        Ui.grid(this, root, cards, 2);
        root.addView(status);
    }

    private void showSection(String sec) {
        open = sec;
        root.removeAllViews();
        TextView title = Ui.text(this, Texts.section(this, sec), 22, 0xFFFFD700);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        for (JSONObject s : sections.get(sec)) {
            try { if (s.getInt("lv") == 0 || advanced) root.addView(row(s)); } catch (Exception ignored) {}
        }
        status = Ui.text(this, "", 14, 0xFF94A3B8);
        root.addView(status);
    }

    private String shown(JSONObject s, int v) throws Exception {
        int t = s.getInt("t");
        if (t == 0) return getString(v != 0 ? com.zekr.core.R.string.yes : com.zekr.core.R.string.no);
        if (t == 2 || t == 3) return Texts.option(this, s.getString("l"), v);
        String u = s.isNull("u") ? null : s.getString("u");
        int id = u == null ? 0 : getResources().getIdentifier(u, "string", getPackageName());
        return id == 0 ? String.valueOf(v) : getString(id, v);
    }

    private LinearLayout row(final JSONObject s) throws Exception {
        final String k = s.getString("k");
        return Ui.stepRow(this, Texts.label(this, k) + (s.getInt("p") != 0 ? " \u2605" : ""), new Ui.Step() {
            @Override public String value() {
                try { return shown(s, values.get(k)); } catch (Exception e) { return "?"; }
            }
            @Override public void step(int dir) { change(s, dir); }
        });
    }

    private void change(JSONObject s, int dir) {
        try {
            String k = s.getString("k");
            int t = s.getInt("t"), min = s.getInt("min"), max = s.getInt("max");
            int v = values.get(k);
            if (t == 0) v = v == 0 ? 1 : 0;
            else {
                int step = t == 1 ? Math.max(1, s.getInt("st")) : 1;
                v += dir * step;
                if (t != 1) v = v > max ? min : v < min ? max : v;
                v = Math.max(min, Math.min(max, v));
            }
            values.put(k, v);
            Store.values.put(k, v);
            send("/api/set", k, String.valueOf(v));
        } catch (Exception ignored) {}
    }

    /** رسالة فورية للشاشة: نافذة كتابة + إرسال، وتظهر على التلفزيون في إطار لعدة ثواني */
    private static final String[] CHIPS = {"تعال", "يلا", "الأكل جاهز", "الشاي جاهز", "اقفل الشاشة", "وقت النوم", "وقت الدرس", "وطّي الصوت"};

    private java.util.ArrayList<String> customChips() {
        java.util.ArrayList<String> l = new java.util.ArrayList<>();
        try {
            org.json.JSONArray a = new org.json.JSONArray(getSharedPreferences("remote", 0).getString("chips", "[]"));
            for (int i = 0; i < a.length(); i++) l.add(a.getString(i));
        } catch (Exception ignored) {}
        return l;
    }

    private void saveChips(java.util.List<String> l) {
        getSharedPreferences("remote", 0).edit().putString("chips", new org.json.JSONArray(l).toString()).apply();
    }

    private void sendMsg(String t) {
        send("/api/msg", "text", t, "sec", "10");
        if (status != null) status.setText(R.string.rm_msg_sent);
    }

    /** رسالة فورية للشاشة: أزرار جاهزة بلمسة (الافتراضية + اللي إنت ضفتها) + كتابة حرة */
    private void askMessage() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint(R.string.rm_msg_hint);
        et.setMaxLines(3);
        final android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), 0);
        final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
        final android.widget.LinearLayout chips = new android.widget.LinearLayout(this);
        chips.setOrientation(android.widget.LinearLayout.VERTICAL);
        fillChips(chips, dlg);
        box.addView(et);
        box.addView(chips);
        android.widget.ScrollView sc = new android.widget.ScrollView(this);
        sc.addView(box);
        dlg[0] = new android.app.AlertDialog.Builder(this).setTitle(R.string.rm_msg).setView(sc)
                .setPositiveButton(R.string.rm_msg_send, (d, w) -> {
                    String t = et.getText().toString().trim();
                    if (!t.isEmpty()) sendMsg(t);
                })
                .setNeutralButton(R.string.rm_chip_add, (d, w) -> {
                    String t = et.getText().toString().trim();
                    if (t.isEmpty()) return;
                    java.util.ArrayList<String> l = customChips();
                    if (!l.contains(t) && l.size() < 30) { l.add(t); saveChips(l); }
                    if (status != null) status.setText(R.string.rm_chip_saved);
                })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void fillChips(final android.widget.LinearLayout host, final android.app.AlertDialog[] dlg) {
        host.removeAllViews();
        final java.util.ArrayList<String> custom = customChips();
        java.util.ArrayList<String> all = new java.util.ArrayList<>(java.util.Arrays.asList(CHIPS));
        all.addAll(custom);
        for (final String t : all) {
            final boolean mine = custom.contains(t);
            android.widget.TextView b = Ui.button(this, t + (mine ? "  ✕" : ""), () -> {
                if (dlg[0] != null) dlg[0].dismiss();
                sendMsg(t);
            });
            b.setTextSize(16);
            if (mine) b.setOnLongClickListener(v -> { custom.remove(t); saveChips(custom); fillChips(host, dlg); return true; });
            host.addView(b);
        }
        if (!custom.isEmpty()) host.addView(Ui.text(this, getString(R.string.rm_chip_hint), 12, 0xFF94A3B8));
    }

    private void askScene() {
        final String[] ids = com.zekr.core.Scenes.IDS;
        final String[] names = new String[ids.length];
        for (int i = 0; i < ids.length; i++) names[i] = com.zekr.core.Scenes.name(this, ids[i]) + " - " + com.zekr.core.Scenes.hint(this, ids[i]);
        new android.app.AlertDialog.Builder(this).setTitle(com.zekr.core.R.string.sc_title)
                .setItems(names, (d, i) -> send("/api/scene", "id", ids[i])).show();
    }

    private void act(String a) { send("/api/action", "a", a); }

    private void send(final String path, final String... kv) {
        new Thread(() -> {
            String err = null;
            try { Client.get(path, kv); } catch (Exception e) { err = e.getMessage(); }
            final String er = err;
            runOnUiThread(() -> { if (status != null) status.setText(er == null ? "" : getString(R.string.rm_fail, er)); });
        }).start();
    }

    @Override protected void onActivityResult(int req, int res, android.content.Intent d) {
        super.onActivityResult(req, res, d);
        if (req != 7 || res != RESULT_OK || d == null || d.getData() == null) return;
        final android.net.Uri u = d.getData();
        if (status != null) status.setText(R.string.rm_uploading);
        new Thread(() -> {
            String msg;
            try {
                java.io.InputStream in = getContentResolver().openInputStream(u);
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                android.graphics.Bitmap bm = com.zekr.core.SsPhotos.decodeSampled(bo.toByteArray(), 1600);
                if (bm == null) throw new Exception("image");
                java.io.ByteArrayOutputStream jo = new java.io.ByteArrayOutputStream();
                bm.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, jo);
                Client.post("/api/photo", jo.toByteArray());
                msg = getString(R.string.rm_uploaded);
            } catch (Exception e) {
                msg = getString(R.string.rm_fail, String.valueOf(e.getMessage()));
            }
            final String m = msg;
            runOnUiThread(() -> { if (status != null) status.setText(m); });
        }).start();
    }

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_BACK && open != null) { showSections(); return true; }
        return super.onKeyDown(k, e);
    }
}
