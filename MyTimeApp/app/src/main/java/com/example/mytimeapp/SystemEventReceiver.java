package com.example.mytimeapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

public class SystemEventReceiver extends BroadcastReceiver {
    private static final String TAG = "SystemEventReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
            return;
        }

        Log.d(TAG, "ACTION_SCREEN_ON received");

        if (TimerService.isRunning()) {
            int remainingSeconds = TimerService.getRemainingSeconds();
            if (remainingSeconds > 0) {
                int remainingMinutes = (remainingSeconds + 59) / 60;
                String message = context.getString(R.string.toast_screen_on_focus, remainingMinutes);
                Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
