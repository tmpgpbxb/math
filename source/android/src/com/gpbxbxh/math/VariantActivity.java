package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 同类型题 · 500 万：10,500 精选 + 4,989,500 模板生成。Pick a family (题型), generate variants
 * on demand, answer, reveal, or switch to another variant. Templates are decrypted from
 * assets/secure/templates.enc; question text is produced locally by VariantBank.
 */
public class VariantActivity extends Activity {
    private VariantBank bank;
    private List<VariantBank.Tpl> tpls;
    private final Random rnd = new Random();
    private LinearLayout root;
    private int curTpl = -1;
    private long curIdx = 0;
    private VariantBank.Q curQ;
    private TextView countTxt, stateTxt, explainTxt;
    private EditText input;
    private boolean revealed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if (RootGuard.enforce(this)) return;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.SURFACE);
        setContentView(root);
        showLoading();
        new Thread(new Runnable() {
            public void run() {
                try {
                    final String body = SecureData.load(VariantActivity.this, "templates");
                    final VariantBank b = new VariantBank(body);
                    final List<VariantBank.Tpl> list = new ArrayList<VariantBank.Tpl>(b.templates());
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (isFinishing()) return;
                            bank = b; tpls = list;
                            showList();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (isFinishing()) return;
                            showError(e);
                        }
                    });
                }
            }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RootGuard.enforce(this)) return;
        Updater.onResume(this);
    }

    @Override
    public void onBackPressed() {
        if (curTpl >= 0) { showList(); return; }
        super.onBackPressed();
    }

    private void toast(String s) { try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {} }

    private LinearLayout bar(String title) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        android.widget.ImageView back = Ui.iconButton(this, R.drawable.ic_back, Ui.ON_SURFACE);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (curTpl >= 0) showList(); else finish(); }
        });
        bar.addView(back);
        bar.addView(Ui.text(this, title, 18, Ui.ON_SURFACE, true));
        return bar;
    }

    private void showLoading() {
        root.removeAllViews();
        root.addView(bar("同类型题 · 500 万"));
        TextView t = Ui.text(this, "正在加载 500 万同类型题库…", 14, Ui.ON_SURFACE_VARIANT, false);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16), 0);
        root.addView(t);
    }

    private void showError(Exception e) {
        root.removeAllViews();
        root.addView(bar("同类型题 · 500 万"));
        TextView t = Ui.text(this, "同类型题库加载失败（仅官方发布版可解密）：" + e.getMessage(), 14, Ui.ERROR, false);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16), 0);
        root.addView(t);
    }

    private void showList() {
        curTpl = -1; curQ = null; revealed = false;
        root.removeAllViews();
        root.addView(bar("同类型题 · 500 万"));
        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 28));

        TextView hero = Ui.text(this, "5,000,000 道题 = 10,500 精选 + 4,989,500 同类型生成\n选一个题型，工具按参数范围自动出同类型题；换一题、对答案、看解析。", 13, Ui.ON_SURFACE, false);
        hero.setLineSpacing(Ui.dp(this, 2), 1.08f);
        hero.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 16, this));
        hero.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        c.addView(hero);
        View sp = new View(this); c.addView(sp, new LinearLayout.LayoutParams(1, Ui.dp(this, 10)));

        String lastGrade = "";
        for (int i = 0; i < tpls.size(); i++) {
            final VariantBank.Tpl t = tpls.get(i);
            if (!t.grade.equals(lastGrade)) {
                lastGrade = t.grade;
                TextView g = Ui.text(this, lastGrade, 13, Ui.ON_SURFACE_VARIANT, true);
                g.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), 0, Ui.dp(this, 6));
                c.addView(g);
            }
            LinearLayout card = Ui.card(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(Ui.text(this, t.topic, 15, Ui.ON_SURFACE, true));
            col.addView(Ui.text(this, t.chapter + " · 可生成 " + String.format("%,d", t.count) + " 题", 12, Ui.ON_SURFACE_VARIANT, false));
            card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            final int ti = i;
            TextView go = Ui.button(this, "练习", Ui.PRIMARY, Ui.PRIMARY, Ui.ON_PRIMARY);
            go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openTpl(ti); } });
            card.addView(go);
            card.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openTpl(ti); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 8);
            c.addView(card, lp);
        }
        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void openTpl(int ti) {
        curTpl = ti; revealed = false;
        curIdx = bank.randomIndex(ti, rnd);
        renderPractice();
    }

    private void nextVariant() {
        if (curTpl < 0) return;
        long n = tpls.get(curTpl).count;
        curIdx = n <= 1 ? 0 : (curIdx + 1 + (long) (rnd.nextDouble() * Math.max(1, n / 3))) % n;
        revealed = false;
        renderPractice();
    }

    private void renderPractice() {
        if (curTpl < 0) return;
        final VariantBank.Tpl t = tpls.get(curTpl);
        curQ = bank.expand(curTpl, curIdx);
        root.removeAllViews();
        root.addView(bar("同类型题"));
        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 28));

        countTxt = Ui.text(this, t.grade + " · " + t.chapter + " · " + t.topic + " · 第 " + String.format("%,d", curIdx + 1) + " / " + String.format("%,d", t.count) + " 题", 12, Ui.ON_SURFACE_VARIANT, false);
        c.addView(countTxt);

        LinearLayout card = Ui.card(this);
        card.setOrientation(LinearLayout.VERTICAL);
        TextView diff = Ui.text(this, "难度：" + (t.difficulty == 1 ? "简单" : (t.difficulty == 2 ? "中等" : "进阶")) + " · 同类型题（模板生成）", 12, Ui.ON_SURFACE_VARIANT, false);
        card.addView(diff);
        TextView q = Ui.text(this, curQ.q, 20, Ui.ON_SURFACE, true);
        q.setLineSpacing(Ui.dp(this, 3), 1.05f);
        q.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 12));
        card.addView(q);
        input = new EditText(this);
        input.setHint("输入答案（分数写 3/4，根号写 √3，坐标写 (1,2)）");
        input.setHintTextColor(Ui.ON_SURFACE_VARIANT);
        input.setTextColor(Ui.ON_SURFACE);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE_CONTAINER_LOWEST, Ui.OUTLINE, 12, this));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        card.addView(input);
        stateTxt = Ui.text(this, "", 14, Ui.ON_SURFACE, false);
        stateTxt.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(stateTxt);
        explainTxt = Ui.text(this, "", 13, Ui.ON_SURFACE_VARIANT, false);
        explainTxt.setLineSpacing(Ui.dp(this, 2), 1.08f);
        explainTxt.setPadding(0, Ui.dp(this, 6), 0, 0);
        explainTxt.setVisibility(View.GONE);
        card.addView(explainTxt);
        c.addView(card, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView check = Ui.button(this, "对答案", Ui.PRIMARY, Ui.PRIMARY, Ui.ON_PRIMARY);
        check.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { checkAnswer(); } });
        row.addView(check);
        TextView next = Ui.button(this, "换一题", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        next.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE_CONTAINER_LOWEST, Ui.OUTLINE_VARIANT, 24, this));
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { nextVariant(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        row.addView(next, lp);
        c.addView(row);

        TextView reveal = Ui.text(this, "不会？看答案与解析 →", 13, Ui.PRIMARY, true);
        reveal.setPadding(0, Ui.dp(this, 14), 0, 0);
        reveal.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { reveal(); } });
        c.addView(reveal);
        TextView backList = Ui.text(this, "← 返回题型列表", 13, Ui.ON_SURFACE_VARIANT, true);
        backList.setPadding(0, Ui.dp(this, 10), 0, 0);
        backList.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showList(); } });
        c.addView(backList);

        sv.addView(c);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private static String norm(String s) {
        if (s == null) return "";
        s = s.replace(" ", "").replace("\u3000", "").replace("　", "");
        s = s.replace("，", ",").replace("。", "").replace("°", "").replace("度", "");
        s = s.replace("（", "(").replace("）", ")").replace("＝", "=").replace("−", "-").replace("－", "-");
        s = s.replace("x=", "").replace("X=", "");
        return s.trim();
    }

    private void checkAnswer() {
        if (curQ == null || revealed) return;
        String got = input == null ? "" : input.getText().toString();
        String g = norm(got), exp = norm(curQ.answer);
        boolean ok = g.length() > 0 && g.equalsIgnoreCase(exp);
        if (!ok && g.length() > 0 && exp.contains("或")) {
            for (String part : exp.split("或")) {
                if (g.equalsIgnoreCase(norm(part))) { ok = true; break; }
            }
        }
        revealed = true;
        stateTxt.setTextColor(ok ? 0xFF2E7D32 : Ui.ERROR);
        stateTxt.setText(ok ? "✓ 回答正确！" : "答案：" + curQ.answer);
        explainTxt.setText(withKeywords(curQ.explain, curQ.keywords));
        explainTxt.setVisibility(View.VISIBLE);
        try { android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE); if (im != null && input != null) im.hideSoftInputFromWindow(input.getWindowToken(), 0); } catch (Exception ignored) {}
    }

    private void reveal() {
        if (curQ == null) return;
        revealed = true;
        stateTxt.setTextColor(Ui.ON_SURFACE);
        stateTxt.setText("答案：" + curQ.answer);
        explainTxt.setText(withKeywords(curQ.explain, curQ.keywords));
        explainTxt.setVisibility(View.VISIBLE);
    }

    private static String withKeywords(String explain, String[] kws) {
        if (kws == null || kws.length == 0) return explain;
        StringBuilder sb = new StringBuilder(explain == null ? "" : explain);
        sb.append("\n关键词：");
        for (int i = 0; i < kws.length; i++) { if (i > 0) sb.append(" / "); sb.append(kws[i]); }
        return sb.toString();
    }
}
