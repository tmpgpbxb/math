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

import java.util.HashMap;
import java.util.Map;

/** Textbook exercise pages (OCR) + teacher-edition answers, grouped by book. */
public class ExercisesActivity extends Activity {
    private LinearLayout list;
    private TextView status;
    private JSONObject exData;
    private JSONObject ansData;
    private int pending = 2;
    private String secureError;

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
        bar.addView(Ui.text(this, "课后习题 · 参考答案", 18, Ui.ON_SURFACE, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        status = Ui.text(this, "正在加载课本习题与教师用书答案…", 13, Ui.ON_SURFACE_VARIANT, false);
        list.addView(status);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        // 试题资源已加密，仅官方发布版（release）可解密；不再从网络明文加载。
        try {
            exData = new JSONObject(SecureData.load(this, "exercises"));
            ansData = new JSONObject(SecureData.load(this, "answers"));
            pending = 0;
        } catch (Exception e) {
            pending = 1;
            secureError = e.getMessage();
        }
        render();
    }

    private void render() {
        list.removeAllViews();
        list.addView(Ui.text(this, "习题原文与参考答案来自课本/教师用书扫描图，已由 AI 视觉逐页重新识别与校对；公式与图形题仍建议对照 PDF 原文。",
                12, Ui.ON_SURFACE_VARIANT, false));
        list.addView(Ui.spacer(this, 6));
        Map<String, JSONObject> answers = new HashMap<String, JSONObject>();
        if (ansData != null) {
            JSONArray ab = ansData.optJSONArray("books");
            if (ab != null) {
                for (int i = 0; i < ab.length(); i++) {
                    JSONObject b = ab.optJSONObject(i);
                    if (b != null) answers.put(b.optString("key"), b);
                }
            }
        }
        if (exData == null) {
            status.setText("试题资源已加密，仅官方发布版（release）可解密。" + (secureError == null ? "" : "（" + secureError + "）"));
            list.addView(status);
            return;
        }
        try {
            JSONArray books = exData.getJSONArray("books");
            for (int b = 0; b < books.length(); b++) {
                final JSONObject book = books.getJSONObject(b);
                final String key = book.optString("key");
                final JSONArray ex = book.optJSONArray("exercises");
                TextView head = Ui.text(ExercisesActivity.this,
                        "北师大版 " + book.optString("title") + "（" + (ex == null ? 0 : ex.length()) + " 处习题）",
                        15, Ui.PRIMARY, true);
                head.setPadding(0, Ui.dp(ExercisesActivity.this, 14), 0, Ui.dp(ExercisesActivity.this, 6));
                list.addView(head);

                JSONObject ansBook = answers.get(key);
                final Map<String, String> bySection = new HashMap<String, String>();
                final Map<Integer, String> byPage = new HashMap<Integer, String>();
                if (ansBook != null && ansBook.optJSONArray("sections") != null) {
                    JSONArray secs = ansBook.getJSONArray("sections");
                    for (int i = 0; i < secs.length(); i++) {
                        JSONObject s = secs.getJSONObject(i);
                        String label = s.optString("section");
                        String text = s.optString("text");
                        if (bySection.get(label) == null) bySection.put(label, text);
                        if (!s.isNull("studentPage")) {
                            int sp = s.optInt("studentPage", -1);
                            if (sp >= 0 && byPage.get(sp) == null) byPage.put(sp, text);
                        }
                    }
                }

                if (ex != null) {
                    for (int i = 0; i < ex.length(); i++) {
                        final JSONObject item = ex.getJSONObject(i);
                        final int page = item.optInt("page");
                        final String section = item.optString("section", "");
                        String ans = section.length() > 0 ? bySection.get(section) : null;
                        if (ans == null) ans = byPage.get(page);
                        final String answer = ans;
                        LinearLayout card = Ui.card(ExercisesActivity.this);
                        card.setPadding(Ui.dp(ExercisesActivity.this, 14), Ui.dp(ExercisesActivity.this, 10),
                                Ui.dp(ExercisesActivity.this, 14), Ui.dp(ExercisesActivity.this, 10));
                        String label = "第 " + page + " 页";
                        if (section.length() > 0) label += " · " + section;
                        if (answer != null) label += " · 有答案";
                        card.addView(Ui.text(ExercisesActivity.this, label, 14, Ui.ON_SURFACE, true));
                        String preview = item.optString("text", "").replace("\n", " ");
                        if (preview.length() > 60) preview = preview.substring(0, 60) + "…";
                        card.addView(Ui.text(ExercisesActivity.this, preview, 12, Ui.ON_SURFACE_VARIANT, false));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = Ui.dp(ExercisesActivity.this, 8);
                        card.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                showText("第 " + page + " 页" + (section.length() > 0 ? " · " + section : ""),
                                        item.optString("text", ""), answer);
                            }
                        });
                        list.addView(card, lp);
                    }
                }

                // teacher-book answer sections
                if (ansBook != null && ansBook.optJSONArray("sections") != null) {
                    JSONArray secs = ansBook.getJSONArray("sections");
                    TextView ahead = Ui.text(ExercisesActivity.this, "教师用书 · 参考答案（" + secs.length() + " 处）",
                            14, Ui.SUCCESS, true);
                    ahead.setPadding(0, Ui.dp(ExercisesActivity.this, 10), 0, Ui.dp(ExercisesActivity.this, 4));
                    list.addView(ahead);
                    for (int i = 0; i < secs.length(); i++) {
                        final JSONObject s = secs.getJSONObject(i);
                        final String label = s.optString("section");
                        LinearLayout card = Ui.card(ExercisesActivity.this);
                        card.setPadding(Ui.dp(ExercisesActivity.this, 14), Ui.dp(ExercisesActivity.this, 8),
                                Ui.dp(ExercisesActivity.this, 14), Ui.dp(ExercisesActivity.this, 8));
                        card.addView(Ui.text(ExercisesActivity.this,
                                label + " 参考答案 · 教师用书第 " + s.optInt("teacherPage") + " 页",
                                13.5f, Ui.ON_SURFACE, true));
                        String preview = s.optString("text", "");
                        if (preview.length() > 50) preview = preview.substring(0, 50) + "…";
                        card.addView(Ui.text(ExercisesActivity.this, preview, 12, Ui.ON_SURFACE_VARIANT, false));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = Ui.dp(ExercisesActivity.this, 6);
                        card.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                showText(label + " · 参考答案（教师用书）", s.optString("text", ""), null);
                            }
                        });
                        list.addView(card, lp);
                    }
                }
            }
        } catch (Exception e) {
            list.addView(Ui.text(this, "解析失败：" + e.getMessage(), 13, Ui.ERROR, false));
        }
    }

    private void showText(String title, String text, String answer) {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        TextView tv = Ui.text(this, text, 14, Ui.ON_SURFACE, false);
        tv.setLineSpacing(Ui.dp(this, 3), 1f);
        box.addView(tv);
        if (answer != null && answer.length() > 0) {
            TextView ah = Ui.text(this, "【参考答案 · 教师用书】", 13.5f, Ui.SUCCESS, true);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Ui.dp(this, 14);
            box.addView(ah, alp);
            TextView atv = Ui.text(this, answer, 13.5f, Ui.ON_SURFACE, false);
            atv.setLineSpacing(Ui.dp(this, 3), 1f);
            box.addView(atv);
        }
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("关闭", null)
                .show();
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
