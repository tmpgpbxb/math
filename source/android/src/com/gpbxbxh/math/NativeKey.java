package com.gpbxbxh.math;

/**
 * Release-only decryption key, moved out of Java bytecode into a native library.
 * libgpbxbnative.so is built at release time from the private signing/secure.key
 * (obfuscated array; not stored in plaintext in the APK). The open-source repo only
 * ships the native template and cannot reproduce a decryptable library.
 */
final class NativeKey {
    static {
        System.loadLibrary("gpbxbnative");
    }

    /** Returns the 32-byte key only when the caller's cert hash is official and no hook/debugger is detected. */
    static native byte[] getKey(String certSha256);

    private NativeKey() {}
}
