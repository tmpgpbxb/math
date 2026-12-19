package com.gpbxbxh.math;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
    private int homeSeq = 0;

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
        Updater.onResume(this);
        updateStreak();
        refreshHome();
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
        if (streakTxt != null) streakTxt.setText("🔥 " + streak);
        if (xpTxt != null) xpTxt.setText("⚡ " + sp.getInt("xp", 0));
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
        if ("blue".equals(name)) return Ui.BLUE;
        if ("yellow".equals(name)) return Ui.YELLOW;
        if ("orange".equals(name)) return Ui.ORANGE;
        if ("purple".equals(name)) return Ui.PURPLE;
        return Ui.PRIMARY;
    }

    private int unitDark(String name) {
        if ("yellow".equals(name)) return 0xFF6B4E00;
        return 0xFFFFFFFF;
    }

    private int unitLight(String name) {
        if ("blue".equals(name)) return Ui.SECONDARY_CONTAINER;
        if ("yellow".equals(name)) return Ui.TERTIARY_CONTAINER;
        if ("purple".equals(name)) return 0xFFF4E6FF;
        if ("orange".equals(name)) return 0xFFFFEDD5;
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
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34));
        logoLp.rightMargin = Ui.dp(this, 8);
        bar.addView(logo, logoLp);
        bar.addView(Ui.text(this, "狗屁数学", 21, Ui.ON_SURFACE, true));
        View sp = new View(this);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        streakTxt = Ui.text(this, "🔥 1", 14, 0xFFFF9600, true);
        streakTxt.setBackgroundDrawable(Ui.round(0xFFFFF1C2, 16, this));
        streakTxt.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        bar.addView(streakTxt);
        xpTxt = Ui.text(this, "⚡ 0", 14, 0xFF1CB0F6, true);
        xpTxt.setBackgroundDrawable(Ui.round(Ui.SECONDARY_CONTAINER, 16, this));
        xpTxt.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        xlp.leftMargin = Ui.dp(this, 6);
        bar.addView(xpTxt, xlp);
        TextView settings = Ui.text(this, "⚙", 20, Ui.ON_SURFACE_VARIANT, true);
        settings.setPadding(Ui.dp(this, 12), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));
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
        final int seq = ++homeSeq;
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 28));

        // ---- Duolingo-style hero: mascot + encouragement + daily goal ----
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackgroundDrawable(Ui.round(Ui.PRIMARY_CONTAINER, 24, this));
        hero.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
        android.widget.ImageView owl = new android.widget.ImageView(this);
        owl.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(Ui.dp(this, 66), Ui.dp(this, 66));
        olp.rightMargin = Ui.dp(this, 14);
        hero.addView(owl, olp);
        LinearLayout hcol = new LinearLayout(this);
        hcol.setOrientation(LinearLayout.VERTICAL);
        hcol.addView(Ui.text(this, "继续学习吧！", 22, Ui.ON_PRIMARY_CONTAINER, true));
        SharedPreferences sp = prefs();
        int done = sp.getStringSet("done_lessons", new HashSet<String>()).size();
        TextView hs = Ui.text(this, "已学完 " + done + " 个课时 · 每个课时 = 例题 + 课后练习 + 互动题", 12.5f, Ui.ON_PRIMARY_CONTAINER, false);
        hs.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        hcol.addView(hs);
        // daily goal bar: 3 lessons a day
        int todayDone = sp.getInt("today_done", 0);
        if (!todayKey().equals(sp.getString("today_day", ""))) todayDone = 0;
        android.widget.ProgressBar goal = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        goal.setMax(3);
        goal.setProgress(Math.min(3, todayDone));
        hcol.addView(goal, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 8)));
        TextView gl = Ui.text(this, "今日目标 " + Math.min(3, todayDone) + "/3 课时 · 完成得 ⚡ XP", 11.5f, Ui.ON_PRIMARY_CONTAINER, false);
        gl.setPadding(0, Ui.dp(this, 4), 0, 0);
        hcol.addView(gl);
        hero.addView(hcol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(hero);

        root.addView(Ui.spacer(this, 16));
        LinearLayout pathHead = Ui.row(this);
        pathHead.addView(Ui.text(this, "学习路径", 19, Ui.ON_SURFACE, true));
        View phsp = new View(this);
        pathHead.addView(phsp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView refresh = Ui.text(this, "刷新", 13, Ui.PRIMARY, true);
        refresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { refreshHome(); }
        });
        pathHead.addView(refresh);
        root.addView(pathHead);
        TextView phSub = Ui.text(this, "一个课时一个视频：先看例题，再做课后练习，视频里还会暂停考考你。", 12.5f, Ui.ON_SURFACE_VARIANT, false);
        phSub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        root.addView(phSub);

        final LinearLayout pathBox = new LinearLayout(this);
        pathBox.setOrientation(LinearLayout.VERTICAL);
        pathBox.addView(Ui.text(this, "正在加载课时…", 13, Ui.ON_SURFACE_VARIANT, false));
        root.addView(pathBox);

        // ---- more features: Duolingo-style quick cards ----
        root.addView(Ui.spacer(this, 20));
        root.addView(Ui.text(this, "更多玩法", 19, Ui.ON_SURFACE, true));
        root.addView(Ui.spacer(this, 8));
        LinearLayout grid1 = new LinearLayout(this);
        grid1.setOrientation(LinearLayout.HORIZONTAL);
        grid1.addView(quickCard("✎", "10000+ 题库", "简单 / 中等 / 进阶 · 跳题", Ui.PRIMARY, Ui.ON_PRIMARY, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, BankActivity.class)); }
        }), quickLp(0));
        grid1.addView(quickCard("模", "考试模拟", "186 套卷 · 交卷后看答案", Ui.BLUE, Ui.ON_PRIMARY, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, ExamActivity.class)); }
        }), quickLp(10));
        root.addView(grid1);
        root.addView(Ui.spacer(this, 10));
        LinearLayout grid2 = new LinearLayout(this);
        grid2.setOrientation(LinearLayout.HORIZONTAL);
        grid2.addView(quickCard("△", "数学画板", "点 / 线 / 圆 · 拖动联动", Ui.PURPLE, Ui.ON_PRIMARY, new Runnable() {
            public void run() { showTab(1); }
        }), quickLp(0));
        grid2.addView(quickCard("▤", "电子课本", "北师大版 7-9 年级", Ui.ORANGE, Ui.ON_PRIMARY, new Runnable() {
            public void run() { showTab(4); }
        }), quickLp(10));
        root.addView(grid2);
        root.addView(Ui.spacer(this, 10));
        LinearLayout grid3 = new LinearLayout(this);
        grid3.setOrientation(LinearLayout.HORIZONTAL);
        grid3.addView(quickCard("★", "知识清单", "7-9 年级公式速记", Ui.YELLOW, 0xFF6B4E00, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, KnowledgeActivity.class)); }
        }), quickLp(0));
        grid3.addView(quickCard("✎", "课后习题", "课本原文 · 教师答案", 0xFF1CB0F6, Ui.ON_PRIMARY, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, ExercisesActivity.class)); }
        }), quickLp(10));
        root.addView(grid3);

        sv.addView(root);

        // load learning path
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
                    int unitNo = 0;
                    for (int u = 0; units != null && u < units.length(); u++) {
                        JSONObject unit = units.optJSONObject(u);
                        if (unit == null) continue;
                        JSONArray ls = unit.optJSONArray("lessons");
                        if (ls == null || ls.length() == 0) continue;
                        unitNo++;
                        String colorName = unit.optString("color", "green");
                        int uc = unitColor(colorName);
                        int ud = unitDark(colorName);
                        int ul = unitLight(colorName);
                        // unit header
                        LinearLayout uh = new LinearLayout(MainActivity.this);
                        uh.setOrientation(LinearLayout.HORIZONTAL);
                        uh.setGravity(Gravity.CENTER_VERTICAL);
                        uh.setPadding(0, Ui.dp(MainActivity.this, 10), 0, Ui.dp(MainActivity.this, 6));
                        TextView badge = Ui.text(MainActivity.this, "单元 " + unitNo, 12, ud, true);
                        badge.setBackgroundDrawable(Ui.round(uc, 14, MainActivity.this));
                        badge.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 5));
                        uh.addView(badge);
                        TextView ut = Ui.text(MainActivity.this, " " + unit.optString("title", ""), 17, Ui.ON_SURFACE, true);
                        uh.addView(ut);
                        View usp = new View(MainActivity.this);
                        uh.addView(usp, new LinearLayout.LayoutParams(0, 1, 1));
                        uh.addView(Ui.text(MainActivity.this, ls.length() + " 课时", 12, Ui.ON_SURFACE_VARIANT, false));
                        LinearLayout uhWrap = new LinearLayout(MainActivity.this);
                        uhWrap.setOrientation(LinearLayout.VERTICAL);
                        uhWrap.setBackgroundDrawable(Ui.round(ul, 18, MainActivity.this));
                        uhWrap.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 12));
                        uhWrap.addView(uh);
                        pathBox.addView(uhWrap, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        // nodes
                        for (int i = 0; i < ls.length(); i++) {
                            final JSONObject l = ls.optJSONObject(i);
                            if (l == null) continue;
                            final String id = l.optString("id", "");
                            boolean isDone = doneSet.contains(id);
                            // connector
                            View line = new View(MainActivity.this);
                            line.setBackgroundColor(0xFFE5E5E5);
                            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 18));
                            llp.gravity = Gravity.CENTER_HORIZONTAL;
                            pathBox.addView(line, llp);
                            // node row (alternate left/right for a path feel)
                            LinearLayout row = new LinearLayout(MainActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            int side = (i % 2 == 0) ? 1 : 0;
                            if (side == 1) {
                                View spc = new View(MainActivity.this);
                                row.addView(spc, new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 14), 1));
                            }
                            LinearLayout node = new LinearLayout(MainActivity.this);
                            node.setOrientation(LinearLayout.VERTICAL);
                            node.setGravity(Gravity.CENTER_HORIZONTAL);
                            node.setPadding(Ui.dp(MainActivity.this, 6), 0, Ui.dp(MainActivity.this, 6), 0);
                            TextView circle = Ui.text(MainActivity.this, isDone ? "✓" : "▶", 26, isDone ? Ui.ON_PRIMARY : Ui.ON_PRIMARY, true);
                            circle.setGravity(Gravity.CENTER);
                            circle.setBackgroundDrawable(isDone
                                    ? Ui.round(Ui.PRIMARY, 40, MainActivity.this)
                                    : (i == 0 || doneSet.contains(id) ? Ui.round(uc, 40, MainActivity.this) : Ui.round(Ui.BLUE, 40, MainActivity.this)));
                            circle.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 68), Ui.dp(MainActivity.this, 68)));
                            circle.setElevation(Ui.dp(MainActivity.this, 3));
                            node.addView(circle);
                            String ttl = l.optString("title", "课时");
                            TextView nt = Ui.text(MainActivity.this, ttl, 15, Ui.ON_SURFACE, true);
                            nt.setPadding(0, Ui.dp(MainActivity.this, 6), 0, 0);
                            node.addView(nt);
                            TextView nd = Ui.text(MainActivity.this, l.optString("desc", ""), 11.5f, Ui.ON_SURFACE_VARIANT, false);
                            nd.setGravity(Gravity.CENTER);
                            nd.setPadding(0, Ui.dp(MainActivity.this, 2), 0, 0);
                            node.addView(nd);
                            int secs = (int) Math.round(l.optDouble("duration", 0));
                            TextView nm = Ui.text(MainActivity.this, (secs > 0 ? String.format("%d:%02d", secs / 60, secs % 60) + " · " : "") + "+" + l.optInt("xp", 20) + " XP" + (isDone ? " · 已完成" : ""), 11, isDone ? Ui.PRIMARY_DARK : Ui.BLUE, true);
                            nm.setPadding(0, Ui.dp(MainActivity.this, 2), 0, 0);
                            node.addView(nm);
                            node.setOnClickListener(new View.OnClickListener() {
                                public void onClick(View v) { openLesson(l); }
                            });
                            row.addView(node);
                            if (side == 0) {
                                View spc = new View(MainActivity.this);
                                row.addView(spc, new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 14), 1));
                            }
                            pathBox.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                        }
                        pathBox.addView(Ui.spacer(MainActivity.this, 6));
                    }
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

    private View quickCard(String glyph, String title, String sub, int bg, int fg, final Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(Ui.round(bg, 20, this));
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        TextView g = Ui.text(this, glyph, 24, fg, true);
        card.addView(g);
        TextView t = Ui.text(this, title, 15, fg, true);
        t.setPadding(0, Ui.dp(this, 6), 0, 0);
        card.addView(t);
        TextView s = Ui.text(this, sub, 11.5f, fg, false);
        s.setAlpha(0.9f);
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

    private View buildVideo() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 24));
        root.addView(sectionHead("课时视频"));
        root.addView(Ui.text(this, "一个课时一个视频：知识讲解 → 例题精讲 → 互动题 → 课后练习 → 小结；可以在看视频时答题，也能下载对应 PPT。", 13, Ui.ON_SURFACE_VARIANT, false));
        root.addView(Ui.spacer(this, 10));
        vChips = new HorizontalScrollView(this);
        vChips.setHorizontalScrollBarEnabled(false);
        root.addView(vChips);
        vList = new LinearLayout(this);
        vList.setOrientation(LinearLayout.VERTICAL);
        vList.setPadding(0, Ui.dp(this, 10), 0, 0);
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
                    allLessons.clear();
                    for (int u = 0; units != null && u < units.length(); u++) {
                        JSONObject unit = units.optJSONObject(u);
                        if (unit == null) continue;
                        JSONArray ls = unit.optJSONArray("lessons");
                        for (int i = 0; ls != null && i < ls.length(); i++) {
                            JSONObject l = ls.optJSONObject(i);
                            if (l == null) continue;
                            if (l.optString("grade", "").length() == 0) l.put("grade", unit.optString("title", ""));
                            l.put("unitColor", unit.optString("color", "green"));
                            allLessons.add(l);
                        }
                    }
                    buildVCats();
                    applyCat(null);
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
            chip.setPadding(Ui.dp(this, 13), Ui.dp(this, 7), Ui.dp(this, 13), Ui.dp(this, 7));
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
                c.setBackgroundDrawable(Ui.round(active ? Ui.PRIMARY_CONTAINER : Ui.WHITE, 16, this));
                if (!active) c.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));
                ((TextView) c).setTextColor(active ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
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
            int light = unitLight(l.optString("unitColor", "green"));
            int dark = unitDark(l.optString("unitColor", "green"));
            LinearLayout card = Ui.card(MainActivity.this);
            LinearLayout row = Ui.row(MainActivity.this);
            TextView play = Ui.text(MainActivity.this, isDone ? "✓" : "▶", 22, Ui.ON_PRIMARY, true);
            play.setGravity(Gravity.CENTER);
            play.setBackgroundDrawable(Ui.round(isDone ? Ui.PRIMARY : color, 30, MainActivity.this));
            play.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 52), Ui.dp(MainActivity.this, 52)));
            row.addView(play);
            LinearLayout col = new LinearLayout(MainActivity.this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = Ui.dp(MainActivity.this, 12);
            TextView tt = Ui.text(MainActivity.this, title, 16, Ui.ON_SURFACE, true);
            col.addView(tt);
            TextView sub = Ui.text(MainActivity.this, l.optString("grade", "") + " · " + l.optString("subtitle", ""), 12, Ui.ON_SURFACE_VARIANT, false);
            sub.setPadding(0, Ui.dp(MainActivity.this, 2), 0, 0);
            col.addView(sub);
            TextView meta = Ui.text(MainActivity.this, desc + " · +" + l.optInt("xp", 20) + " XP" + (isDone ? " · 已完成" : ""), 11.5f, isDone ? Ui.PRIMARY_DARK : Ui.BLUE, true);
            meta.setPadding(0, Ui.dp(MainActivity.this, 4), 0, 0);
            col.addView(meta);
            row.addView(col, clp);
            card.addView(row);
            LinearLayout tags = Ui.row(MainActivity.this);
            tags.setPadding(0, Ui.dp(MainActivity.this, 10), 0, 0);
            TextView pptTag = Ui.text(MainActivity.this, "PPT 可下载", 11, dark, true);
            pptTag.setBackgroundDrawable(Ui.round(light, 12, MainActivity.this));
            pptTag.setPadding(Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4));
            tags.addView(pptTag);
            TextView quizTag = Ui.text(MainActivity.this, "视频内互动答题", 11, Ui.ON_SECONDARY_CONTAINER, true);
            quizTag.setBackgroundDrawable(Ui.round(Ui.SECONDARY_CONTAINER, 12, MainActivity.this));
            quizTag.setPadding(Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4));
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            qlp.leftMargin = Ui.dp(MainActivity.this, 6);
            tags.addView(quizTag, qlp);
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
