package com.android.cam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class RecorderService extends Service {
    public static volatile boolean RUNNING = false;
    private static final String CH = "cam";
    private CamRecorder rec;

    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel c = new NotificationChannel(
                CH, "Camera", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
    }

    @Override public int onStartCommand(Intent i, int f, int s) {
        if (rec == null) {
            Notification n = new Notification.Builder(this, CH)
                .setContentTitle(".")
                .setContentText("Đang quay")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setOngoing(true)
                .build();
            startForeground(1, n);

            rec = new CamRecorder(this);
            rec.start();
            RUNNING = true;
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        super.onDestroy();
        if (rec != null) { rec.stop(); rec = null; }
        RUNNING = false;
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
