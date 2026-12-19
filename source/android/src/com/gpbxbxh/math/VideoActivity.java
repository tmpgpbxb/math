package com.gpbxbxh.math;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.File;

/** Video lesson player: local cache, download progress, seek bar, speed, fullscreen. */
public class VideoActivity extends Activity {
    private VideoView videoView;
    private TextView status;
    private TextView playBtn;
    private TextView timeLabel;
    private TextView speedBtn;
    private TextView sizeLabel;
    private SeekBar seekBar;
    private ProgressBar progressBar;
    private LinearLayout loadingBox;
    private MediaPlayer player;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean dragging = false;
    private boolean landscape = false;
    private final float[] speeds = {1.0f, 1.25f, 1.5f, 2.0f};
    private int speedIndex = 0;
    private BroadcastReceiver dlReceiver;
    private boolean dlRegistered = false;
    private String dlRel = null;

    private final Runnable ticker = new Runnable() {
        public void run() {
            if (videoView != null && !dragging) {
                int pos = videoView.getCurrentPosition();
                int dur = videoView.getDuration();
                if (dur > 0) {
                    seekBar.setMax(dur);
                    seekBar.setProgress(pos);
                    timeLabel.setText(fmt(pos) + " / " + fmt(dur));
                }
                playBtn.setText(videoView.isPlaying() ? "❚❚" : "▶");
            }
            ui.postDelayed(this, 500);
        }
    };

    private static String fmt(int ms) {
        int s = ms / 1000;
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    private static String mb(long bytes) {
        return String.format("%.1f MB", bytes / 1048576.0);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final String title = getIntent().getStringExtra("title");
        final String url = getIntent().getStringExtra("url");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B0F14);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        bar.setBackgroundColor(0xFF121821);
        TextView back = Ui.text(this, "←", 22, 0xFFE6EAF2, true);
        back.setPadding(0, 0, Ui.dp(this, 10), 0);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        bar.addView(Ui.text(this, title == null ? "教学视频" : title, 15, 0xFFE6EAF2, true));
        View sp = new View(this);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView full = Ui.text(this, "全屏", 13, 0xFF9EC6FF, true);
        full.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 6), 0);
        full.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleOrientation(); }
        });
        bar.addView(full);
        TextView open = Ui.text(this, "浏览器", 13, 0xFF9EC6FF, true);
        open.setPadding(Ui.dp(this, 10), 0, 0, 0);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception e) { toast("没有可用的浏览器"); }
            }
        });
        bar.addView(open);
        root.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        FrameLayout stage = new FrameLayout(this);
        stage.setBackgroundColor(0xFF000000);
        videoView = new VideoView(this);
        stage.addView(videoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        loadingBox = new LinearLayout(this);
        loadingBox.setOrientation(LinearLayout.VERTICAL);
        loadingBox.setGravity(Gravity.CENTER);
        loadingBox.setBackgroundColor(0xCC000000);
        status = Ui.text(this, "正在准备视频…", 14, 0xFFE6EAF2, false);
        status.setGravity(Gravity.CENTER);
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 220), Ui.dp(this, 8));
        plp.topMargin = Ui.dp(this, 14);
        sizeLabel = Ui.text(this, "", 12, 0xFFB7C0CC, false);
        sizeLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 10);
        loadingBox.addView(status);
        loadingBox.addView(progressBar, plp);
        loadingBox.addView(sizeLabel, slp);
        stage.addView(loadingBox, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(stage, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(0xFF121821);
        controls.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 8));

        seekBar = new SeekBar(this);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) timeLabel.setText(fmt(progress) + " / " + fmt(videoView.getDuration()));
            }
            public void onStartTrackingTouch(SeekBar sb) { dragging = true; }
            public void onStopTrackingTouch(SeekBar sb) {
                dragging = false;
                videoView.seekTo(sb.getProgress());
                if (videoView.isPlaying()) videoView.start();
            }
        });
        controls.addView(seekBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        playBtn = Ui.text(this, "▶", 20, 0xFFE6EAF2, true);
        playBtn.setGravity(Gravity.CENTER);
        playBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        playBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (videoView.isPlaying()) { videoView.pause(); playBtn.setText("▶"); }
                else { videoView.start(); applySpeed(); playBtn.setText("❚❚"); }
            }
        });
        row.addView(playBtn);
        timeLabel = Ui.text(this, "00:00 / 00:00", 12, 0xFFB7C0CC, false);
        row.addView(timeLabel);
        View sp2 = new View(this);
        row.addView(sp2, new LinearLayout.LayoutParams(0, 1, 1f));
        speedBtn = Ui.text(this, "1.0x", 13, 0xFF9EC6FF, true);
        speedBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        speedBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                speedIndex = (speedIndex + 1) % speeds.length;
                speedBtn.setText(speeds[speedIndex] + "x");
                applySpeed();
            }
        });
        row.addView(speedBtn);
        controls.addView(row);
        root.addView(controls, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            public void onPrepared(MediaPlayer mp) {
                player = mp;
                loadingBox.setVisibility(View.GONE);
                applySpeed();
                videoView.start();
                ui.removeCallbacks(ticker);
                ui.post(ticker);
            }
        });
        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer mp) { playBtn.setText("▶"); }
        });
        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer mp, int what, int extra) {
                loadingBox.setVisibility(View.VISIBLE);
                progressBar.setVisibility(View.GONE);
                status.setText("播放出错（" + what + "/" + extra + "），可点右上角用浏览器打开");
                sizeLabel.setText("");
                return true;
            }
        });

        if (url == null || url.length() == 0) { status.setText("视频地址为空"); return; }
        final File target = Store.local(this, "videos", url);
        if (Store.has(target)) {
            sizeLabel.setText("已缓存 " + mb(target.length()));
            startPlay(target);
            return;
        }
        final String rel = url.startsWith(MainActivity.BASE) ? url.substring(MainActivity.BASE.length()) : url;
        dlRel = rel;
        registerDlReceiver(target);
        if (DownloadService.isDownloading(rel)) {
            progressBar.setProgress(Math.max(0, DownloadService.percent));
            status.setText("正在后台下载并缓存视频… " + Math.max(0, DownloadService.percent) + "%（可退出应用）");
            sizeLabel.setText(DownloadService.totalBytes > 0
                    ? mb(DownloadService.doneBytes) + " / " + mb(DownloadService.totalBytes)
                    : mb(DownloadService.doneBytes));
        } else {
            status.setText("已转入后台下载并缓存视频（可退出应用，完成后自动播放）…");
            DownloadService.start(this, new String[]{rel}, new String[]{"videos"}, new String[]{title == null ? "教学视频" : title});
        }
    }

    private void registerDlReceiver(final File target) {
        if (dlRegistered) return;
        dlReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (DownloadService.ACTION_STATE.equals(action)) {
                    if (dlRel != null && dlRel.equals(intent.getStringExtra("url"))) {
                        int pct = intent.getIntExtra("percent", 0);
                        progressBar.setProgress(Math.max(0, pct));
                        long done = intent.getLongExtra("doneBytes", 0);
                        long tot = intent.getLongExtra("totalBytes", 0);
                        sizeLabel.setText(tot > 0 ? mb(done) + " / " + mb(tot) : (done > 0 ? mb(done) : "0%"));
                        status.setText(pct < 0 ? "下载失败，正在切换下载源…" : "正在后台下载并缓存视频… " + pct + "%（可退出应用）");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    if (Store.has(target)) {
                        progressBar.setVisibility(View.GONE);
                        sizeLabel.setText("已缓存 " + mb(target.length()));
                        status.setText("缓存完成，开始播放");
                        startPlay(target);
                    } else {
                        status.setText("下载未完成，可稍后重试，或点右上角用浏览器打开");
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

    private void applySpeed() {
        if (player == null || Build.VERSION.SDK_INT < 23) return;
        try {
            player.setPlaybackParams(player.getPlaybackParams().setSpeed(speeds[speedIndex]));
        } catch (Exception ignored) {}
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    private void toggleOrientation() {
        landscape = !landscape;
        setRequestedOrientation(landscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        if (landscape) getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }

    private void startPlay(File file) {
        try {
            videoView.setVideoPath(file.getAbsolutePath());
        } catch (Exception e) {
            status.setText("播放失败：" + e.getMessage());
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
        if (videoView != null && videoView.isPlaying()) videoView.pause();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(ticker);
        if (videoView != null) videoView.stopPlayback();
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        Updater.stop(this);
        super.onDestroy();
    }
}
