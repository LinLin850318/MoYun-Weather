package com.oplus.weathereffect.sandust;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public enum SandDustWindConfig {
    LIGHT(0.1f, 0.5f, 0.5f, 0.0f, 0.01f, 0.6f, 4, 1000, 100, 1.0f, 1.0f),
    MIDDLE(0.3f, 1.2f, 0.5f, 0.0f, 0.005f, 0.6f, 7, 1700, 100, 1.0f, 1.0f),
    HEAVY(0.6f, 2.0f, 0.5f, 0.0f, 0.001f, 0.6f, 20, 2500, 100, 1.0f, 1.0f),
    FOLDABLE_LIGHT(0.1f, 0.5f, 0.5f, 0.12f, 0.01f, 1.0f, 1, 1600, 30, 0.5f, 0.5f),
    FOLDABLE_MIDDLE(0.25f, 1.2f, 0.5f, 0.1f, 0.005f, 1.0f, 2, 2000, 30, 0.5f, 0.5f),
    FOLDABLE_HEAVY(0.4f, 2.0f, 0.5f, 0.03f, 0.001f, 1.0f, 4, 2500, 30, 0.5f, 0.5f);

    public final int mAddParticleInterval;
    public final int mDensity;
    public final float mDisturbance;
    public final int mMaxCount;
    public final float mSandSpeedX;
    public final float mSandSpeedY;
    public final float mShooterCenterX;
    public final float mSmogSpeed;
    public final float mSmogXScale;
    public final float mSmogYScale;
    public final float mSpeedRandomScaleX;

    SandDustWindConfig(float f, float f2, float f3, float f4, float f5, float f6, int i, int i2, int i3, float f7, float f8) {
        this.mSmogSpeed = f;
        this.mSandSpeedX = f2;
        this.mSpeedRandomScaleX = f3;
        this.mSandSpeedY = f4;
        this.mDisturbance = f5;
        this.mShooterCenterX = f6;
        this.mDensity = i;
        this.mMaxCount = i2;
        this.mAddParticleInterval = i3;
        this.mSmogXScale = f7;
        this.mSmogYScale = f8;
    }
}
