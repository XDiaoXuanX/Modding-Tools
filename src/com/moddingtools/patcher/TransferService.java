package com.moddingtools.patcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * v4.19: foreground service penerimaan latar belakang Transfer Cepat.
 * Menjaga server HTTP mini + iklan NSD tetap jalan saat aplikasi di
 * latar belakang (toggle "Aktifkan penerimaan di latar belakang").
 */
public class TransferService extends Service {
    private static final String CHANNEL_ID = "transfer_cepat";
    private static final int NOTIF_ID = 4191;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm =
                        (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                    nm.createNotificationChannel(new NotificationChannel(
                            CHANNEL_ID, getString(R.string.transfer_title),
                            NotificationManager.IMPORTANCE_LOW));
                }
            }
            Intent open = new Intent(this, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            Notification n = b
                    .setContentTitle(getString(R.string.transfer_notif_title))
                    .setContentText(getString(R.string.transfer_notif_text,
                            TransferRuntime.deviceName(this)))
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentIntent(pi)
                    .setOngoing(true)
                    .build();
            startForeground(NOTIF_ID, n);
        } catch (Exception ignored) {}
        TransferRuntime.setServiceRunning(this, true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        TransferRuntime.setServiceRunning(this, true);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        TransferRuntime.setServiceRunning(this, false);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
