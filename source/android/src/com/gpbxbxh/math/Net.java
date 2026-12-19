package com.gpbxbxh.math;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tiny HTTP helper; callbacks are delivered on the main thread. Mirror-first, GitHub Pages fallback. */
public final class Net {
    public interface Cb {
        void done(String body, Exception error);
    }

    public interface FileCb {
        void done(File file, Exception error);
    }

    public interface PctCb {
        void onProgress(int percent, long done, long total);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    public static Context appCtx;

    /** GitHub Pages origin (fallback). */
    public static final String GH_ROOT = "https://tmpgpbxb.github.io/math/";
    /** CDN mirrors, tried before GitHub Pages. */
    /** Raw-file proxy that is usually fast and reliable in mainland China. */
    public static final String PROXY_ROOT = "https://gh-proxy.com/https://raw.githubusercontent.com/tmpgpbxb/math/main/";
    public static final String[] MIRROR_BASES = {
            PROXY_ROOT,
            "https://cdn.jsdelivr.net/gh/tmpgpbxb/math@main/",
            "https://fastly.jsdelivr.net/gh/tmpgpbxb/math@main/",
            "https://raw.githubusercontent.com/tmpgpbxb/math/main/",
            // gcore is kept last: it has been observed serving a stale (old) APK; sha256 rejects it.
            "https://gcore.jsdelivr.net/gh/tmpgpbxb/math@main/"
    };

    private Net() {}

    /** Candidate URLs for a resource: mirrors first, then the original GitHub Pages URL. */
    public static String[] candidates(String url) {
        if (url == null || !url.startsWith(GH_ROOT)) return new String[]{url};
        String rel = url.substring(GH_ROOT.length());
        List<String> list = new ArrayList<String>();
        for (String m : MIRROR_BASES) list.add(m + rel);
        list.add(url);
        return list.toArray(new String[list.size()]);
    }

    private static boolean isVersionCheck(String url) {
        return url != null && (url.contains("data/version.json") || url.contains("data/emergency.json"));
    }

    /**
     * Fresh JSON fetch straight from GitHub Pages, with no mirror and no local cache fallback.
     * Used for version.json / emergency.json: freshness matters more than speed here, and 404 /
     * network errors must be distinguishable by the caller.
     */
    public static void getFresh(final String url, final Cb cb) {
        new Thread(new Runnable() {
            public void run() {
                String body = null;
                Exception error = null;
                HttpURLConnection conn = null;
                try {
                    URL uu = new URL(url);
                    conn = (HttpURLConnection) uu.openConnection();
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(12000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("User-Agent", "gpbxbxh-math-app/1.4");
                    conn.setRequestProperty("Accept", "application/json, text/plain, */*");
                    conn.setRequestProperty("Accept-Encoding", "identity");
                    conn.setRequestProperty("Cache-Control", "no-cache");
                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        InputStream in = conn.getInputStream();
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                        in.close();
                        body = new String(bo.toByteArray(), "UTF-8");
                    } else {
                        error = new Exception("HTTP " + code);
                    }
                } catch (Exception e) {
                    error = e;
                } finally {
                    if (conn != null) conn.disconnect();
                }
                final String result = body;
                final Exception err = error;
                MAIN.post(new Runnable() {
                    public void run() { cb.done(result, err); }
                });
            }
        }).start();
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[65536];
        int n;
        try {
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        } finally {
            try { in.close(); } catch (Exception ignored) {}
        }
        byte[] h = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : h) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /**
     * Fast APK/resource download: tries mirrors in fast order, short timeouts, fresh .part for
     * each candidate, and verifies SHA-256 when the server supplied one (so a stale CDN copy of
     * an older APK is rejected and the next mirror is tried).
     */
    public static void downloadFast(final String url, final File target, final String expectedSha,
                                    final FileCb cb, final PctCb pct) {
        new Thread(new Runnable() {
            public void run() {
                Exception error = null;
                boolean ok = false;
                final File part = new File(target.getParentFile(), target.getName() + ".part");
                // Keep gpbxb-math.apk.part between attempts/mirrors so Store can resume with Range.
                try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
                for (String u : candidates(url)) {
                    try {
                        Store.downloadSync(u, target, pct == null ? null : new Store.Progress() {
                            public void onProgress(final int percent, final long done, final long total) {
                                MAIN.post(new Runnable() {
                                    public void run() { pct.onProgress(percent, done, total); }
                                });
                            }
                        }, 5000, 12000);
                        if (expectedSha != null && expectedSha.length() == 64) {
                            String got = sha256(target);
                            if (!got.equalsIgnoreCase(expectedSha)) {
                                try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
                                try { if (part.exists()) part.delete(); } catch (Exception ignored) {}
                                throw new Exception("sha256 mismatch (stale mirror)");
                            }
                        }
                        ok = true;
                        error = null;
                        break;
                    } catch (Exception e) {
                        error = e;
                        try { if (target.exists()) target.delete(); } catch (Exception ignored) {}
                        // keep the .part file for resume on the next mirror / next attempt
                    }
                }
                final File f = ok ? target : null;
                final Exception err = error;
                MAIN.post(new Runnable() {
                    public void run() { cb.done(f, err); }
                });
            }
        }).start();
    }

    public static void get(final String url, final Cb cb) {
        new Thread(new Runnable() {
            public void run() {
                String body = null;
                Exception error = null;
                String[] urls = isVersionCheck(url) ? new String[]{url} : candidates(url);
                for (String u : urls) {
                    HttpURLConnection conn = null;
                    try {
                        URL uu = new URL(u);
                        conn = (HttpURLConnection) uu.openConnection();
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(20000);
                        conn.setInstanceFollowRedirects(true);
                        conn.setRequestProperty("User-Agent", "gpbxbxh-math-app/1.3");
                        conn.setRequestProperty("Accept", "application/json, text/plain, */*");
                        conn.setRequestProperty("Accept-Encoding", "identity");
                        int code = conn.getResponseCode();
                        if (code >= 200 && code < 300) {
                            InputStream in = conn.getInputStream();
                            ByteArrayOutputStream bo = new ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                            in.close();
                            body = new String(bo.toByteArray(), "UTF-8");
                            error = null;
                            break;
                        } else {
                            error = new Exception("HTTP " + code);
                        }
                    } catch (Exception e) {
                        error = e;
                    } finally {
                        if (conn != null) conn.disconnect();
                    }
                }
                // transparent cache: save on success, fall back to cache on failure
                if (appCtx != null) {
                    try {
                        File cd = new File(appCtx.getFilesDir(), "cache");
                        if (!cd.exists()) cd.mkdirs();
                        String name = Integer.toHexString(url.hashCode()) + ".json";
                        File cf = new File(cd, name);
                        if (body != null) {
                            FileOutputStream fo = new FileOutputStream(cf);
                            fo.write(body.getBytes("UTF-8"));
                            fo.close();
                        } else if (cf.exists()) {
                            FileInputStream fi = new FileInputStream(cf);
                            ByteArrayOutputStream bo2 = new ByteArrayOutputStream();
                            byte[] b2 = new byte[8192];
                            int n2;
                            while ((n2 = fi.read(b2)) > 0) bo2.write(b2, 0, n2);
                            fi.close();
                            body = new String(bo2.toByteArray(), "UTF-8");
                        }
                    } catch (Exception ignored) {}
                }
                final String result = body;
                final Exception err = error;
                MAIN.post(new Runnable() {
                    public void run() { cb.done(result, err); }
                });
            }
        }).start();
    }

    /** Download to a local folder, reusing an existing file. */
    public static void download(final String url, final File target, final FileCb cb) {
        download(url, target, cb, null);
    }

    /** Download with progress (percent callback on the main thread); tries mirrors then GitHub Pages. */
    public static void download(final String url, final File target, final FileCb cb, final PctCb pct) {
        new Thread(new Runnable() {
            public void run() {
                File file = target;
                Exception error = null;
                if (!Store.has(file)) {
                    String[] urls = candidates(url);
                    for (String u : urls) {
                        try {
                            Store.downloadSync(u, file, pct == null ? null : new Store.Progress() {
                                public void onProgress(final int percent, final long done, final long total) {
                                    MAIN.post(new Runnable() {
                                        public void run() { pct.onProgress(percent, done, total); }
                                    });
                                }
                            });
                            error = null;
                            break;
                        } catch (Exception e) {
                            error = e;
                        }
                    }
                } else if (pct != null) {
                    MAIN.post(new Runnable() {
                        public void run() { pct.onProgress(100, file.length(), file.length()); }
                    });
                }
                final File f = error == null ? file : null;
                final Exception err = error;
                MAIN.post(new Runnable() {
                    public void run() { cb.done(f, err); }
                });
            }
        }).start();
    }

    /** Blocking mirror-aware download used by DownloadService. */
    public static void downloadBlocking(String url, File target, Store.Progress progress) throws Exception {
        Exception last = null;
        for (String u : candidates(url)) {
            try {
                Store.downloadSync(u, target, progress);
                return;
            } catch (Exception e) {
                last = e;
            }
        }
        throw (last == null ? new Exception("下载失败") : last);
    }
}
