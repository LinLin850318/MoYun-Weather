package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class RenderStateInfo {
    private int blendDstFactor;
    private boolean blendEnable;
    private int blendSrcFactor;

    public void setBlendEnable(boolean z) {
        this.blendEnable = z;
    }

    public void setBlendSrcFactor(int i) {
        this.blendSrcFactor = i;
    }

    public void setBlendDstFactor(int i) {
        this.blendDstFactor = i;
    }

    public boolean getBlendEnable() {
        return this.blendEnable;
    }

    public int getBlendSrcFactor() {
        return this.blendSrcFactor;
    }

    public int getBlendDstFactor() {
        return this.blendDstFactor;
    }

    public RenderStateInfo() {
        this.blendEnable = false;
        this.blendSrcFactor = 770;
        this.blendDstFactor = 771;
    }

    public RenderStateInfo(boolean z, int i, int i2) {
        this.blendEnable = z;
        this.blendSrcFactor = i;
        this.blendDstFactor = i2;
    }
}
