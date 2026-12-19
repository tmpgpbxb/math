package com.gpbxbxh.math;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

/**
 * Update checker: checks data/version.json every 60s; on a newer version shows a dialog with
 * "应用内更新" (download + PackageInstaller session) and "浏览器更新" (open APK URL in browser).
 */
public final class Updater {
    private static final long INTERVAL = 60_000L;
    private static final String ACTION_INSTALL_RESULT = "com.gpbxbxh.math.INSTALL_RESULT";
    private static final Handler H = new Handler(Looper.getMainLooper());

    private static Activity activity;
    private static boolean foreground = false;
    private static boolean scheduled = false;
    private static boolean dialogShowing = false;
    private static int promptedCode = -1;
    private static File pendingFile;
    private static BroadcastReceiver receiver;

    private static final Runnable TICK = new Runnable() {
        public void run() {
            Activity a = activity;
            if (a != null && foreground && !a.isFinishing()) {
                check(a, false);
            }
            H.postDelayed(this, INTERVAL);
        }
    };

    private Updater() {}

    public static void schedule(Activity a) {
        activity = a;
        foreground = true;
        if (!scheduled) {
            scheduled = true;
            H.postDelayed(TICK, 1500L);
        } else {
            H.removeCallbacks(TICK);
            H.postDelayed(TICK, 1500L);
        }
    }

    public static void stop(Activity a) {
        if (activity == a) {
            activity = null;
            foreground = false;
        }
    }

    public static void onResume(Activity a) {
        activity = a;
        foreground = true;
        if (pendingFile != null && pendingFile.exists() && canInstall(a)) {
            File f = pendingFile;
            pendingFile = null;
            installApk(a, f);
        }
    }

    public static void onPause(Activity a) {
        if (activity == a) foreground = false;
    }

    public static void checkNow(Activity a, boolean manual) {
        activity = a;
        foreground = true;
        check(a, manual);
    }

    private static boolean canInstall(Activity a) {
        if (Build.VERSION.SDK_INT >= 26) {
            try { return a.getPackageManager().canRequestPackageInstalls(); } catch (Exception e) { return false; }
        }
        return true;
    }

    private static int currentVersionCode(Activity a) {
        try {
            PackageInfo pi = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return (int) pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private static void toast(Activity a, String msg) {
        try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }

    private static void check(final Activity a, final boolean manual) {
        if (a == null || a.isFinishing()) return;
        Net.get(MainActivity.BASE + "data/version.json", new Net.Cb() {
            public void done(String body, Exception error) {
                if (a.isFinishing()) return;
                if (body == null) {
                    if (manual) toast(a, "检查更新失败：" + (error == null ? "网络错误" : error.getMessage()));
                    return;
                }
                try {
                    JSONObject o = new JSONObject(body);
                    final int code = o.optInt("versionCode", 0);
                    final String name = o.optString("versionName", "");
                    final String notes = o.optString("notes", "");
                    String apk = o.optString("apk", "apk/gpbxb-math.apk");
                    final String url = o.optString("url", MainActivity.BASE + apk);
                    int cur = currentVersionCode(a);
                    if (code <= cur) {
                        if (manual) toast(a, "当前已是最新版本（v" + name + "）");
                        return;
                    }
                    if (!manual && promptedCode == code) return;
                    if (dialogShowing) return;
                    promptedCode = code;
                    showUpdateDialog(a, name, notes, url);
                } catch (Exception e) {
                    if (manual) toast(a, "检查更新失败：" + e.getMessage());
                }
            }
        });
    }

    private static void showUpdateDialog(final Activity a, String name, String notes, final String url) {
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle("发现新版本 v" + name);
        b.setMessage(notes.length() == 0 ? "有新的版本可用，是否更新？" : notes);
        b.setPositiveButton("应用内更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { startInApp(a, url); }
        });
        b.setNegativeButton("浏览器更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { openBrowser(a, url); }
        });
        b.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) { dialogShowing = false; }
        });
        dialogShowing = true;
        b.show();
    }

    private static void openBrowser(Activity a, String url) {
        try {
            String target = url;
            try { target = Net.candidates(url)[0]; } catch (Exception ignored) {}
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(target));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            toast(a, "没有可用的浏览器");
        }
    }

    private static void startInApp(final Activity a, final String url) {
        final File dir = new File(a.getFilesDir(), "update");
        if (!dir.exists()) dir.mkdirs();
        final File target = new File(dir, "gpbxb-math.apk");

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 22), Ui.dp(a, 8), Ui.dp(a, 22), Ui.dp(a, 4));
        final TextView label = Ui.text(a, "正在下载更新… 0%", 13, Ui.ON_SURFACE_VARIANT, false);
        label.setGravity(Gravity.CENTER);
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 8));
        blp.topMargin = Ui.dp(a, 12);
        box.addView(label);
        box.addView(bar, blp);

        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("应用内更新")
                .setView(box)
                .setCancelable(false)
                .show();
        try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
        Net.download(url, target, new Net.FileCb() {
            public void done(File file, Exception error) {
                try { dlg.dismiss(); } catch (Exception ignored) {}
                if (a.isFinishing()) return;
                if (file == null) {
                    toast(a, "更新下载失败：" + (error == null ? "网络错误" : error.getMessage()));
                    return;
                }
                beginInstall(a, file);
            }
        }, new Net.PctCb() {
            public void onProgress(int percent, long done, long total) {
                bar.setProgress(percent);
                String size = total > 0 ? String.format("  %.1f / %.1f MB", done / 1048576.0, total / 1048576.0)
                        : String.format("  %.1f MB", done / 1048576.0);
                label.setText("正在下载更新… " + percent + "%" + size);
            }
        });
    }

    private static void beginInstall(Activity a, File apk) {
        pendingFile = apk;
        if (!canInstall(a)) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                toast(a, "请允许本应用安装未知应用，返回后自动继续安装");
            } catch (Exception e) {
                toast(a, "请到系统设置中允许本应用安装未知应用后重试");
            }
            return;
        }
        pendingFile = null;
        installApk(a, apk);
    }

    private static void installApk(final Activity a, final File apk) {
        try {
            final PackageManager pm = a.getPackageManager();
            final PackageInstaller pi = pm.getPackageInstaller();
            PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            sp.setSize(apk.length());
            final int id = pi.createSession(sp);
            PackageInstaller.Session session = pi.openSession(id);
            FileInputStream in = new FileInputStream(apk);
            OutputStream out = session.openWrite("base.apk", 0, apk.length());
            byte[] buf = new byte[65536];
            int n;
            try {
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.flush();
                try { session.fsync(out); } catch (Exception ignored) {}
            } finally {
                try { out.close(); } catch (Exception ignored) {}
                try { in.close(); } catch (Exception ignored) {}
            }
            Intent result = new Intent(ACTION_INSTALL_RESULT).setPackage(a.getPackageName());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
            PendingIntent pending = PendingIntent.getBroadcast(a, id, result, flags);

            if (receiver == null) {
                receiver = new BroadcastReceiver() {
                    public void onReceive(Context context, Intent intent) {
                        final Activity act = activity;
                        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
                        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                            if (confirm != null && act != null) {
                                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                try { act.startActivity(confirm); } catch (Exception ignored) {}
                            }
                        } else if (status == PackageInstaller.STATUS_SUCCESS) {
                            if (act != null) toast(act, "更新完成");
                        } else {
                            String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                            if (act != null) toast(act, "更新未完成：" + (msg == null ? "已取消" : msg));
                        }
                    }
                };
                IntentFilter filter = new IntentFilter(ACTION_INSTALL_RESULT);
                if (Build.VERSION.SDK_INT >= 33) {
                    a.getApplicationContext().registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
                } else {
                    a.getApplicationContext().registerReceiver(receiver, filter);
                }
            }
            session.commit(pending.getIntentSender());
            try { session.close(); } catch (Exception ignored) {}
        } catch (Exception e) {
            toast(a, "启动安装失败：" + e.getMessage());
        }
    }
}
