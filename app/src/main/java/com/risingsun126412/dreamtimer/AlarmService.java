package com.risingsun126412.dreamtimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class AlarmService extends Service {
    public static final String ACTION_RING = "com.risingsun126412.dreamtimer.RING";
    public static final String ACTION_STOP = "com.risingsun126412.dreamtimer.STOP";
    private static final String CHANNEL = "dream_timer_alarm";
    private static final int NOTIFICATION = 77;
    private AudioTrack track;
    private PowerManager.WakeLock wakeLock;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAlarm();
            return START_NOT_STICKY;
        }
        String ringtone = intent == null ? "chime" : intent.getStringExtra("ringtone");
        startForeground(NOTIFICATION, buildNotification());
        PowerManager pm = (PowerManager)getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DreamTimer:Alarm");
        wakeLock.acquire(10 * 60 * 1000L);
        playLoop(ringtone == null ? "chime" : ringtone);
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Dream Timer alarms",
                NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Alarm notifications for your active Dream Timer");
            ch.setSound(null, null);
            ch.enableVibration(true);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 78, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, AlarmService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 79, stop,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Dream Timer")
            .setContentText("Your timer has finished.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", stopPi)
            .build();
    }

    private void playLoop(String id) {
        stopAudio();
        int[][] melodies = {
            {659, 784, 587, 880, 1047}, {523, 659, 784, 659, 523},
            {261, 392, 523, 659, 784}, {784, 587, 880, 659, 988},
            {262, 330, 392, 494, 440}
        };
        int index = 0;
        if ("box".equals(id)) index = 1;
        else if ("harp".equals(id)) index = 2;
        else if ("bells".equals(id)) index = 3;
        else if ("pad".equals(id)) index = 4;
        int sampleRate = 44100;
        int noteMs = 420;
        int samplesPerNote = sampleRate * noteMs / 1000;
        short[] pcm = new short[samplesPerNote * melodies[index].length];
        int offset = 0;
        for (int hz : melodies[index]) {
            for (int n = 0; n < samplesPerNote; n++) {
                double t = n / (double)sampleRate;
                double envelope = Math.min(1.0, n / 500.0) * Math.exp(-2.4 * t);
                double wave = Math.sin(2 * Math.PI * hz * t)
                    + 0.22 * Math.sin(2 * Math.PI * hz * 2 * t);
                pcm[offset++] = (short)(wave * envelope * 8500);
            }
        }
        AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        AudioFormat format = new AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
        track = new AudioTrack(attrs, format, pcm.length * 2,
            AudioTrack.MODE_STATIC, AudioTrack.WRITE_BLOCKING);
        track.write(pcm, 0, pcm.length);
        track.setLoopPoints(0, pcm.length, -1);
        track.setVolume(0.82f);
        track.play();
    }

    private void stopAudio() {
        if (track != null) {
            try { track.pause(); track.flush(); track.release(); } catch (Exception ignored) {}
            track = null;
        }
    }

    private void stopAlarm() {
        stopAudio();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIFICATION);
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        stopAudio();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}