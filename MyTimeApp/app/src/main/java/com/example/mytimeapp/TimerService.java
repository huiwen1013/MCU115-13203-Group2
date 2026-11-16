package com.example.mytimeapp;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class TimerService extends Service {
    private static final String TAG = "TimerService";

    public static final String ACTION_TIMER_UPDATE = "com.example.mytimeapp.TIMER_UPDATE";
    public static final String ACTION_TIMER_FINISHED = "com.example.mytimeapp.TIMER_FINISHED";
    public static final String EXTRA_REMAINING_SECONDS = "remaining_seconds";
    public static final String EXTRA_DURATION_SECONDS = "duration_seconds";

    private static final String CHANNEL_ID = "pomodoro_notification_channel";
    private static final int NOTIFICATION_ID = 1001;

    private static boolean running = false;
    private static int remainingSeconds = 1500; // Default 25 minutes (1500 seconds)

    private Thread timerThread;
    private volatile boolean isThreadRunning = false;

    public static boolean isRunning() {
        return running;
    }

    public static int getRemainingSeconds() {
        return remainingSeconds;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "TimerService onCreate");
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "TimerService onStartCommand");

        int durationSeconds = 1500;
        if (intent != null && intent.hasExtra(EXTRA_DURATION_SECONDS)) {
            durationSeconds = intent.getIntExtra(EXTRA_DURATION_SECONDS, 1500);
        }

        stopExistingTimer();

        remainingSeconds = durationSeconds;
        running = true;
        isThreadRunning = true;

        Notification foregroundNotification = createForegroundNotification();
        try {
            startForeground(NOTIFICATION_ID, foregroundNotification);
        } catch (Exception e) {
            Log.e(TAG, "Error starting foreground service", e);
        }

        timerThread = new Thread(new Runnable() {
            @Override
            public void run() {
                Log.d(TAG, "Timer thread started. Initial duration: " + remainingSeconds + "s");

                // Send immediate update broadcast
                sendUpdateBroadcast(remainingSeconds);

                while (isThreadRunning && remainingSeconds > 0) {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Log.d(TAG, "Timer thread interrupted");
                        break;
                    }

                    if (!isThreadRunning) {
                        break;
                    }

                    remainingSeconds--;
                    if (remainingSeconds < 0) {
                        remainingSeconds = 0;
                    }

                    sendUpdateBroadcast(remainingSeconds);
                }

                if (isThreadRunning && remainingSeconds <= 0) {
                    remainingSeconds = 0;
                    running = false;
                    isThreadRunning = false;
                    onTimerFinished();
                }
            }
        });
        timerThread.start();

        return START_NOT_STICKY;
    }

    private void stopExistingTimer() {
        isThreadRunning = false;
        if (timerThread != null && timerThread.isAlive()) {
            timerThread.interrupt();
            timerThread = null;
        }
        running = false;
    }

    private void sendUpdateBroadcast(int seconds) {
        Intent broadcastIntent = new Intent(ACTION_TIMER_UPDATE);
        broadcastIntent.putExtra(EXTRA_REMAINING_SECONDS, seconds);
        broadcastIntent.setPackage(getPackageName());
        sendBroadcast(broadcastIntent);
    }

    private void onTimerFinished() {
        Log.d(TAG, "Pomodoro timer finished!");

        // Broadcast finish event
        Intent finishBroadcast = new Intent(ACTION_TIMER_FINISHED);
        finishBroadcast.setPackage(getPackageName());
        sendBroadcast(finishBroadcast);

        // Send notification for completion
        sendFinishNotification();

        // Launch FinishActivity directly
        Intent finishIntent = new Intent(this, FinishActivity.class);
        finishIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try {
            startActivity(finishIntent);
        } catch (Exception e) {
            Log.e(TAG, "Unable to launch FinishActivity from background Service", e);
        }

        stopSelf();
    }

    private Notification createForegroundNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tomato)
                .setContentTitle(getString(R.string.title_app))
                .setContentText(getString(R.string.status_focusing))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    private void sendFinishNotification() {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        Intent intent = new Intent(this, FinishActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tomato)
                .setContentTitle(getString(R.string.timer_finished_notification_title))
                .setContentText(getString(R.string.timer_finished_notification_message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Pomodoro Timer Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Notifications for Pomodoro Timer background countdown");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "TimerService onDestroy");
        stopExistingTimer();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        super.onDestroy();
    }
}
