package com.gpbxbxh.math;

/**
 * Native runtime guard (v3.3): anti-debug / anti-instrumentation checks implemented in
 * libgpbxbnative.so. The same native library also gates the decryption key on the official
 * signing certificate and refuses to return it when a debugger / Frida / hooking framework
 * is detected.
 */
final class NativeGuard {
    static {
        System.loadLibrary("gpbxbnative");
    }

    static native boolean isHooked();

    private NativeGuard() {}
}
