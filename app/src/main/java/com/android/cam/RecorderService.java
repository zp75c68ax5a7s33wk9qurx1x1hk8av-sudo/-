package com.android.cam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public class RecorderService extends Service {
    public static volatile boolean RUNNING = false;
    public static volatile int TIME_LEFT = 0;
    
    private static final String CH = "cam";
    private CamRecorder rec;
    private Handler handler;
    private Runnable timerRunnable;
    private int maxTime = 0;
    private int currentSec = 0;

    @Override public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel c = new NotificationChannel(
                CH, "Camera", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
    }

    @Override public int onStartCommand(Intent intent, int f, int s) {
        if (rec == null) {
            // Lấy thời gian hẹn giờ từ MainActivity gửi sang
            maxTime = intent != null ? intent.getIntExtra("TIMER", 0) : 0;
            currentSec = 0;
            TIME_LEFT = maxTime;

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

            // Bắt đầu đếm ngược nếu có hẹn giờ
            if (maxTime > 0) {
                timerRunnable = new Runnable() {
                    @Override
                    public void run() {
                        currentSec++;
                        TIME_LEFT = maxTime - currentSec;
                        
                        if (TIME_LEFT <= 0) {
                            stopSelf(); // Hết giờ -> tự dừng
                        } else {
                            handler.postDelayed(this, 1000);
                        }
                    }
                };
                handler.postDelayed(timerRunnable, 1000);
            }
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        super.onDestroy();
        if (handler != null) handler.removeCallbacksAndMessages(null);
        if (rec != null) { rec.stop(); rec = null; }
        RUNNING = false;
        TIME_LEFT = 0;
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
