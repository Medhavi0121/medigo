package com.java.medigo.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class BatteryReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BATTERY_LOW.equals(action)) {
            Toast.makeText(context, "Battery Low! Switching to Power Saving Mode 🔋", Toast.LENGTH_LONG).show();

        } else if (Intent.ACTION_BATTERY_OKAY.equals(action)) {
            Toast.makeText(context, "Battery Level OK ⚡", Toast.LENGTH_SHORT).show();
        }
    }
}
