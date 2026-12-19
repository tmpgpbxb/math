# -*- coding: utf-8 -*-
"""Android: background download service integration, notification permission, version bump."""
import io

SRC = r"C:\goupibxb\mathapp\android\src\com\gpbxbxh\math"
MAN = r"C:\goupibxb\mathapp\android\AndroidManifest.xml"


def rd(name):
    return io.open(SRC + "\\" + name, encoding="utf-8").read()


def wr(name, s):
    io.open(SRC + "\\" + name, "w", encoding="utf-8", newline="\n").write(s)


# ---------------- SettingsActivity ----------------
s = rd("SettingsActivity.java")
if "DownloadService" not in s:
    s = s.replace("import android.app.Activity;\nimport android.os.Bundle;",
                  "import android.app.Activity;\nimport android.content.BroadcastReceiver;\nimport android.content.Context;\nimport android.content.Intent;\nimport android.content.IntentFilter;\nimport android.os.Build;\nimport android.os.Bundle;")
    s = s.replace("    private LinearLayout list;\n    private TextView status;",
                  "    private LinearLayout list;\n    private TextView status;\n    private BroadcastReceiver dlReceiver;\n    private boolean dlRegistered = false;")
    s = s.replace('''        list.addView(Ui.text(this, "勾选后点击「下载所选」，下载过的内容可离线使用。", 13, Ui.ON_SURFACE_VARIANT, false));''',
                  '''        list.addView(Ui.text(this, "勾选后点击「下载所选」：下载会转入后台继续（退出应用也不中断），完成后有通知。缓存内容可离线使用。", 13, Ui.ON_SURFACE_VARIANT, false));''')
    # register receiver after setContentView(root);
    s = s.replace("        setContentView(root);\n\n        loadLists();",
                  """        setContentView(root);

        dlReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadService.ACTION_STATE.equals(action)) {
                    int pct = intent.getIntExtra("percent", 0);
                    String title = intent.getStringExtra("title");
                    int fin = intent.getIntExtra("finished", 0);
                    int tot = intent.getIntExtra("total", 0);
                    if (pct < 0) {
                        status.setText("某项下载失败，正在尝试下一个…");
                    } else {
                        status.setText("后台下载中：" + title + " " + pct + "%（" + (fin + 1) + "/" + Math.max(tot, fin + 1) + "）· 可退出应用");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    refreshStates();
                    status.setText("后台下载完成，缓存已保存；可退出应用");
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(DownloadService.ACTION_STATE);
        f.addAction(DownloadService.ACTION_DONE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(dlReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(dlReceiver, f);
        dlRegistered = true;

        loadLists();""")
    # onResume: show live service status
    s = s.replace('''    @Override
    protected void onResume() {
        super.onResume();
        Updater.onResume(this);
    }''', '''    @Override
    protected void onResume() {
        super.onResume();
        Updater.onResume(this);
        if (DownloadService.active) {
            status.setText("后台下载中：" + DownloadService.currentTitle + " " + Math.max(0, DownloadService.percent) + "% · 可退出应用");
        }
    }

    @Override
    protected void onDestroy() {
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        super.onDestroy();
    }''')
    # startDownloads: replace thread loop with foreground service
    old_start = s[s.index("    private void startDownloads() {"):s.index("    private void clearDownloads() {")]
    new_start = '''    private void startDownloads() {
        final List<Item> todo = new ArrayList<Item>();
        for (Item it : items) {
            if (it.box.isChecked() && !Store.has(Store.local(this, it.kind, it.url))) todo.add(it);
        }
        if (todo.isEmpty()) {
            status.setText("没有需要下载的项目（勾选未下载的内容）");
            return;
        }
        String[] urls = new String[todo.size()];
        String[] kinds = new String[todo.size()];
        String[] titles = new String[todo.size()];
        for (int i = 0; i < todo.size(); i++) {
            urls[i] = todo.get(i).url;
            kinds[i] = todo.get(i).kind;
            titles[i] = todo.get(i).title;
            todo.get(i).state.setText("排队后台下载…");
        }
        DownloadService.start(this, urls, kinds, titles);
        status.setText("已转入后台下载（" + todo.size() + " 项）——可退出应用，完成后通知；再次进入本页可查看状态");
        Toast.makeText(this, "已开始后台下载，可退出应用", Toast.LENGTH_SHORT).show();
    }

'''
    s = s.replace(old_start, new_start, 1)
    s = s.replace("import android.widget.TextView;", "import android.widget.TextView;\nimport android.widget.Toast;", 1)
    wr("SettingsActivity.java", s)
    print("SettingsActivity patched")
else:
    print("SettingsActivity already patched")

# ---------------- VideoActivity ----------------
s = rd("VideoActivity.java")
if "DownloadService" not in s:
    s = s.replace("import android.app.Activity;\nimport android.content.Intent;",
                  "import android.app.Activity;\nimport android.content.BroadcastReceiver;\nimport android.content.Context;\nimport android.content.Intent;\nimport android.content.IntentFilter;")
    s = s.replace("    private int speedIndex = 0;",
                  "    private int speedIndex = 0;\n    private BroadcastReceiver dlReceiver;\n    private boolean dlRegistered = false;\n    private String dlRel = null;")
    old_dl = '''        status.setText("正在下载并缓存视频…");
        sizeLabel.setText("0%");
        Net.download(url, target, new Net.FileCb() {
            public void done(File file, Exception error) {
                if (file == null) {
                    progressBar.setVisibility(View.GONE);
                    status.setText("下载失败：" + (error == null ? "网络错误" : error.getMessage()) + "，可点右上角用浏览器打开");
                    sizeLabel.setText("");
                    return;
                }
                sizeLabel.setText("已缓存 " + mb(file.length()));
                startPlay(file);
            }
        }, new Net.PctCb() {
            public void onProgress(int percent, long done, long total) {
                progressBar.setProgress(percent);
                String size = total > 0 ? mb(done) + " / " + mb(total) : mb(done);
                status.setText("正在下载并缓存视频… " + percent + "%");
                sizeLabel.setText(size);
            }
        });
    }'''
    new_dl = '''        final String rel = url.startsWith(MainActivity.BASE) ? url.substring(MainActivity.BASE.length()) : url;
        dlRel = rel;
        registerDlReceiver(target);
        if (DownloadService.isDownloading(rel)) {
            progressBar.setProgress(Math.max(0, DownloadService.percent));
            status.setText("正在后台下载并缓存视频… " + Math.max(0, DownloadService.percent) + "%（可退出应用）");
            sizeLabel.setText(DownloadService.totalBytes > 0
                    ? mb(DownloadService.doneBytes) + " / " + mb(DownloadService.totalBytes)
                    : mb(DownloadService.doneBytes));
        } else {
            status.setText("已转入后台下载并缓存视频（可退出应用，完成后自动播放）…");
            DownloadService.start(this, new String[]{rel}, new String[]{"videos"}, new String[]{title == null ? "教学视频" : title});
        }
    }

    private void registerDlReceiver(final File target) {
        if (dlRegistered) return;
        dlReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadService.ACTION_STATE.equals(action)) {
                    if (dlRel != null && dlRel.equals(intent.getStringExtra("url"))) {
                        int pct = intent.getIntExtra("percent", 0);
                        progressBar.setProgress(Math.max(0, pct));
                        long done = intent.getLongExtra("doneBytes", 0);
                        long tot = intent.getLongExtra("totalBytes", 0);
                        sizeLabel.setText(tot > 0 ? mb(done) + " / " + mb(tot) : (done > 0 ? mb(done) : "0%"));
                        status.setText(pct < 0 ? "下载失败，正在切换下载源…" : "正在后台下载并缓存视频… " + pct + "%（可退出应用）");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    if (Store.has(target)) {
                        progressBar.setVisibility(View.GONE);
                        sizeLabel.setText("已缓存 " + mb(target.length()));
                        status.setText("缓存完成，开始播放");
                        startPlay(target);
                    } else {
                        status.setText("下载未完成，可稍后重试，或点右上角用浏览器打开");
                    }
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(DownloadService.ACTION_STATE);
        f.addAction(DownloadService.ACTION_DONE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(dlReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(dlReceiver, f);
        dlRegistered = true;
    }'''
    assert old_dl in s, "VideoActivity dl anchor missing"
    s = s.replace(old_dl, new_dl, 1)
    s = s.replace('''    @Override
    protected void onDestroy() {
        ui.removeCallbacks(ticker);
        if (videoView != null) videoView.stopPlayback();
        super.onDestroy();''', '''    @Override
    protected void onDestroy() {
        ui.removeCallbacks(ticker);
        if (videoView != null) videoView.stopPlayback();
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        super.onDestroy();''')
    wr("VideoActivity.java", s)
    print("VideoActivity patched")
else:
    print("VideoActivity already patched")

# ---------------- PdfActivity ----------------
s = rd("PdfActivity.java")
if "DownloadService" not in s:
    s = s.replace("import android.app.Activity;\nimport android.content.Context;",
                  "import android.app.Activity;\nimport android.content.BroadcastReceiver;\nimport android.content.Context;\nimport android.content.Intent;\nimport android.content.IntentFilter;\nimport android.os.Build;")
    s = s.replace("public class PdfActivity extends Activity {",
                  "public class PdfActivity extends Activity {\n    private BroadcastReceiver dlReceiver;\n    private boolean dlRegistered = false;\n    private String dlRel = null;")
    old_dl = '''        status.setText("正在下载课本（仅首次，之后离线可用）…");
        downloadBox.setVisibility(View.VISIBLE);
        sizeLabel.setText("0%");
        Net.download(url, target, new Net.FileCb() {
            public void done(File file, Exception error) {
                downloadBox.setVisibility(View.GONE);
                if (file == null) {
                    status.setText("下载失败：" + (error == null ? "网络错误" : error.getMessage()));
                    return;
                }
                openPdf(file);
            }
        }, new Net.PctCb() {
            public void onProgress(int percent, long done, long total) {
                progressBar.setProgress(percent);
                String size = total > 0 ? String.format("%.1f / %.1f MB", done / 1048576.0, total / 1048576.0)
                        : String.format("%.1f MB", done / 1048576.0);
                sizeLabel.setText(percent + "%  " + size);
                status.setText("正在下载课本… " + percent + "%");
            }
        });
    }'''
    new_dl = '''        final String rel = url.startsWith(MainActivity.BASE) ? url.substring(MainActivity.BASE.length()) : url;
        dlRel = rel;
        registerDlReceiver(target);
        downloadBox.setVisibility(View.VISIBLE);
        if (DownloadService.isDownloading(rel)) {
            progressBar.setProgress(Math.max(0, DownloadService.percent));
            sizeLabel.setText(Math.max(0, DownloadService.percent) + "%");
            status.setText("正在后台下载课本… " + Math.max(0, DownloadService.percent) + "%（可退出应用）");
        } else {
            sizeLabel.setText("0%");
            status.setText("已转入后台下载课本（仅首次，之后离线可用；可退出应用）…");
            DownloadService.start(this, new String[]{rel}, new String[]{"pdfs"}, new String[]{bookName});
        }
    }

    private void registerDlReceiver(final File target) {
        if (dlRegistered) return;
        dlReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadService.ACTION_STATE.equals(action)) {
                    if (dlRel != null && dlRel.equals(intent.getStringExtra("url"))) {
                        int pct = intent.getIntExtra("percent", 0);
                        progressBar.setProgress(Math.max(0, pct));
                        long done = intent.getLongExtra("doneBytes", 0);
                        long tot = intent.getLongExtra("totalBytes", 0);
                        String size = tot > 0 ? String.format("%.1f / %.1f MB", done / 1048576.0, tot / 1048576.0)
                                : String.format("%.1f MB", done / 1048576.0);
                        sizeLabel.setText(Math.max(0, pct) + "%  " + size);
                        status.setText(pct < 0 ? "下载失败，正在切换下载源…" : "正在后台下载课本… " + pct + "%（可退出应用）");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    if (Store.has(target)) {
                        downloadBox.setVisibility(View.GONE);
                        openPdf(target);
                    } else {
                        downloadBox.setVisibility(View.GONE);
                        status.setText("下载未完成，可稍后重试");
                    }
                }
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(DownloadService.ACTION_STATE);
        f.addAction(DownloadService.ACTION_DONE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(dlReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(dlReceiver, f);
        dlRegistered = true;
    }'''
    assert old_dl in s, "PdfActivity dl anchor missing"
    s = s.replace(old_dl, new_dl, 1)
    # unregister in onDestroy if exists
    if "protected void onDestroy()" in s:
        idx = s.index("protected void onDestroy()")
        brace = s.index("{", idx)
        s = s[:brace+1] + '''
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }''' + s[brace+1:]
    else:
        s = s.rstrip()
        assert s.endswith("}")
        s = s[:-1] + '''
    @Override
    protected void onDestroy() {
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        super.onDestroy();
    }
}
'''
    wr("PdfActivity.java", s)
    print("PdfActivity patched")
else:
    print("PdfActivity already patched")

# ---------------- MainActivity: POST_NOTIFICATIONS request ----------------
s = rd("MainActivity.java")
if "POST_NOTIFICATIONS" not in s:
    s = s.replace("        setContentView(root);\n        showTab(0);\n        Updater.schedule(this);",
                  """        setContentView(root);
        showTab(0);
        Updater.schedule(this);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            try {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 9001);
            } catch (Exception ignored) {}
        }""")
    wr("MainActivity.java", s)
    print("MainActivity patched")
else:
    print("MainActivity already patched")

# ---------------- Updater: browser opens mirror first ----------------
s = rd("Updater.java")
if "Net.candidates" not in s:
    s = s.replace('''    private static void openBrowser(Activity a, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));''', '''    private static void openBrowser(Activity a, String url) {
        try {
            String target = url;
            try { target = Net.candidates(url)[0]; } catch (Exception ignored) {}
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(target));''')
    wr("Updater.java", s)
    print("Updater patched")
else:
    print("Updater already patched")

# ---------------- Manifest ----------------
s = io.open(MAN, encoding="utf-8").read()
if "DownloadService" not in s:
    s = s.replace('    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />',
                  '''    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />''')
    s = s.replace('''        <activity
            android:name=".MainActivity"''', '''        <service
            android:name=".DownloadService"
            android:exported="false"
            android:foregroundServiceType="dataSync" />

        <activity
            android:name=".MainActivity"''')
    s = s.replace('android:versionCode="3"', 'android:versionCode="4"').replace('android:versionName="1.2"', 'android:versionName="1.3"')
    io.open(MAN, "w", encoding="utf-8", newline="\n").write(s)
    print("Manifest patched")
else:
    print("Manifest already patched")
