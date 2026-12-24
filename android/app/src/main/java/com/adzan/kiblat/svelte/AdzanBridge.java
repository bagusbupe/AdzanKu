package com.adzan.kiblat.svelte;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.webkit.JavascriptInterface;

import androidx.core.content.ContextCompat;

public class AdzanBridge {
    private final Context context;

    public AdzanBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    @JavascriptInterface
    public void schedulePrayer(int requestCode, String prayerName, long triggerAtMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AdzanAlarmReceiver.class);
        intent.setAction(AdzanAlarmReceiver.ACTION_TRIGGER_ADZAN);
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
        ContextCompat.startForegroundService(context, serviceIntent);
    }

    @JavascriptInterface
    public void stopAdzan() {
        Intent serviceIntent = new Intent(context, AdzanPlayerService.class);
        serviceIntent.setAction(AdzanPlayerService.ACTION_STOP);
        context.startService(serviceIntent);
    }
}
