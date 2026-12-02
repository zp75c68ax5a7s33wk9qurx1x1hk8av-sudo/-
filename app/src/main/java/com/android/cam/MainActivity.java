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
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;

public class MainActivity extends Activity {
    private WebView web;
    private Handler handler = new Handler(Looper.getMainLooper());
    private String lastStatus = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestPermissions(new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        }, 10);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);

        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                r.grant(r.getResources());
            }
        });

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void toggleRec(int limit) {
                if (RecorderService.RUNNING) {
                    stopService(new Intent(MainActivity.this, RecorderService.class));
                } else {
                    Intent i = new Intent(MainActivity.this, RecorderService.class);
                    i.putExtra("TIMER", limit);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
                    else startService(i);
                }
            }

            // Hàm lấy danh sách video
            @JavascriptInterface
            public void loadVideos() {
                File dir = new File(android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_MOVIES), "Cam");
                
                if (!dir.exists()) dir.mkdirs();
                File[] files = dir.listFiles((d, name) -> name.endsWith(".mp4"));
                
                JSONArray arr = new JSONArray();
                if (files != null) {
                    java.util.Arrays.sort(files, (f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));
                    for (File f : files) {
                        try {
                            JSONObject obj = new JSONObject();
                            obj.put("path", f.getAbsolutePath());
                            obj.put("time", f.lastModified());
                            arr.put(obj);
                        } catch (Exception ignored) {}
                    }
                }
                
                final String json = arr.toString();
                runOnUiThread(() -> web.evaluateJavascript("window.showVideos('" + json + "');", null));
            }

            // Hàm xóa video
            @JavascriptInterface
            public void deleteVideo(String path) {
                File f = new File(path);
                if (f.exists()) f.delete();
            }
        }, "Android");

        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);

        // Cập nhật trạng thái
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
