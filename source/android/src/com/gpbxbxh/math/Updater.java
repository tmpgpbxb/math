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
import java.security.MessageDigest;

/**
 * Update checker (v2.2).
 *
 * Design goals after the v2.0/v2.1 bug reports:
 *  - Exactly ONE emergency window: it is built once as a custom dialog and UPDATED IN PLACE
 *    when the state switches between "online" and "offline" (never dismissed+recreated).
 *  - ONE download at a time; an already-downloaded APK is reused when its SHA-256 matches the
 *    server's sha256 (no repeated downloads, no dependence on PackageManager archive parsing).
 *  - Install flow: after granting "install unknown apps" the pending APK is installed right
 *    away (plus a delayed retry); the offline page is only shown when the emergency request
 *    really fails, never while installing / downloading / granting permission.
 *  - Emergency target is persisted; offline launch still blocks via "版本落后 · 请打开网络更新".
 */
public final class Updater {
    private static final long INTERVAL = 5_000L;
    private static final String ACTION_INSTALL_RESULT = "com.gpbxbxh.math.INSTALL_RESULT";
    private static final Handler H = new Handler(Looper.getMainLooper());

    private static Activity activity;
    private static boolean foreground = false;
    private static boolean scheduled = false;
    private static int promptedCode = -1;

    // dialogs: optional (normal release) and force (emergency) — never more than one each
    private static AlertDialog optionalDialog;
    private static AlertDialog forceDialog;
    private static LinearLayout forceBox;
    private static TextView forceTitle, forceMsg, forcePos, forceNeg;
    private static boolean forceDialogOffline = false;
    private static boolean forceDialogShowing = false;

    // download / install state
    private static boolean downloading = false;
    private static boolean installing = false;
    private static boolean waitingPermission = false;
    private static File pendingFile;
    private static BroadcastReceiver receiver;

    // check ordering: only the latest started check may apply its result
    private static int checkSeq = 0;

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

    private static Forced pendingForced;
    private static Forced stored;
    private static boolean storeLoaded = false;

    private static final Runnable TICK = new Runnable() {
        public void run() {
            Activity a = activity;
            if (a != null && foreground && !a.isFinishing()) {
                if (!downloading && !installing) check(a, false);
            }
            H.postDelayed(this, INTERVAL);
        }
    };

    private Updater() {}

    /* ------------------------------------------------------------ persisted emergency */

    private static File storeFile(Activity a) {
        return new File(a.getFilesDir(), "emergency_pending.json");
    }

    private static void loadStore(Activity a) {
        if (storeLoaded) return;
        storeLoaded = true;
        try {
            File f = storeFile(a);
            if (!f.exists()) return;
            JSONObject o = new JSONObject(new String(readAll(f), "UTF-8"));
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

    private static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            try {
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            } finally {
                try { in.close(); } catch (Exception ignored) {}
            }
            byte[] h = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /* ------------------------------------------------------------ dialog helpers */

    private static boolean forceShowing() {
        return forceDialog != null && forceDialog.isShowing();
    }

    private static void dismissOptionalDialog() {
        AlertDialog d = optionalDialog;
        optionalDialog = null;
        if (d != null) {
            try { d.dismiss(); } catch (Exception ignored) {}
        }
    }

    private static void dismissForceDialog() {
        AlertDialog d = forceDialog;
        forceDialog = null;
        forceBox = null;
        forceTitle = null;
        forceMsg = null;
        forcePos = null;
        forceNeg = null;
        forceDialogShowing = false;
        forceDialogOffline = false;
        if (d != null) {
            try { d.dismiss(); } catch (Exception ignored) {}
        }
    }

    /* ------------------------------------------------------------ lifecycle */

    public static void schedule(Activity a) {
        activity = a;
        foreground = true;
        loadStore(a);
        if (!scheduled) {
            scheduled = true;
            H.postDelayed(TICK, INTERVAL);
        } else {
            H.removeCallbacks(TICK);
            H.postDelayed(TICK, INTERVAL);
        }
        boolean hasPendingApk = pendingFile != null && pendingFile.exists();
        if (!hasPendingApk && stored != null) {
            if (currentVersionCode(a) >= stored.code) {
                clearStore(a);
            } else {
                pendingForced = stored;
                presentForce(a, stored, true);
            }
        }
        H.postDelayed(new Runnable() {
            public void run() {
                Activity act = activity;
                if (act != null && foreground && !act.isFinishing() && !downloading && !installing) check(act, false);
            }
        }, 250L);
    }

    public static void stop(Activity a) {
        if (activity == a) {
            activity = null;
            foreground = false;
            optionalDialog = null;
            forceDialog = null;
            forceBox = null;
            forceTitle = null;
            forceMsg = null;
            forcePos = null;
            forceNeg = null;
            forceDialogShowing = false;
            forceDialogOffline = false;
        }
    }

    public static void onResume(Activity a) {
        activity = a;
        foreground = true;
        loadStore(a);

        // Returning from "allow unknown apps" / installer: finish the pending install first.
        if (pendingFile != null && pendingFile.exists()) {
            installing = false;
            if (canInstall(a)) {
                File f = pendingFile;
                pendingFile = null;
                waitingPermission = false;
                installing = true;
                installApk(a, f);
                return;
            }
            waitingPermission = true;
            if (stored != null && currentVersionCode(a) < stored.code) pendingForced = stored;
            if (pendingForced != null && currentVersionCode(a) < pendingForced.code) {
                presentForce(a, pendingForced, false);
            }
            // Permission may take a moment to propagate: retry shortly.
            H.postDelayed(new Runnable() {
                public void run() {
                    Activity act = activity;
                    if (act != null && !act.isFinishing() && pendingFile != null && pendingFile.exists()
                            && !installing && canInstall(act)) {
                        File f = pendingFile;
                        pendingFile = null;
                        waitingPermission = false;
                        installing = true;
                        installApk(act, f);
                    }
                }
            }, 450L);
            return;
        }

        // Back in the app: if the system installer / confirm screen is gone, clear the flag so
        // the update flow can never get stuck without a dialog.
        if (installing) installing = false;

        if (stored != null && currentVersionCode(a) >= stored.code) {
            clearStore(a);
            pendingForced = null;
            dismissForceDialog();
        }
        if (pendingForced == null && stored != null && currentVersionCode(a) < stored.code) {
            pendingForced = stored;
        }
        if (downloading || installing) return;
        if (pendingForced != null || stored != null || forceShowing() || optionalDialog != null) {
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
        return forceShowing() || pendingForced != null;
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

    private static String cacheBust(String url, int code) {
        if (url == null) return null;
        return url + (url.indexOf('?') >= 0 ? "&" : "?") + "v=" + code;
    }

    private static void checkLater(final Activity a, long delay) {
        H.postDelayed(new Runnable() {
            public void run() {
                if (a != null && !a.isFinishing() && !downloading && !installing) check(a, false);
            }
        }, delay);
    }

    /* ------------------------------------------------------------ check */

    private static void check(final Activity a, final boolean manual) {
        if (a == null || a.isFinishing()) return;
        final int seq = ++checkSeq;
        final String eurl = MainActivity.BASE + "data/emergency.json?t=" + System.currentTimeMillis();
        Net.getFresh(eurl, new Net.Cb() {
            public void done(String body, Exception error) {
                if (a.isFinishing() || seq != checkSeq) return;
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
                                if (!downloading && !installing) presentForce(a, f, false);
                                return;
                            }
                        }
                    } catch (Exception e) {
                        ok = false;
                    }
                    if (ok) {
                        clearStore(a);
                        pendingForced = null;
                        dismissForceDialog();
                    } else {
                        keepOrOffline(a);
                        return;
                    }
                } else if (is404(error)) {
                    clearStore(a);
                    pendingForced = null;
                    dismissForceDialog();
                } else {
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
        if (downloading || installing) return;
        if (waitingPermission || (pendingFile != null && pendingFile.exists())) {
            presentForce(a, f, false);
        } else {
            presentForce(a, f, true);
        }
    }

    /** Update the single force dialog in place (or create it once). Never stacks dialogs. */
    private static void presentForce(Activity a, Forced f, boolean offline) {
        if (a == null || a.isFinishing()) return;
        if (forceShowing()) {
            updateForceDialog(f, offline);
            return;
        }
        dismissOptionalDialog();
        showForceDialog(a, f, offline);
    }

    private static void updateForceDialog(Forced f, boolean offline) {
        if (forceDialog == null || forceTitle == null || forceMsg == null || forcePos == null || forceNeg == null) return;
        forceDialogOffline = offline;
        forceTitle.setText(offline ? "版本落后 · 请打开网络更新" : "紧急更新 · 必须更新才能继续使用");
        forceMsg.setText(offline
                ? "检测到紧急更新，需要更新到 v" + f.name + "，但当前无法联网。\n请打开网络后完成更新，更新前无法继续使用。\n\n" + f.reason
                : f.reason + "\n\n请更新到 v" + f.name + " 后继续使用。");
        forcePos.setText(offline ? "打开网络设置" : "应用内更新");
        forceNeg.setText(offline ? "重试更新" : "浏览器更新");
    }

    private static void showForceDialog(final Activity a, final Forced f, final boolean offline) {
        if (a == null || a.isFinishing()) return;
        forceDialogOffline = offline;
        forceBox = new LinearLayout(a);
        forceBox.setOrientation(LinearLayout.VERTICAL);
        forceBox.setPadding(Ui.dp(a, 24), Ui.dp(a, 22), Ui.dp(a, 24), Ui.dp(a, 8));
        forceTitle = Ui.text(a, "", 19, Ui.ON_SURFACE, true);
        forceBox.addView(forceTitle);
        forceMsg = Ui.text(a, "", 14, Ui.ON_SURFACE_VARIANT, false);
        forceMsg.setLineSpacing(Ui.dp(a, 2), 1.06f);
        forceMsg.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 10));
        forceBox.addView(forceMsg);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, Ui.dp(a, 8), 0, 0);
        forceNeg = Ui.button(a, "浏览器更新", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        forceNeg.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, a));
        row.addView(forceNeg);
        forcePos = Ui.button(a, "应用内更新", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(a, 10);
        row.addView(forcePos, plp);
        forceBox.addView(row);

        forcePos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Forced cur = pendingForced;
                if (cur == null) return;
                if (forceDialogOffline) {
                    // Keep the single window; open network settings; on return the check updates it.
                    openNetworkSettings(a);
                } else {
                    dismissForceDialog();
                    startInApp(a, cur, true);
                }
            }
        });
        forceNeg.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Forced cur = pendingForced;
                if (cur == null) return;
                if (forceDialogOffline) {
                    // Keep the single window; re-check and update it in place.
                    check(a, false);
                } else {
                    dismissForceDialog();
                    openBrowser(a, cur.url, cur.code);
                }
            }
        });

        AlertDialog dlg = new AlertDialog.Builder(a).setView(forceBox).setCancelable(false).create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.setOnKeyListener(new DialogInterface.OnKeyListener() {
            public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                return keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_SEARCH;
            }
        });
        forceDialog = dlg;
        forceDialogShowing = true;
        try {
            dlg.show();
        } catch (Exception e) {
            forceDialog = null;
            forceDialogShowing = false;
        }
        updateForceDialog(f, offline);
    }

    /** Normal (cancelable) release check via data/version.json. */
    private static void checkVersion(final Activity a, final boolean manual) {
        if (a == null || a.isFinishing()) return;
        final int seq = checkSeq;
        Net.getFresh(MainActivity.BASE + "data/version.json?t=" + System.currentTimeMillis(), new Net.Cb() {
            public void done(String body, Exception error) {
                if (a.isFinishing() || seq != checkSeq) return;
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
                    if (pendingForced != null || forceShowing()) return;
                    if (!manual && promptedCode == code) return;
                    if (optionalDialog != null && optionalDialog.isShowing()) return;
                    promptedCode = code;
                    showUpdateDialog(a, name, notes, url, sha, code);
                } catch (Exception e) {
                    if (manual) toast(a, "检查更新失败：" + e.getMessage());
                }
            }
        });
    }

    private static void showUpdateDialog(final Activity a, final String name, final String notes,
                                         final String url, final String sha, final int code) {
        if (forceShowing() || (optionalDialog != null && optionalDialog.isShowing())) return;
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
            public void onDismiss(DialogInterface d) { if (optionalDialog == d) optionalDialog = null; }
        });
        optionalDialog = dlg;
        try { dlg.show(); } catch (Exception e) { optionalDialog = null; }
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
        }
    }

    /* ------------------------------------------------------------ download + install */

    private static File apkTarget(Activity a) {
        File dir = new File(a.getFilesDir(), "update");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "gpbxb-math.apk");
    }

    /** True when the file is the exact APK the server wants (sha256 match), or version matches. */
    private static boolean reusable(Activity a, File file, Forced f) {
        if (file == null || !file.exists() || file.length() == 0) return false;
        if (f.sha != null && f.sha.length() == 64) {
            return f.sha.equalsIgnoreCase(sha256(file));
        }
        try {
            PackageInfo pi = a.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), 0);
            if (pi != null) {
                int vc = Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
                return vc == f.code;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private static void startInApp(final Activity a, final Forced f, final boolean force) {
        if (a == null || a.isFinishing() || downloading || installing) return;
        final File target = apkTarget(a);

        // Reuse an already downloaded valid APK — never download it again.
        if (reusable(a, pendingFile, f)) {
            beginInstall(a, pendingFile);
            return;
        }
        if (reusable(a, target, f)) {
            beginInstall(a, target);
            return;
        }

        if (optionalDialog != null && optionalDialog.isShowing()) {
            try { optionalDialog.dismiss(); } catch (Exception ignored) {}
            optionalDialog = null;
        }
        try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
        try { File p = new File(target.getParentFile(), target.getName() + ".part"); if (p.exists()) p.delete(); } catch (Exception ignored) {}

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

        final AlertDialog progress = new AlertDialog.Builder(a)
                .setTitle(force ? "紧急更新 · 正在下载" : "应用内更新")
                .setView(box)
                .setCancelable(false)
                .show();
        downloading = true;
        final String url = cacheBust(f.url, f.code);
        Net.downloadFast(url, target, f.sha, new Net.FileCb() {
            public void done(File file, Exception error) {
                downloading = false;
                try { progress.dismiss(); } catch (Exception ignored) {}
                if (a.isFinishing()) return;
                if (file == null) {
                    toast(a, "更新下载失败：" + (error == null ? "网络错误" : error.getMessage()));
                    if (force && pendingForced != null) checkLater(a, 200);
                    return;
                }
                // sha was already checked by downloadFast; do a final confirmation.
                if (f.sha != null && f.sha.length() == 64 && !f.sha.equalsIgnoreCase(sha256(file))) {
                    toast(a, "安装包校验失败，请重试");
                    try { file.delete(); } catch (Exception ignored) {}
                    if (force && pendingForced != null) checkLater(a, 200);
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
        if (apk == null || !apk.exists()) {
            toast(a, "安装包不存在，请重试");
            return;
        }
        if (!canInstall(a)) {
            pendingFile = apk;
            waitingPermission = true;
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
        waitingPermission = false;
        installing = true;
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
                            boolean started = false;
                            if (confirm != null) {
                                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                try { context.startActivity(confirm); started = true; } catch (Exception ignored) {}
                                if (!started && act != null) {
                                    try { act.startActivity(confirm); started = true; } catch (Exception ignored) {}
                                }
                            }
                            if (!started) {
                                installing = false;
                                if (act != null) {
                                    toast(act, "无法打开安装确认，请重试");
                                    if (pendingForced != null && !forceShowing()) presentForce(act, pendingForced, false);
                                }
                            } else {
                                // Watchdog: if the confirm screen never shows and we stay in the app,
                                // release the "installing" flag and show the update window again.
                                H.postDelayed(new Runnable() {
                                    public void run() {
                                        Activity cur = activity;
                                        if (installing && cur != null && foreground && !cur.isFinishing() && !forceShowing()) {
                                            installing = false;
                                            if (pendingForced != null) presentForce(cur, pendingForced, false);
                                        }
                                    }
                                }, 4000L);
                            }
                        } else if (status == PackageInstaller.STATUS_SUCCESS) {
                            installing = false;
                            waitingPermission = false;
                            pendingFile = null;
                            if (act != null) toast(act, "更新完成");
                        } else {
                            installing = false;
                            waitingPermission = false;
                            pendingFile = null;
                            String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                            if (act != null) {
                                toast(act, "更新未完成：" + (msg == null ? "已取消" : msg));
                                if (pendingForced != null && !forceShowing()) {
                                    presentForce(act, pendingForced, false);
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
            installing = false;
            waitingPermission = false;
            toast(a, "启动安装失败：" + e.getMessage());
            if (pendingForced != null) presentForce(a, pendingForced, false);
        }
    }
}
