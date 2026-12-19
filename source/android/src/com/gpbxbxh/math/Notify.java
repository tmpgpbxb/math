package com.gpbxbxh.math;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * Update notifications (v2.3):
 *  - "发现新版本 / 紧急更新" notification when an update is detected;
 *  - ongoing progress notification while downloading (with percent);
 *  - "更新已下载，点击回到应用安装" when the APK is ready;
 *  - Android 13+ asks for POST_NOTIFICATIONS once (never blocks the update if denied).
 */
final class Notify {
    private static final String CHANNEL = "update";
    private static final String PREFS = "gpbxb_prefs";
    private static final String KEY_ASKED = "notif_asked";
    private static final int ID_AVAILABLE = 7001;
    private static final int ID_PROGRESS = 7002;
    private static final int ID_DONE = 7003;
    private static final int REQ_PERM = 7001;

    private Notify() {}

    private static boolean granted(Context c) {
        if (Build.VERSION.SDK_INT < 33) return true;
        try {
            return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) {
            return false;
        }
    }

    /** Ask once at launch; if denied the app keeps working (dialogs + status only). */
    static void maybeRequest(Activity a) {
        if (a == null || Build.VERSION.SDK_INT < 33) return;
        if (granted(a)) return;
        SharedPreferences sp = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (sp.getBoolean(KEY_ASKED, false)) return;
        sp.edit().putBoolean(KEY_ASKED, true).apply();
        try {
            a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_PERM);
        } catch (Exception ignored) {}
    }

    /** Ensure channel exists; returns false when notifications are not permitted. */
    private static boolean ready(Context c) {
        if (c == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                    NotificationChannel ch = new NotificationChannel(CHANNEL, "应用更新", NotificationManager.IMPORTANCE_DEFAULT);
                    ch.setDescription("新版本提醒、更新下载进度与下载完成通知");
                    ch.setShowBadge(false);
                    nm.createNotificationChannel(ch);
                }
            }
        } catch (Exception ignored) {}
        return granted(c);
    }

    private static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 7000, i, flags);
    }

    private static void post(Context c, int id, Notification n) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(id, n);
        } catch (Exception ignored) {}
    }

    private static Notification.Builder builder(Context c) {
        if (Build.VERSION.SDK_INT >= 26) return new Notification.Builder(c, CHANNEL);
        return new Notification.Builder(c);
    }

    /** New version detected (emergency or normal). */
    static void available(Context c, String name, boolean forced, String text) {
        if (!ready(c)) return;
        try {
            Notification.Builder b = builder(c)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle((forced ? "紧急更新" : "发现新版本") + " v" + name)
                    .setContentText(text == null || text.length() == 0 ? "点击打开应用更新" : text)
                    .setStyle(new Notification.BigTextStyle().bigText(text == null || text.length() == 0 ? "点击打开应用更新" : text))
                    .setContentIntent(openApp(c))
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true);
            post(c, ID_AVAILABLE, b.build());
        } catch (Exception ignored) {}
    }

    /** Ongoing download progress notification. */
    static void progress(Context c, String name, int percent, long done, long total) {
        if (!ready(c)) return;
        try {
            if (percent < 0) percent = 0;
            if (percent > 100) percent = 100;
            String text;
            if (total > 0) {
                text = percent + "%  " + String.format("%.1f / %.1f MB", done / 1048576.0, total / 1048576.0);
            } else {
                text = percent + "%  " + String.format("%.1f MB", done / 1048576.0);
            }
            Notification.Builder b = builder(c)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("正在下载更新 v" + name)
                    .setContentText(text)
                    .setContentIntent(openApp(c))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setProgress(100, percent, total <= 0);
            post(c, ID_PROGRESS, b.build());
        } catch (Exception ignored) {}
    }

    /** Download finished; tap to come back and install. */
    static void downloaded(Context c, String name) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(ID_PROGRESS);
        } catch (Exception ignored) {}
        if (!ready(c)) return;
        try {
            Notification.Builder b = builder(c)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("更新已下载：v" + name)
                    .setContentText("点击回到应用完成安装")
                    .setContentIntent(openApp(c))
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true);
            post(c, ID_DONE, b.build());
        } catch (Exception ignored) {}
    }

    static void cancelProgress(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(ID_PROGRESS);
        } catch (Exception ignored) {}
    }

    static void cancelAll(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(ID_AVAILABLE);
                nm.cancel(ID_PROGRESS);
                nm.cancel(ID_DONE);
            }
        } catch (Exception ignored) {}
    }
}
