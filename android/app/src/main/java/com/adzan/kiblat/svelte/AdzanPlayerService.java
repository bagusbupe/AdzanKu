package com.adzan.kiblat.svelte;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.core.app.NotificationCompat;

public class AdzanPlayerService extends Service {
    public static final String CHANNEL_ID = "adzan_alarm_channel";
    public static final int NOTIFICATION_ID = 7001;
    public static final String ACTION_START = "com.adzan.kiblat.svelte.ACTION_START";
    public static final String ACTION_STOP = "com.adzan.kiblat.svelte.ACTION_STOP";
    public static final String EXTRA_PRAYER_NAME = "extra_prayer_name";
    public static final String EXTRA_PRAYER_KEY = "extra_prayer_key";

    private MediaPlayer mediaPlayer;
    private PowerManager.WakeLock wakeLock;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAdzan();
            return START_NOT_STICKY;
        }

        String prayerName = intent != null ? intent.getStringExtra(EXTRA_PRAYER_NAME) : "Sholat";
        String prayerKey = intent != null ? intent.getStringExtra(EXTRA_PRAYER_KEY) : "fajr";
        if (prayerName == null) prayerName = "Sholat";
        if (prayerKey == null) prayerKey = "fajr";

        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification(prayerName, prayerKey));
        acquireWakeLock();
        playAdzanAudio(prayerKey);

        return START_NOT_STICKY;
    }

    private void playAdzanAudio(String prayerKey) {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        try {
            int resId = "fajr".equals(prayerKey) ? R.raw.adzan_jiharkah : R.raw.adzan_reguler;
            mediaPlayer = MediaPlayer.create(this, resId);
            if (mediaPlayer == null) {
                stopAdzan();
                return;
            }
            mediaPlayer.setAudioAttributes(
                new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            );
            mediaPlayer.setLooping(false);
            mediaPlayer.setOnCompletionListener(mp -> stopAdzan());
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                stopAdzan();
                return true;
            });
            mediaPlayer.start();
        } catch (Exception e) {
            stopAdzan();
        }
    }

    private void acquireWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) return;
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AdzanKiblat::WakeLock");
            wakeLock.acquire(6 * 60 * 1000L);
        }
    }

    private void stopAdzan() {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
        } catch (Exception ignored) {}

        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            wakeLock = null;
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        super.onDestroy();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Pengingat Waktu Adzan",
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifikasi dan pemutar suara adzan penuh saat masuk waktu sholat");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.setSound(null, null);
            manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String prayerName, String prayerKey) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPending = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stopIntent = new Intent(this, AdzanPlayerService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String subtitle = "fajr".equals(prayerKey)
            ? "Adzan Subuh (Jiharkah) sedang berkumandang"
            : "Adzan sedang berkumandang";

        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Waktu Sholat " + prayerName + " Telah Tiba")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_pause, "Hentikan Adzan", stopPending)
            .build();
    }
}
