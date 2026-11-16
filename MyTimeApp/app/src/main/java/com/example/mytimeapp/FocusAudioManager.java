package com.example.mytimeapp;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;
import android.widget.Toast;

public class FocusAudioManager {
    private static final String TAG = "FocusAudioManager";
    private static FocusAudioManager instance;

    private Context context;
    private MediaPlayer mediaPlayer;
    private boolean isAudioResourceAvailable = false;

    private FocusAudioManager(Context context) {
        this.context = context.getApplicationContext();
        initMediaPlayer();
    }

    public static synchronized FocusAudioManager getInstance(Context context) {
        if (instance == null) {
            instance = new FocusAudioManager(context);
        }
        return instance;
    }

    private void initMediaPlayer() {
        int resId = context.getResources().getIdentifier("focus_sound", "raw", context.getPackageName());
        if (resId != 0) {
            try {
                mediaPlayer = MediaPlayer.create(context, resId);
                if (mediaPlayer != null) {
                    mediaPlayer.setLooping(true);
                    isAudioResourceAvailable = true;
                    Log.d(TAG, "Media player initialized with raw/focus_sound.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to initialize MediaPlayer", e);
                isAudioResourceAvailable = false;
            }
        } else {
            isAudioResourceAvailable = false;
            Log.w(TAG, "Audio file 'res/raw/focus_sound.mp3' not found. Audio framework is ready.");
        }
    }

    public void onHeadsetPluggedIn() {
        Log.d(TAG, "Headset plugged in -> resuming focus audio.");
        if (isAudioResourceAvailable && mediaPlayer != null) {
            if (!mediaPlayer.isPlaying()) {
                mediaPlayer.start();
            }
        } else {
            Toast.makeText(context, context.getString(R.string.audio_plugged), Toast.LENGTH_SHORT).show();
        }
    }

    public void onHeadsetUnplugged() {
        Log.d(TAG, "Headset unplugged -> pausing focus audio.");
        if (isAudioResourceAvailable && mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
            }
        } else {
            Toast.makeText(context, context.getString(R.string.audio_unplugged), Toast.LENGTH_SHORT).show();
        }
    }

    public void stopAudio() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping media player", e);
            }
            mediaPlayer = null;
            isAudioResourceAvailable = false;
        }
    }
}
