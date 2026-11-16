package com.example.mytimeapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class HeadsetReceiver extends BroadcastReceiver {
    private static final String TAG = "HeadsetReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_HEADSET_PLUG.equals(intent.getAction())) {
            return;
        }

        int state = intent.getIntExtra("state", -1);
        Log.d(TAG, "Headset plug state change received: " + state);

        FocusAudioManager audioManager = FocusAudioManager.getInstance(context);
        if (state == 1) {
            audioManager.onHeadsetPluggedIn();
        } else if (state == 0) {
            audioManager.onHeadsetUnplugged();
        }
    }
}
