package com.gpbxbxh.math;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Client half of the v1.2 server-key protocol (pure Java, unit-testable on the JVM).
 *
 *  GET {base}/k/{cert}/{apk}/{nonce}/{ts}/{proof}
 *  proof = hex(HMAC-SHA256(AUTH_SECRET, "gpbxb-key-v1|"+nonce+"|"+ts+"|"+cert+"|"+apk))
 *  response.wrap = base64(iv(12) || AES-256-GCM(masterKey))
 *  wrapKey = HKDF-SHA256(ikm=AUTH_SECRET, salt=nonceBytes, info="gpbxb-key-wrap-v1", 32)
 *  AAD = "gpbxb-key-v1|"+nonce+"|"+ts+"|"+cert+"|"+apk
 *
 * The data master key is never in the APK; the key server releases it only after
 * cert + APK-hash + HMAC checks pass. AUTH_SECRET is the extractable client attestation
 * secret (one would have to reverse the native lib to impersonate the client online).
 */
final class KeyProtocol {
    static final String KEY_SERVER = "https://gpbxb-keys.netlify.app";
    static final String PREFIX = "gpbxb-key-v1|";

    private KeyProtocol() {}

    static byte[] fetchMasterKey(String baseUrl, String cert, String apk, byte[] authSecret) throws Exception {
        byte[] nonceBytes = new byte[16];
        new SecureRandom().nextBytes(nonceBytes);
        String nonce = hex(nonceBytes);
        long ts = System.currentTimeMillis() / 1000L;
        String msg = PREFIX + nonce + "|" + ts + "|" + cert + "|" + apk;
        String proof = hmacHex(authSecret, msg);
        String url = trimSlash(baseUrl) + "/k/" + cert + "/" + apk + "/" + nonce + "/" + ts + "/" + proof;
        String body = httpGet(url);
        JSONObject o = new JSONObject(body);
        if (o.has("error")) throw new SecurityException("密钥服务器拒绝：" + o.optString("error"));
        byte[] wrap = b64d(o.getString("wrap"));
        if (wrap.length < 12 + 16) throw new SecurityException("密钥响应损坏");
        byte[] iv = Arrays.copyOfRange(wrap, 0, 12);
        byte[] ct = Arrays.copyOfRange(wrap, 12, wrap.length);
        byte[] wrapKey = hkdfSha256(authSecret, nonceBytes, "gpbxb-key-wrap-v1", 32);
        byte[] master = aesGcmDecrypt(wrapKey, iv, ct, msg.getBytes(StandardCharsets.UTF_8));
        Arrays.fill(wrapKey, (byte) 0);
        if (master == null || master.length != 32) throw new SecurityException("密钥长度错误");
        return master;
    }

    static String trimSlash(String s) {
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    static String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(15000);
        c.setRequestMethod("GET");
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("User-Agent", "gpbxb/1.2");
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
        }
        String body = new String(bo.toByteArray(), StandardCharsets.UTF_8);
        c.disconnect();
        if (code != 200) throw new SecurityException("密钥服务器错误 " + code + "：" + body);
        return body;
    }

    static String hmacHex(byte[] key, String msg) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(key, "HmacSHA256"));
        return hex(m.doFinal(msg.getBytes(StandardCharsets.UTF_8)));
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    static byte[] sha256OfFile(String path) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new java.io.FileInputStream(path);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        return md.digest();
    }

    static byte[] hkdfSha256(byte[] ikm, byte[] salt, String info, int len) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(salt, "HmacSHA256"));
        byte[] prk = m.doFinal(ikm);
        ByteArrayOutputStream okm = new ByteArrayOutputStream();
        byte[] t = new byte[0];
        int i = 1;
        while (okm.size() < len) {
            m.init(new SecretKeySpec(prk, "HmacSHA256"));
            m.update(t);
            m.update(info.getBytes(StandardCharsets.UTF_8));
            m.update((byte) i++);
            t = m.doFinal();
            okm.write(t, 0, t.length);
        }
        byte[] out = okm.toByteArray();
        Arrays.fill(prk, (byte) 0);
        return Arrays.copyOf(out, len);
    }

    static byte[] aesGcmDecrypt(byte[] key, byte[] iv, byte[] ct, byte[] aad) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        c.updateAAD(aad);
        return c.doFinal(ct);
    }

    static byte[] b64d(String s) {
        String t = s.replace('-', '+').replace('_', '/');
        while (t.length() % 4 != 0) t += "=";
        int pad = 0;
        if (t.endsWith("==")) pad = 2; else if (t.endsWith("=")) pad = 1;
        int n = (t.length() / 4) * 3 - pad;
        byte[] out = new byte[n];
        int[] map = new int[256];
        Arrays.fill(map, -1);
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        for (int i = 0; i < chars.length(); i++) map[chars.charAt(i)] = i;
        int o = 0;
        for (int i = 0; i < t.length(); i += 4) {
            int a = map[t.charAt(i)], b = map[t.charAt(i + 1)], c = map[t.charAt(i + 2)], d = map[t.charAt(i + 3)];
            out[o++] = (byte) ((a << 2) | (b >> 4));
            if (o < n) out[o++] = (byte) (((b & 15) << 4) | (c >> 2));
            if (o < n) out[o++] = (byte) (((c & 3) << 6) | d);
        }
        return out;
    }

    static String b64e(byte[] b) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < b.length; i += 3) {
            int x = (b[i] & 255) << 16;
            if (i + 1 < b.length) x |= (b[i + 1] & 255) << 8;
            if (i + 2 < b.length) x |= b[i + 2] & 255;
            sb.append(chars.charAt((x >> 18) & 63)).append(chars.charAt((x >> 12) & 63));
            sb.append(i + 1 < b.length ? chars.charAt((x >> 6) & 63) : '=');
            sb.append(i + 2 < b.length ? chars.charAt(x & 63) : '=');
        }
        return sb.toString();
    }
}
