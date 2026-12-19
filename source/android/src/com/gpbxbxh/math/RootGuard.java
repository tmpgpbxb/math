package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

/**
 * Root guard (v3.2): if the device is rooted, the whole app is blocked ("强制禁止").
 *
 * Checks: su binaries in common paths, Magisk / SuperSU / KingRoot artifacts, root manager
 * packages, build tags (test-keys), system superuser apps, `which su`. The result is cached for
 * 4 seconds so onResume re-checks reasonably often. When rooted, a non-dismissable blocking
 * screen is installed instead of the activity content; SecureData also refuses to decrypt.
 */
final class RootGuard {
    private static final String[] SU_PATHS = {
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su",
            "/data/local/bin/su", "/data/local/xbin/su", "/system/sd/xbin/su",
            "/system/bin/failsafe/su", "/data/local/su", "/system/xbin/daemonsu",
            "/system/xbin/sugote", "/system/xbin/sugote-mksh", "/system/xbin/ku.sud",
            "/system/bin/.ext/.su", "/system/bin/daemonsu", "/su/bin/su",
            "/magisk/.core/bin/su", "/data/adb/magisk", "/data/adb/modules",
            "/sbin/.magisk", "/cache/.disable_magisk", "/data/adb/magisk.db",
            "/data/adb/magisk_simple", "/init.magisk.rc", "/system/etc/init/magisk.rc",
            "/system/app/Superuser.apk", "/system/app/SuperSU", "/system/app/SuperSU.apk",
            "/system/app/Kinguser.apk", "/data/local/tmp/su"
    };

    private static final String[] ROOT_PACKAGES = {
            "com.topjohnwu.magisk", "com.noshufou.android.su", "com.noshufou.android.su.elite",
            "com.koushikdutta.superuser", "eu.chainfire.supersu", "com.kingroot.kinguser",
            "com.kingo.root", "com.qihoo.root", "com.zachspong.temprootremovejb",
            "com.ramdroid.appquarantine", "com.thirdparty.superuser", "com.yellowes.su",
            "com.devadvance.rootcloak", "com.devadvance.rootcloakplus", "com.formyhm.hideroot",
            "me.phh.superuser", "com.kingroot.kinguser", "com.superuser", "com.root"
    };

    private static Boolean cached = null;
    private static long checkedAt = 0L;
    private static boolean blocked = false;
    private static boolean hookBlocked = false;

    private RootGuard() {}

    static boolean isBlocked() {
        return blocked;
    }

    /** True when a debugger / Frida / hooking framework is detected by the native guard. */
    static boolean isHooked(Context c) {
        try { return NativeGuard.isHooked(); } catch (Throwable t) { return false; }
    }

    /** True when the device looks rooted; cached for 4 seconds. */
    static boolean isRooted(Context c) {
        long now = System.currentTimeMillis();
        if (cached != null && now - checkedAt < 4000L) return cached;
        boolean r = false;
        try {
            for (String p : SU_PATHS) {
                if (new File(p).exists()) { r = true; break; }
            }
            if (!r) {
                PackageManager pm = c.getPackageManager();
                for (String pkg : ROOT_PACKAGES) {
                    try {
                        pm.getPackageInfo(pkg, 0);
                        r = true;
                        break;
                    } catch (Exception ignored) {}
                }
            }
            if (!r && Build.TAGS != null && Build.TAGS.contains("test-keys")) r = true;
            if (!r) {
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{"which", "su"});
                    BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;
                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.endsWith("/su") || line.equals("su")) { r = true; break; }
                    }
                    try { br.close(); } catch (Exception ignored) {}
                    try { p.destroy(); } catch (Exception ignored) {}
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        cached = r;
        checkedAt = now;
        return r;
    }

    /**
     * Call at the start of onCreate / onResume. If rooted, replaces the content with a blocking
     * screen and returns true (caller must return immediately).
     */
    static boolean enforce(Activity a) {
        if (a == null || a.isFinishing()) return false;
        boolean hooked = isHooked(a);
        if (!isRooted(a) && !hooked) {
            blocked = false;
            hookBlocked = false;
            return false;
        }
        blocked = true;
        hookBlocked = hooked && !isRooted(a);
        try { a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); } catch (Exception ignored) {}
        if (a.findViewById(android.R.id.content) != null && a.getWindow().getDecorView().findViewWithTag("gpbxb_root_block") != null) {
            return true;
        }
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Ui.SURFACE);
        root.setPadding(Ui.dp(a, 32), Ui.dp(a, 32), Ui.dp(a, 32), Ui.dp(a, 32));
        root.setTag("gpbxb_root_block");

        LinearLayout iconWrap = new LinearLayout(a);
        iconWrap.setGravity(Gravity.CENTER);
        iconWrap.setBackgroundDrawable(Ui.round(Ui.ERROR_CONTAINER, 40, a));
        iconWrap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 80), Ui.dp(a, 80)));
        iconWrap.addView(Ui.icon(a, R.drawable.ic_lock, Ui.ERROR, 36));
        root.addView(iconWrap);

        TextView logo = Ui.text(a, "狗屁数学", 16, Ui.ON_SURFACE_VARIANT, true);
        logo.setPadding(0, Ui.dp(a, 18), 0, 0);
        root.addView(logo);
        TextView title = Ui.text(a, hookBlocked ? "检测到调试/注入环境" : "检测到已 Root 设备", 24, Ui.ON_SURFACE, true);
        title.setPadding(0, Ui.dp(a, 8), 0, 0);
        root.addView(title);
        TextView msg = Ui.text(a, hookBlocked
                        ? "检测到调试器、Frida 或其他注入/钩子环境。\n为了保障题库与考试安全，本应用在此环境下无法使用。"
                        : "为了保障题库与考试安全，本应用在 Root 设备上无法使用。\n请恢复未 Root 的系统后再打开。",
                14, Ui.ON_SURFACE_VARIANT, false);
        msg.setGravity(Gravity.CENTER);
        msg.setLineSpacing(Ui.dp(a, 3), 1.1f);
        msg.setPadding(Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 24));
        root.addView(msg);
        TextView exit = Ui.button(a, "退出应用", Ui.ERROR, Ui.ERROR, Ui.ON_ERROR);
        exit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { a.finishAffinity(); } catch (Exception ignored) {}
                try { System.exit(0); } catch (Exception ignored) {}
            }
        });
        root.addView(exit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView hint = Ui.text(a, "未 Root 的系统可正常使用；本限制仅用于防止题库/考试被绕过。", 12, Ui.ON_SURFACE_VARIANT, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(a, 18), 0, 0);
        root.addView(hint);

        a.setContentView(root);
        return true;
    }
}
