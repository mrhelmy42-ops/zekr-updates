package com.zekr.clock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.zekr.core.Prefs;
import com.zekr.core.Ui;
import com.zekr.core.R;
import com.zekr.core.time.Occasion;
import com.zekr.core.time.OccasionStore;

import java.util.List;

/** إدارة المناسبات على الشاشة نفسها (ريموت/كيبورد): قايمة + إضافة/تعديل/حذف + صورة من فلاشة/ذاكرة + تجربة */
public class OccasionsActivity extends Activity {
    private LinearLayout root;
    private long photoFor = 0;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(com.zekr.core.Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.orient(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20));
        sv.addView(root);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        root.removeAllViews();
        TextView t = Ui.text(this, getString(R.string.oc_title), 26, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        root.addView(Ui.button(this, getString(R.string.oc_add), () -> edit(null)));
        root.addView(Ui.button(this, getString(R.string.oc_now), this::editNow));
        List<Occasion> l = OccasionStore.load(this);
        if (l.isEmpty()) root.addView(Ui.text(this, getString(R.string.oc_empty), 16, 0xFF94A3B8));
        for (final Occasion o : l) {
            boolean ph = new java.io.File(OccasionStore.photoPath(this, o.id)).exists();
            root.addView(Ui.card(this, o.name, OccasionStore.dateText(this, o) + (ph ? "  🖼" : "") + (o.on ? "" : "  (⏸)"), () -> actions(o)));
        }
        if (root.getChildCount() > 2) root.getChildAt(1).requestFocus();
    }

    private void actions(final Occasion o) {
        String[] it = {getString(R.string.oc_test), getString(R.string.oc_edit), getString(R.string.oc_photo), getString(R.string.oc_del)};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(o.name).setItems(it, (d, w) -> {
            if (w == 0) test(o.id, null, null);
            else if (w == 1) edit(o);
            else if (w == 2) pickPhoto(o.id);
            else new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setMessage(R.string.oc_del_q)
                    .setPositiveButton(R.string.oc_del, (d2, w2) -> { OccasionStore.delete(this, o.id); draw(); })
                    .setNegativeButton(android.R.string.cancel, null).show();
        }).show();
    }

    /** تجربة: بتظهر النص والصورة والإطار على الشاشة فورًا (لازم الساعة تكون شغّالة) */
    private void test(long id, String name, String msg) {
        if (!Prefs.b(this, "enabled")) { Toast.makeText(this, R.string.oc_need_service, Toast.LENGTH_LONG).show(); return; }
        try {
            Intent i = new Intent(this, OverlayService.class).setAction(OverlayService.A_TEST_OCC)
                    .putExtra("id", id).putExtra("name", name).putExtra("msg", msg);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.oc_need_service, Toast.LENGTH_LONG).show();
        }
    }

    private void editNow() {
        final EditText n = field(getString(R.string.oc_name), "");
        final EditText m = field(getString(R.string.oc_msg), "");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(R.string.oc_now).setView(box(n, m))
                .setPositiveButton(R.string.oc_test, (d, w) -> test(0, n.getText().toString(), m.getText().toString()))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void edit(final Occasion o) {
        final EditText n = field(getString(R.string.oc_name), o == null ? "" : o.name);
        final EditText m = field(getString(R.string.oc_msg), o == null ? "" : o.msg);
        final EditText day = num(getString(R.string.oc_day), o == null ? 1 : o.day);
        final EditText mon = num(getString(R.string.oc_month), o == null ? 1 : o.month + 1);
        final EditText hr = num(getString(R.string.oc_hour), o == null ? 9 : o.hour);
        final EditText mi = num(getString(R.string.oc_minute), o == null ? 0 : o.minute);
        final Spinner ty = new Spinner(this);
        ty.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{getString(R.string.oc_greg), getString(R.string.oc_hijri)}));
        ty.setSelection(o == null ? 0 : o.type);
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(o == null ? R.string.oc_add : R.string.oc_edit)
                .setView(box(n, m, ty, day, mon, hr, mi))
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String name = n.getText().toString().trim();
                    if (name.isEmpty()) return;
                    Occasion x = o == null ? new Occasion() : o;
                    x.name = name;
                    x.msg = m.getText().toString().trim();
                    x.type = ty.getSelectedItemPosition();
                    x.day = clamp(day, 1, 31, 1);
                    x.month = clamp(mon, 1, 12, 1) - 1;
                    x.hour = clamp(hr, 0, 23, 9);
                    x.minute = clamp(mi, 0, 59, 0);
                    long id = OccasionStore.upsert(this, x);
                    draw();
                    if (o == null) pickPhoto(id); // مناسبة جديدة: نعرض اختيار الصورة على طول (ممكن Back لتخطّيها)
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private static int clamp(EditText e, int lo, int hi, int d) {
        try { return Math.max(lo, Math.min(hi, Integer.parseInt(e.getText().toString().trim()))); } catch (Exception x) { return d; }
    }

    private EditText field(String hint, String v) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(v);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0xFF94A3B8);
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

    /** ACTION_OPEN_DOCUMENT (يشوف الفلاشة)، ولو مفيش متصفّح بنجرّب GET_CONTENT، ولو لسه مفيش: رسالة واضحة */
    private void pickPhoto(final long id) {
        photoFor = id;
        String[] it = {getString(R.string.oc_photo_phone), getString(R.string.oc_photo_flash)};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(R.string.oc_pick_title)
                .setItems(it, (d, w) -> {
                    if (w == 1) startActivityForResult(new Intent(this, FilePickerActivity.class), 22);
                    else pickFromPhone();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void pickFromPhone() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            startActivityForResult(i, 21);
        } catch (Exception e) {
            try {
                startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 21);
            } catch (Exception e2) {
                Toast.makeText(this, R.string.oc_no_picker, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (res != RESULT_OK || d == null) return;
        if (req == 22) { // من متصفح الفلاشة الداخلي
            final String path = d.getStringExtra("path");
            final long fid = photoFor;
            if (path == null) return;
            new Thread(() -> {
                final boolean ok = OccasionStore.importFile(this, path, fid);
                runOnUiThread(() -> { Toast.makeText(this, ok ? R.string.oc_photo_ok : R.string.oc_photo_fail, Toast.LENGTH_SHORT).show(); draw(); });
            }).start();
            return;
        }
        if (req != 21 || d.getData() == null) return;
        final Uri u = d.getData();
        final long id = photoFor;
        new Thread(() -> {
            final boolean ok = OccasionStore.importPhoto(this, u, id);
            runOnUiThread(() -> { Toast.makeText(this, ok ? R.string.oc_photo_ok : R.string.oc_photo_fail, Toast.LENGTH_SHORT).show(); draw(); });
        }).start();
    }
}
