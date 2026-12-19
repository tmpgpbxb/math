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

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

/**
 * Update checker.
 *
 * Two independent server files:
 *   data/version.json    - normal releases. If versionCode > installed, a NORMAL, cancelable
 *                          dialog offers 应用内更新 / 浏览器更新. No forcing here.
 *   data/emergency.json  - ONLY present/active when the server declares an emergency update.
 *                          When active and the installed version is below its target version,
 *                          a non-cancelable "紧急更新" dialog blocks the whole app until the
 *                          user updates (应用内更新 or 浏览器更新) or the server withdraws the
 *                          emergency file. Removing the file (HTTP 404) or "active": false
 *                          lifts the block again.
 *
 * The emergency file is fetched with a cache-busting timestamp at launch, every 60s, on every
 * resume, and right after an install is cancelled / the browser is closed.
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

        Forced(int code, String name, String reason, String url) {
            this.code = code;
            this.name = name;
            this.reason = reason;
            this.url = url;
        }
    }

    /** Non-null while the server's emergency update is active and we are still outdated. */
    private static Forced pendingForced;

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
        // Check right away as well: an emergency update should block as early as possible.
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
            dialogShowing = false;
            optionalDialog = null;
            forceDialog = null;
        }
    }

    public static void onResume(Activity a) {
        activity = a;
        foreground = true;
        boolean installing = false;
        if (pendingFile != null && pendingFile.exists() && canInstall(a)) {
            File f = pendingFile;
            pendingFile = null;
            installApk(a, f);
            installing = true;
        }
        if (!installing && pendingForced != null) {
            if (currentVersionCode(a) >= pendingForced.code) {
                pendingForced = null;
                dismissForceDialog();
            } else if (!forceDialogShowing) {
                showForceDialog(a, pendingForced);
            }
        }
        // Re-read the emergency file whenever something might have changed.
        if (pendingForced != null || forceDialogShowing) {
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

    /** True while a mandatory emergency-update dialog is blocking the UI. */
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

    private static void toast(Activity a, String msg) {
        try { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }

    private static boolean is404(Exception e) {
        return e != null && e.getMessage() != null && e.getMessage().contains("404");
    }

    /** Step 1: emergency file. Step 2: normal version.json (only if not blocked). */
    private static void check(final Activity a, final boolean manual) {
        if (a == null || a.isFinishing()) return;
        final String eurl = MainActivity.BASE + "data/emergency.json?t=" + System.currentTimeMillis();
        Net.get(eurl, new Net.Cb() {
            public void done(String body, Exception error) {
                if (a.isFinishing()) return;
                boolean active = false;
                boolean parsed = false;
                if (body != null) {
                    try {
                        JSONObject o = new JSONObject(body);
                        parsed = true;
                        active = o.optBoolean("active", true);
                        if (active) {
                            int ec = o.optInt("versionCode", 0);
                            int emin = o.optInt("minVersionCode", 0);
                            int target = Math.max(ec, emin);
                            if (target > 0 && currentVersionCode(a) < target) {
                                String name = o.optString("versionName", String.valueOf(target));
                                String reason = o.optString("reason", o.optString("notes", "服务器发布了紧急更新，请立即更新。"));
                                String apk = o.optString("apk", "apk/gpbxb-math.apk");
                                String url = o.optString("url", MainActivity.BASE + apk);
                                pendingForced = new Forced(target, name, reason, url);
                                if (!forceDialogShowing) showForceDialog(a, pendingForced);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        // Malformed file: ignore it, but never lift a block that is already active.
                        parsed = false;
                    }
                }
                boolean revoked = false;
                if (parsed) {
                    revoked = !active || currentVersionCode(a) >= (pendingForced == null ? 0 : pendingForced.code);
                } else if (body == null && is404(error)) {
                    // Server removed emergency.json -> emergency is over.
                    revoked = true;
                }
                if (revoked) {
                    pendingForced = null;
                    dismissForceDialog();
                } else if (pendingForced != null) {
                    if (currentVersionCode(a) >= pendingForced.code) {
                        pendingForced = null;
                        dismissForceDialog();
                    } else if (!forceDialogShowing) {
                        // Network error / malformed response while an emergency is known: stay blocked.
                        showForceDialog(a, pendingForced);
                        return;
                    }
                }
                if (pendingForced != null) return;
                checkVersion(a, manual);
            }
        });
    }

    private static void dismissForceDialog() {
        forceDialogShowing = false;
        dialogShowing = false;
        AlertDialog d = forceDialog;
        forceDialog = null;
        if (d != null) {
            try { d.dismiss(); } catch (Exception ignored) {}
        }
    }

    /** Normal (cancelable) release check via data/version.json. */
    private static void checkVersion(final Activity a, final boolean manual) {
        Net.get(MainActivity.BASE + "data/version.json?t=" + System.currentTimeMillis(), new Net.Cb() {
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
                    // Normal releases are never forced: force only comes from emergency.json.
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
            public void onClick(DialogInterface d, int w) { startInApp(a, url, false); }
        });
        b.setNegativeButton("浏览器更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { openBrowser(a, url); }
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

    /** Non-cancelable blocking dialog, shown only while data/emergency.json is active. */
    private static void showForceDialog(final Activity a, final Forced f) {
        if (a == null || a.isFinishing()) return;
        if (optionalDialog != null) {
            try { optionalDialog.dismiss(); } catch (Exception ignored) {}
            optionalDialog = null;
        }
        forceDialogShowing = true;
        dialogShowing = true;
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle("紧急更新 · 必须更新才能继续使用");
        String msg = f.reason + "\n\n请更新到 v" + f.name + " 后继续使用。";
        b.setMessage(msg);
        b.setCancelable(false);
        b.setPositiveButton("应用内更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                forceDialogShowing = false;
                dialogShowing = false;
                startInApp(a, f.url, true);
            }
        });
        b.setNegativeButton("浏览器更新", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                forceDialogShowing = false;
                dialogShowing = false;
                openBrowser(a, f.url);
            }
        });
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
                dialogShowing = false;
            }
        });
        try {
            dlg.show();
        } catch (Exception e) {
            forceDialog = null;
            forceDialogShowing = false;
            dialogShowing = false;
        }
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
            if (pendingForced != null) showForceDialog(a, pendingForced);
        }
    }

    private static void startInApp(final Activity a, final String url, final boolean force) {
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
                .setTitle(force ? "紧急更新 · 正在下载" : "应用内更新")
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
                    if (force && pendingForced != null) showForceDialog(a, pendingForced);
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
                                // If the emergency update is still active, block again.
                                if (pendingForced != null && !forceDialogShowing && currentVersionCode(act) < pendingForced.code) {
                                    showForceDialog(act, pendingForced);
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
            if (pendingForced != null && !forceDialogShowing) showForceDialog(a, pendingForced);
        }
    }
}
