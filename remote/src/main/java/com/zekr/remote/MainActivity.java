package com.zekr.remote;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.zekr.core.InfoActivity;
import com.zekr.core.SettingsActivity;
import com.zekr.core.PreviewActivity;
import com.zekr.core.Splash;
import com.zekr.core.UpdateActivity;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Splash.show(this, getString(R.string.app_name), BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE);
        root.addView(Splash.button(this, getString(R.string.rm_connect_title), () -> startActivity(new Intent(this, ConnectActivity.class))));
        root.addView(Splash.button(this, "\uD83C\uDF89  " + getString(R.string.rm_occ),
                () -> startActivity(new Intent(this, OccasionsActivity.class))));
        root.addView(Splash.button(this, getString(com.zekr.core.R.string.open_settings),
                () -> startActivity(new Intent(this, SettingsActivity.class))));
        root.addView(Splash.button(this, getString(com.zekr.core.R.string.info_today),
                () -> startActivity(new Intent(this, InfoActivity.class))));
        root.addView(Splash.button(this, getString(com.zekr.core.R.string.pv_title),
                () -> startActivity(new Intent(this, PreviewActivity.class))));
        root.addView(Splash.button(this, getString(com.zekr.core.R.string.upd_title),
                () -> startActivity(new Intent(this, UpdateActivity.class))));
    }
}
