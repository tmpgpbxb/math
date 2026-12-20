package com.gpbxbxh.math;

/**
 * Native client-attestation secret (v1.2). This is NOT the data master key: the master key only
 * lives in the key server (Cloudflare Worker behind the Netlify relay) and is fetched at runtime
 * with a cert + APK-hash + HMAC proof. The secret is split into two random arrays in native and
 * gated by the official cert hash + anti-debug check. The open-source repo cannot reproduce it.
 */
final class NativeKey {
    static {
        System.loadLibrary("gpbxbnative");
    }

    /** Returns the 32-byte attestation secret only for the official cert and a clean runtime. */
    static native byte[] getAuthSecret(String certSha256);

    private NativeKey() {}
}
