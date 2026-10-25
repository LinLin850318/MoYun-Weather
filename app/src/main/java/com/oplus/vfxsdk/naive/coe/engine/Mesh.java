package com.oplus.vfxsdk.naive.coe.engine;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/* loaded from: classes4.dex */
public class Mesh extends NativeObject {
    public static ByteBuffer quadMesh;

    private static native long nativeInit(long j, ByteBuffer byteBuffer);

    private static native void nativeUpdateMesh(long j, ByteBuffer byteBuffer);

    static {
        ByteBuffer order = ByteBuffer.allocateDirect(1024).order(ByteOrder.nativeOrder());
        quadMesh = order;
        float[] fArr = {-1.0f, -1.0f, 0.0f, 1.0f, -1.0f, 0.0f, 1.0f, 1.0f, 0.0f, -1.0f, 1.0f, 0.0f};
        float[] fArr2 = {0.0f, 0.0f, 1.0f, 0.0f, 1.0f, 1.0f, 0.0f, 1.0f};
        float[] fArr3 = {0.0f, 0.0f, 1.0f};
        int[] iArr = {0, 0, 0, 1, 1, 0, 2, 2, 0, 2, 2, 0, 3, 3, 0, 0, 0, 0};
        order.limit(1024);
        quadMesh.putInt(4);
        for (int i = 0; i < 12; i++) {
            quadMesh.putFloat(fArr[i]);
        }
        quadMesh.putInt(4);
        for (int i2 = 0; i2 < 8; i2++) {
            quadMesh.putFloat(fArr2[i2]);
        }
        quadMesh.putInt(1);
        for (int i3 = 0; i3 < 3; i3++) {
            quadMesh.putFloat(fArr3[i3]);
        }
        quadMesh.putInt(2);
        for (int i4 = 0; i4 < 18; i4++) {
            quadMesh.putInt(iArr[i4]);
        }
        quadMesh.flip();
    }

    public Mesh(NativeEngine nativeEngine, ByteBuffer byteBuffer) {
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, byteBuffer);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void updateMesh(ByteBuffer byteBuffer) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeUpdateMesh(j, byteBuffer);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
