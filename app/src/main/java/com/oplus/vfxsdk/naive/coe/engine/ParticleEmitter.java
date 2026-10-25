package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class ParticleEmitter extends NativeObject {
    private static native long nativeInit(long j, String str);

    public ParticleEmitter(NativeEngine nativeEngine, String str) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, str);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
