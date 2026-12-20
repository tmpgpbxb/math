package com.gpbxbxh.math;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 考试模拟：31 省 × 3 难度 × 12 套 = 1116 套卷。
 * 只给题目；作答后按答案关键词给分（支持输入关键词或语音说出关键词）。
 */
public class ExamActivity extends Activity {
    private static final int REQ_MIC = 9201;

    private LinearLayout root;
    private JSONArray examProvinces, examLevels, examPapers;
    private final Map<Integer, JSONObject> bank = new HashMap<Integer, JSONObject>();
    private final List<JSONObject> papersOfProvince = new ArrayList<JSONObject>();
    private String provinceKey = "beijing";
    private String levelKey = "easy";

    // running state
    private JSONObject paper;
    private final List<JSONObject> qs = new ArrayList<JSONObject>();
    private final List<Integer> pts = new ArrayList<Integer>();
    private int[] scores;
    private boolean[] done;
    private int cur = 0;
    private int totalScore = 0;
    private int remaining = 0;
    private boolean running = false;
    private boolean finished = false;
    // answers[cur]: choice letter or fill text; shown only after 交卷
    private String[] answers;
    // whether this exam's progress is saved (chosen at the start dialog)
    private boolean saveMode = true;
    private TextView timerTxt;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!running) return;
            remaining--;
            if (remaining <= 0) {
                remaining = 0;
                updateTimer();
                finishExam(true);
                return;
            }
            updateTimer();
            timer.postDelayed(this, 1000);
        }
    };

    // current question input / speech
    private EditText currentEdit;
    private SpeechRecognizer speech;
    private boolean listening = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        if (RootGuard.enforce(this)) return;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.SURFACE);
        setContentView(root);
        try {
            initSpeech();
        } catch (Exception ignored) {}
        loadData();
    }

    private void toast(String s) { try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {} }

    private void loadData() {
        root.removeAllViews();
        root.addView(bar("考试模拟", new Runnable() { public void run() { finish(); } }));
        TextView loading = Ui.text(this, "正在加载 500 万题库与 1116 套试卷…", 14, Ui.ON_SURFACE_VARIANT, false);
        loading.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 16));
        root.addView(loading);
        new Thread(new Runnable() {
            public void run() {
                try {
                    final String bankBody = SecureData.load(ExamActivity.this, "problems");
                    final String examBody = SecureData.load(ExamActivity.this, "exams");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (isFinishing()) return;
                            try {
                                bank.clear();
                                JSONArray arr = new JSONObject(bankBody).getJSONArray("questions");
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject q = arr.getJSONObject(i);
                                    bank.put(q.optInt("id", 0), q);
                                }
                                JSONObject ex = new JSONObject(examBody);
                                examProvinces = ex.optJSONArray("provinces");
                                examLevels = ex.optJSONArray("levels");
                                examPapers = ex.optJSONArray("papers");
                                showPicker();
                            } catch (Exception e) {
                                showLoadError(e);
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (!isFinishing()) showLoadError(e);
                        }
                    });
                }
            }
        }).start();
    }

    private void showLoadError(Exception e) {
        root.removeAllViews();
        root.addView(bar("考试模拟", new Runnable() { public void run() { finish(); } }));
        TextView t = Ui.text(this, "加载失败（仅官方发布版可解密）：" + e.getMessage(), 14, Ui.ON_SURFACE_VARIANT, false);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 16));
        root.addView(t);
    }

    private LinearLayout bar(String title, final Runnable backAction) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        TextView back = Ui.text(this, "←", 22, Ui.ON_SURFACE, true);
        back.setPadding(0, 0, Ui.dp(this, 14), 0);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (backAction != null) backAction.run(); else finish();
            }
        });
        b.addView(back);
        b.addView(Ui.text(this, title, 18, Ui.ON_SURFACE, true));
        return b;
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

    /* ------------------------------------------------------------ progress save */

    private File progressFile() { return new File(getFilesDir(), "exam_progress.json"); }

    private static byte[] readAllBytes(File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toByteArray();
        } finally { try { in.close(); } catch (Exception ignored) {} }
    }

    private JSONObject readProgress() {
        try {
            File f = progressFile();
            if (!f.exists()) return null;
            return new JSONObject(new String(readAllBytes(f), "UTF-8"));
        } catch (Exception e) { return null; }
    }

    private void clearProgress() {
        try { File f = progressFile(); if (f.exists()) f.delete(); } catch (Exception ignored) {}
    }

    /** Persist the running exam so it can be resumed after leaving the app. */
    private void saveProgress() {
        if (!running || !saveMode || paper == null || answers == null || qs.isEmpty()) return;
        try {
            JSONObject o = new JSONObject();
            o.put("paperTitle", paper.optString("title", ""));
            JSONArray a = new JSONArray();
            for (String x : answers) a.put(x == null ? "" : x);
            o.put("answers", a);
            JSONArray d = new JSONArray();
            for (boolean b : done) d.put(b);
            o.put("done", d);
            JSONArray sc = new JSONArray();
            for (int v : scores) sc.put(v);
            o.put("scores", sc);
            o.put("cur", cur);
            o.put("remaining", remaining);
            o.put("savedAt", System.currentTimeMillis());
            File f = progressFile();
            File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
            FileOutputStream os = new FileOutputStream(tmp);
            os.write(o.toString().getBytes("UTF-8"));
            os.close();
            if (f.exists()) f.delete();
            tmp.renameTo(f);
        } catch (Exception ignored) {}
    }

    /* ------------------------------------------------------------ picker */
    private void showPicker() {
        running = false;
        finished = false;
        stopTimer();
        root.removeAllViews();
        root.addView(bar("考试模拟", new Runnable() { public void run() { finish(); } }));

        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 28));

        TextView intro = Ui.text(this, "31 省 × 3 难度 × 12 套 = 1116 套模拟卷（题目来自 10,500 精选库；同类型题另见题库「同类型题 · 500 万」）。难度按各省备考难度系数与「基础 / 提高 / 压轴」分层组卷（系数为备考参考，非官方数据）。\n只给题目，交卷后统一显示答案与解析；开考时可选择保存或不保存进度，保存后退出也能继续作答。", 13, Ui.ON_SURFACE_VARIANT, false);
        intro.setLineSpacing(Ui.dp(this, 2), 1.05f);
        c.addView(intro);
        TextView helpLink = Ui.text(this, "查看做题格式 & 给分说明（分数 / 多解 / 分类讨论 / 语音）→", 13, Ui.PRIMARY, true);
        helpLink.setPadding(0, Ui.dp(this, 8), 0, 0);
        helpLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { FormatHelp.show(ExamActivity.this); }
        });
        c.addView(helpLink);

        // 续做上次考试（只有选择“保存进度”的考试才会留下记录）
        final JSONObject savedProg = readProgress();
        if (savedProg != null) {
            LinearLayout rc = Ui.card(this);
            rc.setBackgroundDrawable(Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 16, this));
            rc.addView(Ui.text(this, "继续上次考试", 14, Ui.ON_PRIMARY_CONTAINER, true));
            int ansCount = 0;
            JSONArray dArr = savedProg.optJSONArray("done");
            if (dArr != null) for (int i = 0; i < dArr.length(); i++) if (dArr.optBoolean(i, false)) ansCount++;
            int rem = savedProg.optInt("remaining", 0);
            TextView info = Ui.text(this, savedProg.optString("paperTitle", "模拟卷") + " · 已答 " + ansCount + " 题 · 剩余 "
                    + String.format("%02d:%02d", rem / 60, rem % 60), 12, Ui.ON_PRIMARY_CONTAINER, false);
            info.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
            rc.addView(info);
            LinearLayout rb = new LinearLayout(this);
            rb.setOrientation(LinearLayout.HORIZONTAL);
            TextView goOn = Ui.button(this, "继续作答", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
            goOn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String title = savedProg.optString("paperTitle", "");
                    JSONObject found = null;
                    for (int i = 0; examPapers != null && i < examPapers.length(); i++) {
                        JSONObject p = examPapers.optJSONObject(i);
                        if (p != null && title.equals(p.optString("title", ""))) { found = p; break; }
                    }
                    if (found == null) {
                        clearProgress();
                        toast("找不到上次的试卷（题库已更新），已清除进度");
                        showPicker();
                        return;
                    }
                    resumeSaved(found, savedProg);
                }
            });
            rb.addView(goOn);
            TextView drop = Ui.button(this, "放弃进度", 0xFFFFFFFF, 0xFFEDEDED, Ui.ON_SURFACE_VARIANT);
            drop.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.leftMargin = Ui.dp(this, 8);
            drop.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { clearProgress(); showPicker(); }
            });
            rb.addView(drop, dlp);
            rc.addView(rb);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Ui.dp(this, 12);
            c.addView(rc, rlp);
        }

        c.addView(Ui.spacer(this, 12));
        c.addView(Ui.text(this, "选择省份", 13, Ui.ON_SURFACE_VARIANT, true));
        HorizontalScrollView psc = new HorizontalScrollView(this);
        psc.setHorizontalScrollBarEnabled(false);
        final LinearLayout pchips = new LinearLayout(this);
        pchips.setOrientation(LinearLayout.HORIZONTAL);
        pchips.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        psc.addView(pchips);
        c.addView(psc);

        c.addView(Ui.text(this, "选择难度", 13, Ui.ON_SURFACE_VARIANT, true));
        HorizontalScrollView lsc = new HorizontalScrollView(this);
        lsc.setHorizontalScrollBarEnabled(false);
        final LinearLayout lchips = new LinearLayout(this);
        lchips.setOrientation(LinearLayout.HORIZONTAL);
        lchips.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        lsc.addView(lchips);
        c.addView(lsc);

        final LinearLayout paperList = new LinearLayout(this);
        paperList.setOrientation(LinearLayout.VERTICAL);
        c.addView(paperList);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = new Runnable() {
            public void run() {
                pchips.removeAllViews();
                for (int i = 0; examProvinces != null && i < examProvinces.length(); i++) {
                    final JSONObject p = examProvinces.optJSONObject(i);
                    if (p == null) continue;
                    final String k = p.optString("key");
                    TextView t = chip(p.optString("name") + "  " + p.optDouble("factor", 1.0), k.equals(provinceKey));
                    t.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { provinceKey = k; rebuild[0].run(); }
                    });
                    pchips.addView(t);
                }
                lchips.removeAllViews();
                for (int i = 0; examLevels != null && i < examLevels.length(); i++) {
                    final JSONObject l = examLevels.optJSONObject(i);
                    if (l == null) continue;
                    final String k = l.optString("key");
                    TextView t = chip(l.optString("name"), k.equals(levelKey));
                    t.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { levelKey = k; rebuild[0].run(); }
                    });
                    lchips.addView(t);
                }
                paperList.removeAllViews();
                String pname = provinceKey, factor = "";
                for (int i = 0; examProvinces != null && i < examProvinces.length(); i++) {
                    JSONObject p = examProvinces.optJSONObject(i);
                    if (p != null && provinceKey.equals(p.optString("key"))) {
                        pname = p.optString("name");
                        factor = "难度系数 " + p.optDouble("factor", 1.0);
                    }
                }
                for (int i = 0; examPapers != null && i < examPapers.length(); i++) {
                    final JSONObject p = examPapers.optJSONObject(i);
                    if (p == null || !provinceKey.equals(p.optString("province")) || !levelKey.equals(p.optString("level"))) continue;
                    LinearLayout card = Ui.card(ExamActivity.this);
                    LinearLayout row = Ui.row(ExamActivity.this);
                    LinearLayout col = new LinearLayout(ExamActivity.this);
                    col.setOrientation(LinearLayout.VERTICAL);
                    col.addView(Ui.text(ExamActivity.this, p.optString("title", "模拟卷"), 16, Ui.ON_SURFACE, true));
                    col.addView(Ui.text(ExamActivity.this, "20 题 · 满分 " + p.optInt("total", 100) + " 分 · 建议 " + p.optInt("minutes", 90) + " 分钟 · " + factor, 12, Ui.ON_SURFACE_VARIANT, false));
                    row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    TextView go = Ui.button(ExamActivity.this, "开始", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
                    row.addView(go);
                    card.addView(row);
                    go.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { startPaper(p); }
                    });
                    card.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { startPaper(p); }
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = Ui.dp(ExamActivity.this, 10);
                    paperList.addView(card, lp);
                }
            }
        };
        rebuild[0].run();
        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    /* ------------------------------------------------------------ exam */
    private void startPaper(JSONObject p) {
        startPaper(p, false);
    }

    private void startPaper(final JSONObject p, boolean skipDialog) {
        if (!skipDialog) {
            new AlertDialog.Builder(this)
                    .setTitle("保存考试进度？")
                    .setMessage("开启后：作答过程会自动保存，退出/切后台后可在选卷页「继续上次考试」接着做；\n关闭后：本场考试不保存进度，退出即作废。")
                    .setPositiveButton("保存进度", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { beginRun(p, true); }
                    })
                    .setNegativeButton("不保存", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { beginRun(p, false); }
                    })
                    .setNeutralButton("取消", null)
                    .show();
            return;
        }
        beginRun(p, true);
    }

    private void preparePaper(JSONObject p) {
        paper = p;
        qs.clear();
        pts.clear();
        totalScore = 0;
        cur = 0;
        JSONArray arr = p.optJSONArray("questions");
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject it = arr.optJSONObject(i);
            if (it == null) continue;
            JSONObject q = bank.get(it.optInt("qid", 0));
            if (q == null) continue;
            qs.add(q);
            pts.add(it.optInt("points", 5));
        }
        scores = new int[qs.size()];
        done = new boolean[qs.size()];
        answers = new String[qs.size()];
        remaining = p.optInt("minutes", 90) * 60;
    }

    private void beginRun(JSONObject p, boolean save) {
        preparePaper(p);
        saveMode = save;
        running = true;
        finished = false;
        if (save) saveProgress(); else clearProgress();
        renderExam();
        startTimer();
    }

    /** Restore a saved exam (answers are kept; answers/explanations stay hidden until 交卷). */
    private void resumeSaved(JSONObject p, JSONObject saved) {
        preparePaper(p);
        saveMode = true;
        try {
            JSONArray a = saved.optJSONArray("answers");
            JSONArray d = saved.optJSONArray("done");
            JSONArray sc = saved.optJSONArray("scores");
            for (int i = 0; i < qs.size(); i++) {
                answers[i] = a != null ? a.optString(i, "") : "";
                done[i] = d != null && d.optBoolean(i, false);
                scores[i] = sc != null ? sc.optInt(i, 0) : 0;
            }
            cur = Math.max(0, Math.min(qs.size() - 1, saved.optInt("cur", 0)));
            remaining = saved.optInt("remaining", p.optInt("minutes", 90) * 60);
            if (remaining <= 0) remaining = p.optInt("minutes", 90) * 60;
        } catch (Exception ignored) {}
        running = true;
        finished = false;
        renderExam();
        startTimer();
    }

    private void startTimer() {
        stopTimer();
        if (running) timer.postDelayed(tick, 1000);
        updateTimer();
    }

    private void stopTimer() {
        timer.removeCallbacks(tick);
    }

    private void updateTimer() {
        if (timerTxt == null) return;
        int m = remaining / 60, s = remaining % 60;
        timerTxt.setText(String.format("%02d:%02d", m, s));
        timerTxt.setTextColor(remaining <= 300 ? Ui.ERROR : Ui.PRIMARY);
    }

    private void renderExam() {
        root.removeAllViews();
        root.addView(bar(paper.optString("title", "考试模拟"), new Runnable() {
            public void run() { confirmQuit(); }
        }));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        info.setGravity(Gravity.CENTER_VERTICAL);
        TextView prog = Ui.text(this, "第 " + (cur + 1) + " / " + qs.size() + " 题 · 满分 " + paper.optInt("total", 100), 13, Ui.ON_SURFACE_VARIANT, false);
        info.addView(prog, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        timerTxt = Ui.text(this, "00:00", 16, Ui.PRIMARY, true);
        info.addView(timerTxt);
        TextView handIn = Ui.text(this, "交卷", 13, Ui.ERROR, true);
        handIn.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4));
        handIn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmFinish(); }
        });
        info.addView(handIn);
        root.addView(info);
        updateTimer();

        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 28));
        c.addView(renderQuestion());
        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private View renderQuestion() {
        JSONObject q = qs.get(cur);
        final int points = pts.get(cur);
        boolean isChoice = "choice".equals(q.optString("type", "choice"));
        String diff = q.optInt("difficulty", 2) == 1 ? "简单" : (q.optInt("difficulty", 2) == 2 ? "中等" : "进阶");
        LinearLayout card = Ui.card(this);
        LinearLayout tagRow = Ui.row(this);
        TextView tag = Ui.text(this, (cur < 10 ? "选择题" : "填空/简答") + " · " + q.optString("topic", "综合") + " · " + diff + " · " + points + " 分", 12, Ui.PRIMARY, true);
        tag.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 12, this));
        tag.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        tagRow.addView(tag);
        card.addView(tagRow);

        TextView stem = Ui.text(this, (cur + 1) + ". " + q.optString("q", ""), 17, Ui.ON_SURFACE, true);
        stem.setLineSpacing(Ui.dp(this, 3), 1.05f);
        stem.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10));
        card.addView(stem);

        final TextView feedback = Ui.text(this, "", 13, Ui.ON_SURFACE_VARIANT, false);
        feedback.setLineSpacing(Ui.dp(this, 2), 1.05f);
        feedback.setPadding(0, Ui.dp(this, 12), 0, 0);
        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, Ui.dp(this, 12), 0, 0);
        currentFeedback = feedback;
        currentActions = actions;

        final JSONObject fq = q;
        currentEdit = null;
        if (isChoice) {
            final JSONArray opts = q.optJSONArray("options");
            final List<TextView> views = new ArrayList<TextView>();
            final String chosen = answers[cur];
            for (int i = 0; i < (opts == null ? 0 : opts.length()); i++) {
                final int oi = i;
                final String letter = String.valueOf("ABCD".charAt(i));
                TextView o = Ui.text(this, letter + ". " + opts.optString(i), 15, Ui.ON_SURFACE, false);
                o.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
                boolean sel = chosen != null && chosen.equals(letter);
                o.setBackgroundDrawable(sel ? Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 14, this)
                        : Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, this));
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                olp.topMargin = Ui.dp(this, 8);
                o.setLayoutParams(olp);
                views.add(o);
                o.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (finished) return;
                        answers[cur] = letter;
                        done[cur] = true;
                        // 交卷前只记录选择，不显示对错与正确答案
                        scores[cur] = (oi == fq.optInt("answer", -1)) ? fpointsOf() : 0;
                        for (int k = 0; k < views.size(); k++) {
                            views.get(k).setBackgroundDrawable(k == oi
                                    ? Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 14, ExamActivity.this)
                                    : Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, ExamActivity.this));
                        }
                        feedback.setText("已选择 " + letter + "，交卷后统一判分。");
                        feedback.setTextColor(Ui.PRIMARY);
                        if (saveMode) saveProgress();
                        showNextActions(actions, fq);
                    }
                });
                card.addView(o);
            }
        } else {
            EditText input = new EditText(this);
            input.setHint("输入答案关键词；也可点「语音作答」说出关键词");
            input.setTextSize(15);
            input.setTextColor(Ui.ON_SURFACE);
            input.setHintTextColor(0xFF8A8F98);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 14, this));
            input.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            if (answers[cur] != null && answers[cur].length() > 0) input.setText(answers[cur]);
            card.addView(input);
            currentEdit = input;
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.setPadding(0, Ui.dp(this, 10), 0, 0);
            TextView submit = Ui.button(this, "保存答案", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
            btns.addView(submit);
            TextView voice = Ui.button(this, "语音作答", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            vlp.leftMargin = Ui.dp(this, 8);
            btns.addView(voice, vlp);
            card.addView(btns);
            submit.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { submitFill(fq, fpointsOf(), feedback, actions); }
            });
            voice.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { askVoice(); }
            });
        }
        if (done[cur]) {
            if (answers[cur] != null && answers[cur].length() > 0) {
                feedback.setText(isChoice ? ("已选择 " + answers[cur] + "，交卷后统一判分。") : "已记录答案，交卷后统一显示得分、参考答案与解析。");
                feedback.setTextColor(Ui.PRIMARY);
            }
            showNextActions(actions, fq);
        }
        TextView skip = Ui.text(this, "跳过本题（交卷前可回来补答）", 13, Ui.PRIMARY, true);
        skip.setPadding(0, Ui.dp(this, 12), 0, 0);
        skip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (finished) return;
                if (cur + 1 >= qs.size()) { toast("已是最后一题，可点右上角「交卷」"); return; }
                cur++;
                if (saveMode) saveProgress();
                renderExam();
            }
        });
        card.addView(feedback);
        card.addView(actions);
        card.addView(skip);
        return card;
    }

    private int fpointsOf() { return pts.get(cur); }

    private void showNextActions(final LinearLayout actions, final JSONObject q) {
        actions.removeAllViews();
        TextView next = Ui.button(this, cur + 1 >= qs.size() ? "交卷 · 查看成绩" : "下一题", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (cur + 1 >= qs.size()) {
                    confirmFinish();
                } else {
                    cur++;
                    if (saveMode) saveProgress();
                    renderExam();
                }
            }
        });
        actions.addView(next);
        TextView listBtn = Ui.button(this, "题号", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        actions.addView(listBtn, lp);
        listBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showJump(); }
        });
    }

    private void submitFill(JSONObject q, int points, TextView feedback, LinearLayout actions) {
        if (finished || currentEdit == null) return;
        String in = currentEdit.getText().toString();
        if (Score.norm(in).isEmpty()) { toast("请先输入或说出答案关键词"); return; }
        answers[cur] = in;
        done[cur] = true;
        int[] r = Score.fillScore(q, in, points);
        scores[cur] = r[0];
        feedback.setText("已记录答案，交卷后统一显示得分、参考答案与解析。");
        feedback.setTextColor(Ui.PRIMARY);
        if (saveMode) saveProgress();
        showNextActions(actions, q);
    }

    private void confirmFinish() {
        if (qs.isEmpty() || finished) return;
        int unanswered = 0;
        for (boolean b : done) if (!b) unanswered++;
        String msg = unanswered > 0
                ? "还有 " + unanswered + " 题未作答，未答按 0 分计。确认交卷？"
                : "确认交卷？交卷后将显示成绩、参考答案与解析。";
        new AlertDialog.Builder(this).setTitle("交卷")
                .setMessage(msg)
                .setPositiveButton("确认交卷", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { finishExam(false); }
                })
                .setNegativeButton("继续答题", null).show();
    }

    private void finishExam(boolean timeUp) {
        running = false;
        finished = true;
        stopTimer();
        stopSpeech();
        if (qs.isEmpty()) { showPicker(); return; }
        clearProgress();
        totalScore = 0;
        if (scores != null) for (int v : scores) totalScore += v;
        int total = 0;
        for (int p : pts) total += p;
        int pct = total > 0 ? (int) Math.round(totalScore * 100.0 / total) : 0;
        String comment = pct >= 90 ? "优秀！这套卷被你拿捏了。" : pct >= 75 ? "不错，基础比较扎实，再抠一抠错题。" : pct >= 60 ? "刚过及格线，薄弱知识点要回去补一补。" : "别灰心，先回到题库按知识点练一练再来。";
        root.removeAllViews();
        root.addView(bar("考试成绩", new Runnable() { public void run() { showPicker(); } }));
        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 28));
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 24, this));
        hero.setPadding(Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20));
        hero.addView(Ui.text(this, paper.optString("title", ""), 15, Ui.ON_PRIMARY_CONTAINER, true));
        TextView sc = Ui.text(this, totalScore + " / " + total + " 分", 34, Ui.ON_PRIMARY_CONTAINER, true);
        sc.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
        hero.addView(sc);
        hero.addView(Ui.text(this, "得分率 " + pct + "%" + (timeUp ? " · 时间到，已自动交卷" : "") + "\n" + comment, 14, Ui.ON_PRIMARY_CONTAINER, false));
        c.addView(hero);
        c.addView(Ui.spacer(this, 14));
        c.addView(Ui.text(this, "逐题回顾", 15, Ui.ON_SURFACE, true));
        for (int i = 0; i < qs.size(); i++) {
            JSONObject q = qs.get(i);
            int p = pts.get(i);
            int s = scores[i];
            LinearLayout card = Ui.card(this);
            TextView head = Ui.text(this, (i + 1) + ". " + (s >= p ? "✓" : (s > 0 ? "◐" : "✗")) + " " + s + "/" + p + " 分 · " + q.optString("topic", ""), 13, s >= p ? Ui.SUCCESS : (s > 0 ? 0xFF9A6700 : Ui.ERROR), true);
            card.addView(head);
            String mine = answers != null && answers[i] != null && answers[i].length() > 0 ? answers[i] : "未作答";
            TextView body = Ui.text(this, q.optString("q", "") + "\n你的答案：" + mine + "\n参考答案：" + q.optString("answerText", "") + "\n" + q.optString("explain", ""), 13, Ui.ON_SURFACE_VARIANT, false);
            body.setLineSpacing(Ui.dp(this, 2), 1.05f);
            body.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(body);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 8);
            c.addView(card, lp);
        }
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setPadding(0, Ui.dp(this, 14), 0, 0);
        TextView again = Ui.button(this, "重做本卷", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        again.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startPaper(paper, true); } });
        btns.addView(again);
        TextView back = Ui.button(this, "返回选卷", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        btns.addView(back, lp);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showPicker(); } });
        c.addView(btns);
        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void showJump() {
        final String[] items = new String[qs.size()];
        for (int i = 0; i < qs.size(); i++) {
            JSONObject q = qs.get(i);
            items[i] = "第 " + (i + 1) + " 题 · " + q.optString("topic", "") + (done[i] ? "  · 已答" : "  · 未答");
        }
        new AlertDialog.Builder(this).setTitle("跳到题目")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        cur = which;
                        renderExam();
                    }
                }).show();
    }

    private void confirmQuit() {
        if (running && saveMode) {
            new AlertDialog.Builder(this).setTitle("退出考试？")
                    .setMessage("当前已答 " + answeredCount() + " 题。已开启进度保存，退出后可在选卷页「继续上次考试」接着做。")
                    .setPositiveButton("保存并退出", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            saveProgress();
                            running = false; stopTimer(); stopSpeech(); showPicker();
                        }
                    })
                    .setNeutralButton("不保存退出", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            saveMode = false; clearProgress();
                            running = false; stopTimer(); stopSpeech(); showPicker();
                        }
                    })
                    .setNegativeButton("继续答题", null).show();
        } else {
            new AlertDialog.Builder(this).setTitle("退出考试？")
                    .setMessage("当前已答 " + answeredCount() + " 题。本场未开启进度保存，退出后本次作答不会保留。")
                    .setPositiveButton("退出考试", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            clearProgress();
                            running = false; stopTimer(); stopSpeech(); showPicker();
                        }
                    })
                    .setNegativeButton("继续答题", null).show();
        }
    }

    private int answeredCount() {
        int n = 0;
        if (done != null) for (boolean b : done) if (b) n++;
        return n;
    }

    @Override
    public void onBackPressed() {
        if (running) { confirmQuit(); return; }
        if (finished) { showPicker(); return; }
        super.onBackPressed();
    }

    /* ------------------------------------------------------------ speech */
    private void initSpeech() {
        speech = SpeechRecognizer.createSpeechRecognizer(this);
        speech.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle p) { toast("请说出答案关键词…"); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float r) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onError(int e) {
                listening = false;
                toast("语音识别不可用（" + e + "），请直接输入关键词");
            }
            public void onResults(Bundle b) {
                listening = false;
                ArrayList<String> rs = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (rs != null && rs.size() > 0 && currentEdit != null && !done[cur]) {
                    currentEdit.setText(rs.get(0));
                    toast("识别结果：" + rs.get(0));
                    submitFill(qs.get(cur), pts.get(cur), currentFeedback, currentActions);
                }
            }
            public void onPartialResults(Bundle b) {}
            public void onEvent(int e, Bundle b) {}
        });
    }

    private TextView currentFeedback;
    private LinearLayout currentActions;

    private void askVoice() {
        if (done[cur] || currentEdit == null) return;
        if (listening) { stopSpeech(); return; }
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        startVoice();
    }

    private void startVoice() {
        try {
            if (speech == null) initSpeech();
            if (speech == null) { toast("此设备不支持语音识别，请直接输入关键词"); return; }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            listening = true;
            speech.startListening(i);
        } catch (Exception e) {
            listening = false;
            toast("语音识别不可用，请直接输入关键词");
        }
    }

    private void stopSpeech() {
        listening = false;
        try { if (speech != null) speech.stopListening(); } catch (Exception ignored) {}
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC) {
            if (grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) startVoice();
            else toast("未授予麦克风权限，可直接输入答案关键词");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RootGuard.enforce(this)) return;
        Updater.onResume(this);
        if (running) startTimer();
    }

    @Override
    protected void onPause() {
        super.onPause();
        Updater.onPause(this);
        if (running && saveMode) saveProgress();
        stopTimer();
        stopSpeech();
    }

    @Override
    protected void onDestroy() {
        stopTimer();
        stopSpeech();
        try { if (speech != null) speech.destroy(); } catch (Exception ignored) {}
        Updater.stop(this);
        super.onDestroy();
    }
}
