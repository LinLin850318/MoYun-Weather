package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class RenderTexture extends Texture {
    private static native long nativeInit(long j, TexCreateInfo[] texCreateInfoArr);

    public RenderTexture(NativeEngine nativeEngine, int i, int i2) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    TexCreateInfo[] texCreateInfoArr = {new TexCreateInfo()};
                    texCreateInfoArr[0].setWidth(i);
                    texCreateInfoArr[0].setHeight(i2);
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, texCreateInfoArr);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
