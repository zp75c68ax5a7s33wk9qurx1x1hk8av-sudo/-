package com.android.cam;

import android.Manifest;
import android.app.Activity;
}
}
package com.android.cam;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;
    private Handler handler = new Handler(Looper.getMainLooper());
    private String lastStatus = "";
    private int currentTimer = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestPermissions(new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        }, 10);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);

        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                r.grant(r.getResources());
            }
        });

        // Cầu nối để HTML gọi Java
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void toggleRec(int limit) {
                currentTimer = limit;
                if (RecorderService.RUNNING) {
                    stopService(new Intent(MainActivity.this, RecorderService.class));
                } else {
                    Intent i = new Intent(MainActivity.this, RecorderService.class);
                    i.putExtra("TIMER", limit);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
                    else startService(i);
                }
            }
        }, "Android");

        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);

        // Cập nhật trạng thái lên Web liên tục
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                String status = RecorderService.RUNNING + "_" + RecorderService.TIME_LEFT;
                if (!status.equals(lastStatus)) {
                    lastStatus = status;
                    if (web != null) {
                        web.evaluateJavascript("window.updateUI(" + RecorderService.RUNNING + "," + RecorderService.TIME_LEFT + ");", null);
                    }
                }
                handler.postDelayed(this, 500);
            }
        }, 500);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
