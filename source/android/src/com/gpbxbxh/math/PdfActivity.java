package com.gpbxbxh.math;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In-app PDF reader with pen annotations (stored locally per book). */
public class PdfActivity extends Activity {
    private BroadcastReceiver dlReceiver;
    private boolean dlRegistered = false;
    private String dlRel = null;
    private PageView pageView;
    private TextView status;
    private ProgressBar progressBar;
    private TextView sizeLabel;
    private LinearLayout downloadBox;
    private TextView pageLabel;
    private TextView prevBtn, nextBtn, penBtn, colorBtn;
    private ScrollView scroll;

    private PdfRenderer renderer;
    private ParcelFileDescriptor pfd;
    private int pageCount = 0;
    private int pageIndex = 0;

    private String bookName = "book";
    private String bookKey = "7a";
    private JSONArray ocrPages = null;
    private final Map<Integer, List<List<float[]>>> notes = new HashMap<Integer, List<List<float[]>>>();
    private boolean penMode = false;
    private int colorIndex = 0;
    private static final int[] COLORS = {0xFFD32F2F, 0xFF1976D2, 0xFF2E7D32, 0xFF212121};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (RootGuard.enforce(this)) return;
        final String url = getIntent().getStringExtra("url");
        String title = getIntent().getStringExtra("title");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.SURFACE);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bar.setBackgroundDrawable(Ui.roundStroke(Ui.SURFACE, Ui.OUTLINE_VARIANT, 0, this));
        bar.addView(Ui.text(this, title == null ? "电子课本" : title, 14, Ui.ON_SURFACE, true));
        View sp = new View(this);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView textBtn = Ui.text(this, "文字", 12.5f, Ui.PRIMARY, true);
        textBtn.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        textBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showOcrText(); }
        });
        bar.addView(textBtn);
        TextView saveTip = Ui.text(this, "批注自动保存", 11.5f, Ui.ON_SURFACE_VARIANT, false);
        bar.addView(saveTip);
        root.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        status = Ui.text(this, "正在准备…", 12.5f, Ui.ON_SURFACE_VARIANT, false);
        status.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 4));
        root.addView(status);

        LinearLayout dlBox = new LinearLayout(this);
        dlBox.setOrientation(LinearLayout.HORIZONTAL);
        dlBox.setGravity(Gravity.CENTER_VERTICAL);
        dlBox.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 6));
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        dlBox.addView(progressBar, new LinearLayout.LayoutParams(0, Ui.dp(this, 8), 1f));
        sizeLabel = Ui.text(this, "", 11.5f, Ui.ON_SURFACE_VARIANT, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(this, 10);
        dlBox.addView(sizeLabel, slp);
        root.addView(dlBox);
        dlBox.setVisibility(View.GONE);
        downloadBox = dlBox;

        scroll = new ScrollView(this);
        pageView = new PageView(this);
        pageView.setNoteSaver(new Runnable() {
            public void run() { saveNotes(); }
        });
        scroll.addView(pageView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        penBtn = Ui.button(this, "✎ 批注", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        penBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                penMode = !penMode;
                pageView.setPenMode(penMode);
                penBtn.setText(penMode ? "✎ 批注中" : "✎ 批注");
                penBtn.setBackgroundDrawable(Ui.round(penMode ? Ui.PRIMARY : Ui.SECONDARY_CONTAINER, 24, PdfActivity.this));
                penBtn.setTextColor(penMode ? Ui.ON_PRIMARY : Ui.ON_SECONDARY_CONTAINER);
            }
        });
        tools.addView(penBtn);
        colorBtn = Ui.button(this, "颜色", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 6);
        colorBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                colorIndex = (colorIndex + 1) % COLORS.length;
                pageView.setPenColor(COLORS[colorIndex]);
            }
        });
        tools.addView(colorBtn, clp);
        TextView undo = Ui.button(this, "撤销", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.leftMargin = Ui.dp(this, 6);
        undo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pageView.undo(); saveNotes(); }
        });
        tools.addView(undo, ulp);
        TextView clear = Ui.button(this, "清页", Ui.WHITE, 0xFFEDEDED, Ui.ERROR);
        clear.setBackgroundDrawable(Ui.roundStroke(Ui.WHITE, Ui.OUTLINE_VARIANT, 24, this));
        LinearLayout.LayoutParams clr = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clr.leftMargin = Ui.dp(this, 6);
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pageView.clearPage(); saveNotes(); }
        });
        tools.addView(clear, clr);
        root.addView(tools);

        LinearLayout pager = new LinearLayout(this);
        pager.setOrientation(LinearLayout.HORIZONTAL);
        pager.setGravity(Gravity.CENTER);
        pager.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 16), Ui.dp(this, 10));
        prevBtn = Ui.button(this, "上一页", Ui.SECONDARY_CONTAINER, 0xFFBFCBEA, Ui.ON_SECONDARY_CONTAINER);
        pager.addView(prevBtn);
        pageLabel = Ui.text(this, "— / —", 14, Ui.ON_SURFACE, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 16);
        lp.rightMargin = Ui.dp(this, 16);
        pager.addView(pageLabel, lp);
        nextBtn = Ui.button(this, "下一页", Ui.PRIMARY, 0xFF004494, Ui.ON_PRIMARY);
        pager.addView(nextBtn);
        root.addView(pager);

        prevBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (pageIndex > 0) showPage(pageIndex - 1); }
        });
        nextBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (pageIndex < pageCount - 1) showPage(pageIndex + 1); }
        });

        setContentView(root);

        if (url == null || url.length() == 0) { status.setText("地址为空"); return; }
        final File target = Store.local(this, "pdfs", url);
        bookName = Store.baseName(url);
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("bsd2024-(7a|7b|8a|8b|9a|9b)").matcher(url);
        if (km.find()) bookKey = km.group(1);
        loadNotes();
        if (Store.has(target)) { openPdf(target); return; }
        final String rel = url.startsWith(MainActivity.BASE) ? url.substring(MainActivity.BASE.length()) : url;
        dlRel = rel;
        registerDlReceiver(target);
        downloadBox.setVisibility(View.VISIBLE);
        if (DownloadService.isDownloading(rel)) {
            progressBar.setProgress(Math.max(0, DownloadService.percent));
            sizeLabel.setText(Math.max(0, DownloadService.percent) + "%");
            status.setText("正在后台下载课本… " + Math.max(0, DownloadService.percent) + "%（可退出应用）");
        } else {
            sizeLabel.setText("0%");
            status.setText("已转入后台下载课本（仅首次，之后离线可用；可退出应用）…");
            DownloadService.start(this, new String[]{rel}, new String[]{"pdfs"}, new String[]{bookName});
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
                        String size = tot > 0 ? String.format("%.1f / %.1f MB", done / 1048576.0, tot / 1048576.0)
                                : String.format("%.1f MB", done / 1048576.0);
                        sizeLabel.setText(Math.max(0, pct) + "%  " + size);
                        status.setText(pct < 0 ? "下载失败，正在切换下载源…" : "正在后台下载课本… " + pct + "%（可退出应用）");
                    }
                } else if (DownloadService.ACTION_DONE.equals(action)) {
                    if (Store.has(target)) {
                        downloadBox.setVisibility(View.GONE);
                        openPdf(target);
                    } else {
                        downloadBox.setVisibility(View.GONE);
                        status.setText("下载未完成，可稍后重试");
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

    private int printedPage() {
        int off = 0;
        if ("7a".equals(bookKey)) off = 7;
        else if ("7b".equals(bookKey)) off = 4;
        else if ("8a".equals(bookKey)) off = 9;
        else if ("8b".equals(bookKey)) off = 6;
        else if ("9a".equals(bookKey)) off = 7;
        else if ("9b".equals(bookKey)) off = 4;
        int p = pageIndex + 1 - off;
        return p > 0 ? p : pageIndex + 1;
    }

    private void showOcrText() {
        if (ocrPages != null) { showPageText(); return; }
        status.setText("正在加载本页文字…");
        Net.get(MainActivity.BASE + "data/booktext/" + bookKey + ".json", new Net.Cb() {
            public void done(String body, Exception error) {
                if (body == null) { status.setText("文字加载失败"); return; }
                try {
                    ocrPages = new JSONObject(body).getJSONArray("pages");
                    showPageText();
                } catch (Exception e) { status.setText("文字解析失败：" + e.getMessage()); }
            }
        });
    }

    private void showPageText() {
        String txt = "";
        if (ocrPages != null && pageIndex < ocrPages.length()) txt = ocrPages.optString(pageIndex, "");
        if (txt.length() == 0) txt = "本页没有识别到文字";
        ScrollView sv = new ScrollView(this);
        TextView tv = Ui.text(this, txt, 14, Ui.ON_SURFACE, false);
        tv.setLineSpacing(Ui.dp(this, 3), 1f);
        tv.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        sv.addView(tv);
        new android.app.AlertDialog.Builder(this).setTitle("第 " + printedPage() + " 页 · 课文（AI 识别）")
                .setView(sv).setPositiveButton("关闭", null).show();
    }

    private void openPdf(File file) {
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(pfd);
            pageCount = renderer.getPageCount();
            status.setText("共 " + pageCount + " 页 · 开启「批注」后可在页面上写字");
            showPage(0);
        } catch (Exception e) {
            status.setText("无法打开 PDF：" + e.getMessage());
        }
    }

    private void showPage(int index) {
        if (renderer == null || index < 0 || index >= pageCount) return;
        try {
            PdfRenderer.Page page = renderer.openPage(index);
            int pw = page.getWidth();
            int ph = page.getHeight();
            float scale = 1100f / pw;
            int bw = Math.max(1, (int) (pw * scale));
            int bh = Math.max(1, (int) (ph * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            bmp.eraseColor(Color.WHITE);
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            page.close();
            pageIndex = index;
            List<List<float[]>> strokes = notes.get(index);
            if (strokes == null) { strokes = new ArrayList<List<float[]>>(); notes.put(index, strokes); }
            pageView.setPage(bmp, strokes);
            pageLabel.setText((index + 1) + " / " + pageCount);
            prevBtn.setAlpha(index > 0 ? 1f : 0.4f);
            nextBtn.setAlpha(index < pageCount - 1 ? 1f : 0.4f);
            scroll.scrollTo(0, 0);
        } catch (Exception e) {
            Toast.makeText(this, "渲染失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /* ---------------- annotation storage ---------------- */

    private File notesFile() {
        return new File(Store.dir(this, "annotations"), bookName + ".json");
    }

    private void loadNotes() {
        try {
            File f = notesFile();
            if (!f.exists()) return;
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[(int) f.length()];
            int n = in.read(buf);
            in.close();
            if (n <= 0) return;
            JSONObject root = new JSONObject(new String(buf, 0, n, "UTF-8"));
            JSONObject pages = root.optJSONObject("pages");
            if (pages == null) return;
            for (java.util.Iterator<String> it = pages.keys(); it.hasNext(); ) {
                String key = it.next();
                int pi = Integer.parseInt(key);
                JSONArray arr = pages.getJSONArray(key);
                List<List<float[]>> strokes = new ArrayList<List<float[]>>();
                for (int s = 0; s < arr.length(); s++) {
                    JSONArray pts = arr.getJSONArray(s);
                    List<float[]> stroke = new ArrayList<float[]>();
                    for (int p = 0; p < pts.length(); p++) {
                        JSONArray xy = pts.getJSONArray(p);
                        stroke.add(new float[]{(float) xy.getDouble(0), (float) xy.getDouble(1)});
                    }
                    strokes.add(stroke);
                }
                notes.put(pi, strokes);
            }
        } catch (Exception ignored) {}
    }

    private void saveNotes() {
        try {
            JSONObject root = new JSONObject();
            JSONObject pages = new JSONObject();
            for (Map.Entry<Integer, List<List<float[]>>> e : notes.entrySet()) {
                List<List<float[]>> strokes = e.getValue();
                if (strokes == null || strokes.isEmpty()) continue;
                JSONArray sarr = new JSONArray();
                for (List<float[]> stroke : strokes) {
                    JSONArray parr = new JSONArray();
                    for (float[] xy : stroke) {
                        JSONArray xya = new JSONArray();
                        xya.put(xy[0]);
                        xya.put(xy[1]);
                        parr.put(xya);
                    }
                    sarr.put(parr);
                }
                pages.put(String.valueOf(e.getKey()), sarr);
            }
            root.put("pages", pages);
            File f = notesFile();
            FileOutputStream out = new FileOutputStream(f);
            out.write(root.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception ignored) {}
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
        saveNotes();
    }

    @Override
    protected void onDestroy() {
        if (dlRegistered && dlReceiver != null) {
            try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
            dlRegistered = false;
        }
        saveNotes();
        try {
            if (renderer != null) renderer.close();
            if (pfd != null) pfd.close();
        } catch (Exception ignored) {}
        Updater.stop(this);
        super.onDestroy();
    }

    /* ---------------- drawing view ---------------- */

    private static class PageView extends View {
        private Bitmap bmp;
        private List<List<float[]>> strokes = new ArrayList<List<float[]>>();
        private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint penPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean penMode = false;
        private Runnable saver;
        private List<float[]> current;

        PageView(Context c) {
            super(c);
            penPaint.setStyle(Paint.Style.STROKE);
            penPaint.setStrokeCap(Paint.Cap.ROUND);
            penPaint.setStrokeJoin(Paint.Join.ROUND);
            penPaint.setStrokeWidth(Ui.dp(c, 2.5f));
            penPaint.setColor(0xFFD32F2F);
        }

        void setNoteSaver(Runnable r) { saver = r; }
        void setPenMode(boolean on) { penMode = on; }
        void setPenColor(int color) { penPaint.setColor(color); }
        void setPage(Bitmap b, List<List<float[]>> s) {
            bmp = b;
            strokes = s;
            requestLayout();
            invalidate();
        }
        void undo() {
            if (strokes != null && !strokes.isEmpty()) {
                strokes.remove(strokes.size() - 1);
                invalidate();
                if (saver != null) saver.run();
            }
        }
        void clearPage() {
            if (strokes != null) strokes.clear();
            invalidate();
            if (saver != null) saver.run();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            int h;
            if (bmp != null && bmp.getWidth() > 0) {
                h = (int) (w * (bmp.getHeight() / (float) bmp.getWidth()));
            } else {
                h = MeasureSpec.getSize(heightMeasureSpec);
            }
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (bmp == null) return;
            canvas.drawBitmap(bmp, null, new android.graphics.RectF(0, 0, getWidth(), getHeight()), bmpPaint);
            if (strokes != null) {
                for (List<float[]> stroke : strokes) {
                    if (stroke.size() < 2) continue;
                    Path path = new Path();
                    float[] p0 = stroke.get(0);
                    path.moveTo(p0[0] * getWidth(), p0[1] * getHeight());
                    for (int i = 1; i < stroke.size(); i++) {
                        float[] p = stroke.get(i);
                        path.lineTo(p[0] * getWidth(), p[1] * getHeight());
                    }
                    canvas.drawPath(path, penPaint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!penMode) return super.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    current = new ArrayList<float[]>();
                    current.add(new float[]{e.getX() / getWidth(), e.getY() / getHeight()});
                    if (strokes != null) strokes.add(current);
                    invalidate();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (current != null) {
                        current.add(new float[]{e.getX() / getWidth(), e.getY() / getHeight()});
                        invalidate();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    current = null;
                    if (saver != null) saver.run();
                    break;
            }
            return true;
        }
    }
}
