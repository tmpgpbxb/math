package com.gpbxbxh.math;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * v1.2 server-key client: obtains the data master key from the key server after proving
 * cert + APK hash + native HMAC, then caches it device-bound via Android Keystore (API 23+)
 * so later launches work offline for up to 30 days. No data master key is in the APK.
 */
final class KeyClient {
    private static final String PREF = "gpbxb_prefs";
    private static final String K_WRAP = "v12_mk_wrap", K_EXP = "v12_mk_exp", K_ID = "v12_mk_id";
    private static final String ALIAS = "gpbxb_mk_wrap";
    private static final long TTL_MS = 30L * 24L * 3600L * 1000L;

    private KeyClient() {}

    static byte[] getMasterKey(Context ctx, String certSha) throws Exception {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long exp = sp.getLong(K_EXP, 0L);
        byte[] cached = null;
        String w = sp.getString(K_WRAP, null);
        if (w != null) {
            try { cached = unwrap(ctx, w); } catch (Exception ignored) { cached = null; }
        }
        if (cached != null && cached.length == 32 && exp > System.currentTimeMillis() + 60_000L) return cached;
        byte[] auth = null;
        try {
            auth = NativeKey.getAuthSecret(certSha);
            if (auth == null || auth.length != 32) throw new SecurityException("缺少客户端证明密钥");
            String apkSha = KeyProtocol.hex(KeyProtocol.sha256OfFile(ctx.getPackageCodePath()));
            byte[] mk;
            try {
                mk = KeyProtocol.fetchMasterKey(KeyProtocol.KEY_SERVER, certSha, apkSha, auth);
            } catch (Exception e) {
                if (cached != null && cached.length == 32) return cached;
                throw new SecurityException("无法从密钥服务器获取密钥（首次使用需联网）：" + e.getMessage());
            }
            try {
                sp.edit().putString(K_WRAP, wrap(ctx, mk)).putLong(K_EXP, System.currentTimeMillis() + TTL_MS).putString(K_ID, "k1").apply();
            } catch (Exception ignored) {}
            return mk;
        } finally {
            if (auth != null) Arrays.fill(auth, (byte) 0);
        }
    }

    private static SecretKey getOrCreateKeystoreKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey) ks.getKey(ALIAS, null);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return kg.generateKey();
    }

    private static String wrap(Context ctx, byte[] mk) throws Exception {
        if (Build.VERSION.SDK_INT < 23) return "r:" + KeyProtocol.b64e(mk);
        SecretKey k = getOrCreateKeystoreKey();
        byte[] iv = new byte[12]; new SecureRandom().nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, k, new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(mk);
        byte[] out = new byte[iv.length + ct.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(ct, 0, out, iv.length, ct.length);
        return "k:" + KeyProtocol.b64e(out);
    }

    private static byte[] unwrap(Context ctx, String w) throws Exception {
        if (w.startsWith("r:")) return KeyProtocol.b64d(w.substring(2));
        if (!w.startsWith("k:") || Build.VERSION.SDK_INT < 23) return null;
        byte[] all = KeyProtocol.b64d(w.substring(2));
        byte[] iv = Arrays.copyOfRange(all, 0, 12);
        byte[] ct = Arrays.copyOfRange(all, 12, all.length);
        SecretKey k = (SecretKey) KeyStore.getInstance("AndroidKeyStore").getKey(ALIAS, null);
        if (k == null) return null;
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, k, new GCMParameterSpec(128, iv));
        return c.doFinal(ct);
    }
}
