package com.oplus.weathereffect.hail;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public enum HailConfig {
    HAIL(10.0f, 36.0f, -1.7f, 0.8f, 260, 5.5f, 1.0f, 1.0f, 1.0f),
    HAIL_WITH_RAIN_THUNDER(-10.0f, -20.0f, -1.0f, 1.5f, 130, 3.0f, 0.7f, 1.0f, 1.0f),
    FOLDABLE_HAIL(8.0f, 20.0f, -1.5f, 0.9f, 700, 6.0f, 1.3f, 1.0f, 1.0f),
    FOLDABLE_HAIL_WITH_RAIN_THUNDER(-10.0f, -20.0f, -1.0f, 1.5f, 400, 2.6f, 1.1f, 1.0f, 1.0f);

    public final float mCOR;
    public final float mDegreeMax;
    public final float mDegreeMin;
    public final float mDensity;
    public final int mParticleTotal;
    public final float mXMax;
    public final float mXMin;
    public final float mXSpeedScale;
    public final float mYSpeedScale;

    HailConfig(float f, float f2, float f3, float f4, int i, float f5, float f6, float f7, float f8) {
        this.mDegreeMin = f;
        this.mDegreeMax = f2;
        this.mXMin = f3;
        this.mXMax = f4;
        this.mParticleTotal = i;
        this.mDensity = f5;
        this.mCOR = f6;
        this.mXSpeedScale = f7;
        this.mYSpeedScale = f8;
    }
}
