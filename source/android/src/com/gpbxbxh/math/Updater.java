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
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Update checker (v1.8).
 *
 * Normal updates: data/version.json (fresh fetch, no cache) -> cancelable dialog.
 * Emergency updates: data/emergency.json (fresh fetch) -> when active and installed version is
 * below its target, the target is written to filesDir/emergency_pending.json and a blocking
 * dialog is shown. Even after the app is killed or the phone is offline, the persisted flag
 * keeps blocking with "版本落后 · 请打开网络更新" until the app is actually updated (or the
 * server withdraws emergency.json).
 *
 * In-app download uses fast mirrors (gh-proxy / jsDelivr / GitHub Pages), short timeouts,
 * SHA-256 verification and an APK versionCode check, so a stale CDN copy can never be installed
 * and the update does not hang on a slow mirror.
 */
public final class Updater {
    private static final long INTERVAL = 60_000L;
    private static final String ACTION_INSTALL_RESULT = "com.gpbxbxh.math.INSTALL_RESULT";
    private static final Handler H = new Handler(Looper.getMainLooper());

    private static Activity activity;
    private static boolean foreground = false;
    private static boolean scheduled = false;
    private static boolean dialogShowing = false;
    private static boolean forceDialogShowing = false;
    private static boolean forceDialogOffline = false;
    private static boolean forceOffline = false;
    private static int promptedCode = -1;
    private static AlertDialog optionalDialog;
    private static AlertDialog forceDialog;
    private static File pendingFile;
    private static BroadcastReceiver receiver;

    private static final class Forced {
        final int code;
        final String name;
        final String reason;
        final String url;
        final String sha;

        Forced(int code, String name, String reason, String url, String sha) {
            this.code = code;
            this.name = name;
            this.reason = reason;
            this.url = url;
            this.sha = sha == null ? "" : sha;
        }
    }

    /** Non-null while the server's emergency update is known and we are still outdated. */
    private static Forced pendingForced;
    /** Mirror of pendingForced persisted to filesDir/emergency_pending.json. */
    private static Forced stored;
    private static boolean storeLoaded = false;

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

    /* ------------------------------------------------------------ store */

    private static File storeFile(Activity a) {
        return new File(a.getFilesDir(), "emergency_pending.json");
    }

    private static void loadStore(Activity a) {
        if (storeLoaded) return;
        storeLoaded = true;
        try {
            File f = storeFile(a);
            if (!f.exists()) return;
            byte[] data = readAll(f);
            JSONObject o = new JSONObject(new String(data, "UTF-8"));
            int code = o.optInt("versionCode", 0);
            if (code > 0) {
                stored = new Forced(code, o.optString("versionName", String.valueOf(code)),
                        o.optString("reason", ""), o.optString("url", MainActivity.BASE + "apk/gpbxb-math.apk"),
                        o.optString("sha256", ""));
            }
        } catch (Exception ignored) {
            stored = null;
        }
    }

    private static void saveStore(Activity a, Forced f) {
        stored = f;
        try {
            JSONObject o = new JSONObject();
            o.put("versionCode", f.code);
            o.put("versionName", f.name);
            o.put("reason", f.reason);
            o.put("url", f.url);
            o.put("sha256", f.sha);
            o.put("savedAt", System.currentTimeMillis());
            File f2 = storeFile(a);
            File tmp = new File(f2.getParentFile(), f2.getName() + ".tmp");
            FileOutputStream os = new FileOutputStream(tmp);
            os.write(o.toString().getBytes("UTF-8"));
            os.close();
            if (f2.exists()) f2.delete();
            tmp.renameTo(f2);
        } catch (Exception ignored) {
        }
    }

    private static void clearStore(Activity a) {
        stored = null;
        try {
            File f = storeFile(a);
            if (f.exists()) f.delete();
        } catch (Exception ignored) {
        }
    }

    private static byte[] readAll(File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        } finally {
            try { in.close(); } catch (Exception ignored) {}
        }
    }

    /* ------------------------------------------------------------ lifecycle */

    public static void schedule(Activity a) {
        activity = a;
        foreground = true;
        loadStore(a);
        if (!scheduled) {
            scheduled = true;
            H.postDelayed(TICK, 1500L);
        } else {
            H.removeCallbacks(TICK);
            H.postDelayed(TICK, 1500L);
        }
        // Offline-first: if an emergency was persisted earlier, block immediately (even with no
        // network) before the fresh online check comes back.
        if (stored != null) {
            if (currentVersionCode(a) >= stored.code) {
                clearStore(a);
            } else {
                pendingForced = stored;
                forceOffline = true;
                if (!forceDialogShowing) showForceDialog(a, stored, true);
            }
        }
        H.postDelayed(new Runnable() {
            public void run() {
                Activity act = activity;
                if (act != null && foreground && !act.isFinishing()) check(act, false);
            }
        }, 250L);
    }

    public static void stop(Activity a) {
        if (activity == a) {
            activity = null;
            foreground = false;
            forceDialogShowing = false;
            forceDialogOffline = false;
            dialogShowing = false;
            optionalDialog = null;
            forceDialog = null;
        }
    }

    public static void onResume(Activity a) {
        activity = a;
        foreground = true;
        loadStore(a);
        boolean installing = false;
        if (pendingFile != null && pendingFile.exists() && canInstall(a)) {
            File f = pendingFile;
            pendingFile = null;
            installApk(a, f);
            installing = true;
        }
        if (stored != null && currentVersionCode(a) >= stored.code) {
            clearStore(a);
            pendingForced = null;
            dismissForceDialog();
        }
        if (pendingForced == null && stored != null && currentVersionCode(a) < stored.code) {
            pendingForced = stored;
        }
        if (pendingForced != null && currentVersionCode(a) < pendingForced.code) {
            forceOffline = true;
            if (!installing && !forceDialogShowing) showForceDialog(a, pendingForced, true);
        }
        if (pendingForced != null || forceDialogShowing || stored != null || installing) {
            check(a, false);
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

    public static boolean isForceBlocking() {
        return forceDialogShowing || pendingForced != null;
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

    private static int apkVersionCode(Activity a, File apk) {
        try {
            PackageInfo pi = a.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (pi == null) return -1;
            if (Build.VERSION.SDK_INT >= 28) return (int) pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Exception e) {
            return -1;
        }
    }

    private static void toast(Activity a, String msg) {
        try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }

    private static boolean is404(Exception e) {
        return e != null && e.getMessage() != null && e.getMessage().contains("404");
    }

    private static String cacheBust(String url, int code) {
        if (url == null) return null;
        return url + (url.indexOf('?') >= 0 ? "&" : "?") + "v=" + code;
    }

    /* ------------------------------------------------------------ check */

    private static void check(final Activity a, final boolean manual) {
        if (a == null || a.isFinishing()) return;
        final String eurl = MainActivity.BASE + "data/emergency.json?t=" + System.currentTimeMillis();
        Net.getFresh(eurl, new Net.Cb() {
            public void done(String body, Exception error) {
                if (a.isFinishing()) return;
                int cur = currentVersionCode(a);
                if (body != null) {
                    boolean active = false;
                    boolean ok = false;
                    try {
                        JSONObject o = new JSONObject(body);
                        ok = true;
                        active = o.optBoolean("active", true);
                        if (active) {
                            int ec = o.optInt("versionCode", 0);
                            int emin = o.optInt("minVersionCode", 0);
                            int target = Math.max(ec, emin);
                            if (target > 0 && cur < target) {
                                String name = o.optString("versionName", String.valueOf(target));
                                String reason = o.optString("reason", o.optString("notes", "服务器发布了紧急更新，请立即更新。"));
                                String apk = o.optString("apk", "apk/gpbxb-math.apk");
                                String url = o.optString("url", MainActivity.BASE + apk);
                                Forced f = new Forced(target, name, reason, url, o.optString("sha256", ""));
                                pendingForced = f;
                                saveStore(a, f);
                                presentForce(a, f, false);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        ok = false;
                    }
                    if (ok) {
                        // Emergency satisfied / inactive: lift the persisted block.
                        clearStore(a);
                        pendingForced = null;
                        dismissForceDialog();
                    } else {
                        keepOrOffline(a);
                        return;
                    }
                } else if (is404(error)) {
                    // Server removed emergency.json -> emergency is over.
                    clearStore(a);
                    pendingForced = null;
                    dismissForceDialog();
                } else {
                    // Network error: keep blocking from the persisted file if we have one.
                    keepOrOffline(a);
                    return;
                }
                if (pendingForced != null && cur < pendingForced.code) return;
                checkVersion(a, manual);
            }
        });
    }

    private static void keepOrOffline(Activity a) {
        loadStore(a);
        int cur = currentVersionCode(a);
        Forced f = pendingForced != null ? pendingForced : stored;
        if (f == null || cur >= f.code) {
            if (stored != null && cur >= stored.code) clearStore(a);
            pendingForced = null;
            dismissForceDialog();
            return;
        }
        pendingForced = f;
        forceOffline = true;
        presentForce(a, f, true);
    }

    private static void presentForce(Activity a, Forced f, boolean offline) {
        if (forceDialogShowing) {
            if (forceDialogOffline == offline) return;
            dismissForceDialog();
        }
        forceOffline = offline;
        showForceDialog(a, f, offline);
    }

    private static void dismissForceDialog() {
        forceDialogShowing = false;
        forceDialogOffline = false;
        dialogShowing = false;
        AlertDialog d = forceDialog;
        forceDialog = null;
        if (d != null) {
            try { d.dismiss(); } catch (Exception ignored) {}
        }
    }

    /** Normal (cancelable) release check via data/version.json. */
    private static void checkVersion(final Activity a, final boolean manual) {
        Net.getFresh(MainActivity.BASE + "data/version.json?t=" + System.currentTimeMillis(), new Net.Cb() {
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
                    final String sha = o.optString("sha256", "");
                    int cur = currentVersionCode(a);
                    if (code <= cur) {
                        if (manual) toast(a, "当前已是最新版本（v" + name + "）");
                        return;
                    }
                    // Normal releases are never forced: force only comes from emergency.json.
                    if (!manual && promptedCode == code) return;
                    if (dialogShowing) return;
                    promptedCode = code;
                    showUpdateDialog(a, name, notes, url, sha, code);
                } catch (Exception e) {
                    if (manual) toast(a, "检查更新失败：" + e.getMessage());
                }
            }
        });
    }

    private static void showUpdateDialog(final Activity a, String name, String notes, final String url, final String sha, final int code) {
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle("发现新版本 v" + name);
        b.setMessage(notes.length() == 0 ? "有新的版本可用，是否更新？" : notes);
        b.setPositiveButton("应用内更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                Forced f = new Forced(code, name, "", url, sha);
                startInApp(a, f, false);
            }
        });
        b.setNegativeButton("浏览器更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { openBrowser(a, url, code); }
        });
        final AlertDialog dlg = b.create();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                if (optionalDialog == d) optionalDialog = null;
                dialogShowing = false;
            }
        });
        optionalDialog = dlg;
        dialogShowing = true;
        dlg.show();
    }

    /** Non-cancelable blocking dialog. offline=true -> "版本落后 · 请打开网络更新". */
    private static void showForceDialog(final Activity a, final Forced f, final boolean offline) {
        if (a == null || a.isFinishing()) return;
        if (optionalDialog != null) {
            try { optionalDialog.dismiss(); } catch (Exception ignored) {}
            optionalDialog = null;
        }
        forceDialogShowing = true;
        forceDialogOffline = offline;
        dialogShowing = true;
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        if (offline) {
            b.setTitle("版本落后 · 请打开网络更新");
            b.setMessage("检测到紧急更新，需要更新到 v" + f.name + "，但当前无法联网。\n请打开网络后完成更新，更新前无法继续使用。\n\n" + f.reason);
        } else {
            b.setTitle("紧急更新 · 必须更新才能继续使用");
            b.setMessage(f.reason + "\n\n请更新到 v" + f.name + " 后继续使用。");
        }
        b.setCancelable(false);
        if (offline) {
            b.setPositiveButton("打开网络设置", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    forceDialogShowing = false;
                    forceDialogOffline = false;
                    dialogShowing = false;
                    openNetworkSettings(a);
                    H.postDelayed(new Runnable() {
                        public void run() {
                            if (pendingForced != null && currentVersionCode(a) < pendingForced.code && !forceDialogShowing) {
                                showForceDialog(a, pendingForced, true);
                            }
                        }
                    }, 400L);
                }
            });
            b.setNegativeButton("重试更新", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    forceDialogShowing = false;
                    forceDialogOffline = false;
                    dialogShowing = false;
                    check(a, false);
                    H.postDelayed(new Runnable() {
                        public void run() {
                            if (pendingForced != null && currentVersionCode(a) < pendingForced.code && !forceDialogShowing) {
                                showForceDialog(a, pendingForced, true);
                            }
                        }
                    }, 400L);
                }
            });
        } else {
            b.setPositiveButton("应用内更新", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    forceDialogShowing = false;
                    forceDialogOffline = false;
                    dialogShowing = false;
                    startInApp(a, f, true);
                }
            });
            b.setNegativeButton("浏览器更新", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    forceDialogShowing = false;
                    forceDialogOffline = false;
                    dialogShowing = false;
                    openBrowser(a, f.url, f.code);
                }
            });
        }
        final AlertDialog dlg = b.create();
        forceDialog = dlg;
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnKeyListener(new DialogInterface.OnKeyListener() {
            public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                return keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_SEARCH;
            }
        });
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                if (forceDialog == d) forceDialog = null;
                forceDialogShowing = false;
                forceDialogOffline = false;
                dialogShowing = false;
            }
        });
        try {
            dlg.show();
        } catch (Exception e) {
            forceDialog = null;
            forceDialogShowing = false;
            forceDialogOffline = false;
            dialogShowing = false;
        }
    }

    private static void openNetworkSettings(Activity a) {
        try {
            Intent i = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Settings.ACTION_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
            } catch (Exception ignored) {
                toast(a, "请到系统设置中打开网络");
            }
        }
    }

    private static void openBrowser(Activity a, String url, int code) {
        try {
            String target = cacheBust(url, code);
            try { target = Net.candidates(target)[0]; } catch (Exception ignored) {}
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(target));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            toast(a, "没有可用的浏览器");
            if (pendingForced != null) presentForce(a, pendingForced, forceOffline);
        }
    }

    private static void startInApp(final Activity a, final Forced f, final boolean force) {
        final File dir = new File(a.getFilesDir(), "update");
        if (!dir.exists()) dir.mkdirs();
        final File target = new File(dir, "gpbxb-math.apk");
        try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
        try { File p = new File(dir, target.getName() + ".part"); if (p.exists()) p.delete(); } catch (Exception ignored) {}

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 22), Ui.dp(a, 8), Ui.dp(a, 22), Ui.dp(a, 4));
        final TextView label = Ui.text(a, "正在连接更新源… 0%", 13, Ui.ON_SURFACE_VARIANT, false);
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
                .setTitle(force ? "紧急更新 · 正在下载" : "应用内更新")
                .setView(box)
                .setCancelable(false)
                .show();
        final String url = cacheBust(f.url, f.code);
        Net.downloadFast(url, target, f.sha, new Net.FileCb() {
            public void done(File file, Exception error) {
                try { dlg.dismiss(); } catch (Exception ignored) {}
                if (a.isFinishing()) return;
                if (file == null) {
                    toast(a, "更新下载失败：" + (error == null ? "网络错误" : error.getMessage()));
                    if (force && pendingForced != null) {
                        H.postDelayed(new Runnable() {
                            public void run() {
                                if (pendingForced != null && !forceDialogShowing) check(a, false);
                            }
                        }, 200L);
                    }
                    return;
                }
                int vc = apkVersionCode(a, file);
                if (vc > 0 && vc != f.code) {
                    toast(a, "下载到的安装包版本不符（v" + vc + "），请重试");
                    try { file.delete(); } catch (Exception ignored) {}
                    if (force && pendingForced != null) {
                        H.postDelayed(new Runnable() {
                            public void run() {
                                if (pendingForced != null && !forceDialogShowing) check(a, false);
                            }
                        }, 200L);
                    }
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
                            if (act != null) {
                                toast(act, "更新未完成：" + (msg == null ? "已取消" : msg));
                                if (pendingForced != null && !forceDialogShowing && currentVersionCode(act) < pendingForced.code) {
                                    showForceDialog(act, pendingForced, false);
                                }
                            }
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
            if (pendingForced != null && !forceDialogShowing) showForceDialog(a, pendingForced, false);
        }
    }
}
