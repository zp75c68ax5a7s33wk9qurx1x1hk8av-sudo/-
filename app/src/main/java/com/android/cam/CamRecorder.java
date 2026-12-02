package com.android.cam;

import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.camera2.*;
import android.media.MediaRecorder;
import android.os.*;
import android.util.Log;

import java.io.File;
import java.util.*;

public class CamRecorder {
    private static final String TAG = "CamRecorder";
    private final Context ctx;
    private CameraDevice cam;
    private CameraCaptureSession ses;
    private MediaRecorder recorder;
    private HandlerThread ht;
    private Handler h;
    private boolean useFront = false;

    public CamRecorder(Context c) { ctx = c; }

    public void start() {
        ht = new HandlerThread("cam"); ht.start();
        h = new Handler(ht.getLooper());

        File dir = new File(Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_MOVIES), "Cam");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "VID_" + System.currentTimeMillis() + ".mp4");

        try {
            recorder = new MediaRecorder();
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setVideoSize(720, 1280);
            recorder.setVideoFrameRate(30);
            recorder.setVideoEncodingBitRate(4_000_000);
            recorder.setOutputFile(out.getAbsolutePath());
            recorder.prepare();

            openCamera();
        } catch (Exception e) {
            Log.e(TAG, "start failed", e);
        }
    }

    private void openCamera() {
        CameraManager mgr = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        try {
            String id = null;
            for (String cid : mgr.getCameraIdList()) {
                Integer f = mgr.getCameraCharacteristics(cid)
                    .get(CameraCharacteristics.LENS_FACING);
                if (f == null) continue;
                if (useFront && f == CameraCharacteristics.LENS_FACING_FRONT) { id = cid; break; }
                if (!useFront && f == CameraCharacteristics.LENS_FACING_BACK) { id = cid; break; }
            }
            if (id == null && mgr.getCameraIdList().length > 0)
                id = mgr.getCameraIdList()[0];
            if (id == null) { Log.e(TAG, "no camera"); return; }

            if (ctx.checkSelfPermission(android.Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                Log.e(TAG, "no permission"); return;
            }

            final String finalId = id;
            mgr.openCamera(id, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice c) {
                    cam = c;
                    startSession();
                }
                @Override public void onDisconnected(CameraDevice c) { c.close(); }
                @Override public void onError(CameraDevice c, int e) {
                    Log.e(TAG, "cam error " + e); c.close();
                }
            }, h);
        } catch (Exception e) { Log.e(TAG, "openCamera", e); }
    }

    private void startSession() {
        try {
            List<android.view.Surface> outs = Collections.singletonList(recorder.getSurface());
            CaptureRequest.Builder b = cam.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            for (android.view.Surface s : outs) b.addTarget(s);

            cam.createCaptureSession(outs, new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) {
                    ses = s;
                    try {
                        s.setRepeatingRequest(b.build(), null, h);
                        recorder.start();
                        Log.i(TAG, "recording");
                    } catch (Exception e) { Log.e(TAG, "startRec", e); }
                }
                @Override public void onConfigureFailed(CameraCaptureSession s) {
                    Log.e(TAG, "config failed");
                }
            }, h);
        } catch (Exception e) { Log.e(TAG, "startSession", e); }
    }

    public void stop() {
        try { if (ses != null) ses.close(); } catch (Exception ignored) {}
        try { if (cam != null) cam.close(); } catch (Exception ignored) {}
        try { if (recorder != null) { recorder.stop(); recorder.release(); } } catch (Exception ignored) {}
        recorder = null;
        if (ht != null) ht.quitSafely();
    }
}
