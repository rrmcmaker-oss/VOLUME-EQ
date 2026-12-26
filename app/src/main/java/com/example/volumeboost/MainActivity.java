package com.example.volumeboost;

import android.app.Activity;
import android.app.AlertDialog;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);

        SharedPreferences prefs = getSharedPreferences("levels", MODE_PRIVATE);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(32, 32, 32, 32);

        add(list, "Loud audio can damage hearing and speakers. Raise levels slowly.");
        Button start = new Button(this);
        start.setText("Start boost");
        start.setOnClickListener(v -> startForegroundService(new Intent(this, BoostService.class)));
        list.addView(start);
        Button stop = new Button(this);
        stop.setText("Stop boost");
        stop.setOnClickListener(v -> stopService(new Intent(this, BoostService.class)));
        list.addView(stop);

        PackageManager pm = getPackageManager();
        Map<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(launcher, 0)) {
            String pkg = r.activityInfo.packageName;
            if (!pkg.equals(getPackageName()))
                apps.put(r.loadLabel(pm) + "\n" + pkg, pkg);
        }

        for (Map.Entry<String, String> app : apps.entrySet()) {
            String name = app.getKey().split("\n")[0];
            String pkg = app.getValue();
            int saved = prefs.getInt(pkg, 100);
            TextView label = add(list, name + ": " + saved + "%");
            SeekBar bar = new SeekBar(this);
            bar.setMin(100);
            bar.setMax(BoostService.MAX);
            bar.setProgress(saved);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int value, boolean user) {
                    label.setText(name + ": " + value + "%");
                    prefs.edit().putInt(pkg, value).apply();
                    if (BoostService.running != null) BoostService.running.refresh();
                }
                public void onStartTrackingTouch(SeekBar s) { }
                public void onStopTrackingTouch(SeekBar s) { }
            });
            list.addView(bar);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        // keep content clear of system bars (edge-to-edge on Android 15+)
        scroll.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return in;
        });
        setContentView(scroll);
        askUnrestrictedBattery();
    }

    private void askUnrestrictedBattery() {
        PowerManager power = getSystemService(PowerManager.class);
        if (power.isIgnoringBatteryOptimizations(getPackageName())) return;
        new AlertDialog.Builder(this)
            .setTitle("Keep boost running")
            .setMessage("Let Volume Boost run in the background without battery limits?")
            .setPositiveButton("Open setting", (d, w) -> {
                Uri me = Uri.parse("package:" + getPackageName());
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me));
                } catch (ActivityNotFoundException e) {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me));
                }
            })
            .setNegativeButton("Not now", null)
            .show();
    }

    private TextView add(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setPadding(0, 24, 0, 8);
        parent.addView(t);
        return t;
    }
}
