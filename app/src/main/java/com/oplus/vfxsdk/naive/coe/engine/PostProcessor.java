package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class PostProcessor extends NativeObject {
    public Boolean batchEnabled = Boolean.FALSE;

    private static native void nativeAddEffect(long j, String str, Material material, long j2);

    private static native long nativeInit(long j);

    private static native void nativeSetBatchEnabled(long j, boolean z);

    public PostProcessor(NativeEngine nativeEngine) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void addEffect(String str, Material material) {
        synchronized (this.mLock) {
            try {
                if (CheckHandle()) {
                    nativeAddEffect(this.mNativeHandle, str, material, this.mEngine.mNativeHandle);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBatchEnabled(boolean z) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetBatchEnabled(j, z);
                    this.batchEnabled = Boolean.valueOf(z);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
