package com.example.volumeboost;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.LoudnessEnhancer;
import android.os.*;
import java.util.HashMap;
import java.util.Map;

public class BoostService extends Service {
    static final int MAX = 250;
    static BoostService running;

    private static class Session {
        String app;
        LoudnessEnhancer fx;
    }
    private final Map<Integer, Session> sessions = new HashMap<>();

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int id = i.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0);
            String app = i.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME);
            if (id <= 0 || app == null) return;
            close(id);
            if (AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION.equals(i.getAction())) {
                try {
                    Session s = new Session();
                    s.app = app;
                    s.fx = new LoudnessEnhancer(id);
                    sessions.put(id, s);
                    apply(s);
                } catch (RuntimeException e) {
                    android.util.Log.w("Boost", "Cannot boost " + app, e);
                }
            }
        }
    };

    private void apply(Session s) {
        int pct = getSharedPreferences("levels", MODE_PRIVATE).getInt(s.app, 100);
        pct = Math.max(100, Math.min(MAX, pct));
        // percent of signal amplitude -> millibels (250% is about 796 mB)
        s.fx.setTargetGain((int) Math.round(2000 * Math.log10(pct / 100.0)));
        s.fx.setEnabled(pct > 100);
    }

    void refresh() {
        for (Session s : sessions.values()) {
            try { apply(s); } catch (RuntimeException ignored) { }
        }
    }

    private void close(int id) {
        Session s = sessions.remove(id);
        if (s != null) s.fx.release();
    }

    @Override public void onCreate() {
        super.onCreate();
        running = this;
        IntentFilter f = new IntentFilter();
        f.addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION);
        f.addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(receiver, f);
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("boost", "Boost", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "boost")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("Volume Boost is on")
            .setContentIntent(PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
            .build();
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        unregisterReceiver(receiver);
        for (Session s : sessions.values()) s.fx.release();
        sessions.clear();
        running = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
