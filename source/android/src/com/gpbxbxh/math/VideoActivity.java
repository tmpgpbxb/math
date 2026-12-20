package com.gpbxbxh.math;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lesson player (v3.0, Duolingo-style):
 *  - streams immediately (cached copy used when present), remembers position;
 *  - chapters (知识讲解 / 例题精讲 / 互动 / 课后练习 / 小结) + -10s/+10s + speed + fullscreen;
 *  - interactive quizzes pause the video at their timestamp, give instant feedback and +XP;
 *  - completion marks the lesson done (+XP) and updates the learning path;
 *  - PPT download (system DownloadManager) and optional offline video cache.
 */
public class VideoActivity extends Activity {
    private static final String PREFS = "gpbxb_prefs";
    private final float[] speeds = {1.0f, 1.25f, 1.5f, 2.0f};
    private int speedIndex = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private FrameLayout root;
    private LinearLayout mainCol, infoBox, bar, controls, fsTop, fsPanel;
    private ImageView fsExit, fsPlay;
    private TextView fsTitle;
    private SeekBar fsSeek;
    private TextView fsTime, fsSpeed, fsChapter;
    private LinearLayout fsChapterWrap;
    private VideoView videoView;
    private MediaPlayer player;
    private FrameLayout stage;
    private LinearLayout loadingBox;
    private TextView statusTxt, sizeLabel, timeLabel, speedBtn, chapterLabel, cacheBtn, pptBtn;
    private ImageView bigPlay;
    private ProgressBar loadingBar;
    private SeekBar seekBar;
    private LinearLayout chapterRow, quizRow;
    private ScrollView quizOverlay, doneOverlay;
    private LinearLayout quizCol, quizOptions, doneCol;
    private TextView quizTag, quizQ, quizFeedback, quizContinue, quizFeedback2;

    private JSONObject lesson;
    private JSONArray quizzes, sections;
    private String lessonId = "", title = "课时视频", url = "", ppt = "", grade = "";
    private final List<Integer> answered = new ArrayList<Integer>();
    private final List<Integer> handled = new ArrayList<Integer>();
    private int quizIndex = -1;
    private boolean dragging = false, landscape = false, prepared = false, quizActive = false, doneShown = false;
    private int duration = 0;
    private boolean firstCompletion = false;
    private long lastSave = 0;
    private String dlRel = null;
    private BroadcastReceiver dlReceiver;
    private boolean dlRegistered = false;

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    private static String todayKey() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return String.format("%04d%02d%02d", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    private static String fmt(int ms) {
        if (ms < 0) ms = 0;
        int s = ms / 1000;
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    private void toast(String s) { try { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {} }

    private final Runnable ticker = new Runnable() {
        public void run() {
            if (videoView != null && prepared) {
                int pos = videoView.getCurrentPosition();
                int dur = videoView.getDuration();
                if (dur > 0 && duration <= 0) duration = dur;
                if (!dragging && dur > 0) {
                    seekBar.setMax(dur);
                    seekBar.setProgress(pos);
                    timeLabel.setText(fmt(pos) + " / " + fmt(dur));
                    if (fsSeek != null) { fsSeek.setMax(dur); fsSeek.setProgress(pos); fsTime.setText(fmt(pos) + " / " + fmt(dur)); }
                }
                bigPlay.setVisibility(videoView.isPlaying() || quizActive || doneShown ? View.GONE : View.VISIBLE);
                if (fsPlay != null) fsPlay.setImageResource(videoView.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
                if (chapterLabel != null && sections != null) {
                    String cur = "";
                    for (int i = 0; i < sections.length(); i++) {
                        JSONObject s = sections.optJSONObject(i);
                        if (s != null && pos >= (int) (s.optDouble("t", 0) * 1000)) cur = s.optString("title", "");
                    }
                    if (cur.length() > 0 && !cur.equals(chapterLabel.getText().toString())) chapterLabel.setText(cur);
                    if (fsChapter != null) {
                        fsChapter.setText(cur);
                        fsChapterWrap.setVisibility(View.GONE);
                    }
                    highlightChapter(pos);
                }
                // interactive quizzes: pause when reaching their timestamp
                if (!quizActive && !doneShown && quizzes != null && videoView.isPlaying()) {
                    for (int i = 0; i < quizzes.length(); i++) {
                        if (answered.contains(i) || handled.contains(i)) continue;
                        int t = (int) (quizzes.optJSONObject(i).optDouble("t", 0) * 1000);
                        if (pos >= t && pos < t + 1800) {
                            showQuiz(i);
                            break;
                        }
                    }
                }
                long now = System.currentTimeMillis();
                if (now - lastSave > 3000 && !quizActive && !doneShown) {
                    lastSave = now;
                    if (pos > 2000 && pos < dur - 2000) prefs().edit().putInt("vpos_" + lessonId, pos).apply();
                }
            }
            ui.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (RootGuard.enforce(this)) return;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        title = getIntent().getStringExtra("title") == null ? "课时视频" : getIntent().getStringExtra("title");
        url = getIntent().getStringExtra("url") == null ? "" : getIntent().getStringExtra("url");
        lessonId = getIntent().getStringExtra("id") == null ? "" : getIntent().getStringExtra("id");
        String lj = getIntent().getStringExtra("lesson");
        if (lj != null) {
            try {
                lesson = new JSONObject(lj);
                title = lesson.optString("title", title);
                String u = lesson.optString("url", "");
                if (u.length() > 0 && !u.startsWith("http")) url = MainActivity.BASE + u;
                ppt = lesson.optString("ppt", "");
                grade = lesson.optString("grade", "");
                quizzes = lesson.optJSONArray("quizzes");
                sections = lesson.optJSONArray("sections");
                if (lessonId.length() == 0) lessonId = lesson.optString("id", "");
            } catch (Exception ignored) {}
        }
        if (url.startsWith("videos/") || url.startsWith("pptx/")) url = MainActivity.BASE + url;
        try { answeredFromPrefs(); } catch (Exception ignored) {}

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.SURFACE);
        mainCol = new LinearLayout(this);
        mainCol.setOrientation(LinearLayout.VERTICAL);
        mainCol.setBackgroundColor(Ui.SURFACE);

        // ---------------- top bar ----------------
        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        bar.setBackgroundColor(Ui.SURFACE);
        ImageView back = Ui.iconButton(this, R.drawable.ic_back, Ui.ON_SURFACE);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        TextView titleTv = Ui.text(this, title, 16, Ui.ON_SURFACE, true);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(titleTv, tlp);
        if (ppt != null && ppt.length() > 0) {
            pptBtn = Ui.text(this, "PPT", 13, Ui.ON_TERTIARY_CONTAINER, true);
            pptBtn.setBackgroundDrawable(Ui.ripple(Ui.TERTIARY_CONTAINER, 8, this));
            pptBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            pptBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { downloadPpt(); } });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.leftMargin = Ui.dp(this, 4);
            bar.addView(pptBtn, plp);
        }
        ImageView full = Ui.iconButton(this, R.drawable.ic_fullscreen, Ui.ON_SURFACE_VARIANT);
        full.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggleOrientation(); } });
        bar.addView(full);
        mainCol.addView(bar);

        // ---------------- video stage ----------------
        stage = new FrameLayout(this);
        stage.setBackgroundColor(0xFF000000);
        videoView = new VideoView(this);
        stage.addView(videoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        videoView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { togglePlay(); }
        });

        loadingBox = new LinearLayout(this);
        loadingBox.setOrientation(LinearLayout.VERTICAL);
        loadingBox.setGravity(Gravity.CENTER);
        loadingBox.setBackgroundColor(0xCC000000);
        statusTxt = Ui.text(this, "正在准备视频…", 14, 0xFFFFFFFF, false);
        statusTxt.setGravity(Gravity.CENTER);
        loadingBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loadingBar.setMax(100);
        loadingBar.setProgress(0);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 8));
        plp.topMargin = Ui.dp(this, 12);
        sizeLabel = Ui.text(this, "", 12, 0xFFCCCCCC, false);
        sizeLabel.setGravity(Gravity.CENTER);
        loadingBox.addView(statusTxt);
        loadingBox.addView(loadingBar, plp);
        loadingBox.addView(sizeLabel);
        stage.addView(loadingBox, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // chapter label pill
        chapterLabel = Ui.text(this, "", 12, 0xFFFFFFFF, true);
        chapterLabel.setBackgroundDrawable(Ui.round(0xCC000000, 12, this));
        chapterLabel.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 12);
        clp.topMargin = Ui.dp(this, 10);
        stage.addView(chapterLabel, clp);

        // big play button
        bigPlay = new ImageView(this);
        bigPlay.setImageResource(R.drawable.ic_play);
        bigPlay.setColorFilter(0xFFFFFFFF);
        bigPlay.setScaleType(ImageView.ScaleType.CENTER);
        bigPlay.setBackgroundDrawable(Ui.round(0x99000000, 44, this));
        bigPlay.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20));
        bigPlay.setLayoutParams(new FrameLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78), Gravity.CENTER));
        bigPlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { togglePlay(); } });
        stage.addView(bigPlay);
        mainCol.addView(stage);
        applyLayout();

        // ---------------- controls ----------------
        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(Ui.SURFACE);
        controls.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 6));

        seekBar = new SeekBar(this);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) { timeLabel.setText(fmt(progress) + " / " + fmt(duration)); if (fsTime != null) fsTime.setText(fmt(progress) + " / " + fmt(duration)); }
            }
            public void onStartTrackingTouch(SeekBar sb) { dragging = true; }
            public void onStopTrackingTouch(SeekBar sb) {
                dragging = false;
                videoView.seekTo(sb.getProgress());
                if (videoView.isPlaying()) { videoView.start(); applySpeed(); }
            }
        });
        controls.addView(seekBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView play = Ui.iconButton(this, R.drawable.ic_play, Ui.ON_SURFACE);
        play.setTag("play");
        play.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { togglePlay(); } });
        row.addView(play);
        TextView minus = Ui.text(this, "-10s", 12, Ui.ON_SURFACE_VARIANT, true);
        minus.setPadding(Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6));
        minus.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { seekBy(-10000); }
        });
        row.addView(minus);
        TextView plus = Ui.text(this, "+10s", 12, Ui.ON_SURFACE_VARIANT, true);
        plus.setPadding(Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6));
        plus.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { seekBy(10000); }
        });
        row.addView(plus);
        timeLabel = Ui.text(this, "00:00 / 00:00", 11.5f, Ui.ON_SURFACE_VARIANT, false);
        row.addView(timeLabel);
        View sp = new View(this);
        row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        speedBtn = Ui.text(this, "1.0x", 12, Ui.BLUE, true);
        speedBtn.setPadding(Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6));
        speedBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { cycleSpeed(); }
        });
        row.addView(speedBtn);
        cacheBtn = Ui.text(this, "缓存", 12, Ui.PRIMARY_DARK, true);
        cacheBtn.setPadding(Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        cacheBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cacheVideo(); } });
        row.addView(cacheBtn);
        controls.addView(row);

        // chapter chips
        chapterRow = new LinearLayout(this);
        chapterRow.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView chs = new HorizontalScrollView(this);
        chs.setHorizontalScrollBarEnabled(false);
        chs.addView(chapterRow);
        chapterRow.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 2));
        controls.addView(chs);
        buildChapterChips();

        // quiz chips
        quizRow = new LinearLayout(this);
        quizRow.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView qhs = new HorizontalScrollView(this);
        qhs.setHorizontalScrollBarEnabled(false);
        qhs.addView(quizRow);
        qhs.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
        controls.addView(qhs);
        buildQuizChips();
        mainCol.addView(controls);

        // info box
        infoBox = new LinearLayout(this);
        infoBox.setOrientation(LinearLayout.VERTICAL);
        infoBox.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 22));
        if (lesson != null) {
            infoBox.addView(Ui.text(this, grade + " · " + lesson.optString("chapter", ""), 12.5f, Ui.ON_SURFACE_VARIANT, true));
            TextView sub = Ui.text(this, lesson.optString("subtitle", ""), 17, Ui.ON_SURFACE, true);
            sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            infoBox.addView(sub);
            TextView desc = Ui.text(this, lesson.optString("desc", "") + "\n看完视频后可以在学习路径看到完成标记；答对互动题额外 +5 XP。", 12.5f, Ui.ON_SURFACE_VARIANT, false);
            desc.setLineSpacing(Ui.dp(this, 2), 1.05f);
            infoBox.addView(desc);
            LinearLayout acts = new LinearLayout(this);
            acts.setOrientation(LinearLayout.HORIZONTAL);
            acts.setPadding(0, Ui.dp(this, 10), 0, 0);
            if (ppt != null && ppt.length() > 0) {
                TextView dl = Ui.button(this, "下载本节 PPT", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
                dl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                dl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { downloadPpt(); } });
                acts.addView(dl);
            }
            TextView tips = Ui.text(this, "看视频时遇到互动题会自动暂停，答完继续播放", 11.5f, Ui.ON_SURFACE_VARIANT, false);
            tips.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), 0, 0);
            acts.addView(tips);
            infoBox.addView(acts);
        }
        mainCol.addView(infoBox);
        root.addView(mainCol, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // ---------------- fullscreen overlays (clean chrome) ----------------
        fsTop = new LinearLayout(this);
        fsTop.setOrientation(LinearLayout.HORIZONTAL);
        fsTop.setGravity(Gravity.CENTER_VERTICAL);
        fsTop.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 8));
        fsTop.setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xCC000000, 0x00000000}));
        fsExit = new ImageView(this);
        fsExit.setImageResource(R.drawable.ic_back);
        fsExit.setColorFilter(0xFFFFFFFF);
        fsExit.setScaleType(ImageView.ScaleType.CENTER);
        fsExit.setBackgroundDrawable(Ui.ripple(0x66000000, 20, this));
        fsExit.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        fsExit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setFullscreen(false); } });
        LinearLayout.LayoutParams exlp = new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38));
        fsTop.addView(fsExit, exlp);
        fsTitle = Ui.text(this, title, 15, 0xFFFFFFFF, true);
        fsTitle.setSingleLine(true);
        fsTitle.setEllipsize(TextUtils.TruncateAt.END);
        fsTitle.setShadowLayer(3f, 0f, 1f, 0x99000000);
        LinearLayout.LayoutParams ftlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ftlp.leftMargin = Ui.dp(this, 10);
        fsTop.addView(fsTitle, ftlp);
        fsChapterWrap = new LinearLayout(this);
        fsChapterWrap.setOrientation(LinearLayout.HORIZONTAL);
        fsChapterWrap.setBackgroundDrawable(Ui.round(0x99000000, 12, this));
        fsChapterWrap.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        fsChapter = Ui.text(this, "", 11.5f, 0xFFFFFFFF, true);
        fsChapterWrap.addView(fsChapter);
        fsChapterWrap.setVisibility(View.GONE);
        fsTop.addView(fsChapterWrap);
        root.addView(fsTop, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        fsPanel = new LinearLayout(this);
        fsPanel.setOrientation(LinearLayout.VERTICAL);
        fsPanel.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 12));
        fsPanel.setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xE6000000, 0x99000000}));
        fsSeek = new SeekBar(this);
        fsSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) { timeLabel.setText(fmt(progress) + " / " + fmt(duration)); fsTime.setText(fmt(progress) + " / " + fmt(duration)); }
            }
            public void onStartTrackingTouch(SeekBar sb) { dragging = true; }
            public void onStopTrackingTouch(SeekBar sb) {
                dragging = false;
                videoView.seekTo(sb.getProgress());
                if (videoView.isPlaying()) { videoView.start(); applySpeed(); }
            }
        });
        fsPanel.addView(fsSeek, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout fsRow = new LinearLayout(this);
        fsRow.setOrientation(LinearLayout.HORIZONTAL);
        fsRow.setGravity(Gravity.CENTER_VERTICAL);
        fsPlay = new ImageView(this);
        fsPlay.setImageResource(R.drawable.ic_play);
        fsPlay.setColorFilter(0xFFFFFFFF);
        fsPlay.setScaleType(ImageView.ScaleType.CENTER);
        fsPlay.setBackgroundDrawable(Ui.ripple(0x33FFFFFF, 20, this));
        fsPlay.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        fsPlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { togglePlay(); } });
        fsRow.addView(fsPlay, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        TextView fMinus = Ui.text(this, "-10s", 12, 0xFFFFFFFF, true);
        fMinus.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        fMinus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seekBy(-10000); } });
        fsRow.addView(fMinus);
        TextView fPlus = Ui.text(this, "+10s", 12, 0xFFFFFFFF, true);
        fPlus.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        fPlus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { seekBy(10000); } });
        fsRow.addView(fPlus);
        fsTime = Ui.text(this, "00:00 / 00:00", 12, 0xFFDDDDDD, false);
        fsTime.setPadding(Ui.dp(this, 6), 0, 0, 0);
        fsRow.addView(fsTime);
        fsRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        fsSpeed = Ui.text(this, "1.0x", 12, 0xFFFFFFFF, true);
        fsSpeed.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        fsSpeed.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cycleSpeed(); } });
        fsRow.addView(fsSpeed);
        TextView fExit = Ui.text(this, "退出全屏", 12, 0xFFFFFFFF, true);
        fExit.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
        fExit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setFullscreen(false); } });
        fsRow.addView(fExit);
        fsPanel.addView(fsRow);
        fsPanel.setVisibility(View.GONE);
        root.addView(fsPanel, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        // ---------------- quiz overlay (full screen) ----------------
        quizOverlay = new ScrollView(this);
        quizOverlay.setBackgroundColor(Ui.SURFACE);
        quizOverlay.setVisibility(View.GONE);
        quizCol = new LinearLayout(this);
        quizCol.setOrientation(LinearLayout.VERTICAL);
        quizCol.setPadding(Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 28));
        quizTag = Ui.text(this, "互动题 · 答对 +5 XP", 13, Ui.BLUE_T, true);
        quizTag.setBackgroundDrawable(Ui.round(Ui.SECONDARY_CONTAINER, 14, this));
        quizTag.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        quizCol.addView(quizTag);
        quizQ = Ui.text(this, "", 24, Ui.ON_SURFACE, true);
        quizQ.setLineSpacing(Ui.dp(this, 3), 1.08f);
        quizQ.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 14));
        quizCol.addView(quizQ);
        quizOptions = new LinearLayout(this);
        quizOptions.setOrientation(LinearLayout.VERTICAL);
        quizCol.addView(quizOptions);
        quizFeedback2 = Ui.text(this, "", 14, Ui.ON_SURFACE, false);
        quizFeedback2.setVisibility(View.GONE);
        quizFeedback2.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4), 0);
        quizFeedback2.setLineSpacing(Ui.dp(this, 2), 1.06f);
        quizCol.addView(quizFeedback2);
        quizContinue = Ui.button(this, "继续观看", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
        quizContinue.setVisibility(View.GONE);
        quizContinue.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeQuiz(true); } });
        LinearLayout.LayoutParams qclp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qclp.topMargin = Ui.dp(this, 16);
        quizCol.addView(quizContinue, qclp);
        TextView skip = Ui.text(this, "先跳过这题，继续看视频", 13, Ui.ON_SURFACE_VARIANT, true);
        skip.setPadding(0, Ui.dp(this, 16), 0, 0);
        skip.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeQuiz(true); } });
        quizCol.addView(skip);
        quizOverlay.addView(quizCol);
        root.addView(quizOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // ---------------- completion overlay ----------------
        doneOverlay = new ScrollView(this);
        doneOverlay.setBackgroundColor(Ui.SURFACE);
        doneOverlay.setVisibility(View.GONE);
        doneCol = new LinearLayout(this);
        doneCol.setOrientation(LinearLayout.VERTICAL);
        doneCol.setGravity(Gravity.CENTER_HORIZONTAL);
        doneCol.setPadding(Ui.dp(this, 24), Ui.dp(this, 70), Ui.dp(this, 24), Ui.dp(this, 28));
        root.addView(doneOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
        try { setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT); } catch (Exception ignored) {}

        // ---------------- player wiring ----------------
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            public void onPrepared(MediaPlayer mp) {
                player = mp;
                prepared = true;
                duration = videoView.getDuration();
                loadingBox.setVisibility(View.GONE);
                applySpeed();
                int pos = prefs().getInt("vpos_" + lessonId, 0);
                if (pos > 3000 && pos < duration - 5000) {
                    videoView.seekTo(pos);
                    toast("已从上次位置继续播放（" + fmt(pos) + "）");
                }
                videoView.start();
                ui.removeCallbacks(ticker);
                ui.post(ticker);
            }
        });
        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer mp) {
                bigPlay.setVisibility(View.VISIBLE);
                markDone();
            }
        });
        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer mp, int what, int extra) {
                loadingBox.setVisibility(View.VISIBLE);
                loadingBar.setVisibility(View.GONE);
                statusTxt.setText("播放出错（" + what + "/" + extra + "）\n可点「缓存」重试，或检查网络");
                sizeLabel.setText("");
                return true;
            }
        });

        if (url == null || url.length() == 0) {
            statusTxt.setText("视频地址为空");
            return;
        }
        final String rel = url.startsWith(MainActivity.BASE) ? url.substring(MainActivity.BASE.length()) : url;
        dlRel = rel;
        registerDlReceiver();
        final File cached = Store.local(this, "videos", url);
        if (Store.has(cached)) {
            loadingBox.setVisibility(View.GONE);
            cacheBtn.setText("已缓存");
            startPlay(cached.getAbsolutePath());
        } else {
            // stream immediately; offline caching is optional (缓存 button)
            statusTxt.setText("正在加载视频…");
            loadingBar.setVisibility(View.GONE);
            videoView.setVideoURI(Uri.parse(url));
            if (DownloadService.isDownloading(rel)) {
                cacheBtn.setText("缓存中 " + Math.max(0, DownloadService.percent) + "%");
            }
        }
    }

    private void answeredFromPrefs() {
        String s = prefs().getString("quiz_" + lessonId, "");
        if (s == null || s.length() == 0) return;
        for (String p : s.split(",")) {
            try { answered.add(Integer.parseInt(p.trim())); } catch (Exception ignored) {}
        }
    }

    private void saveAnswered() {
        StringBuilder sb = new StringBuilder();
        for (int i : answered) { if (sb.length() > 0) sb.append(","); sb.append(i); }
        prefs().edit().putString("quiz_" + lessonId, sb.toString()).apply();
    }

    private void applyLayout() {
        if (stage == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int rw = root != null && root.getWidth() > 0 ? root.getWidth() : sw;
        int rh = root != null && root.getHeight() > 0 ? root.getHeight() : sh;
        ViewGroup.LayoutParams lp = stage.getLayoutParams();
        if (landscape) {
            if (bar != null) bar.setVisibility(View.GONE);
            if (controls != null) controls.setVisibility(View.GONE);
            if (infoBox != null) infoBox.setVisibility(View.GONE);
            if (chapterLabel != null) chapterLabel.setVisibility(View.GONE);
            if (fsTop != null) fsTop.setVisibility(View.GONE);
            if (fsPanel != null) fsPanel.setVisibility(View.VISIBLE);
            if (root != null) root.setBackgroundColor(0xFF000000);
            lp.height = LinearLayout.LayoutParams.MATCH_PARENT;
            stage.setLayoutParams(lp);
            // fit the 16:9 video inside the full screen with black bars, never stretch
            int vw = rw, vh = (int) (rw * 9f / 16f + 0.5f);
            if (vh > rh) { vh = rh; vw = (int) (rh * 16f / 9f + 0.5f); }
            videoView.setLayoutParams(new FrameLayout.LayoutParams(vw, vh, Gravity.CENTER));
        } else {
            if (bar != null) bar.setVisibility(View.VISIBLE);
            if (controls != null) controls.setVisibility(View.VISIBLE);
            if (infoBox != null) infoBox.setVisibility(View.VISIBLE);
            if (chapterLabel != null) chapterLabel.setVisibility(View.VISIBLE);
            if (fsTop != null) fsTop.setVisibility(View.GONE);
            if (fsPanel != null) fsPanel.setVisibility(View.GONE);
            if (root != null) root.setBackgroundColor(Ui.SURFACE);
            lp.height = (int) (rw * 9f / 16f + 0.5f);
            stage.setLayoutParams(lp);
            videoView.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
    }

    private void startPlay(String path) {
        try {
            loadingBox.setVisibility(View.VISIBLE);
            loadingBar.setVisibility(View.GONE);
            statusTxt.setText("正在加载视频…");
            videoView.setVideoPath(path);
        } catch (Exception e) {
            statusTxt.setText("播放失败：" + e.getMessage());
        }
    }

    private void togglePlay() {
        if (!prepared || quizActive || doneShown) return;
        if (videoView.isPlaying()) { videoView.pause(); bigPlay.setVisibility(View.VISIBLE); }
        else { videoView.start(); applySpeed(); bigPlay.setVisibility(View.GONE); }
    }

    private void seekBy(int delta) {
        if (!prepared || quizActive || doneShown) return;
        int pos = Math.max(0, Math.min(duration, videoView.getCurrentPosition() + delta));
        videoView.seekTo(pos);
        if (videoView.isPlaying()) { videoView.start(); applySpeed(); }
    }

    private void applySpeed() {
        if (player == null || Build.VERSION.SDK_INT < 23) return;
        try { player.setPlaybackParams(player.getPlaybackParams().setSpeed(speeds[speedIndex])); } catch (Exception ignored) {}
    }

    /* ------------------------------------------------------------ chapters / quizzes */

    private void buildChapterChips() {
        chapterRow.removeAllViews();
        if (sections == null) return;
        for (int i = 0; i < sections.length(); i++) {
            final JSONObject s = sections.optJSONObject(i);
            if (s == null) continue;
            final int t = (int) (s.optDouble("t", 0) * 1000);
            TextView c = Ui.text(this, s.optString("title", ""), 12, Ui.ON_SURFACE_VARIANT, true);
            c.setPadding(Ui.dp(this, 11), Ui.dp(this, 5), Ui.dp(this, 11), Ui.dp(this, 5));
            c.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 14, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 6);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!prepared || quizActive || doneShown) return;
                    videoView.seekTo(t);
                    if (videoView.isPlaying()) { videoView.start(); applySpeed(); } else { videoView.start(); applySpeed(); }
                }
            });
            chapterRow.addView(c, lp);
        }
    }

    private void highlightChapter(int pos) {
        if (chapterRow == null || sections == null) return;
        int cur = -1;
        for (int i = 0; i < sections.length() && i < chapterRow.getChildCount(); i++) {
            JSONObject s = sections.optJSONObject(i);
            if (s != null && pos >= (int) (s.optDouble("t", 0) * 1000)) cur = i;
        }
        for (int i = 0; i < chapterRow.getChildCount(); i++) {
            View v = chapterRow.getChildAt(i);
            if (!(v instanceof TextView)) continue;
            boolean on = i == cur;
            v.setBackgroundDrawable(on ? Ui.round(Ui.PRIMARY_CONTAINER, 14, this) : Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 14, this));
            ((TextView) v).setTextColor(on ? Ui.ON_PRIMARY_CONTAINER : Ui.ON_SURFACE_VARIANT);
        }
    }

    private void buildQuizChips() {
        quizRow.removeAllViews();
        if (quizzes == null || quizzes.length() == 0) return;
        for (int i = 0; i < quizzes.length(); i++) {
            final int idx = i;
            boolean ok = answered.contains(i);
            TextView c = Ui.text(this, (ok ? "" : "") + "互动题 " + (i + 1), 12, ok ? Ui.PRIMARY_DARK : Ui.BLUE_T, true);
            c.setBackgroundDrawable(Ui.round(ok ? Ui.PRIMARY_CONTAINER : Ui.SECONDARY_CONTAINER, 14, this));
            c.setPadding(Ui.dp(this, 11), Ui.dp(this, 5), Ui.dp(this, 11), Ui.dp(this, 5));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 6);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!prepared || doneShown || quizActive) return;
                    JSONObject q = quizzes.optJSONObject(idx);
                    int t = (int) (q.optDouble("t", 0) * 1000);
                    videoView.seekTo(t);
                    if (!answered.contains(idx)) { showQuiz(idx); }
                    else if (videoView.isPlaying()) { videoView.start(); applySpeed(); }
                }
            });
            quizRow.addView(c, lp);
        }
    }

    private void showQuiz(final int idx) {
        if (quizActive || doneShown || quizzes == null || idx < 0 || idx >= quizzes.length()) return;
        final JSONObject q = quizzes.optJSONObject(idx);
        if (q == null) return;
        quizIndex = idx;
        if (landscape) setFullscreen(false);
        quizActive = true;
        try { getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); } catch (Exception ignored) {}
        try { if (videoView.isPlaying()) videoView.pause(); } catch (Exception ignored) {}
        bigPlay.setVisibility(View.GONE);
        quizOptions.removeAllViews();
        quizTag.setText("互动题 " + (idx + 1) + " / " + quizzes.length() + " · 答对 +" + q.optInt("xp", 5) + " XP");
        quizQ.setText(q.optString("q", ""));
        final JSONArray opts = q.optJSONArray("options");
        final int ans = q.optInt("answer", 0);
        final List<TextView> views = new ArrayList<TextView>();
        for (int i = 0; i < (opts == null ? 0 : opts.length()); i++) {
            final int oi = i;
            TextView o = Ui.text(this, "ABCD".charAt(i) + ". " + opts.optString(i), 18, Ui.ON_SURFACE, false);
            o.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
            o.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, this));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            olp.topMargin = Ui.dp(this, 10);
            views.add(o);
            o.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (quizFeedback2.getVisibility() == View.VISIBLE) return;
                    boolean right = oi == ans;
                    for (int k = 0; k < views.size(); k++) {
                        if (k == ans) views.get(k).setBackgroundDrawable(Ui.roundStroke(Ui.PRIMARY_CONTAINER, Ui.PRIMARY, 16, VideoActivity.this));
                        else if (k == oi) views.get(k).setBackgroundDrawable(Ui.roundStroke(Ui.ERROR_CONTAINER, Ui.ERROR, 16, VideoActivity.this));
                        else views.get(k).setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 16, VideoActivity.this));
                    }
                    quizFeedback2.setVisibility(View.VISIBLE);
                    quizFeedback2.setTextColor(right ? Ui.PRIMARY_DARK : Ui.ERROR);
                    quizFeedback2.setText((right ? "回答正确！" : "✗ 再想想～ 正确答案是 " + "ABCD".charAt(ans) + "。")
                            + "\n" + q.optString("explain", ""));
                    if (right && !answered.contains(idx)) {
                        answered.add(idx);
                        saveAnswered();
                        addXp(q.optInt("xp", 5));
                        buildQuizChips();
                        quizTag.setText("互动题 " + (idx + 1) + " / " + quizzes.length() + " · 已答对 +" + q.optInt("xp", 5) + " XP");
                    }
                    quizContinue.setVisibility(View.VISIBLE);
                }
            });
            quizOptions.addView(o, olp);
        }
        quizFeedback2.setVisibility(View.GONE);
        quizContinue.setVisibility(View.GONE);
        quizOverlay.setVisibility(View.VISIBLE);
        quizOverlay.scrollTo(0, 0);
    }

    private void closeQuiz(boolean resume) {
        if (quizIndex >= 0 && !answered.contains(quizIndex)) handled.add(quizIndex);
        quizOverlay.setVisibility(View.GONE);
        quizActive = false;
        quizIndex = -1;
        try { getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE); } catch (Exception ignored) {}
        if (resume && prepared && !videoView.isPlaying()) {
            videoView.start();
            applySpeed();
        }
    }

    private void addXp(int xp) {
        SharedPreferences sp = prefs();
        sp.edit().putInt("xp", sp.getInt("xp", 0) + xp).apply();
    }

    /* ------------------------------------------------------------ completion */

    private void markDone() {
        if (doneShown) return;
        doneShown = true;
        SharedPreferences sp = prefs();
        Set<String> done = new HashSet<String>(sp.getStringSet("done_lessons", new HashSet<String>()));
        firstCompletion = !done.contains(lessonId);
        int xp = lesson == null ? 20 : lesson.optInt("xp", 20);
        if (firstCompletion) {
            done.add(lessonId);
            int newXp = sp.getInt("xp", 0) + xp;
            int td = todayKey().equals(sp.getString("today_day", "")) ? sp.getInt("today_done", 0) : 0;
            sp.edit().putStringSet("done_lessons", done).putInt("xp", newXp)
                    .putString("today_day", todayKey()).putInt("today_done", td + 1).apply();
        }
        sp.edit().remove("vpos_" + lessonId).apply();
        showDone();
    }

    private void showDone() {
        doneCol.removeAllViews();
        doneCol.addView(Ui.logo(this, 84));
        TextView h = Ui.text(this, "本节完成！", 30, Ui.ON_SURFACE, true);
        h.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
        doneCol.addView(h);
        int xp = lesson == null ? 20 : lesson.optInt("xp", 20);
        TextView sub = Ui.text(this, title, 15, Ui.ON_SURFACE_VARIANT, true);
        doneCol.addView(sub);
        TextView gain = Ui.text(this, (firstCompletion ? "+" + xp + " XP" : "复习完成（不重复加 XP）") + "\n例题 · 互动 · 课后练习全部完成", 15, Ui.PRIMARY_DARK, true);
        gain.setGravity(Gravity.CENTER);
        gain.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 8));
        doneCol.addView(gain);
        TextView replay = Ui.button(this, "重播本节", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        replay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                doneOverlay.setVisibility(View.GONE);
                doneShown = false;
                videoView.seekTo(0);
                videoView.start();
                applySpeed();
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 18);
        doneCol.addView(replay, rlp);
        TextView back = Ui.button(this, "返回学习路径", Ui.PRIMARY, 0xFF3F8F00, Ui.ON_PRIMARY);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 10);
        doneCol.addView(back, blp);
        doneOverlay.addView(doneCol);
        doneOverlay.setVisibility(View.VISIBLE);
        doneOverlay.scrollTo(0, 0);
    }

    /* ------------------------------------------------------------ downloads */

    private void downloadPpt() {
        if (ppt == null || ppt.length() == 0) { toast("本节暂无 PPT"); return; }
        String u = ppt.startsWith("http") ? ppt : MainActivity.BASE + ppt;
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(u));
            req.setTitle(title + " · 课件 PPT");
            req.setDescription("狗屁数学课时课件（PPT）");
            req.setMimeType("application/vnd.openxmlformats-officedocument.presentationml.presentation");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            String fn = "gpbxb-" + (lessonId.length() > 0 ? lessonId : "lesson") + ".pptx";
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn);
            dm.enqueue(req);
            toast("PPT 开始下载，完成后在「下载」中打开");
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
            } catch (Exception e2) {
                toast("下载 PPT 失败：" + e.getMessage());
            }
        }
    }

    private void cacheVideo() {
        if (dlRel == null || dlRel.length() == 0) { toast("没有可缓存的视频地址"); return; }
        File target = Store.local(this, "videos", url);
        if (Store.has(target)) { toast("视频已缓存，可离线观看"); cacheBtn.setText("已缓存"); return; }
        if (DownloadService.isDownloading(dlRel)) { toast("正在后台缓存视频…"); return; }
        DownloadService.start(this, new String[]{dlRel}, new String[]{"videos"}, new String[]{title});
        cacheBtn.setText("缓存中…");
        toast("已开始后台缓存视频，可退出应用");
    }

    private void registerDlReceiver() {
        if (dlRegistered) return;
        dlReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadService.ACTION_STATE.equals(action)) {
                    if (dlRel != null && dlRel.equals(intent.getStringExtra("url"))) {
                        int pct = intent.getIntExtra("percent", 0);
                        if (pct >= 0) cacheBtn.setText("缓存中 " + pct + "%");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    File target = Store.local(VideoActivity.this, "videos", url);
                    if (Store.has(target)) {
                        cacheBtn.setText("已缓存");
                        toast("视频已缓存，下次将离线播放");
                    } else {
                        cacheBtn.setText("缓存");
                        toast("视频缓存未完成，可稍后重试");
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
    }

    private void cycleSpeed() {
        speedIndex = (speedIndex + 1) % speeds.length;
        String l = speeds[speedIndex] + "x";
        if (speedBtn != null) speedBtn.setText(l);
        if (fsSpeed != null) fsSpeed.setText(l);
        applySpeed();
    }

    private void applyImmersive(boolean on) {
        Window w = getWindow();
        if (on) {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
        } else {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = w.getInsetsController();
                if (c != null) c.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            } else {
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        }
    }

    private void setFullscreen(boolean on) {
        if (landscape == on) return;
        landscape = on;
        setRequestedOrientation(on ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        applyImmersive(on);
        applyLayout();
        if (root != null) {
            root.postDelayed(new Runnable() { public void run() { applyLayout(); if (landscape) applyImmersive(true); } }, 60);
            root.postDelayed(new Runnable() { public void run() { applyLayout(); if (landscape) applyImmersive(true); } }, 320);
        }
    }

    private void toggleOrientation() { setFullscreen(!landscape); }

    @Override
    public void onBackPressed() {
        if (landscape) { setFullscreen(false); return; }
        super.onBackPressed();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && landscape) applyImmersive(true);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (landscape) applyImmersive(true);
        applyLayout();
        if (root != null) root.postDelayed(new Runnable() { public void run() { applyLayout(); if (landscape) applyImmersive(true); } }, 120);
    }

    private void savePosition() {
        try {
            if (prepared && videoView != null && !doneShown && duration > 0) {
                int pos = videoView.getCurrentPosition();
                if (pos > 2000 && pos < duration - 2000) prefs().edit().putInt("vpos_" + lessonId, pos).apply();
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RootGuard.enforce(this)) return;
        Updater.onResume(this);
        if (landscape) applyImmersive(true);
        if (prepared && !quizActive && !doneShown && videoView != null && !videoView.isPlaying()) {
            bigPlay.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Updater.onPause(this);
        savePosition();
        try { if (videoView != null && videoView.isPlaying() && !quizActive && !doneShown) videoView.pause(); } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(ticker);
        savePosition();
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        Updater.stop(this);
        super.onDestroy();
    }
}
