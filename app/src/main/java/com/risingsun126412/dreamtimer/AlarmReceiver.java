package com.risingsun126412.dreamtimer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String ringtone = context.getSharedPreferences("dream_timer_alarm", 0)
            .getString("ringtone", "chime");
        Intent service = new Intent(context, AlarmService.class)
            .setAction(AlarmService.ACTION_RING).putExtra("ringtone", ringtone);
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
        else context.startService(service);
        AlarmScheduler.clear(context);
    }
}