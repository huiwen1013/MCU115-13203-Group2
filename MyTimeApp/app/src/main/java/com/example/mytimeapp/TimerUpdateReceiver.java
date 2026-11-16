package com.example.mytimeapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class TimerUpdateReceiver extends BroadcastReceiver {
    private static final String TAG = "TimerUpdateReceiver";

    public interface TimerUpdateCallback {
        void onTimerUpdate(int remainingSeconds);
        void onTimerFinished();
    }

    private TimerUpdateCallback callback;

    public TimerUpdateReceiver() {
    }

    public TimerUpdateReceiver(TimerUpdateCallback callback) {
        this.callback = callback;
    }

    public void setCallback(TimerUpdateCallback callback) {
        this.callback = callback;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        Log.d(TAG, "onReceive action: " + action);

        if (TimerService.ACTION_TIMER_UPDATE.equals(action)) {
            int seconds = intent.getIntExtra(TimerService.EXTRA_REMAINING_SECONDS, 0);
            if (callback != null) {
                callback.onTimerUpdate(seconds);
            }
        } else if (TimerService.ACTION_TIMER_FINISHED.equals(action)) {
            if (callback != null) {
                callback.onTimerFinished();
            }
        }
    }
}
