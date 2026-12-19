package com.gpbxbxh.math;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Settings: choose videos / textbooks to download ahead of time. */
public class SettingsActivity extends Activity {
    private static class Item {
        String title;
        String url;
        String kind; // videos / pdfs
        CheckBox box;
        TextView state;
    }

    private final List<Item> items = new ArrayList<Item>();
    private LinearLayout list;
    private TextView status;
    private BroadcastReceiver dlReceiver;
    private boolean dlRegistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (RootGuard.enforce(this)) return;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.SURFACE);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        TextView back = Ui.text(this, "←", 22, Ui.ON_SURFACE, true);
        back.setPadding(0, 0, Ui.dp(this, 14), 0);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        bar.addView(Ui.text(this, "设置 · 离线下载", 18, Ui.ON_SURFACE, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        list.addView(Ui.text(this, "勾选后点击「下载所选」：下载会转入后台继续（退出应用也不中断），完成后有通知。缓存内容可离线使用。", 13, Ui.ON_SURFACE_VARIANT, false));
        list.addView(Ui.spacer(this, 8));
        status = Ui.text(this, "正在加载列表…", 13, Ui.ON_SURFACE_VARIANT, false);
        list.addView(status);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 12));
        TextView dl = Ui.button(this, "下载所选", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        dl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startDownloads(); }
        });
        actions.addView(dl);
        TextView clear = Ui.button(this, "清空已下载", 0xFFFFFFFF, 0xFFEDEDED, Ui.ERROR);
        clear.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 10);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { clearDownloads(); }
        });
        actions.addView(clear, lp);
        TextView update = Ui.button(this, "检查更新", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        update.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Ui.dp(this, 10);
        update.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Updater.checkNow(SettingsActivity.this, true); }
        });
        actions.addView(update, ulp);
        root.addView(actions);

        // 更新调试（假更新）：验证紧急更新窗口 / 通知 / 进度缓存与断点续传 / 安装流程
        LinearLayout debugRow = new LinearLayout(this);
        debugRow.setOrientation(LinearLayout.HORIZONTAL);
        debugRow.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 12));
        TextView fake = Ui.button(this, "假更新调试", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        fake.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        fake.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Updater.debugFakeUpdate(SettingsActivity.this); }
        });
        debugRow.addView(fake);
        TextView exitFake = Ui.button(this, "关假更新", 0xFFFFFFFF, 0xFFEDEDED, Ui.ON_SURFACE_VARIANT);
        exitFake.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.leftMargin = Ui.dp(this, 8);
        exitFake.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Updater.exitDebugFake(SettingsActivity.this); }
        });
        debugRow.addView(exitFake, flp);
        TextView clearCache = Ui.button(this, "清缓存", 0xFFFFFFFF, 0xFFEDEDED, Ui.ERROR);
        clearCache.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 8);
        clearCache.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Updater.clearUpdateCache(SettingsActivity.this); }
        });
        debugRow.addView(clearCache, clp);
        root.addView(debugRow);
        setContentView(root);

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

        loadLists();
    }

    @Override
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
        Updater.stop(this);
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        super.onPause();
        Updater.onPause(this);
    }

    private void loadLists() {
        final int[] pending = {2};
        Net.get(MainActivity.BASE + "data/lessons.json", new Net.Cb() {
            public void done(String body, Exception error) {
                addItems(body, "lessons", "videos", "教学视频");
                if (--pending[0] == 0) refreshStates();
            }
        });
        Net.get(MainActivity.BASE + "data/books.json", new Net.Cb() {
            public void done(String body, Exception error) {
                addItems(body, "books", "pdfs", "电子课本");
                if (--pending[0] == 0) refreshStates();
            }
        });
    }

    private void addItems(String body, String arrayName, String kind, String label) {
        if (body == null) return;
        try {
            JSONArray arr = new JSONObject(body).getJSONArray(arrayName);
            TextView head = Ui.text(this, label, 15, Ui.PRIMARY, true);
            head.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
            list.addView(head);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.title = o.optString("title", "内容");
                it.url = o.optString("url", "");
                it.kind = kind;
                LinearLayout row = Ui.card(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
                it.box = new CheckBox(this);
                row.addView(it.box);
                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = Ui.dp(this, 6);
                col.addView(Ui.text(this, it.title, 14, Ui.ON_SURFACE, true));
                it.state = Ui.text(this, "", 12, Ui.ON_SURFACE_VARIANT, false);
                col.addView(it.state);
                row.addView(col, clp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Ui.dp(this, 8);
                list.addView(row, lp);
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        int i = list.indexOfChild(v);
                        View first = ((ViewGroup) v).getChildAt(0);
                        if (first instanceof CheckBox) ((CheckBox) first).toggle();
                    }
                });
                items.add(it);
            }
        } catch (Exception ignored) {}
    }

    private void refreshStates() {
        int done = 0;
        for (Item it : items) {
            File f = Store.local(this, it.kind, it.url);
            boolean has = Store.has(f);
            if (has) done++;
            it.state.setText(has ? "已下载（" + Math.round(f.length() / 1024) + " KB）" : "未下载");
        }
        status.setText("共 " + items.size() + " 项，已下载 " + done + " 项");
    }

    private void startDownloads() {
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

    private void clearDownloads() {
        for (Item it : items) {
            File f = Store.local(this, it.kind, it.url);
            if (f.exists()) f.delete();
        }
        refreshStates();
        status.setText("已清空下载");
    }
}
