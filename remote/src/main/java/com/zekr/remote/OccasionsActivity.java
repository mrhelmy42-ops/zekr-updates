package com.zekr.remote;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.zekr.core.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

/** إدارة المناسبات من الموبايل: إضافة/تعديل/حذف + صورة + «جرّب دلوقتي» */
public class OccasionsActivity extends Activity {
    private LinearLayout root;
    private TextView status;
    private long photoFor = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20));
        sv.addView(root);
        setContentView(sv);
        reload();
    }

    private void reload() {
        new Thread(() -> {
            String js = null, err = null;
            try { js = Client.get("/api/occ"); } catch (Exception e) { err = e.getMessage(); }
            final String j = js, er = err;
            runOnUiThread(() -> draw(j, er));
        }).start();
    }

    private void draw(String js, String err) {
        root.removeAllViews();
        TextView t = Ui.text(this, getString(R.string.rm_occ), 24, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        root.addView(Ui.button(this, getString(R.string.rm_occ_add), () -> edit(null)));
        root.addView(Ui.button(this, getString(R.string.rm_occ_now), () -> editNow()));
        status = Ui.text(this, err == null ? "" : getString(R.string.rm_fail, err), 14, 0xFF94A3B8);
        if (js == null) { root.addView(status); return; }
        try {
            JSONArray a = new JSONArray(js);
            if (a.length() == 0) root.addView(Ui.text(this, getString(R.string.rm_occ_empty), 16, 0xFF94A3B8));
            for (int i = 0; i < a.length(); i++) {
                final JSONObject o = a.getJSONObject(i);
                String sub = o.getString("text") + (o.getBoolean("photo") ? "  🖼" : "") + (o.getBoolean("on") ? "" : "  (⏸)");
                root.addView(Ui.card(this, o.getString("name"), sub, () -> actions(o)));
            }
        } catch (Exception ignored) {}
        root.addView(status);
    }

    private void actions(final JSONObject o) {
        String[] it = {getString(R.string.rm_occ_test), getString(R.string.rm_occ_edit), getString(R.string.rm_occ_photo), getString(R.string.rm_occ_del)};
        new AlertDialog.Builder(this).setTitle(o.optString("name")).setItems(it, (d, w) -> {
            long id = o.optLong("id");
            if (w == 0) call("/api/occ/test", "id", String.valueOf(id));
            else if (w == 1) edit(o);
            else if (w == 2) pickPhoto(id);
            else new AlertDialog.Builder(this).setMessage(R.string.rm_occ_del_q)
                    .setPositiveButton(R.string.rm_occ_del, (d2, w2) -> { call("/api/occ/del", "id", String.valueOf(id)); reload(); })
                    .setNegativeButton(android.R.string.cancel, null).show();
        }).show();
    }

    /** «دلوقتي فورًا»: يعرض اسم/نص من غير حفظ */
    private void editNow() {
        final EditText n = field(getString(R.string.rm_occ_name), "");
        final EditText m = field(getString(R.string.rm_occ_msg), "");
        LinearLayout l = box(n, m);
        new AlertDialog.Builder(this).setTitle(R.string.rm_occ_now).setView(l)
                .setPositiveButton(R.string.rm_occ_test, (d, w) -> call("/api/occ/test", "id", "0", "name", n.getText().toString(), "msg", m.getText().toString()))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void edit(final JSONObject o) {
        final EditText n = field(getString(R.string.rm_occ_name), o == null ? "" : o.optString("name"));
        final EditText m = field(getString(R.string.rm_occ_msg), o == null ? "" : o.optString("msg"));
        final EditText day = num(getString(R.string.rm_occ_day), o == null ? 1 : o.optInt("day", 1));
        final EditText mon = num(getString(R.string.rm_occ_month), o == null ? 1 : o.optInt("month", 0) + 1);
        final EditText hr = num(getString(R.string.rm_occ_hour), o == null ? 9 : o.optInt("hour", 9));
        final EditText mi = num(getString(R.string.rm_occ_minute), o == null ? 0 : o.optInt("minute", 0));
        final Spinner ty = new Spinner(this);
        ty.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{getString(R.string.rm_occ_greg), getString(R.string.rm_occ_hijri)}));
        ty.setSelection(o == null ? 0 : o.optInt("type", 0));
        LinearLayout l = box(n, m, ty, day, mon, hr, mi);
        new AlertDialog.Builder(this).setTitle(o == null ? R.string.rm_occ_add : R.string.rm_occ_edit).setView(l)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    final boolean isNew = o == null;
                    final String[] kv = {"id", isNew ? "0" : String.valueOf(o.optLong("id")),
                            "name", n.getText().toString(), "msg", m.getText().toString(),
                            "type", String.valueOf(ty.getSelectedItemPosition()),
                            "day", iv(day, 1), "month", String.valueOf(Integer.parseInt(iv(mon, 1)) - 1), "hour", iv(hr, 9), "minute", iv(mi, 0)};
                    new Thread(() -> {
                        long newId = 0;
                        String err = null;
                        try {
                            String r = Client.get("/api/occ/save", kv);
                            if (isNew) newId = new JSONObject(r).optLong("id", 0);
                        } catch (Exception e) { err = e.getMessage(); }
                        final long nid = newId;
                        final String er = err;
                        runOnUiThread(() -> {
                            if (er != null) { if (status != null) status.setText(getString(R.string.rm_fail, er)); return; }
                            reload();
                            if (nid > 0) pickPhoto(nid); // مناسبة جديدة: نختار صورتها على طول (Back لتخطّيها)
                        });
                    }).start();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private static String iv(EditText e, int d) {
        try { return String.valueOf(Integer.parseInt(e.getText().toString().trim())); } catch (Exception x) { return String.valueOf(d); }
    }

    private EditText field(String hint, String v) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(v);
        return e;
    }

    private EditText num(String hint, int v) {
        EditText e = field(hint, String.valueOf(v));
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        return e;
    }

    private LinearLayout box(android.view.View... vs) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);
        for (android.view.View v : vs) l.addView(v);
        return l;
    }

    private void call(final String path, final String... kv) {
        new Thread(() -> {
            String err = null;
            try { Client.get(path, kv); } catch (Exception e) { err = e.getMessage(); }
            final String er = err;
            runOnUiThread(() -> { if (status != null) status.setText(er == null ? getString(R.string.rm_msg_sent) : getString(R.string.rm_fail, er)); });
        }).start();
    }

    private void pickPhoto(long id) {
        photoFor = id;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(Intent.createChooser(i, getString(R.string.rm_occ_photo)), 9);
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req != 9 || res != RESULT_OK || d == null || d.getData() == null) return;
        final Uri u = d.getData();
        final long id = photoFor;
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
                // تصغير على الموبايل قبل الرفع (800px كفاية) علشان الشبكة والذاكرة
                android.graphics.Bitmap bm = com.zekr.core.SsPhotos.decodeSampled(bo.toByteArray(), 800);
                if (bm == null) throw new Exception("image");
                java.io.ByteArrayOutputStream jo = new java.io.ByteArrayOutputStream();
                bm.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, jo);
                Client.post("/api/occphoto?id=" + id + "&x=1", jo.toByteArray());
                msg = getString(R.string.rm_uploaded);
            } catch (Exception e) {
                msg = getString(R.string.rm_fail, String.valueOf(e.getMessage()));
            }
            final String m = msg;
            runOnUiThread(() -> { if (status != null) status.setText(m); reload(); });
        }).start();
    }
}
