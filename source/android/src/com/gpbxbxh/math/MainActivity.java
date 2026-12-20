package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    // Duolingo-style home / progress
    private TextView streakTxt, xpTxt;
    private ImageView[] navIcons;
    private View[] navPills;
    private int homeSeq = 0;

    // videos
    private final List<JSONObject> allLessons = new ArrayList<JSONObject>();
    private final List<JSONObject> shownLessons = new ArrayList<JSONObject>();
    private String vCat = null;
    private LinearLayout vList;
    private HorizontalScrollView vChips;
    private UnitAccordion videoAcc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (RootGuard.enforce(this)) return;
        cleanOldVideoCache();
        Net.appCtx = getApplicationContext();
        updateStreak();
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
        if (RootGuard.enforce(this)) return;
        Updater.onResume(this);
        updateStreak();
        refreshHome();
    }

    /** v1.0: old cached lesson videos (removed owl mascot / old bitrate) are cleared once. */
    private void cleanOldVideoCache() {
        try {
            SharedPreferences sp = prefs();
            if ("1.0".equals(sp.getString("cache_ver", ""))) return;
            File d = new File(getFilesDir(), "videos");
            if (d.exists()) deleteTree(d);
            sp.edit().putString("cache_ver", "1.0").apply();
        } catch (Exception ignored) {}
    }

    private static void deleteTree(File f) {
        try {
            if (f.isDirectory()) {
                File[] fs = f.listFiles();
                if (fs != null) for (File c : fs) deleteTree(c);
            }
            f.delete();
        } catch (Exception ignored) {}
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("gpbxb_prefs", Context.MODE_PRIVATE);
    }

    private static String todayKey() {
        Calendar c = Calendar.getInstance();
        return String.format("%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    private static String yesterdayKey() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -1);
        return String.format("%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /** Streak + XP shown in the top bar (Duolingo-style). */
    private void updateStreak() {
        SharedPreferences sp = prefs();
        String today = todayKey();
        String last = sp.getString("last_day", "");
        int streak = sp.getInt("streak", 0);
        if (!today.equals(last)) {
            if (last.equals(yesterdayKey())) streak = Math.max(1, streak + 1);
            else streak = 1;
            sp.edit().putString("last_day", today).putInt("streak", streak).apply();
        } else if (streak <= 0) {
            streak = 1;
            sp.edit().putInt("streak", streak).apply();
        }
        if (streakTxt != null) streakTxt.setText(String.valueOf(streak));
        if (xpTxt != null) xpTxt.setText(String.valueOf(sp.getInt("xp", 0)));
    }

    private void refreshHome() {
        panels[0] = buildHome();
        if (current == 0) {
            content.removeAllViews();
            View p = panels[0];
            content.addView(p, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    private int unitColor(String name) {
        if ("blue".equals(name)) return Ui.SECONDARY_CONTAINER;
        if ("yellow".equals(name)) return Ui.TERTIARY_CONTAINER;
        if ("purple".equals(name)) return Ui.TERTIARY_CONTAINER;
        if ("orange".equals(name)) return Ui.SECONDARY_CONTAINER;
        return Ui.PRIMARY_CONTAINER;
    }

    private int unitDark(String name) {
        if ("blue".equals(name)) return Ui.ON_SECONDARY_CONTAINER;
        if ("yellow".equals(name)) return Ui.ON_TERTIARY_CONTAINER;
        if ("purple".equals(name)) return Ui.ON_TERTIARY_CONTAINER;
        if ("orange".equals(name)) return Ui.ON_SECONDARY_CONTAINER;
        return Ui.ON_PRIMARY_CONTAINER;
    }

    private int unitLight(String name) {
        if ("blue".equals(name)) return Ui.SECONDARY_CONTAINER;
        if ("yellow".equals(name)) return Ui.TERTIARY_CONTAINER;
        if ("purple".equals(name)) return Ui.TERTIARY_CONTAINER;
        if ("orange".equals(name)) return Ui.SECONDARY_CONTAINER;
        return Ui.PRIMARY_CONTAINER;
    }

    private void openLesson(JSONObject l) {
        Intent it = new Intent(MainActivity.this, VideoActivity.class);
        it.putExtra("lesson", l.toString());
        it.putExtra("title", l.optString("title", "课时视频"));
        String u = l.optString("url", "");
        it.putExtra("url", u.startsWith("http") ? u : BASE + u);
        it.putExtra("id", l.optString("id", ""));
        startActivity(it);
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
        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        bar.setBackgroundColor(Ui.SURFACE);
        bar.addView(Ui.logo(this, 36));
        TextView title = Ui.text(this, "狗屁数学", 20, Ui.ON_SURFACE, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(this, 8);
        bar.addView(title, tlp);
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        // streak chip
        LinearLayout sc = Ui.row(this);
        sc.setBackgroundDrawable(Ui.round(Ui.SURFACE_CONTAINER_HIGH, 16, this));
        sc.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        sc.addView(Ui.icon(this, R.drawable.ic_fire, 0xFFB35400, 16));
        streakTxt = Ui.text(this, "1", 13, Ui.ON_SURFACE, true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(this, 2);
        sc.addView(streakTxt, slp);
        bar.addView(sc);
        // xp chip
        LinearLayout xc = Ui.row(this);
        xc.setBackgroundDrawable(Ui.round(Ui.SURFACE_CONTAINER_HIGH, 16, this));
        xc.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        xc.addView(Ui.icon(this, R.drawable.ic_bolt, Ui.PRIMARY, 16));
        xpTxt = Ui.text(this, "0", 13, Ui.ON_SURFACE, true);
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        xlp.leftMargin = Ui.dp(this, 2);
        xc.addView(xpTxt, xlp);
        LinearLayout.LayoutParams xclp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        xclp.leftMargin = Ui.dp(this, 6);
        bar.addView(xc, xclp);
        ImageView settings = Ui.iconButton(this, R.drawable.ic_settings, Ui.ON_SURFACE_VARIANT);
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
        nav.setBackgroundColor(Ui.SURFACE);
        nav.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 10));
        int[] icons = {R.drawable.ic_home, R.drawable.ic_board, R.drawable.ic_quiz, R.drawable.ic_video, R.drawable.ic_book};
        String[] labels = {"首页", "画板", "题库", "视频", "课本"};
        navItems = new TextView[glyphsLen(icons)];
        navIcons = new ImageView[icons.length];
        navPills = new View[icons.length];
        for (int i = 0; i < icons.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 2), 0, 0);
            item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            FrameLayout pill = new FrameLayout(this);
            pill.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 32)));
            ImageView ic = Ui.icon(this, icons[i], Ui.ON_SURFACE_VARIANT, 24);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24), Gravity.CENTER);
            pill.addView(ic, ilp);
            item.addView(pill);
            TextView label = Ui.text(this, labels[i], 12, Ui.ON_SURFACE_VARIANT, false);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(this, 2), 0, 0);
            item.addView(label);
            navItems[i] = label;
            navIcons[i] = ic;
            navPills[i] = pill;
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showTab(idx); }
            });
            nav.addView(item);
        }
        return nav;
    }

    private static int glyphsLen(int[] a) { return a.length; }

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
            boolean on = i == idx;
            navItems[i].setTextColor(on ? Ui.ON_SURFACE : Ui.ON_SURFACE_VARIANT);
            navItems[i].setTypeface(android.graphics.Typeface.create("sans-serif", on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
            if (navIcons != null && i < navIcons.length) {
                navIcons[i].setColorFilter(on ? Ui.ON_SECONDARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
            }
            if (navPills != null && i < navPills.length) {
                navPills[i].setBackgroundDrawable(on ? Ui.round(Ui.SECONDARY_CONTAINER, 16, this) : null);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (RootGuard.isBlocked()) { finishAffinity(); return; }
        // Mandatory update: the blocking dialog must not be bypassed with BACK.
        if (Updater.isForceBlocking()) return;
        if (current != 0) { showTab(0); } else { super.onBackPressed(); }
    }

    /* ------------------------------------------------------------ home */

    private View buildHome() {
        final int seq = ++homeSeq;
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.SURFACE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 96));

        // ---- M3 tonal hero: G mascot + greeting + daily goal ----
        LinearLayout hero = Ui.tonalCard(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(Ui.logo(this, 68));
        LinearLayout hcol = new LinearLayout(this);
        hcol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        hclp.leftMargin = Ui.dp(this, 16);
        hcol.addView(Ui.text(this, "继续学习", 22, Ui.ON_SURFACE, true));
        SharedPreferences sp = prefs();
        int doneL = sp.getStringSet("done_lessons", new HashSet<String>()).size();
        TextView hs = Ui.text(this, "已学完 " + doneL + " 个课时 · 一个课时 = 例题 + 课后练习 + 互动", 13, Ui.ON_SURFACE_VARIANT, false);
        hs.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        hcol.addView(hs);
        int todayDone = sp.getInt("today_done", 0);
        if (!todayKey().equals(sp.getString("today_day", ""))) todayDone = 0;
        android.widget.ProgressBar goal = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        goal.setMax(3);
        goal.setProgress(Math.min(3, todayDone));
        try {
            goal.setProgressTintList(ColorStateList.valueOf(Ui.PRIMARY));
            goal.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.SURFACE_CONTAINER_HIGHEST));
        } catch (Exception ignored) {}
        hcol.addView(goal, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 8)));
        TextView gl = Ui.text(this, "今日目标 " + Math.min(3, todayDone) + "/3 课时", 12, Ui.ON_SURFACE_VARIANT, false);
        gl.setPadding(0, Ui.dp(this, 6), 0, 0);
        hcol.addView(gl);
        hero.addView(hcol, hclp);
        root.addView(hero);

        root.addView(Ui.spacer(this, 20));
        // ---- learning path ----
        LinearLayout pathHead = Ui.row(this);
        pathHead.addView(Ui.text(this, "学习路径", 20, Ui.ON_SURFACE, true));
        pathHead.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        ImageView refresh = Ui.iconButton(this, R.drawable.ic_refresh, Ui.ON_SURFACE_VARIANT);
        refresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { refreshHome(); }
        });
        pathHead.addView(refresh);
        root.addView(pathHead);
        TextView phSub = Ui.text(this, "按教材单元折叠展示：点击单元标签展开/收起；每个课时一个视频：知识讲解 → 例题 → 互动 → 课后练习 → 小结。", 13, Ui.ON_SURFACE_VARIANT, false);
        phSub.setLineSpacing(Ui.dp(this, 2), 1.05f);
        phSub.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 12));
        root.addView(phSub);

        final LinearLayout pathBox = new LinearLayout(this);
        pathBox.setOrientation(LinearLayout.VERTICAL);
        TextView loading = Ui.text(this, "正在加载课时…", 13, Ui.ON_SURFACE_VARIANT, false);
        loading.setPadding(0, Ui.dp(this, 8), 0, 0);
        pathBox.addView(loading);
        root.addView(pathBox);

        // ---- more features ----
        root.addView(Ui.spacer(this, 24));
        root.addView(Ui.text(this, "更多功能", 20, Ui.ON_SURFACE, true));
        root.addView(Ui.spacer(this, 10));
        LinearLayout g1 = new LinearLayout(this);
        g1.setOrientation(LinearLayout.HORIZONTAL);
        g1.addView(quickCard(R.drawable.ic_quiz, "500万题库", "10,500 精选 + 同类型生成", Ui.PRIMARY_CONTAINER, Ui.ON_PRIMARY_CONTAINER, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, BankActivity.class)); }
        }), quickLp(0));
        g1.addView(quickCard(R.drawable.ic_trophy, "考试模拟", "1116 套卷 · 交卷后看答案", Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, ExamActivity.class)); }
        }), quickLp(10));
        root.addView(g1);
        root.addView(Ui.spacer(this, 10));
        LinearLayout g2 = new LinearLayout(this);
        g2.setOrientation(LinearLayout.HORIZONTAL);
        g2.addView(quickCard(R.drawable.ic_board, "数学画板", "点 / 线 / 圆 · 拖动联动", Ui.TERTIARY_CONTAINER, Ui.ON_TERTIARY_CONTAINER, new Runnable() {
            public void run() { showTab(1); }
        }), quickLp(0));
        g2.addView(quickCard(R.drawable.ic_book, "电子课本", "北师大版 7-9 年级", Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER, new Runnable() {
            public void run() { showTab(4); }
        }), quickLp(10));
        root.addView(g2);
        root.addView(Ui.spacer(this, 10));
        LinearLayout g3 = new LinearLayout(this);
        g3.setOrientation(LinearLayout.HORIZONTAL);
        g3.addView(quickCard(R.drawable.ic_star, "知识清单", "7-9 年级公式速记", Ui.TERTIARY_CONTAINER, Ui.ON_TERTIARY_CONTAINER, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, KnowledgeActivity.class)); }
        }), quickLp(0));
        g3.addView(quickCard(R.drawable.ic_edit, "课后习题", "课本原文 · 教师答案", Ui.PRIMARY_CONTAINER, Ui.ON_PRIMARY_CONTAINER, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, ExercisesActivity.class)); }
        }), quickLp(10));
        root.addView(g3);

        sv.addView(root);

        // load path (collapsible unit tabs)
        Net.getFresh(BASE + "data/lessons.json?t=" + System.currentTimeMillis(), new Net.Cb() {
            public void done(String body, Exception error) {
                if (seq != homeSeq || isFinishing()) return;
                pathBox.removeAllViews();
                if (body == null) {
                    TextView e = Ui.text(MainActivity.this, "学习路径加载失败：" + (error == null ? "网络错误" : error.getMessage()), 13, Ui.ERROR, false);
                    e.setPadding(0, Ui.dp(MainActivity.this, 8), 0, 0);
                    pathBox.addView(e);
                    return;
                }
                try {
                    JSONObject o = new JSONObject(body);
                    JSONArray units = o.optJSONArray("units");
                    Set<String> doneSet = prefs().getStringSet("done_lessons", new HashSet<String>());
                    new UnitAccordion(pathBox, units, doneSet, "open_home_unit").build();
                } catch (Exception e) {
                    pathBox.addView(Ui.text(MainActivity.this, "学习路径解析失败：" + e.getMessage(), 13, Ui.ERROR, false));
                }
            }
        });
        return sv;
    }

    private LinearLayout.LayoutParams quickLp(int left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(this, left);
        return lp;
    }

    private View quickCard(int iconRes, String title, String sub, int bg, int fg, final Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(Ui.ripple(bg, 16, this));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        card.addView(Ui.icon(this, iconRes, fg, 26));
        TextView t = Ui.text(this, title, 15, fg, true);
        t.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(t);
        TextView s = Ui.text(this, sub, 11.5f, fg, false);
        s.setAlpha(0.85f);
        s.setPadding(0, Ui.dp(this, 2), 0, 0);
        card.addView(s);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { action.run(); }
        });
        return card;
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

    private class UnitAccordion {
        final LinearLayout container;
        final JSONArray units;
        final Set<String> doneSet;
        final String prefKey;
        final List<JSONObject> unitList = new ArrayList<JSONObject>();
        final List<JSONArray> lessonsList = new ArrayList<JSONArray>();
        final List<LinearLayout> cards = new ArrayList<LinearLayout>();
        final List<LinearLayout> heads = new ArrayList<LinearLayout>();
        final List<LinearLayout> bodies = new ArrayList<LinearLayout>();
        final List<ImageView> chevrons = new ArrayList<ImageView>();
        final List<Boolean> built = new ArrayList<Boolean>();
        int open = -1;

        UnitAccordion(LinearLayout container, JSONArray units, Set<String> doneSet, String prefKey) {
            this.container = container; this.units = units; this.doneSet = doneSet; this.prefKey = prefKey;
        }

        void build() {
            container.removeAllViews();
            unitList.clear(); lessonsList.clear(); cards.clear(); heads.clear(); bodies.clear(); chevrons.clear(); built.clear();
            if (units == null) return;
            int unitNo = 0;
            for (int u = 0; u < units.length(); u++) {
                JSONObject unit = units.optJSONObject(u);
                if (unit == null) continue;
                JSONArray ls = unit.optJSONArray("lessons");
                if (ls == null || ls.length() == 0) continue;
                unitList.add(unit); lessonsList.add(ls);
                final int idx = unitNo;
                unitNo++;
                int total = ls.length(), done = 0;
                for (int i = 0; i < total; i++) {
                    JSONObject l = ls.optJSONObject(i);
                    if (l != null && doneSet.contains(l.optString("id", ""))) done++;
                }
                int uc = unitColor(unit.optString("color", "green"));
                int ud = unitDark(unit.optString("color", "green"));
                final LinearLayout wrap = new LinearLayout(MainActivity.this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.setBackgroundDrawable(Ui.rippleStroke(Ui.SURFACE_CONTAINER_LOWEST, Ui.OUTLINE_VARIANT, 16, MainActivity.this));
                final LinearLayout head = new LinearLayout(MainActivity.this);
                head.setOrientation(LinearLayout.HORIZONTAL);
                head.setGravity(Gravity.CENTER_VERTICAL);
                head.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 10), Ui.dp(MainActivity.this, 12));
                head.setBackgroundDrawable(Ui.ripple(Ui.SURFACE_CONTAINER_LOWEST, 16, MainActivity.this));
                TextView badge = Ui.text(MainActivity.this, "单元 " + (idx + 1), 11, ud, true);
                badge.setBackgroundDrawable(Ui.round(uc, 8, MainActivity.this));
                badge.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 3), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 3));
                head.addView(badge);
                TextView title = Ui.text(MainActivity.this, "  " + unit.optString("title", ""), 16, Ui.ON_SURFACE, true);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = Ui.dp(MainActivity.this, 6);
                head.addView(title, tlp);
                TextView cnt = Ui.text(MainActivity.this, done + "/" + total, 12, done > 0 && done == total ? Ui.PRIMARY : Ui.ON_SURFACE_VARIANT, true);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.leftMargin = Ui.dp(MainActivity.this, 6);
                head.addView(cnt, clp);
                ImageView chev = Ui.icon(MainActivity.this, R.drawable.ic_chevron, Ui.ON_SURFACE_VARIANT, 22);
                LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 22), Ui.dp(MainActivity.this, 22));
                chlp.leftMargin = Ui.dp(MainActivity.this, 4);
                head.addView(chev, chlp);
                wrap.addView(head);
                final LinearLayout body = new LinearLayout(MainActivity.this);
                body.setOrientation(LinearLayout.VERTICAL);
                body.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 2), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 8));
                body.setVisibility(View.GONE);
                wrap.addView(body);
                head.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { toggle(idx); }
                });
                LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                wlp.bottomMargin = Ui.dp(MainActivity.this, 10);
                container.addView(wrap, wlp);
                cards.add(wrap); heads.add(head); bodies.add(body); chevrons.add(chev); built.add(false);
            }
            int want = prefs().getInt(prefKey, -1);
            open = -1;
            if (want >= 0 && want < bodies.size()) openUnit(want, true);
        }

        void toggle(int idx) {
            if (open == idx) {
                closeUnit(idx); open = -1;
                prefs().edit().putInt(prefKey, -1).apply();
            } else {
                if (open >= 0) closeUnit(open);
                openUnit(idx, true); open = idx;
                prefs().edit().putInt(prefKey, idx).apply();
            }
        }

        void openUnit(int idx, boolean scroll) {
            if (!built.get(idx)) { buildRows(idx); built.set(idx, true); }
            bodies.get(idx).setVisibility(View.VISIBLE);
            chevrons.get(idx).setRotation(90f);
            heads.get(idx).setBackgroundDrawable(Ui.ripple(Ui.SECONDARY_CONTAINER, 16, MainActivity.this));
        }

        void closeUnit(int idx) {
            bodies.get(idx).setVisibility(View.GONE);
            chevrons.get(idx).setRotation(0f);
            heads.get(idx).setBackgroundDrawable(Ui.ripple(Ui.SURFACE_CONTAINER_LOWEST, 16, MainActivity.this));
        }

        void buildRows(int idx) {
            JSONObject unit = unitList.get(idx);
            JSONArray ls = lessonsList.get(idx);
            int uc = unitColor(unit.optString("color", "green"));
            int ud = unitDark(unit.optString("color", "green"));
            LinearLayout body = bodies.get(idx);
            body.removeAllViews();
            for (int i = 0; i < ls.length(); i++) {
                final JSONObject l = ls.optJSONObject(i);
                if (l == null) continue;
                String id = l.optString("id", "");
                boolean isDone = doneSet.contains(id);
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 8));
                row.setBackgroundDrawable(Ui.ripple(Ui.SURFACE, 12, MainActivity.this));
                FrameLayout icWrap = new FrameLayout(MainActivity.this);
                icWrap.setBackgroundDrawable(Ui.round(isDone ? Ui.PRIMARY : uc, 20, MainActivity.this));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 40), Ui.dp(MainActivity.this, 40));
                row.addView(icWrap, ilp);
                ImageView ic = Ui.icon(MainActivity.this, isDone ? R.drawable.ic_check : R.drawable.ic_play, isDone ? Ui.ON_PRIMARY : ud, 20);
                icWrap.addView(ic, new FrameLayout.LayoutParams(Ui.dp(MainActivity.this, 20), Ui.dp(MainActivity.this, 20), Gravity.CENTER));
                LinearLayout col = new LinearLayout(MainActivity.this);
                col.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams colp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                colp.leftMargin = Ui.dp(MainActivity.this, 10);
                TextView t = Ui.text(MainActivity.this, l.optString("title", "课时"), 15, Ui.ON_SURFACE, true);
                t.setSingleLine(true);
                t.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(t);
                String sub = l.optString("subtitle", l.optString("desc", ""));
                if (sub.length() > 0) {
                    TextView st = Ui.text(MainActivity.this, sub, 12, Ui.ON_SURFACE_VARIANT, false);
                    st.setSingleLine(true);
                    st.setEllipsize(TextUtils.TruncateAt.END);
                    st.setPadding(0, Ui.dp(MainActivity.this, 1), 0, 0);
                    col.addView(st);
                }
                int secs = (int) Math.round(l.optDouble("duration", 0));
                String meta = (secs > 0 ? String.format("%d:%02d", secs / 60, secs % 60) + " · " : "") + "+" + l.optInt("xp", 20) + " XP";
                if (isDone) meta += " · 已完成";
                if (l.optJSONArray("quizzes") != null && l.optJSONArray("quizzes").length() > 0) meta += " · 含互动题";
                if (l.optString("ppt", "").length() > 0) meta += " · 有 PPT";
                TextView mt = Ui.text(MainActivity.this, meta, 11.5f, isDone ? Ui.PRIMARY : Ui.ON_SURFACE_VARIANT, false);
                mt.setPadding(0, Ui.dp(MainActivity.this, 2), 0, 0);
                col.addView(mt);
                row.addView(col, colp);
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { openLesson(l); }
                });
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = Ui.dp(MainActivity.this, 4);
                body.addView(row, rlp);
            }
        }
    }

    private View buildVideo() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.SURFACE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 100));
        root.addView(Ui.text(this, "课时视频", 22, Ui.ON_SURFACE, true));
        final TextView sub = Ui.text(this, "教材 125 节 · 141 个视频；按单元折叠，点击单元标签展开/收起。一个课时一个视频：知识讲解 → 例题精讲 → 互动答题 → 课后练习 → 小结。", 13, Ui.ON_SURFACE_VARIANT, false);
        sub.setLineSpacing(Ui.dp(this, 2), 1.05f);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        root.addView(sub);
        vList = new LinearLayout(this);
        vList.setOrientation(LinearLayout.VERTICAL);
        vList.setPadding(0, Ui.dp(this, 2), 0, 0);
        root.addView(vList);
        sv.addView(root);

        vList.addView(Ui.text(this, "正在加载课时列表…", 13, Ui.ON_SURFACE_VARIANT, false));

        Net.getFresh(BASE + "data/lessons.json?t=" + System.currentTimeMillis(), new Net.Cb() {
            public void done(String body, Exception error) {
                if (isFinishing()) return;
                vList.removeAllViews();
                if (body == null) {
                    vList.addView(Ui.text(MainActivity.this, "课时列表加载失败：" + (error == null ? "网络错误" : error.getMessage()), 13, Ui.ERROR, false));
                    return;
                }
                try {
                    JSONObject o = new JSONObject(body);
                    JSONArray units = o.optJSONArray("units");
                    int total = 0;
                    for (int u = 0; units != null && u < units.length(); u++) {
                        JSONObject unit = units.optJSONObject(u);
                        JSONArray ls = unit == null ? null : unit.optJSONArray("lessons");
                        if (ls != null) total += ls.length();
                    }
                    sub.setText("共 " + total + " 个视频 · 按教材单元折叠，点击单元标签展开/收起；每个课时一个视频（含互动题与 PPT）。");
                    Set<String> doneSet = prefs().getStringSet("done_lessons", new HashSet<String>());
                    videoAcc = new UnitAccordion(vList, units, doneSet, "open_video_unit");
                    videoAcc.build();
                } catch (Exception e) {
                    vList.addView(Ui.text(MainActivity.this, "课时数据解析失败：" + e.getMessage(), 13, Ui.ERROR, false));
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
        for (JSONObject l : allLessons) cats.add(l.optString("grade", "其他"));
        final List<String> all = new ArrayList<String>();
        all.add(null);
        all.addAll(cats);
        for (int i = 0; i < all.size(); i++) {
            final String t = all.get(i);
            TextView chip = Ui.text(this, t == null ? "全部" : t, 13, Ui.ON_SURFACE_VARIANT, true);
            chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            chip.setBackgroundDrawable(Ui.rippleStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 8, this));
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
                c.setBackgroundDrawable(active ? Ui.ripple(Ui.SECONDARY_CONTAINER, 8, this) : Ui.rippleStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 8, this));
                ((TextView) c).setTextColor(active ? Ui.ON_SECONDARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
            }
        }
        SharedPreferences sp = prefs();
        Set<String> doneSet = sp.getStringSet("done_lessons", new HashSet<String>());
        for (final JSONObject l : allLessons) {
            if (cat != null && !cat.equals(l.optString("grade", "其他"))) continue;
            String title = l.optString("title", "课时");
            String desc = l.optString("desc", "");
            boolean isDone = doneSet.contains(l.optString("id", ""));
            int color = unitColor(l.optString("unitColor", "green"));
            int dark = unitDark(l.optString("unitColor", "green"));
            LinearLayout card = Ui.card(MainActivity.this);
            card.setBackgroundDrawable(Ui.rippleStroke(Ui.SURFACE_CONTAINER_LOWEST, Ui.OUTLINE_VARIANT, 16, MainActivity.this));
            LinearLayout row = Ui.row(MainActivity.this);
            FrameLayout icWrap = new FrameLayout(MainActivity.this);
            icWrap.setBackgroundDrawable(Ui.round(isDone ? Ui.PRIMARY : color, 26, MainActivity.this));
            icWrap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 52), Ui.dp(MainActivity.this, 52)));
            ImageView ic = Ui.icon(MainActivity.this, isDone ? R.drawable.ic_check : R.drawable.ic_play, isDone ? Ui.ON_PRIMARY : dark, 24);
            icWrap.addView(ic, new FrameLayout.LayoutParams(Ui.dp(MainActivity.this, 24), Ui.dp(MainActivity.this, 24), Gravity.CENTER));
            row.addView(icWrap);
            LinearLayout col = new LinearLayout(MainActivity.this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = Ui.dp(MainActivity.this, 12);
            col.addView(Ui.text(MainActivity.this, title, 16, Ui.ON_SURFACE, true));
            TextView sm = Ui.text(MainActivity.this, l.optString("grade", "") + " · " + l.optString("subtitle", ""), 12, Ui.ON_SURFACE_VARIANT, false);
            sm.setPadding(0, Ui.dp(MainActivity.this, 2), 0, 0);
            col.addView(sm);
            TextView meta = Ui.text(MainActivity.this, desc + " · +" + l.optInt("xp", 20) + " XP" + (isDone ? " · 已完成" : ""), 11.5f, Ui.ON_SURFACE_VARIANT, false);
            meta.setPadding(0, Ui.dp(MainActivity.this, 4), 0, 0);
            col.addView(meta);
            row.addView(col, clp);
            card.addView(row);
            LinearLayout tags = Ui.row(MainActivity.this);
            tags.setPadding(0, Ui.dp(MainActivity.this, 10), 0, 0);
            if (l.optString("ppt", "").length() > 0) {
                tags.addView(tagChip(R.drawable.ic_slideshow, "PPT 可下载", Ui.TERTIARY_CONTAINER, Ui.ON_TERTIARY_CONTAINER));
            }
            if (l.optJSONArray("quizzes") != null && l.optJSONArray("quizzes").length() > 0) {
                tags.addView(tagChip(R.drawable.ic_help, "视频内互动答题", Ui.SECONDARY_CONTAINER, Ui.ON_SECONDARY_CONTAINER));
            }
            card.addView(tags);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(MainActivity.this, 10);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openLesson(l); }
            });
            vList.addView(card, lp);
        }
    }

    private View tagChip(int iconRes, String text, int bg, int fg) {
        LinearLayout c = Ui.row(this);
        c.setBackgroundDrawable(Ui.round(bg, 8, this));
        c.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        c.addView(Ui.icon(this, iconRes, fg, 14));
        TextView t = Ui.text(this, text, 11, fg, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 4);
        c.addView(t, lp);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.rightMargin = Ui.dp(this, 6);
        c.setLayoutParams(olp);
        return c;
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
