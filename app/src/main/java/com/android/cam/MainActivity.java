package com.android.cam;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView tv;
    private Button btn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 200, 40, 40);
        ll.setBackgroundColor(0xFF000000);

        tv = new TextView(this);
        tv.setText("Sẵn sàng");
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(22);

        btn = new Button(this);
        btn.setText("BẮT ĐẦU QUAY");
        btn.setOnClickListener(v -> toggle());

        ll.addView(tv);
        ll.addView(btn);
        setContentView(ll);

        requestPermissions(new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        }, 10);
    }

    private void toggle() {
        if (RecorderService.RUNNING) {
            stopService(new Intent(this, RecorderService.class));
            btn.setText("BẮT ĐẦU QUAY");
            tv.setText("Đã dừng");
        } else {
            Intent i = new Intent(this, RecorderService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
            else startService(i);
            btn.setText("DỪNG");
            tv.setText("Đang quay... (thoát app vẫn quay)");
        }
    }
}
