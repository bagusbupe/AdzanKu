package com.adzan.kiblat.svelte;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.content.ContextCompat;

public class AdzanAlarmReceiver extends BroadcastReceiver {
    public static final String ACTION_TRIGGER_ADZAN = "com.adzan.kiblat.svelte.TRIGGER_ADZAN";
    public static final String EXTRA_PRAYER_NAME = "extra_prayer_name";
    public static final String EXTRA_PRAYER_KEY = "extra_prayer_key";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && ACTION_TRIGGER_ADZAN.equals(intent.getAction())) {
            String prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME);
            String prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY);
            Intent serviceIntent = new Intent(context, AdzanPlayerService.class);
            serviceIntent.setAction(AdzanPlayerService.ACTION_START);
            serviceIntent.putExtra(AdzanPlayerService.EXTRA_PRAYER_NAME, prayerName != null ? prayerName : "Sholat");
            serviceIntent.putExtra(AdzanPlayerService.EXTRA_PRAYER_KEY, prayerKey != null ? prayerKey : "fajr");
            ContextCompat.startForegroundService(context, serviceIntent);
        }
    }
}
