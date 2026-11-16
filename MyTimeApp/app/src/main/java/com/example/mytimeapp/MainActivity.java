package com.example.mytimeapp;

import android.Manifest;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements TimerUpdateReceiver.TimerUpdateCallback {

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 101;

    private TextView tvStatus;
    private TextView tvTimer;
    private Button btnStart;
    private Button btnStop;

    private TimerUpdateReceiver timerUpdateReceiver;
    private SystemEventReceiver systemEventReceiver;
    private HeadsetReceiver headsetReceiver;
    private boolean isReceiverRegistered = false;

    // Default duration is 25 minutes (1500 seconds)
    private static final int DEFAULT_DURATION_SECONDS = 25 * 60;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupClickListeners();
        requestNotificationPermission();
    }

    private void initViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvTimer = findViewById(R.id.tvTimer);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);

        timerUpdateReceiver = new TimerUpdateReceiver(this);
        systemEventReceiver = new SystemEventReceiver();
        headsetReceiver = new HeadsetReceiver();
    }

    private void setupClickListeners() {
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startFocusTimer();
            }
        });

        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopFocusTimer();
            }
        });
    }

    private void startFocusTimer() {
        Log.d(TAG, "Start Focus clicked");

        if (TimerService.isRunning()) {
            Log.d(TAG, "TimerService is already running");
            return;
        }

        Intent serviceIntent = new Intent(this, TimerService.class);
        serviceIntent.putExtra(TimerService.EXTRA_DURATION_SECONDS, DEFAULT_DURATION_SECONDS);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        updateUIState(true, DEFAULT_DURATION_SECONDS);
    }

    private void stopFocusTimer() {
        Log.d(TAG, "Stop Focus clicked");

        Intent serviceIntent = new Intent(this, TimerService.class);
        stopService(serviceIntent);

        int lastRemainingSeconds = TimerService.getRemainingSeconds();
        updateUIState(false, lastRemainingSeconds);
        tvStatus.setText(getString(R.string.status_stopped));
    }

    private void updateUIState(boolean isRunning, int seconds) {
        if (isRunning) {
            tvStatus.setText(getString(R.string.status_focusing));
            btnStart.setEnabled(false);
            btnStop.setEnabled(true);
        } else {
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
        }
        tvTimer.setText(formatTime(seconds));
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceivers();
        refreshUIFromServiceState();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceivers();
    }

    private void refreshUIFromServiceState() {
        if (TimerService.isRunning()) {
            int remaining = TimerService.getRemainingSeconds();
            updateUIState(true, remaining);
        } else {
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
            if (tvStatus.getText().toString().equals(getString(R.string.status_focusing))) {
                tvStatus.setText(getString(R.string.status_ready));
            }
        }
    }

    private void registerReceivers() {
        if (isReceiverRegistered) return;

        // Register TimerUpdateReceiver
        IntentFilter timerFilter = new IntentFilter();
        timerFilter.addAction(TimerService.ACTION_TIMER_UPDATE);
        timerFilter.addAction(TimerService.ACTION_TIMER_FINISHED);
        ContextCompat.registerReceiver(this, timerUpdateReceiver, timerFilter, ContextCompat.RECEIVER_NOT_EXPORTED);

        // Register SystemEventReceiver (ACTION_SCREEN_ON must be dynamically registered)
        IntentFilter screenFilter = new IntentFilter(Intent.ACTION_SCREEN_ON);
        ContextCompat.registerReceiver(this, systemEventReceiver, screenFilter, ContextCompat.RECEIVER_EXPORTED);

        // Register HeadsetReceiver (ACTION_HEADSET_PLUG)
        IntentFilter headsetFilter = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        ContextCompat.registerReceiver(this, headsetReceiver, headsetFilter, ContextCompat.RECEIVER_EXPORTED);

        isReceiverRegistered = true;
        Log.d(TAG, "Dynamic receivers registered successfully.");
    }

    private void unregisterReceivers() {
        if (!isReceiverRegistered) return;

        try {
            unregisterReceiver(timerUpdateReceiver);
            unregisterReceiver(systemEventReceiver);
            unregisterReceiver(headsetReceiver);
        } catch (Exception e) {
            Log.e(TAG, "Error unregistering receivers", e);
        }

        isReceiverRegistered = false;
        Log.d(TAG, "Dynamic receivers unregistered successfully.");
    }

    @Override
    public void onTimerUpdate(final int remainingSeconds) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                tvTimer.setText(formatTime(remainingSeconds));
                if (!tvStatus.getText().toString().equals(getString(R.string.status_focusing))) {
                    tvStatus.setText(getString(R.string.status_focusing));
                }
                btnStart.setEnabled(false);
                btnStop.setEnabled(true);
            }
        });
    }

    @Override
    public void onTimerFinished() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                tvTimer.setText(getString(R.string.finish_timer));
                tvStatus.setText(getString(R.string.status_ready));
                btnStart.setEnabled(true);
                btnStop.setEnabled(false);

                Intent finishIntent = new Intent(MainActivity.this, FinishActivity.class);
                startActivity(finishIntent);
            }
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        PERMISSION_REQUEST_CODE
                );
            }
        }
    }
}
