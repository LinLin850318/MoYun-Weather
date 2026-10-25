package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class ParticleEffect extends NativeObject {
    private static native long nativeInitEffect(long j, String str);

    public ParticleEffect(NativeEngine nativeEngine, String str) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckEngine()) {
                    this.mNativeHandle = nativeInitEffect(this.mEngine.mNativeHandle, str);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
