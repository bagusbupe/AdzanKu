package com.adzan.kiblat.svelte;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.webkit.JavascriptInterface;

import androidx.core.content.ContextCompat;

public class AdzanBridge {
    private final Context context;
    private final SensorManager sensorManager;
    private final Sensor rotationSensor;
    private volatile float currentAzimuth = 0f;
    private volatile boolean compassActive = false;

    private final SensorEventListener compassListener = new SensorEventListener() {
        private final float[] rotationMatrix = new float[9];
        private final float[] orientation = new float[3];

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                SensorManager.getOrientation(rotationMatrix, orientation);
                float deg = (float) Math.toDegrees(orientation[0]);
                currentAzimuth = (deg + 360f) % 360f;
                compassActive = true;
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    public AdzanBridge(Context context) {
        this.context = context.getApplicationContext();
        this.sensorManager = (SensorManager) this.context.getSystemService(Context.SENSOR_SERVICE);
        this.rotationSensor = this.sensorManager != null
            ? this.sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            : null;
    }

    @JavascriptInterface
    public void schedulePrayer(int requestCode, String prayerKey, String prayerName, long triggerAtMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AdzanAlarmReceiver.class);
        intent.setAction(AdzanAlarmReceiver.ACTION_TRIGGER_ADZAN);
        intent.putExtra(AdzanAlarmReceiver.EXTRA_PRAYER_KEY, prayerKey);
        intent.putExtra(AdzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerName);

        PendingIntent pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        boolean canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms();
        if (canExact) {
            Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            PendingIntent showIntent = PendingIntent.getActivity(
                context, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            alarmManager.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pi);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }

    @JavascriptInterface
    public void cancelPrayer(int requestCode) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AdzanAlarmReceiver.class);
        intent.setAction(AdzanAlarmReceiver.ACTION_TRIGGER_ADZAN);
        PendingIntent pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (pi != null) {
            alarmManager.cancel(pi);
        }
    }

    @JavascriptInterface
    public void playTestAdzan() {
        Intent serviceIntent = new Intent(context, AdzanPlayerService.class);
        serviceIntent.setAction(AdzanPlayerService.ACTION_START);
        serviceIntent.putExtra(AdzanPlayerService.EXTRA_PRAYER_NAME, "Uji Coba");
        serviceIntent.putExtra(AdzanPlayerService.EXTRA_PRAYER_KEY, "fajr");
        ContextCompat.startForegroundService(context, serviceIntent);
    }

    @JavascriptInterface
    public void stopAdzan() {
        Intent serviceIntent = new Intent(context, AdzanPlayerService.class);
        serviceIntent.setAction(AdzanPlayerService.ACTION_STOP);
        context.startService(serviceIntent);
    }

    @JavascriptInterface
    public boolean startCompass() {
        if (sensorManager == null || rotationSensor == null) return false;
        sensorManager.unregisterListener(compassListener);
        return sensorManager.registerListener(compassListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
    }

    @JavascriptInterface
    public void stopCompass() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(compassListener);
        }
    }

    @JavascriptInterface
    public float getCompassHeading() {
        return compassActive ? currentAzimuth : -1f;
    }
}
