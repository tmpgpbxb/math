package com.gpbxbxh.math;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Local storage helpers and file downloading. */
public final class Store {
    public interface Cb {
        void done(File file, Exception error);
    }

    public interface Progress {
        void onProgress(int percent, long done, long total);
    }

    private Store() {}

    public static File dir(Context c, String sub) {
        File d = new File(c.getFilesDir(), sub);
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static String baseName(String url) {
        String u = url;
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        int i = u.lastIndexOf('/');
        String n = i >= 0 ? u.substring(i + 1) : u;
        return n.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    public static File local(Context c, String sub, String url) {
        return new File(dir(c, sub), baseName(url));
    }

    public static boolean has(File f) {
        return f != null && f.exists() && f.length() > 0;
    }

    /** Blocking download; call from a background thread. */
    public static void downloadSync(String url, File out) throws Exception {
        downloadSync(url, out, null);
    }

    public static void downloadSync(String url, File out, Progress progress) throws Exception {
        downloadSync(url, out, progress, 15000, 30000);
    }

    public static void downloadSync(String url, File out, Progress progress, int connectMs, int readMs) throws Exception {
        File tmp = new File(out.getParentFile(), out.getName() + ".part");
        HttpURLConnection conn = null;
        FileOutputStream os = null;
        try {
            long existing = tmp.exists() ? tmp.length() : 0;
            URL u = new URL(url);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "gpbxbxh-math-app/1.3");
            conn.setRequestProperty("Accept-Encoding", "identity");
            if (existing > 0) conn.setRequestProperty("Range", "bytes=" + existing + "-");
            int code = conn.getResponseCode();
            if (code == 206) {
                // server supports resume: append to the partial file
            } else if (code >= 200 && code < 300) {
                existing = 0; // server ignored Range: restart from scratch
            } else {
                throw new Exception("HTTP " + code);
            }
            long total = conn.getContentLength() > 0 ? existing + conn.getContentLength() : -1;
            InputStream in = conn.getInputStream();
            os = new FileOutputStream(tmp, existing > 0 && code == 206);
            byte[] buf = new byte[16384];
            int n;
            long done = existing;
            int lastPct = -1;
            long lastTick = 0;
            if (existing > 0 && progress != null && total > 0) {
                progress.onProgress((int) (done * 100 / total), done, total);
            }
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                done += n;
                if (progress != null && total > 0) {
                    int pct = (int) (done * 100 / total);
                    long now = System.currentTimeMillis();
                    if (pct != lastPct && (pct == 100 || now - lastTick > 120)) {
                        lastPct = pct;
                        lastTick = now;
                        progress.onProgress(pct, done, total);
                    }
                }
            }
            os.close();
            os = null;
            in.close();
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new Exception("重命名失败");
            if (progress != null) progress.onProgress(100, done, total);
        } finally {
            if (os != null) { try { os.close(); } catch (Exception ignored) {} }
            if (conn != null) conn.disconnect();
        }
    }
}
