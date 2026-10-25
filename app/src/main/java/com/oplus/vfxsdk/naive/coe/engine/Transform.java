package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class Transform extends NativeObject {
    private static native long nativeInit(long j, float[] fArr);

    private static native void nativeSetEuler(long j, float f, float f2, float f3);

    private static native void nativeSetPosition(long j, float f, float f2, float f3);

    private static native void nativeSetScale(long j, float f, float f2, float f3);

    public Transform(NativeEngine nativeEngine) {
        if (nativeEngine == null || !nativeEngine.CheckHandle()) {
            return;
        }
        this.mNativeHandle = nativeInit(nativeEngine.mNativeHandle, null);
        this.mEngine = nativeEngine;
        nativeEngine.setNativeObjectLocked(this);
    }

    public void setPosition(float f, float f2, float f3) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetPosition(j, f, f2, f3);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setEuler(float f, float f2, float f3) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetEuler(j, f, f2, f3);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setScale(float f, float f2, float f3) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetScale(j, f, f2, f3);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
