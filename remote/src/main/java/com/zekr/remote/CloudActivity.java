package com.zekr.remote;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.zekr.core.Cloud;
import com.zekr.core.Lang;
import com.zekr.core.Ui;

/** التحكم من خارج البيت (Firebase REST): ربط مرة واحدة على نفس الشبكة، وبعدها رسائل طوارئ وإغلاق الشاشة من أي مكان */
public class CloudActivity extends Activity {
    private TextView status;
    private EditText url, free;
    private LinearLayout urlBox;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF0B1220);
        sv.addView(root);
        setContentView(sv);
        TextView t = Ui.text(this, getString(com.zekr.core.R.string.cl_title), 24, 0xFFFFD700);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        status = Ui.text(this, "", 14, 0xFF94A3B8);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        // الرابط: بعد الربط بيتخفي (مقنّع) وبيظهر زر «تعديل الرابط»؛ الخانة بتظهر بس لو مش مربوط أو ضغطت تعديل
        urlBox = new LinearLayout(this);
        urlBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(urlBox);
        buildUrlBox(!Cloud.linked(this));
        // رسالة حرة بتظهر في منتصف شاشة الساعة من خارج البيت
        root.addView(Ui.text(this, getString(com.zekr.core.R.string.cl_free_title), 18, 0xFFFFD700));
        free = new EditText(this);
        free.setHint(com.zekr.core.R.string.cl_free_hint);
        free.setMaxLines(3);
        free.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(200)});
        free.setTextColor(0xFFFFFFFF);
        free.setHintTextColor(0xFF64748B);
        root.addView(free);
        root.addView(Ui.button(this, getString(com.zekr.core.R.string.cl_free_send), this::sendFree));
        root.addView(Ui.text(this, getString(com.zekr.core.R.string.cl_emerg), 18, 0xFFFFD700));
        int[] em = {com.zekr.core.R.string.cl_em1, com.zekr.core.R.string.cl_em2, com.zekr.core.R.string.cl_em3, com.zekr.core.R.string.cl_em4};
        for (final int r : em) root.addView(Ui.button(this, getString(r), () -> push(Cloud.cmd("msg", getString(r), 20, 0))));
        root.addView(Ui.button(this, "\uD83C\uDF11  " + getString(com.zekr.core.R.string.cl_screen_off), () -> push(Cloud.cmd("screen_off", "", 0, 0))));
        root.addView(Ui.button(this, "\uD83D\uDCA1  " + getString(com.zekr.core.R.string.cl_screen_on), () -> push(Cloud.cmd("screen_on", "", 0, 0))));
        refresh();
    }

    /** editing=true: خانة الرابط ظاهرة (فاضية، الرابط القديم ما بيتعرضش). false: حالة «مربوط» ومقنّع + زر تعديل */
    private void buildUrlBox(boolean editing) {
        urlBox.removeAllViews();
        if (editing) {
            urlBox.addView(Ui.text(this, getString(com.zekr.core.R.string.cl_url), 15, 0xFFFFFFFF));
            url = new EditText(this);
            url.setSingleLine(true);
            url.setHint("https://xxxx-default-rtdb.firebaseio.com");
            url.setTextColor(0xFFFFFFFF);
            url.setHintTextColor(0xFF64748B);
            url.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
            url.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            urlBox.addView(url);
            urlBox.addView(Ui.button(this, getString(com.zekr.core.R.string.cl_save), this::save));
        } else {
            url = null;
            urlBox.addView(Ui.text(this, getString(com.zekr.core.R.string.cl_hidden, Ui.ltr(Cloud.masked(Cloud.url(this)))), 15, 0xFF4ADE80));
            urlBox.addView(Ui.button(this, getString(com.zekr.core.R.string.cl_edit_url), () -> buildUrlBox(true)));
        }
    }

    private void sendFree() {
        String t = free.getText().toString().trim();
        if (t.isEmpty()) return;
        push(Cloud.cmd("msg", t, 20, 0));
        free.setText("");
    }

    private void say(final String s) { runOnUiThread(() -> status.setText(s)); }

    private void refresh() {
        if (!Cloud.validUrl(Cloud.url(this)) || !Cloud.validRoom(Cloud.room(this))) return;
        new Thread(() -> {
            long t = Cloud.lastSeen(this);
            String when = t == 0 ? getString(com.zekr.core.R.string.cl_never)
                    : DateUtils.getRelativeTimeSpanString(t, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
            say(getString(com.zekr.core.R.string.cl_linked, when));
        }).start();
    }

    private void save() {
        if (url == null) return;
        final String u = Cloud.clean(url.getText().toString());
        if (!Cloud.validUrl(u)) { status.setText(com.zekr.core.R.string.cl_bad_url); return; }
        final String room = Cloud.validRoom(Cloud.room(this)) ? Cloud.room(this) : Cloud.newRoom();
        Cloud.set(this, u, room, true);
        buildUrlBox(false);
        new Thread(() -> {
            try {
                if (Client.host.isEmpty()) throw new Exception("lan");
                Client.get("/api/cloudset", "u", u, "r", room, "on", "1");
                say(getString(com.zekr.core.R.string.cl_sent));
                refresh();
            } catch (Exception e) {
                say(getString(com.zekr.core.R.string.cl_need_lan));
            }
        }).start();
    }

    private void push(final String json) {
        if (!Cloud.validUrl(Cloud.url(this)) || !Cloud.validRoom(Cloud.room(this))) { status.setText(com.zekr.core.R.string.cl_need_lan); return; }
        new Thread(() -> {
            try {
                Cloud.send(this, json);
                say(getString(com.zekr.core.R.string.cl_sent));
            } catch (Exception e) {
                say(getString(com.zekr.core.R.string.cl_fail, String.valueOf(e.getMessage())));
            }
        }).start();
    }
}
