package com.oplus.vfxsdk.naive.coe.engine;

import java.lang.ref.WeakReference;

/* loaded from: classes4.dex */
public class Pass extends NativeObject {
    public RenderStateInfo state = new RenderStateInfo();
    public WeakReference attachedMaterial = null;

    private static native long nativeInit(long j, String str, String str2, boolean z, int i, RenderStateInfo renderStateInfo);

    private static native void nativeSetRenderState(long j, RenderStateInfo renderStateInfo);

    private static native void nativeSetRenderTexture(long j, long j2, long j3);

    public Pass(NativeEngine nativeEngine, String str, String str2, Boolean bool, int i) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, str, str2, bool.booleanValue(), i, null);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setAttachedMaterial(Material material) {
        this.attachedMaterial = new WeakReference(material);
    }

    public void setEnableBlend(boolean z) {
        synchronized (this.mLock) {
            try {
                this.state.setBlendEnable(z);
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeSetRenderState(j, this.state);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBlendSrcFactor(int i) {
        synchronized (this.mLock) {
            try {
                this.state.setBlendSrcFactor(i);
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeSetRenderState(j, this.state);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBlendDstFactor(int i) {
        synchronized (this.mLock) {
            try {
                this.state.setBlendDstFactor(i);
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeSetRenderState(j, this.state);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setRenderTexture(RenderTexture renderTexture) {
        synchronized (this.mLock) {
            try {
                if (this.mNativeHandle != 0 && CheckEngine()) {
                    if (renderTexture != null) {
                        nativeSetRenderTexture(this.mNativeHandle, renderTexture.mNativeHandle, this.mEngine.mNativeHandle);
                    } else {
                        nativeSetRenderTexture(this.mNativeHandle, 0L, this.mEngine.mNativeHandle);
                    }
                }
            } finally {
            }
        }
    }

    public final void setParameter(String str, Object... objArr) {
        synchronized (this.mLock) {
            try {
                WeakReference weakReference = this.attachedMaterial;
                if (weakReference != null) {
                    ((Material) weakReference.get()).setParameter(0, str, objArr);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
