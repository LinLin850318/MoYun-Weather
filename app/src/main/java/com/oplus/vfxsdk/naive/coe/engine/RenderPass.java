package com.oplus.vfxsdk.naive.coe.engine;

import java.nio.ByteBuffer;

@Deprecated(since = "naiveEngine:1.2.0")
/* loaded from: classes4.dex */
public class RenderPass extends NativeObject {
    public void detachEngineHandle() {
    }

    public void enable(boolean z) {
    }

    public void enableBlend(boolean z) {
    }

    public void enableBlend(boolean z, int i, int i2) {
    }

    public void setBlendDstFactor(int i) {
    }

    public void setBlendSrcFactor(int i) {
    }

    public void setLayerSortingOrder(int i) {
    }

    @SafeVarargs
    public final <T> void setParameter(String str, boolean z, T... tArr) {
    }

    @SafeVarargs
    public final <T> void setParameter(String str, T... tArr) {
    }

    public void setSortingOrder(int i) {
    }

    public void setSortingOrder(int i, int i2) {
    }

    public void updateMesh(ByteBuffer byteBuffer) {
    }

    public RenderPass(long j, String str, String str2, int i, boolean z) {
        super(0L);
    }

    public RenderPass(long j, String str, String str2, int i, boolean z, ByteBuffer byteBuffer) {
        super(0L);
    }

    public RenderPass(long j, String str, String str2, int i, boolean z, ByteBuffer byteBuffer, int i2, int i3) {
        super(0L);
    }
}
