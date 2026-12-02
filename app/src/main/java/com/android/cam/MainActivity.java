package com.android.cam;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView tvStatus;
    private Button btnToggle;
    private EditText edtTimer;
    private Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        // Tạo giao diện
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER);
        ll.setPadding(50, 50, 50, 50);
        ll.setBackgroundColor(0xFF000000); // Nền đen

        tvStatus = new TextView(this);
        tvStatus.setText("Sẵn sàng");
        tvStatus.setTextColor(0xFFFFFFFF);
        tvStatus.setTextSize(24);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(0, 0, 0, 60);

        // Ô nhập hẹn giờ
        edtTimer = new EditText(this);
        edtTimer.setHint("Hẹn giờ (giây) - Bỏ trống nếu không");
        edtTimer.setHintTextColor(0xFFAAAAAA);
        edtTimer.setTextColor(0xFFFFFFFF);
        edtTimer.setInputType(InputType.TYPE_CLASS_NUMBER);
        edtTimer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 60);
        edtTimer.setLayoutParams(params);

        // Nút Quay / Dừng
        btnToggle = new Button(this);
        btnToggle.setTextSize(20);
        btnToggle.setPadding(0, 40, 0, 40);
        btnToggle.setOnClickListener(v -> toggleRec());

        ll.addView(tvStatus);
        ll.addView(edtTimer);
        ll.addView(btnToggle);
        setContentView(ll);

        // Xin quyền
        requestPermissions(new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        }, 10);

        // Cập nhật trạng thái mỗi 0.5 giây
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                updateUI();
                handler.postDelayed(this, 500);
            }
        }, 500);
    }

    private void updateUI() {
        if (RecorderService.RUNNING) {
            btnToggle.setText("DỪNG QUAY");
            btnToggle.setBackgroundColor(0xFFFF0000); // Đỏ
            if (RecorderService.TIME_LEFT > 0) {
                tvStatus.setText("Đang quay...\nCòn lại: " + RecorderService.TIME_LEFT + "s");
            } else {
                tvStatus.setText("Đang quay... (thoát app vẫn quay)");
            }
            edtTimer.setEnabled(false);
        } else {
            btnToggle.setText("BẮT ĐẦU QUAY");
            btnToggle.setBackgroundColor(0xFF00AA00); // Xanh lá
            tvStatus.setText("Sẵn sàng");
            edtTimer.setEnabled(true);
        }
    }

    private void toggleRec() {
        if (RecorderService.RUNNING) {
            stopService(new Intent(this, RecorderService.class));
        } else {
            // Lấy thời gian hẹn giờ
            String str = edtTimer.getText().toString().trim();
            int seconds = 0;
            if (!str.isEmpty()) {
                try { seconds = Integer.parseInt(str); } catch (Exception ignored) {}
            }

            // Gửi thời gian qua Service
            Intent i = new Intent(this, RecorderService.class);
            i.putExtra("TIMER", seconds);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
            else startService(i);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
