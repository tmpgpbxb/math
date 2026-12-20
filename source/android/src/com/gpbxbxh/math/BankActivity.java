package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/** 10,000+ question bank: difficulty filter, topic filter, jump-to-question, fill/choice scoring. */
public class BankActivity extends Activity {
    private final List<JSONObject> all = new ArrayList<JSONObject>();
    private final List<JSONObject> list = new ArrayList<JSONObject>();
    private final List<String> topics = new ArrayList<String>();
    private LinearLayout chipsDiff, chipsTopic, qBox;
    private TextView statusTxt, countTxt;
    private EditText jumpEdit;
    private Integer difficulty = null;
    private String topic = null;
    private int idx = 0;
    private boolean answered = false;
    private int correct = 0;
    private int answeredCount = 0;
    private final Random rnd = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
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
        bar.addView(Ui.text(this, "题库 · 500万题", 18, Ui.ON_SURFACE, true));
        View sp = new View(this);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        countTxt = Ui.text(this, "", 12, Ui.ON_SURFACE_VARIANT, false);
        bar.addView(countTxt);
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 28));

        TextView helpBanner = Ui.text(this, "做题格式 & 给分说明：分数写 3/4，多解写 2,-3 或 2或-3，根号写 √3…（点此查看细化分类与示例图）", 13, Ui.ON_SURFACE, false);
        helpBanner.setLineSpacing(Ui.dp(this, 2), 1.05f);
        helpBanner.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 16, this));
        helpBanner.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        helpBanner.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { FormatHelp.show(BankActivity.this); }
        });
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 8);
        hlp.bottomMargin = Ui.dp(this, 10);
        content.addView(helpBanner, hlp);

        TextView variantBanner = Ui.text(this, "同类型题 · 500 万（10,500 精选 + 4,989,500 模板生成，可换题/对答案/看解析）→", 13, Ui.ON_PRIMARY_CONTAINER, true);
        variantBanner.setLineSpacing(Ui.dp(this, 2), 1.05f);
        variantBanner.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 16, this));
        variantBanner.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        variantBanner.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(BankActivity.this, VariantActivity.class)); }
        });
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = Ui.dp(this, 2);
        vlp.bottomMargin = Ui.dp(this, 8);
        content.addView(variantBanner, vlp);

        content.addView(Ui.text(this, "难度", 13, Ui.ON_SURFACE_VARIANT, true));
        HorizontalScrollView dsc = new HorizontalScrollView(this);
        dsc.setHorizontalScrollBarEnabled(false);
        chipsDiff = new LinearLayout(this);
        chipsDiff.setOrientation(LinearLayout.HORIZONTAL);
        chipsDiff.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        dsc.addView(chipsDiff);
        content.addView(dsc);

        content.addView(Ui.text(this, "知识点", 13, Ui.ON_SURFACE_VARIANT, true));
        HorizontalScrollView tsc = new HorizontalScrollView(this);
        tsc.setHorizontalScrollBarEnabled(false);
        chipsTopic = new LinearLayout(this);
        chipsTopic.setOrientation(LinearLayout.HORIZONTAL);
        chipsTopic.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        tsc.addView(chipsTopic);
        content.addView(tsc);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        TextView prev = Ui.button(this, "上一题", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        prev.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { go(idx - 1); } });
        nav.addView(prev);
        TextView next = Ui.button(this, "下一题", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        next.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.leftMargin = Ui.dp(this, 8);
        nav.addView(next, nlp);
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { go(idx + 1); } });

        jumpEdit = new EditText(this);
        jumpEdit.setHint("题号");
        jumpEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        jumpEdit.setTextSize(13);
        jumpEdit.setGravity(Gravity.CENTER);
        jumpEdit.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 12, this));
        jumpEdit.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(Ui.dp(this, 62), Ui.dp(this, 40));
        jlp.leftMargin = Ui.dp(this, 8);
        nav.addView(jumpEdit, jlp);
        TextView jump = Ui.button(this, "跳转", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        LinearLayout.LayoutParams jblp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        jblp.leftMargin = Ui.dp(this, 6);
        nav.addView(jump, jblp);
        jump.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    int n = Integer.parseInt(jumpEdit.getText().toString().trim());
                    go(n - 1);
                } catch (Exception e) {
                    toast("请输入 1~" + list.size() + " 的题号");
                }
            }
        });
        content.addView(nav);

        statusTxt = Ui.text(this, "正在加载题库…", 13, Ui.ON_SURFACE_VARIANT, false);
        statusTxt.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        content.addView(statusTxt);

        qBox = new LinearLayout(this);
        qBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(qBox);

        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        load();
        if (FormatHelp.autoShow(this)) {
            qBox.postDelayed(new Runnable() {
                public void run() {
                    if (!isFinishing()) FormatHelp.show(BankActivity.this);
                }
            }, 500L);
        }
    }

    private void toast(String s) { try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {} }

    private void load() {
        statusTxt.setText("正在加载 10,500 精选 + 500 万同类型题库…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final String body = SecureData.load(BankActivity.this, "problems");
                    final ArrayList<JSONObject> qs = new ArrayList<JSONObject>();
                    final LinkedHashSet<String> ts = new LinkedHashSet<String>();
                    JSONArray arr = new JSONObject(body).getJSONArray("questions");
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject q = arr.getJSONObject(i);
                        qs.add(q);
                        String t = q.optString("topic", "");
                        if (t.length() > 0 && !t.equals("综合")) ts.add(t);
                    }
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (isFinishing()) return;
                            all.clear();
                            all.addAll(qs);
                            topics.clear();
                            topics.addAll(ts);
                            buildChips();
                            applyFilter();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (isFinishing()) return;
                            statusTxt.setText("题库加载失败（仅官方发布版可解密）：" + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void buildChips() {
        chipsDiff.removeAllViews();
        final Integer[] ds = {null, 1, 2, 3};
        final String[] names = {"全部难度", "简单", "中等", "进阶"};
        for (int i = 0; i < ds.length; i++) {
            final Integer d = ds[i];
            boolean sel = (difficulty == null && d == null) || (difficulty != null && difficulty.equals(d));
            TextView c = chip(names[i], sel);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { difficulty = d; buildChips(); applyFilter(); }
            });
            chipsDiff.addView(c);
        }
        chipsTopic.removeAllViews();
        TextView allC = chip("全部知识点", topic == null);
        allC.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { topic = null; buildChips(); applyFilter(); }
        });
        chipsTopic.addView(allC);
        for (final String t : topics) {
            TextView c = chip(t, t.equals(topic));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { topic = t; buildChips(); applyFilter(); }
            });
            chipsTopic.addView(c);
        }
    }

    private TextView chip(String s, boolean selected) {
        TextView t = Ui.text(this, s, 13, selected ? Ui.ON_PRIMARY : Ui.ON_SURFACE_VARIANT, selected);
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
        t.setBackgroundDrawable(Ui.round(selected ? Ui.PRIMARY : Ui.SURFACE_CONTAINER, 18, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 8);
        t.setLayoutParams(lp);
        return t;
    }

    private void applyFilter() {
        list.clear();
        for (JSONObject q : all) {
            if (difficulty != null && q.optInt("difficulty", 2) != difficulty) continue;
            if (topic != null && !topic.equals(q.optString("topic", ""))) continue;
            list.add(q);
        }
        idx = 0;
        answered = false;
        correct = 0;
        answeredCount = 0;
        render();
    }

    private void go(int n) {
        if (list.isEmpty()) return;
        if (n < 0) n = 0;
        if (n >= list.size()) n = list.size() - 1;
        idx = n;
        answered = false;
        render();
    }

    private void render() {
        qBox.removeAllViews();
        jumpEdit.setHint("1-" + list.size());
        countTxt.setText("共 " + all.size() + " 题 · 当前筛选 " + list.size() + " 题");
        if (list.isEmpty()) {
            statusTxt.setText("没有符合条件的题目，请切换难度或知识点");
            return;
        }
        JSONObject q = list.get(idx);
        int diff = q.optInt("difficulty", 2);
        String dn = diff == 1 ? "简单" : (diff == 2 ? "中等" : "进阶");
        statusTxt.setText("第 " + (idx + 1) + " / " + list.size() + " 题 · 已答 " + answeredCount + " 题 · 答对 " + correct + " 题");

        LinearLayout card = Ui.card(this);
        LinearLayout tagRow = Ui.row(this);
        TextView tag = Ui.text(this, q.optString("topic", "综合") + " · " + dn, 12, Ui.PRIMARY, true);
        tag.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 12, this));
        tag.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        tagRow.addView(tag);
        card.addView(tagRow);
        TextView stem = Ui.text(this, q.optString("q", ""), 17, Ui.ON_SURFACE, true);
        stem.setLineSpacing(Ui.dp(this, 3), 1.05f);
        stem.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10));
        card.addView(stem);

        final String type = q.optString("type", "choice");
        final TextView feedback = Ui.text(this, "", 13, Ui.ON_SURFACE_VARIANT, false);
        feedback.setLineSpacing(Ui.dp(this, 2), 1.05f);
        feedback.setPadding(0, Ui.dp(this, 10), 0, 0);
        final LinearLayout nextRow = new LinearLayout(this);
        nextRow.setOrientation(LinearLayout.HORIZONTAL);
        nextRow.setPadding(0, Ui.dp(this, 12), 0, 0);

        if ("choice".equals(type)) {
            final JSONArray opts = q.optJSONArray("options");
            final int ans = q.optInt("answer", -1);
            final List<TextView> views = new ArrayList<TextView>();
            for (int i = 0; i < (opts == null ? 0 : opts.length()); i++) {
                final int oi = i;
                TextView o = Ui.text(this, "ABCD".charAt(i) + ". " + opts.optString(i), 15, Ui.ON_SURFACE, false);
                o.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
                o.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, this));
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                olp.topMargin = Ui.dp(this, 8);
                o.setLayoutParams(olp);
                views.add(o);
                o.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (answered) return;
                        answered = true;
                        answeredCount++;
                        boolean ok = oi == ans;
                        if (ok) correct++;
                        for (int k = 0; k < views.size(); k++) {
                            TextView tv = views.get(k);
                            if (k == ans) {
                                tv.setBackgroundDrawable(Ui.roundStroke(Ui.SUCCESS_CONTAINER, Ui.SUCCESS, 14, BankActivity.this));
                                tv.setTextColor(Ui.ON_SURFACE);
                            } else if (k == oi) {
                                tv.setBackgroundDrawable(Ui.roundStroke(Ui.ERROR_CONTAINER, Ui.ERROR, 14, BankActivity.this));
                            } else {
                                tv.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, BankActivity.this));
                            }
                        }
                        feedback.setText((ok ? "回答正确" : "✗ 回答错误") + "　正确答案：" + "ABCD".charAt(ans) + ". " + opts.optString(ans)
                                + "\n" + q.optString("explain", ""));
                        feedback.setTextColor(ok ? Ui.SUCCESS : Ui.ERROR);
                        showNext(nextRow);
                        statusTxt.setText("第 " + (idx + 1) + " / " + list.size() + " 题 · 已答 " + answeredCount + " 题 · 答对 " + correct + " 题");
                    }
                });
                card.addView(o);
            }
        } else {
            EditText input = new EditText(this);
            input.setHint("输入答案关键词（如：3、x=2、2,-3）");
            input.setTextSize(15);
            input.setTextColor(Ui.ON_SURFACE);
            input.setHintTextColor(0xFF8A8F98);
            input.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, this));
            input.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            card.addView(input);
            final EditText fin = input;
            TextView submit = Ui.button(this, "提交答案", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 10);
            card.addView(submit, slp);
            submit.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (answered) return;
                    String in = fin.getText().toString();
                    if (Score.norm(in).isEmpty()) { toast("请输入答案或关键词"); return; }
                    answered = true;
                    answeredCount++;
                    int[] r = Score.fillScore(q, in, 1);
                    boolean ok = r[0] >= 1;
                    if (ok) correct++;
                    feedback.setText((ok ? "回答正确" : "✗ 回答错误") + "　参考答案：" + q.optString("answerText", "")
                            + (r[2] > 1 ? "（关键词命中 " + r[1] + "/" + r[2] + "）" : "")
                            + "\n" + q.optString("explain", ""));
                    feedback.setTextColor(ok ? Ui.SUCCESS : Ui.ERROR);
                    fin.setEnabled(false);
                    submit.setVisibility(View.GONE);
                    showNext(nextRow);
                    statusTxt.setText("第 " + (idx + 1) + " / " + list.size() + " 题 · 已答 " + answeredCount + " 题 · 答对 " + correct + " 题");
                }
            });
            TextView skip = Ui.text(this, "不会，看答案", 13, Ui.PRIMARY, true);
            skip.setPadding(0, Ui.dp(this, 12), 0, 0);
            skip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (answered) return;
                    answered = true;
                    answeredCount++;
                    feedback.setText("参考答案：" + q.optString("answerText", "") + "\n" + q.optString("explain", ""));
                    feedback.setTextColor(Ui.ON_SURFACE_VARIANT);
                    fin.setEnabled(false);
                    showNext(nextRow);
                    statusTxt.setText("第 " + (idx + 1) + " / " + list.size() + " 题 · 已答 " + answeredCount + " 题 · 答对 " + correct + " 题");
                }
            });
            card.addView(skip);
        }
        card.addView(feedback);
        card.addView(nextRow);
        qBox.addView(card);
    }

    private void showNext(LinearLayout row) {
        row.removeAllViews();
        TextView next = Ui.button(this, idx + 1 >= list.size() ? "下一题（已是最后一题）" : "下一题", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { go(idx + 1); }
        });
        row.addView(next);
        TextView rand = Ui.button(this, "随机跳题", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        row.addView(rand, lp);
        rand.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (list.size() <= 1) return;
                int n = idx;
                while (n == idx) n = rnd.nextInt(list.size());
                go(n);
            }
        });
    }

    @Override
    protected void onResume() { super.onResume(); if (RootGuard.enforce(this)) return; Updater.onResume(this); }

    @Override
    protected void onPause() { super.onPause(); Updater.onPause(this); }

    @Override
    protected void onDestroy() { Updater.stop(this); super.onDestroy(); }
}
