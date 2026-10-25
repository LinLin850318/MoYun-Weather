package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class Texture extends NativeObject {
    protected int texId;
    protected int texType;

    private static native int nativeGetTexId(long j, long j2);

    private static native int nativeGetTexType(long j, long j2);

    private static native long nativeInit(long j, TexCreateInfo texCreateInfo);

    public Texture() {
        this.texId = 0;
        this.texType = 3;
    }

    public Texture(long j) {
        super(j);
        this.texId = 0;
        this.texType = 3;
    }

    public Texture(NativeEngine nativeEngine, TexCreateInfo texCreateInfo) {
        this.texId = 0;
        this.texType = 3;
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, texCreateInfo);
                }
                this.mEngine.setNativeObjectLocked(this);
            } finally {
            }
        }
        synchronized (this.mLock) {
            try {
                if (CheckHandle()) {
                    setTexId(nativeGetTexId(this.mNativeHandle, this.mEngine.mNativeHandle));
                    setTexType(nativeGetTexType(this.mNativeHandle, this.mEngine.mNativeHandle));
                }
            } finally {
            }
        }
    }

    public int getTexId() {
        return this.texId;
    }

    public void setTexId(int i) {
        this.texId = i;
    }

    public int getTexType() {
        return this.texType;
    }

    public void setTexType(int i) {
        this.texType = i;
    }
}
