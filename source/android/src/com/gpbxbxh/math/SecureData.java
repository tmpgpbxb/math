package com.gpbxbxh.math;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Loads the encrypted question resources bundled in assets/secure/*.enc.
 *
 * Protection model:
 *  - v2 (1.1): per-file random DEK + AES-256-GCM, DEK wrapped by a rotated master key, AAD binds pack name;
 *    (it lives with the release signing material and is injected at release build time).
 *  - Additionally the running APK's signing certificate must match the official release
 *    certificate fingerprint; debug / self-signed / forked builds are rejected even if
 *    they somehow obtained a key.
 * Only the official signed release can decrypt the question bank, exercises and answers.
 */
final class SecureData {
    private static final String CERT_SHA256 = "32c31a2467c85d3ff48ca0f38e3d492089e6640b98d5ea8eef15e3d9fb66b852";
    private static final byte[] MAGIC = "GPBXSEC1".getBytes();
    private static final byte[] MAGIC2 = "GPBXSEC2".getBytes();
    private static final int NONCE = 12;

    private SecureData() {}

    static String load(Context ctx, String name) throws Exception {
        String certSha = verifyOfficial(ctx);
        if (RootGuard.isRooted(ctx)) {
            throw new SecurityException("检测到 Root 设备，已禁止解密题库");
        }
        if (RootGuard.isHooked(ctx)) {
            throw new SecurityException("检测到调试/注入环境，已禁止解密题库");
        }
        byte[] enc = readAsset(ctx, "secure/" + name + ".enc");
        byte[] key;
        try {
            key = NativeKey.getKey(certSha);
        } catch (Throwable t) {
            throw new SecurityException("缺少发布密钥（native），无法解密资源");
        }
        if (key == null || key.length != 32) throw new SecurityException("缺少发布密钥，无法解密资源");
        // v2 envelope: random DEK + master-key wrap, AAD binds pack name; master key is rotated per release.
        if (enc.length >= MAGIC2.length + NONCE * 2 + 48 + 16 && startsWith(enc, MAGIC2)) {
            int o = MAGIC2.length;
            byte[] pn = Arrays.copyOfRange(enc, o, o + NONCE); o += NONCE;
            byte[] wn = Arrays.copyOfRange(enc, o, o + NONCE); o += NONCE;
            byte[] wrapped = Arrays.copyOfRange(enc, o, o + 48); o += 48;
            byte[] ct = Arrays.copyOfRange(enc, o, enc.length);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, wn));
            c.updateAAD(("gpbxb:v2:key:" + name).getBytes("UTF-8"));
            byte[] dek = c.doFinal(wrapped);
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(dek, "AES"), new GCMParameterSpec(128, pn));
            c.updateAAD(("gpbxb:v2:data:" + name).getBytes("UTF-8"));
            byte[] plain = c.doFinal(ct);
            Arrays.fill(dek, (byte) 0);
            return new String(maybeGunzip(plain), "UTF-8");
        }
        // legacy v1 packs (kept only for compatibility with older resource files)
        if (enc.length < MAGIC.length + NONCE + 16 || !startsWith(enc, MAGIC)) throw new SecurityException("资源文件损坏");
        for (int i = 0; i < MAGIC.length; i++) {
            if (enc[i] != MAGIC[i]) throw new SecurityException("资源文件格式错误");
        }
        byte[] nonce = new byte[NONCE];
        System.arraycopy(enc, MAGIC.length, nonce, 0, NONCE);
        byte[] ct = new byte[enc.length - MAGIC.length - NONCE];
        System.arraycopy(enc, MAGIC.length + NONCE, ct, 0, ct.length);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        byte[] plain = c.doFinal(ct);
        return new String(maybeGunzip(plain), "UTF-8");
    }

    /** Newer resource packs are gzip-compressed before encryption (smaller APK). */
    private static byte[] maybeGunzip(byte[] data) throws Exception {
        if (data.length >= 2 && (data[0] & 0xFF) == 0x1f && (data[1] & 0xFF) == 0x8b) {
            GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(data));
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                return out.toByteArray();
            } finally {
                try { in.close(); } catch (Exception ignored) {}
            }
        }
        return data;
    }

    private static String verifyOfficial(Context ctx) throws Exception {
        byte[] cert = signerCert(ctx);
        if (cert == null) throw new SecurityException("无法读取签名证书");
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] h = md.digest(cert);
        StringBuilder sb = new StringBuilder();
        for (byte b : h) sb.append(String.format("%02x", b));
        String got = sb.toString();
        if (!CERT_SHA256.equals(got)) {
            throw new SecurityException("非官方发布版：无法解密试题资源");
        }
        return got;
    }

    private static byte[] signerCert(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            String pkg = ctx.getPackageName();
            if (Build.VERSION.SDK_INT >= 28) {
                // Use reflection so older ART devices never resolve API-28-only classes.
                PackageInfo pi = pm.getPackageInfo(pkg, 0x08000000 /* GET_SIGNING_CERTIFICATES */);
                Object si = PackageInfo.class.getField("signingInfo").get(pi);
                if (si != null) {
                    Object multi = si.getClass().getMethod("hasMultipleSigners").invoke(si);
                    Signature[] sigs;
                    if (Boolean.TRUE.equals(multi)) {
                        sigs = (Signature[]) si.getClass().getMethod("getApkContentsSigners").invoke(si);
                    } else {
                        sigs = (Signature[]) si.getClass().getMethod("getSigningCertificateHistory").invoke(si);
                    }
                    if (sigs != null && sigs.length > 0) return sigs[0].toByteArray();
                }
            }
            PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
            if (pi.signatures != null && pi.signatures.length > 0) return pi.signatures[0].toByteArray();
        } catch (Exception ignored) {
        }
        return null;
    }

    private static boolean startsWith(byte[] a, byte[] prefix) {
        if (a == null || a.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) if (a[i] != prefix[i]) return false;
        return true;
    }

    private static byte[] readAsset(Context ctx, String path) throws Exception {
        InputStream in = ctx.getAssets().open(path);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            try { in.close(); } catch (Exception ignored) {}
        }
    }
}
