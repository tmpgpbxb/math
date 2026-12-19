package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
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

/** Single-activity shell with a bottom navigation bar and five screens. */
public class MainActivity extends Activity {
    public static final String BASE = "https://tmpgpbxb.github.io/math/";

    private FrameLayout content;
    private View[] panels;
    private TextView[] navItems;
    private int current = 0;

    private BoardView boardView;

    // practice
    private final List<JSONObject> allQuestions = new ArrayList<JSONObject>();
    private final List<JSONObject> questions = new ArrayList<JSONObject>();
    private int qIndex = 0;
    private int qCorrect = 0;
    private String qTopic = null;
    private LinearLayout qContainer;
    private TextView qProgress;
    private HorizontalScrollView qChips;

    // videos
    private final List<JSONObject> allLessons = new ArrayList<JSONObject>();
    private final List<JSONObject> shownLessons = new ArrayList<JSONObject>();
    private String vCat = null;
    private LinearLayout vList;
    private HorizontalScrollView vChips;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Net.appCtx = getApplicationContext();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.SURFACE);

        root.addView(buildTopBar());

        content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(content);

        root.addView(buildBottomNav());

        panels = new View[]{ buildHome(), buildBoard(), new View(this), buildVideo(), buildBooks() };
        setContentView(root);
        showTab(0);
        Updater.schedule(this);
        Notify.maybeRequest(this);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            try {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 9001);
            } catch (Exception ignored) {}
        }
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

    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        logoLp.rightMargin = Ui.dp(this, 8);
        bar.addView(logo, logoLp);
        bar.addView(Ui.text(this, "狗屁数学", 20, Ui.ON_SURFACE, true));
        View sp = new View(this);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView settings = Ui.text(this, "设置", 13, Ui.PRIMARY, true);
        settings.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        settings.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        bar.addView(settings);
        return bar;
    }

    private View buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE_CONTAINER, Ui.OUTLINE_VARIANT, 0, this));
        nav.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));

        String[] glyphs = {"⌂", "△", "✎", "▶", "▤"};
        String[] labels = {"首页", "画板", "题库", "视频", "课本"};
        navItems = new TextView[glyphs.length];
        for (int i = 0; i < glyphs.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            item.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1f));

            TextView icon = Ui.text(this, glyphs[i], 18, Ui.ON_SURFACE_VARIANT, false);
            icon.setGravity(Gravity.CENTER);
            item.addView(icon);
            TextView label = Ui.text(this, labels[i], 11, Ui.ON_SURFACE_VARIANT, true);
            label.setGravity(Gravity.CENTER);
            item.addView(label);

            navItems[i] = label;
            item.setTag(icon);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showTab(idx); }
            });
            nav.addView(item);
        }
        return nav;
    }

    private void showTab(int idx) {
        if (idx < 0 || idx >= panels.length) return;
        // 题库改为独立页面：10,000+ 题、难度筛选、跳题、填空/选择判题
        if (idx == 2) {
            startActivity(new Intent(MainActivity.this, BankActivity.class));
            return;
        }
        boolean changed = idx != current;
        current = idx;
        if (content != null) {
            content.removeAllViews();
            View p = panels[idx];
            if (p.getParent() != null) ((ViewGroup) p.getParent()).removeView(p);
            content.addView(p, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (changed) {
                p.setAlpha(0f);
                p.setTranslationY(Ui.dp(this, 14));
                p.animate().alpha(1f).translationY(0f).setDuration(220)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
        }
        for (int i = 0; i < navItems.length; i++) {
            if (navItems[i] == null) continue;
            navItems[i].setTextColor(i == idx ? Ui.PRIMARY : Ui.ON_SURFACE_VARIANT);
            View item = (View) navItems[i].getParent();
            View icon = (View) item.getTag();
            if (icon instanceof TextView) {
                ((TextView) icon).setTextColor(i == idx ? Ui.PRIMARY : Ui.ON_SURFACE_VARIANT);
            }
            item.animate().scaleX(i == idx ? 1.08f : 1f).scaleY(i == idx ? 1.08f : 1f).setDuration(160).start();
            item.setBackgroundDrawable(i == idx
                    ? Ui.round(Ui.PRIMARY_CONTAINER, 16, this)
                    : null);
        }
    }

    @Override
    public void onBackPressed() {
        // Mandatory update: the blocking dialog must not be bypassed with BACK.
        if (Updater.isForceBlocking()) return;
        if (current != 0) { showTab(0); } else { super.onBackPressed(); }
    }

    /* ------------------------------------------------------------ home */

    private View buildHome() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 24, this));
        hero.setPadding(Ui.dp(this, 22), Ui.dp(this, 22), Ui.dp(this, 22), Ui.dp(this, 22));
        hero.addView(Ui.text(this, "把每一道题讲明白", 26, Ui.ON_PRIMARY_CONTAINER, true));
        TextView hs = Ui.text(this, "初中数学学习工具：几何画板、10000+ 题库、考试模拟、教学视频、电子课本，还有课本习题和教师用书答案。",
                14, Ui.ON_PRIMARY_CONTAINER, false);
        hs.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 14));
        hero.addView(hs);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView b1 = Ui.button(this, "开始刷题", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        b1.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(MainActivity.this, BankActivity.class)); } });
        btns.addView(b1);
        TextView b2 = Ui.button(this, "打开画板", 0xFFFFFFFF, 0xFFE3E8F5, Ui.PRIMARY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 10);
        btns.addView(b2, lp);
        b2.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showTab(1); } });
        hero.addView(btns);
        root.addView(hero);

        root.addView(Ui.spacer(this, 18));
        root.addView(sectionHead("主要功能"));
        root.addView(featureCard("△", "数学画板", "像几何画板一样作图：点、线段、直线、圆，拖动顶点实时联动，自动显示长度与半径。", 1));
        root.addView(Ui.spacer(this, 10));
        root.addView(featureCard("✎", "同步题库 · 10000+ 题", "简单 / 中等 / 进阶三档难度，按知识点练习，支持跳题、随机跳题、选择与填空判题。", 2));
        root.addView(Ui.spacer(this, 10));
        root.addView(launchCard("模", "考试模拟 · 186 套卷", "31 省难度系数 × 基础 / 提高 / 压轴 × 2 套；只给题目，作答后按答案关键词给分，支持语音说出关键词。", ExamActivity.class));
        root.addView(Ui.spacer(this, 10));
        root.addView(featureCard("▶", "教学视频", "把知识点做成短视频，配有语音讲解，手机上一键观看。", 3));
        root.addView(Ui.spacer(this, 10));
        root.addView(featureCard("▤", "电子课本", "新版北师大版 7-9 年级数学课本，内置阅读器在线看。", 4));

        root.addView(Ui.spacer(this, 18));
        root.addView(sectionHead("更多"));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView k = Ui.button(this, "知识清单 7-9 年级", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        k.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, KnowledgeActivity.class)); }
        });
        row.addView(k);
        TextView s = Ui.button(this, "设置 · 离线下载", 0xFFFFFFFF, 0xFFEDEDED, Ui.PRIMARY);
        s.setBackgroundDrawable(Ui.roundStroke(0xFFFFFFFF, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(this, 10);
        s.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        row.addView(s, slp);
        root.addView(row);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = Ui.dp(this, 10);
        TextView exBtn = Ui.button(this, "课后习题（课本原文）", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        exBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, ExercisesActivity.class)); }
        });
        row2.addView(exBtn);
        root.addView(row2, r2lp);

        sv.addView(root);
        return sv;
    }

    private View launchCard(String glyph, String title, String desc, final Class<?> cls) {
        LinearLayout card = Ui.card(this);
        LinearLayout row = Ui.row(this);
        TextView ic = Ui.text(this, glyph, 20, Ui.ON_TERTIARY_CONTAINER, true);
        ic.setBackgroundDrawable(Ui.round(Ui.TERTIARY_CONTAINER, 12, this));
        ic.setGravity(Gravity.CENTER);
        int s = Ui.dp(this, 40);
        ic.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        row.addView(ic);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        TextView t = Ui.text(this, title, 15, Ui.ON_SURFACE, true);
        TextView d = Ui.text(this, desc, 12.5f, Ui.ON_SURFACE_VARIANT, false);
        d.setPadding(0, Ui.dp(this, 2), 0, 0);
        col.addView(t); col.addView(d);
        row.addView(col, clp);
        card.addView(row);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, cls)); }
        });
        return card;
    }

    private TextView sectionHead(String s) {
        TextView t = Ui.text(this, s, 16, Ui.ON_SURFACE, true);
        t.setPadding(0, 0, 0, Ui.dp(this, 10));
        return t;
    }

    private View featureCard(String glyph, String title, String desc, final int tab) {
        LinearLayout card = Ui.card(this);
        LinearLayout row = Ui.row(this);
        TextView ic = Ui.text(this, glyph, 20, Ui.ON_TERTIARY_CONTAINER, true);
        ic.setBackgroundDrawable(Ui.round(Ui.TERTIARY_CONTAINER, 12, this));
        ic.setGravity(Gravity.CENTER);
        int s = Ui.dp(this, 40);
        ic.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        row.addView(ic);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        TextView t = Ui.text(this, title, 15, Ui.ON_SURFACE, true);
        TextView d = Ui.text(this, desc, 12.5f, Ui.ON_SURFACE_VARIANT, false);
        d.setPadding(0, Ui.dp(this, 2), 0, 0);
        col.addView(t); col.addView(d);
        row.addView(col, clp);
        card.addView(row);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showTab(tab); }
        });
        return card;
    }

    /* ------------------------------------------------------------ board */

    private View buildBoard() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 4));
        final String[] names = {"点", "线段", "直线", "射线", "圆", "三角形", "角", "中点", "平行", "垂直", "移动", "删除"};
        final int[] modes = {BoardView.MODE_POINT, BoardView.MODE_SEGMENT, BoardView.MODE_LINE, BoardView.MODE_RAY,
                BoardView.MODE_CIRCLE, BoardView.MODE_TRIANGLE, BoardView.MODE_ANGLE, BoardView.MODE_MIDPOINT,
                BoardView.MODE_PARALLEL, BoardView.MODE_PERP, BoardView.MODE_MOVE, BoardView.MODE_DELETE};

        boardView = new BoardView(this);
        boardView.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));

        final TextView[] chips = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            final int m = modes[i];
            final TextView b = Ui.text(this, names[i], 13, Ui.ON_SURFACE_VARIANT, true);
            b.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 13), Ui.dp(this, 8));
            b.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 20, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boardView.setMode(m);
                    for (int k = 0; k < chips.length; k++) {
                        boolean on = k == idx;
                        chips[k].setTextColor(on ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
                        chips[k].setBackgroundDrawable(on
                                ? Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 20, MainActivity.this)
                                : Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 20, MainActivity.this));
                    }
                    if (idx == 6) Toast.makeText(MainActivity.this, "角：依次点 A、顶点、B", Toast.LENGTH_SHORT).show();
                    if (idx == 8 || idx == 9) Toast.makeText(MainActivity.this, "先点一条线段/直线，再点一个点", Toast.LENGTH_SHORT).show();
                    if (idx == 7) Toast.makeText(MainActivity.this, "依次点两个已有的点", Toast.LENGTH_SHORT).show();
                }
            });
            chips[i] = b;
            tools.addView(b, lp);
        }
        chips[0].setTextColor(Ui.ON_PRIMARY_CONTAINER);
        chips[0].setBackgroundDrawable(Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 20, this));
        hsv.addView(tools);
        root.addView(hsv);

        TextView tip = Ui.text(this, "点一下或按住拖动画图 · 「移动」拖动顶点/空白处平移 · 「删除」点选对象",
                11.5f, Ui.ON_SURFACE_VARIANT, false);
        tip.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 6));
        root.addView(tip);

        LinearLayout boardBox = new LinearLayout(this);
        boardBox.setOrientation(LinearLayout.VERTICAL);
        boardBox.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        boardBox.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        boardView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        boardBox.addView(boardView);
        root.addView(boardBox);

        HorizontalScrollView ahsv = new HorizontalScrollView(this);
        ahsv.setHorizontalScrollBarEnabled(false);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 12));
        TextView undo = Ui.button(this, "撤销", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        undo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.undo(); }
        });
        actions.addView(undo);
        TextView redo = Ui.button(this, "重做", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = Ui.dp(this, 8);
        redo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.redo(); }
        });
        actions.addView(redo, rlp);
        TextView clear = Ui.button(this, "清空", Ui.WHITE, 0xFFEDEDED, Ui.ERROR);
        clear.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.clearAll(); }
        });
        actions.addView(clear, lp);
        TextView zi = Ui.button(this, "放大", Ui.WHITE, 0xFFEDEDED, Ui.PRIMARY);
        zi.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zlp.leftMargin = Ui.dp(this, 8);
        zi.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.zoomBy(1.25f); }
        });
        actions.addView(zi, zlp);
        TextView zo = Ui.button(this, "缩小", Ui.WHITE, 0xFFEDEDED, Ui.PRIMARY);
        zo.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams zolp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zolp.leftMargin = Ui.dp(this, 8);
        zo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { boardView.zoomBy(0.8f); }
        });
        actions.addView(zo, zolp);
        TextView grid = Ui.button(this, "网格", Ui.WHITE, 0xFFEDEDED, Ui.PRIMARY);
        grid.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.leftMargin = Ui.dp(this, 8);
        grid.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boardView.toggleSnapGrid();
                Toast.makeText(MainActivity.this, "网格吸附：" + (boardView.isSnapGrid() ? "开" : "关"), Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(grid, glp);
        final boolean[] green = {false};
        final TextView theme = Ui.button(this, "绿化带主题", Ui.WHITE, 0xFFEDEDED, Ui.SUCCESS);
        theme.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(this, 8);
        theme.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                green[0] = !green[0];
                boardView.setGreenTheme(green[0]);
                theme.setText(green[0] ? "绿化带主题：开" : "绿化带主题");
                Toast.makeText(MainActivity.this,
                        green[0] ? "绿化带主题已开启（合作伙伴：绿化带食品供应无限公司）" : "已恢复默认蓝色主题",
                        Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(theme, tlp);
        ahsv.addView(actions);
        root.addView(ahsv);

        TextView partner = Ui.text(this,
                "画板合作伙伴：绿化带食品供应无限公司（虚构）· 学生餐 / 大马饲料 / 课间加餐盒 ↗",
                11, Ui.PRIMARY, true);
        partner.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 8));
        partner.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://tmpgpbxb.github.io/lvhuadai/")));
                } catch (Exception ignored) {}
            }
        });
        root.addView(partner);

        return root;
    }

    /* ------------------------------------------------------------ practice */

    private View buildPractice() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));

        root.addView(sectionHead("同步题库"));
        qProgress = Ui.text(this, "正在加载题库…", 12, Ui.ON_SURFACE_VARIANT, false);
        root.addView(qProgress);

        qChips = new HorizontalScrollView(this);
        qChips.setHorizontalScrollBarEnabled(false);
        qContainer = new LinearLayout(this);
        qContainer.setOrientation(LinearLayout.VERTICAL);
        qContainer.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(qContainer);
        sv.addView(root);

        loadPractice();
        return sv;
    }

    private void loadPractice() {
        // 题库资源已加密，仅官方发布版（release）可解密。
        try {
            String body = SecureData.load(MainActivity.this, "problems");
            JSONArray arr = new JSONObject(body).getJSONArray("questions");
            allQuestions.clear();
            for (int i = 0; i < arr.length(); i++) allQuestions.add(arr.getJSONObject(i));
            buildQTopics();
            applyTopic(null);
        } catch (Exception e) {
            qProgress.setText("题库已加密，仅官方发布版（release）可解密：" + e.getMessage());
        }
    }

    private void buildQTopics() {
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        qChips.addView(chips);
        qChips.setTag(chips);
        LinkedHashSet<String> topics = new LinkedHashSet<String>();
        for (JSONObject q : allQuestions) topics.add(q.optString("topic", "其他"));
        final List<String> all = new ArrayList<String>();
        all.add(null);
        all.addAll(topics);
        for (int i = 0; i < all.size(); i++) {
            final String t = all.get(i);
            TextView chip = Ui.text(this, t == null ? "全部" : t, 12, Ui.ON_SURFACE_VARIANT, true);
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            chip.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { applyTopic(t); }
            });
            chips.addView(chip, lp);
        }
        qContainer.addView(qChips);
    }

    private void applyTopic(String topic) {
        qTopic = topic;
        questions.clear();
        for (JSONObject q : allQuestions) {
            if (topic == null || topic.equals(q.optString("topic"))) questions.add(q);
        }
        qIndex = 0;
        qCorrect = 0;
        if (qChips.getTag() instanceof ViewGroup) {
            ViewGroup chips = (ViewGroup) qChips.getTag();
            for (int i = 0; i < chips.getChildCount(); i++) {
                View c = chips.getChildAt(i);
                boolean active = (topic == null && i == 0) || (topic != null && ((TextView) c).getText().toString().equals(topic));
                c.setBackgroundDrawable(Ui.roundStroke(active ? Ui.PRIMARY_CONTAINER : Ui.WHITE,
                        active ? Ui.PRIMARY : Ui.OUTLINE_VARIANT, 16, this));
                ((TextView) c).setTextColor(active ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
            }
        }
        renderQuestion();
    }

    private void renderQuestion() {
        // remove everything below chips
        while (qContainer.getChildCount() > 1) qContainer.removeViewAt(qContainer.getChildCount() - 1);
        if (questions.isEmpty()) {
            qProgress.setText("该分类暂无题目");
            return;
        }
        if (qIndex >= questions.size()) {
            qProgress.setText("已完成 · 共 " + questions.size() + " 题");
            qContainer.addView(Ui.text(this, "本次答对 " + qCorrect + " 题，继续加油。", 16, Ui.ON_SURFACE, true));
            TextView again = Ui.button(this, "重新开始", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
            again.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { qIndex = 0; qCorrect = 0; renderQuestion(); }
            });
            qContainer.addView(again);
            return;
        }
        JSONObject q = questions.get(qIndex);
        qProgress.setText((qTopic == null ? "" : qTopic + " · ") + "第 " + (qIndex + 1) + " / " + questions.size() + " 题 · 已答对 " + qCorrect + " 题");
        try {
            TextView qt = Ui.text(this, q.getString("q"), 18, Ui.ON_SURFACE, true);
            qt.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 14));
            qContainer.addView(qt);

            final JSONArray opts = q.getJSONArray("options");
            final int answer = q.getInt("answer");
            final List<TextView> optViews = new ArrayList<TextView>();
            for (int i = 0; i < opts.length(); i++) {
                final int idx = i;
                TextView o = Ui.text(this, ((char) ('A' + i)) + ". " + opts.getString(i), 15, Ui.ON_SURFACE, false);
                o.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
                o.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 14, this));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Ui.dp(this, 8);
                o.setClickable(true);
                optViews.add(o);
                qContainer.addView(o, lp);
            }

            final TextView explain = Ui.text(this, "", 13.5f, Ui.ON_SURFACE_VARIANT, false);
            explain.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 6));

            for (int i = 0; i < optViews.size(); i++) {
                final int idx = i;
                optViews.get(i).setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        for (TextView o : optViews) o.setClickable(false);
                        if (idx == answer) {
                            qCorrect++;
                            ((TextView) v).setBackgroundDrawable(Ui.round(Ui.SUCCESS_CONTAINER, 14, MainActivity.this));
                            ((TextView) v).setTextColor(Ui.SUCCESS);
                            explain.setText("✔ 回答正确。" + q.optString("explain", ""));
                        } else {
                            ((TextView) v).setBackgroundDrawable(Ui.round(Ui.ERROR_CONTAINER, 14, MainActivity.this));
                            ((TextView) v).setTextColor(Ui.ERROR);
                            optViews.get(answer).setBackgroundDrawable(Ui.round(Ui.SUCCESS_CONTAINER, 14, MainActivity.this));
                            optViews.get(answer).setTextColor(Ui.SUCCESS);
                            explain.setText("✘ 回答错误。" + q.optString("explain", ""));
                        }
                        qContainer.addView(explain);
                        TextView next = Ui.button(MainActivity.this, "下一题", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
                        next.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v2) { qIndex++; renderQuestion(); }
                        });
                        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        nlp.topMargin = Ui.dp(MainActivity.this, 8);
                        qContainer.addView(next, nlp);
                    }
                });
            }
        } catch (Exception e) {
            qContainer.addView(Ui.text(this, "题目数据异常：" + e.getMessage(), 14, Ui.ERROR, false));
        }
    }

    /* ------------------------------------------------------------ videos */

    private View buildVideo() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));
        root.addView(sectionHead("教学视频"));
        vChips = new HorizontalScrollView(this);
        vChips.setHorizontalScrollBarEnabled(false);
        root.addView(vChips);
        vList = new LinearLayout(this);
        vList.setOrientation(LinearLayout.VERTICAL);
        vList.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(vList);
        sv.addView(root);

        vList.addView(Ui.text(this, "正在加载视频列表…", 13, Ui.ON_SURFACE_VARIANT, false));

        Net.get(BASE + "data/lessons.json", new Net.Cb() {
            public void done(String body, Exception error) {
                vList.removeAllViews();
                if (body == null) {
                    vList.addView(Ui.text(MainActivity.this, "视频列表加载失败：" + (error == null ? "网络错误" : error.getMessage()), 13, Ui.ERROR, false));
                    return;
                }
                try {
                    JSONArray arr = new JSONObject(body).getJSONArray("lessons");
                    allLessons.clear();
                    for (int i = 0; i < arr.length(); i++) allLessons.add(arr.getJSONObject(i));
                    buildVCats();
                    applyCat(null);
                } catch (Exception e) {
                    vList.addView(Ui.text(MainActivity.this, "视频数据解析失败：" + e.getMessage(), 13, Ui.ERROR, false));
                }
            }
        });
        return sv;
    }

    private void buildVCats() {
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        vChips.addView(chips);
        vChips.setTag(chips);
        LinkedHashSet<String> cats = new LinkedHashSet<String>();
        for (JSONObject l : allLessons) cats.add(l.optString("category", "其他"));
        final List<String> all = new ArrayList<String>();
        all.add(null);
        all.addAll(cats);
        for (int i = 0; i < all.size(); i++) {
            final String t = all.get(i);
            TextView chip = Ui.text(this, t == null ? "全部" : t, 12, Ui.ON_SURFACE_VARIANT, true);
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            chip.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { applyCat(t); }
            });
            chips.addView(chip, lp);
        }
    }

    private void applyCat(String cat) {
        vCat = cat;
        vList.removeAllViews();
        if (vChips.getTag() instanceof ViewGroup) {
            ViewGroup chips = (ViewGroup) vChips.getTag();
            for (int i = 0; i < chips.getChildCount(); i++) {
                View c = chips.getChildAt(i);
                boolean active = (cat == null && i == 0) || (cat != null && ((TextView) c).getText().toString().equals(cat));
                c.setBackgroundDrawable(Ui.roundStroke(active ? Ui.PRIMARY_CONTAINER : Ui.WHITE,
                        active ? Ui.PRIMARY : Ui.OUTLINE_VARIANT, 16, this));
                ((TextView) c).setTextColor(active ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
            }
        }
        for (final JSONObject l : allLessons) {
            if (cat != null && !cat.equals(l.optString("category", "其他"))) continue;
            final String title = l.optString("title", "视频");
            final String url = l.optString("url", "");
            final String desc = l.optString("desc", "");
            final String category = l.optString("category", "其他");
            LinearLayout card = Ui.card(MainActivity.this);
            card.addView(Ui.text(MainActivity.this, "▶ " + title + "  ·  " + category, 15, Ui.ON_SURFACE, true));
            if (desc.length() > 0) {
                TextView d = Ui.text(MainActivity.this, desc, 12.5f, Ui.ON_SURFACE_VARIANT, false);
                d.setPadding(0, Ui.dp(MainActivity.this, 4), 0, 0);
                card.addView(d);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(MainActivity.this, 10);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Intent it = new Intent(MainActivity.this, VideoActivity.class);
                    it.putExtra("title", title);
                    it.putExtra("url", url.startsWith("http") ? url : BASE + url);
                    startActivity(it);
                }
            });
            vList.addView(card, lp);
        }
    }

    /* ------------------------------------------------------------ books */

    private View buildBooks() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 24));
        root.addView(sectionHead("电子课本"));
        root.addView(Ui.text(this, "新版北师大版 7-9 年级，点开直接阅读。", 12.5f, Ui.ON_SURFACE_VARIANT, false));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(list);
        sv.addView(root);

        list.addView(Ui.text(this, "正在加载课本列表…", 13, Ui.ON_SURFACE_VARIANT, false));

        Net.get(BASE + "data/books.json", new Net.Cb() {
            public void done(String body, Exception error) {
                list.removeAllViews();
                if (body == null) {
                    list.addView(Ui.text(MainActivity.this, "课本列表加载失败：" + (error == null ? "网络错误" : error.getMessage()), 13, Ui.ERROR, false));
                    return;
                }
                try {
                    JSONArray arr = new JSONObject(body).getJSONArray("books");
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject b = arr.getJSONObject(i);
                        final String title = b.optString("title", "课本");
                        final String url = b.optString("url", "");
                        final String desc = b.optString("desc", "");
                        LinearLayout card = Ui.card(MainActivity.this);
                        card.addView(Ui.text(MainActivity.this, "▤ " + title, 15, Ui.ON_SURFACE, true));
                        if (desc.length() > 0) {
                            TextView d = Ui.text(MainActivity.this, desc, 12.5f, Ui.ON_SURFACE_VARIANT, false);
                            d.setPadding(0, Ui.dp(MainActivity.this, 4), 0, 0);
                            card.addView(d);
                        }
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = Ui.dp(MainActivity.this, 10);
                        card.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                Intent it = new Intent(MainActivity.this, PdfActivity.class);
                                it.putExtra("title", title);
                                it.putExtra("url", BASE + url);
                                startActivity(it);
                            }
                        });
                        list.addView(card, lp);
                    }
                } catch (Exception e) {
                    list.addView(Ui.text(MainActivity.this, "课本数据解析失败：" + e.getMessage(), 13, Ui.ERROR, false));
                }
            }
        });
        return sv;
    }
}
