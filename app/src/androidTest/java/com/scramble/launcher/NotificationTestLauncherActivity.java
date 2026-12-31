package com.scramble.launcher;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Bundle;

/** Test-only notifier that can run in its own process without the Kotlin runtime. */
public final class NotificationTestLauncherActivity extends Activity {
    public static final String ACTION_CANCEL = "com.scramble.launcher.test.CANCEL_QUIET_NOTIFICATION";
    public static final String CHANNEL_ID = "scramble_quiet_e2e";
    public static final int NOTIFICATION_ID = 731_004;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (ACTION_CANCEL.equals(getIntent().getAction())) {
            manager.cancel(NOTIFICATION_ID);
            finish();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Quiet Mode test", NotificationManager.IMPORTANCE_DEFAULT)
            );
        }
        manager.notify(
            NOTIFICATION_ID,
            new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentTitle("Private test title")
                .setContentText("Private test text must not enter Scramble storage")
                .build()
        );
        finish();
    }
}
