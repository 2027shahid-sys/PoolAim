package com.poolaim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;

public class CaptureService extends Service {
    MediaProjection mp;
    ImageReader reader;
    long last = 0;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
            "poolaim", "PoolAim", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "poolaim")
            .setContentTitle("PoolAim")
            .setContentText("الالتقاط شغّال")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build();
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);

        MediaProjectionManager m = getSystemService(MediaProjectionManager.class);
        mp = m.getMediaProjection(intent.getIntExtra("code", 0),
            (Intent) intent.getParcelableExtra("data"));
        mp.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { stopSelf(); }
        }, new Handler(Looper.getMainLooper()));

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w = dm.widthPixels / 2, h = dm.heightPixels / 2;
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        mp.createVirtualDisplay("poolaim", w, h, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.getSurface(), null, null);

        HandlerThread t = new HandlerThread("capture");
        t.start();
        reader.setOnImageAvailableListener(r -> {
            Image img = r.acquireLatestImage();
            if (img == null) return;
            long now = SystemClock.uptimeMillis();
            if (now - last > 200) {
                last = now;
                Log.d("PoolAim", "frame " + img.getWidth() + "x" + img.getHeight());
            }
            img.close();
        }, new Handler(t.getLooper()));
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (mp != null) mp.stop();
        super.onDestroy();
    }
}
