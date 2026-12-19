package com.risingsun126412.dreamtimer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class AlarmScheduler {
    private static final String PREFS = "dream_timer_alarm";
    private static final int REQUEST = 4107;

    static PendingIntent pending(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class);
        return PendingIntent.getBroadcast(c, REQUEST, i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c, long durationMs, String ringtone) {
        long at = System.currentTimeMillis() + durationMs;
        c.getSharedPreferences(PREFS, 0).edit()
            .putLong("at", at).putString("ringtone", ringtone == null ? "chime" : ringtone).apply();
        AlarmManager am = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        Intent show = new Intent(c, MainActivity.class);
        PendingIntent showPi = PendingIntent.getActivity(c, 4108, show,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager.AlarmClockInfo info = new AlarmManager.AlarmClockInfo(at, showPi);
        am.setAlarmClock(info, pending(c));
    }

    public static void cancel(Context c) {
        ((AlarmManager)c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c));
        clear(c);
    }

    public static void clear(Context c) {
        c.getSharedPreferences(PREFS, 0).edit().clear().apply();
    }

    public static void restore(Context c) {
        long at = c.getSharedPreferences(PREFS, 0).getLong("at", 0);
        if (at <= 0) return;
        if (at <= System.currentTimeMillis()) {
            Intent s = new Intent(c, AlarmService.class).setAction(AlarmService.ACTION_RING);
            s.putExtra("ringtone", c.getSharedPreferences(PREFS, 0).getString("ringtone", "chime"));
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
            clear(c);
        } else {
            schedule(c, at - System.currentTimeMillis(),
                c.getSharedPreferences(PREFS, 0).getString("ringtone", "chime"));
        }
    }
}