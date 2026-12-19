package com.gpbxbxh.math;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Knowledge list grouped by grade and chapter; tap to read the full notes. */
public class KnowledgeActivity extends Activity {
    private LinearLayout list;
    private TextView status;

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
        bar.addView(Ui.text(this, "知识清单 · 7-9 年级", 18, Ui.ON_SURFACE, true));
        root.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        status = Ui.text(this, "正在加载知识清单…", 13, Ui.ON_SURFACE_VARIANT, false);
        list.addView(status);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        Net.get(MainActivity.BASE + "data/knowledge.json", new Net.Cb() {
            public void done(String body, Exception error) {
                if (body == null) {
                    status.setText("加载失败：" + (error == null ? "网络错误" : error.getMessage()));
                    return;
                }
                try {
                    list.removeAllViews();
                    JSONArray grades = new JSONObject(body).getJSONArray("grades");
                    for (int g = 0; g < grades.length(); g++) {
                        JSONObject grade = grades.getJSONObject(g);
                        final String gradeKey = grade.optString("key", "");
                        TextView head = Ui.text(KnowledgeActivity.this,
                                grade.optString("grade") + " · " + grade.optString("book"),
                                15, Ui.PRIMARY, true);
                        head.setPadding(0, Ui.dp(KnowledgeActivity.this, 14), 0, Ui.dp(KnowledgeActivity.this, 6));
                        list.addView(head);
                        JSONArray chs = grade.getJSONArray("chapters");
                        for (int c = 0; c < chs.length(); c++) {
                            final JSONObject ch = chs.getJSONObject(c);
                            LinearLayout card = Ui.card(KnowledgeActivity.this);
                            card.setPadding(Ui.dp(KnowledgeActivity.this, 14), Ui.dp(KnowledgeActivity.this, 12),
                                    Ui.dp(KnowledgeActivity.this, 14), Ui.dp(KnowledgeActivity.this, 12));
                            card.addView(Ui.text(KnowledgeActivity.this, ch.getString("title"), 14.5f, Ui.ON_SURFACE, true));
                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            lp.bottomMargin = Ui.dp(KnowledgeActivity.this, 8);
                            card.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) {
                                    try {
                                        showChapter(ch, gradeKey);
                                    } catch (Exception ignored) {}
                                }
                            });
                            list.addView(card, lp);
                        }
                    }
                } catch (Exception e) {
                    status.setText("解析失败：" + e.getMessage());
                }
            }
        });
    }

    private void showChapter(final JSONObject ch, final String gradeKey) {
        String title = ch.optString("title", "");
        String content = ch.optString("content", "");
        StringBuilder sb = new StringBuilder(content);
        JSONArray ex = ch.optJSONArray("exercises");
        if (ex != null && ex.length() > 0) {
            sb.append("\n\n【课后练习】");
            for (int i = 0; i < ex.length(); i++) {
                JSONObject e = ex.optJSONObject(i);
                if (e == null) continue;
                sb.append("\n").append(i + 1).append(". ").append(e.optString("q"));
                JSONArray opts = e.optJSONArray("options");
                if (opts != null) {
                    char c = 'A';
                    for (int k = 0; k < opts.length(); k++) {
                        sb.append("\n   ").append(c++).append(". ").append(opts.optString(k));
                    }
                }
                int ans = e.optInt("answer", 0);
                sb.append("\n   答案：").append((char) ('A' + ans));
                String explain = e.optString("explain", "");
                if (explain.length() > 0) sb.append("  解析：").append(explain);
            }
        }
        ScrollView sv = new ScrollView(this);
        TextView tv = Ui.text(this, sb.toString(), 14.5f, Ui.ON_SURFACE, false);
        tv.setLineSpacing(Ui.dp(this, 4), 1f);
        tv.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(sv)
                .setNeutralButton("课本原文", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { openTextbook(gradeKey, title); }
                })
                .setPositiveButton("关闭", null)
                .show();
    }
    private void openTextbook(final String key, final String title) {
        if (key.length() == 0) return;
        Net.get(MainActivity.BASE + "data/bookchapters/" + key + ".json", new Net.Cb() {
            public void done(String body, Exception error) {
                if (body == null) { status.setText("原文加载失败"); return; }
                try {
                    JSONArray chs = new JSONObject(body).getJSONArray("chapters");
                    for (int i = 0; i < chs.length(); i++) {
                        JSONObject c = chs.getJSONObject(i);
                        if (title.equals(c.optString("title"))) {
                            showTextDialog(title + " · 课本原文", c.optString("text"));
                            return;
                        }
                    }
                    status.setText("未找到该章原文");
                } catch (Exception e) { status.setText("原文解析失败：" + e.getMessage()); }
            }
        });
    }
    private void showTextDialog(String title, String text) {
        ScrollView sv = new ScrollView(this);
        TextView tv = Ui.text(this, text, 13.5f, Ui.ON_SURFACE, false);
        tv.setLineSpacing(Ui.dp(this, 2), 1f);
        tv.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        sv.addView(tv);
        new AlertDialog.Builder(this).setTitle(title).setView(sv).setPositiveButton("关闭", null).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Updater.onResume(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Updater.onPause(this);
    }

    @Override
    protected void onDestroy() {
        Updater.stop(this);
        super.onDestroy();
    }
}
