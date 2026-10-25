package com.oplus.vfxsdk.naive.coe.engine;

import android.util.Log;

/* loaded from: classes.dex */
public abstract class NativeObject {
    private static boolean libraryFound = false;
    protected NativeEngine mEngine;
    final Object mLock;
    protected long mNativeHandle;

    private static native void nativeRelease(long j, long j2);

    private static native void nativeRetain(long j, long j2);

    static {
        loadLibrary();
    }

    public static void loadLibrary() {
        if (libraryFound) {
            return;
        }
        try {
            System.loadLibrary("naiveEngine");
            libraryFound = true;
        } catch (Error e) {
            libraryFound = false;
            Log.d("COE_LOGGER", "System.loadLibrary Error: " + e);
        } catch (Exception e2) {
            libraryFound = false;
            Log.d("COE_LOGGER", "System.loadLibrary Exception: " + e2);
        }
    }

    public boolean CheckEngine() {
        NativeEngine nativeEngine = this.mEngine;
        return (nativeEngine == null || nativeEngine.mNativeHandle == 0) ? false : true;
    }

    public boolean CheckHandle() {
        boolean z;
        synchronized (this.mLock) {
            try {
                z = this.mNativeHandle != 0 && CheckEngine();
            } finally {
            }
        }
        return z;
    }

    public NativeObject() {
        this.mNativeHandle = 0L;
        this.mLock = new Object();
    }

    public NativeObject(long j) {
        this.mLock = new Object();
        this.mNativeHandle = j;
    }

    public NativeObject(NativeObject nativeObject) {
        this.mNativeHandle = 0L;
        this.mLock = new Object();
        nativeObject.retain();
        this.mNativeHandle = nativeObject.mNativeHandle;
        this.mEngine = nativeObject.mEngine;
    }

    public long getNativeHandle() {
        return this.mNativeHandle;
    }

    public void setNativeHandle(long j) {
        this.mNativeHandle = j;
    }

    public void finalize() throws Throwable {
        try {
            release();
        } finally {
            super.finalize();
        }
    }

    public void retain() {
        synchronized (this.mLock) {
            try {
                if (this.mNativeHandle != 0 && CheckEngine()) {
                    nativeRetain(this.mNativeHandle, this.mEngine.mNativeHandle);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void release() {
        synchronized (this.mLock) {
            try {
                if (this.mNativeHandle != 0 && CheckEngine()) {
                    nativeRelease(this.mNativeHandle, this.mEngine.mNativeHandle);
                    this.mNativeHandle = 0L;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
