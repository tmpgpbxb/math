package com.gpbxbxh.math;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Foreground download service: keeps caching videos / textbooks while the app is in background or
 * after the activity is closed (process stays alive with a progress notification). Supports resume
 * of .part files and mirror-first fallback. Pending jobs are persisted so a system restart resumes.
 */
public class DownloadService extends Service {
    public static final String ACTION_STATE = "com.gpbxbxh.math.DL_STATE";
    public static final String ACTION_DONE = "com.gpbxbxh.math.DL_DONE";
    public static final String EXTRA_URLS = "urls";
    public static final String EXTRA_KINDS = "kinds";
    public static final String EXTRA_TITLES = "titles";

    public static volatile boolean active = false;
    public static volatile String currentUrl = "";
    public static volatile String currentTitle = "";
    public static volatile int percent = 0;
    public static volatile int finished = 0;
    public static volatile int total = 0;
    public static volatile long doneBytes = 0;
    public static volatile long totalBytes = 0;

    private static final int NOTIF_ID = 7001;
    private static final String CHANNEL = "download_cache";
    private final List<Job> queue = new ArrayList<Job>();
    private final Object lock = new Object();
    private Thread worker;
    private boolean working = false;

    private static class Job {
        String url;
        String kind;
        String title;
    }

    public static void start(Activity a, String[] urls, String[] kinds, String[] titles) {
        Intent i = new Intent(a, DownloadService.class);
        i.putExtra(EXTRA_URLS, urls);
        i.putExtra(EXTRA_KINDS, kinds);
        i.putExtra(EXTRA_TITLES, titles);
        if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(i);
        else a.startService(i);
    }

    public static boolean isDownloading(String relUrl) {
        return active && relUrl != null && relUrl.equals(currentUrl);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CHANNEL, "后台下载缓存", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("视频、电子课本等资源在后台下载");
            nm.createNotificationChannel(ch);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getStringArrayExtra(EXTRA_URLS) != null) {
            String[] urls = intent.getStringArrayExtra(EXTRA_URLS);
            String[] kinds = intent.getStringArrayExtra(EXTRA_KINDS);
            String[] titles = intent.getStringArrayExtra(EXTRA_TITLES);
            synchronized (lock) {
                for (int i = 0; i < urls.length; i++) {
                    Job j = new Job();
                    j.url = urls[i];
                    j.kind = kinds != null && i < kinds.length ? kinds[i] : "videos";
                    j.title = titles != null && i < titles.length ? titles[i] : j.url;
                    if (Store.has(Store.local(this, j.kind, j.url))) continue;
                    queue.add(j);
                }
                savePending();
                total = finished + queue.size() + (working ? 1 : 0);
            }
        } else if (!active) {
            // restarted by the system after being killed: reload pending jobs
            loadPending();
        }
        startForegroundSafe(buildNotification("准备后台下载…", 0));
        active = true;
        startWorker();
        return START_STICKY;
    }

    private void startForegroundSafe(Notification n) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Exception e) {
            try { startForeground(NOTIF_ID, n); } catch (Exception ignored) {}
        }
    }

    private void startWorker() {
        synchronized (lock) {
            if (working) return;
            working = true;
            worker = new Thread(new Runnable() {
                public void run() { runQueue(); }
            });
            worker.start();
        }
    }

    private void runQueue() {
        while (true) {
            Job job;
            synchronized (lock) {
                if (queue.isEmpty()) { working = false; break; }
                job = queue.remove(0);
                total = Math.max(total, finished + 1 + queue.size());
            }
            currentUrl = job.url;
            currentTitle = job.title;
            percent = 0;
            doneBytes = 0;
            totalBytes = 0;
            broadcastState();
            notifyProgress("正在下载：" + job.title, 0);
            final File target = Store.local(this, job.kind, job.url);
            try {
                Net.downloadBlocking(MainActivity.BASE + job.url, target, new Store.Progress() {
                    public void onProgress(int pct, long done, long tot) {
                        percent = pct;
                        doneBytes = done;
                        totalBytes = tot;
                        broadcastState();
                        notifyProgress("正在下载：" + currentTitle, pct);
                    }
                });
                finished++;
            } catch (Exception e) {
                percent = -1;
                broadcastState();
            }
            synchronized (lock) { savePending(); }
        }
        currentUrl = "";
        currentTitle = "";
        active = false;
        broadcastDone();
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            Notification n = buildDoneNotification(finished + " 项资源已缓存完成");
            nm.notify(NOTIF_ID, n);
        } catch (Exception ignored) {}
        try { Thread.sleep(1200); } catch (Exception ignored) {}
        stopForeground(true);
        stopSelf();
    }

    private Notification buildNotification(String text, int pct) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("狗屁数学 · 后台缓存")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false);
        if (pct > 0) b.setProgress(100, pct, false);
        else b.setProgress(0, 0, true);
        return b.build();
    }

    private Notification buildDoneNotification(String text) {
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("狗屁数学 · 缓存完成")
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setShowWhen(false);
        return b.build();
    }

    private void notifyProgress(String text, int pct) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(NOTIF_ID, buildNotification(text, pct));
        } catch (Exception ignored) {}
    }

    private void broadcastState() {
        try {
            Intent i = new Intent(ACTION_STATE);
            i.setPackage(getPackageName());
            i.putExtra("percent", percent);
            i.putExtra("url", currentUrl);
            i.putExtra("title", currentTitle);
            i.putExtra("finished", finished);
            i.putExtra("total", total);
            i.putExtra("doneBytes", doneBytes);
            i.putExtra("totalBytes", totalBytes);
            sendBroadcast(i);
        } catch (Exception ignored) {}
    }

    private void broadcastDone() {
        try {
            Intent i = new Intent(ACTION_DONE);
            i.setPackage(getPackageName());
            i.putExtra("finished", finished);
            i.putExtra("total", total);
            sendBroadcast(i);
        } catch (Exception ignored) {}
    }

    private File pendingFile() {
        return new File(getFilesDir(), "dl_pending.txt");
    }

    private void savePending() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Job j : queue) sb.append(j.url).append('\t').append(j.kind).append('\t').append(j.title).append('\n');
            FileOutputStream fo = new FileOutputStream(pendingFile());
            fo.write(sb.toString().getBytes("UTF-8"));
            fo.close();
        } catch (Exception ignored) {}
    }

    private void loadPending() {
        try {
            File f = pendingFile();
            if (!f.exists()) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            List<Job> jobs = new ArrayList<Job>();
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", 3);
                if (p.length < 2) continue;
                Job j = new Job();
                j.url = p[0];
                j.kind = p[1];
                j.title = p.length > 2 ? p[2] : p[0];
                if (Store.has(Store.local(this, j.kind, j.url))) continue;
                jobs.add(j);
            }
            r.close();
            synchronized (lock) {
                if (queue.isEmpty() && !working) {
                    queue.addAll(jobs);
                    total = finished + queue.size();
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        active = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
