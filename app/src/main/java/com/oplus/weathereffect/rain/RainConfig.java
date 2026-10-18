package com.oplus.weathereffect.rain;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public enum RainConfig {
    LIGHT_RAIN_LIGHT_WIND(0.24f, 0.492f, 0.5f, 0.0f, 1.175f, 11.9f, 123.6f, 4.2f, 5.0f, 3.0f),
    LIGHT_RAIN_MIDDLE_WIND(0.29f, 0.492f, 0.69f, 7.2f, 1.325f, 25.2f, 123.6f, 7.8f, 5.0f, 3.0f),
    LIGHT_RAIN_HEAVY_WIND(0.5f, 0.564f, 0.69f, 7.2f, 2.05f, 38.5f, 123.6f, 9.9f, 5.0f, 3.0f),
    MIDDLE_RAIN_LIGHT_WIND(0.0f, 0.492f, 0.5f, 0.0f, 1.5f, 7.0f, 144.3f, 10.2f, 5.0f, 3.0f),
    MIDDLE_RAIN_MIDDLE_WIND(0.29f, 0.492f, 0.5f, 5.4f, 2.125f, 25.2f, 144.39f, 10.2f, 5.0f, 3.0f),
    MIDDLE_RAIN_HEAVY_WIND(0.51f, 0.564f, 0.5f, 5.4f, 2.55f, 38.5f, 144.39f, 10.2f, 5.0f, 3.0f),
    HEAVY_RAIN_LIGHT_WIND(0.5f, 0.732f, 0.7f, 7.2f, 1.325f, 12.6f, 144.39f, 19.2f, 5.0f, 3.0f),
    HEAVY_RAIN_MIDDLE_WIND(0.5f, 0.732f, 0.7f, 7.2f, 1.625f, 30.8f, 144.39f, 19.2f, 5.0f, 3.0f),
    HEAVY_RAIN_HEAVY_WIND(0.5f, 0.708f, 0.7f, 7.2f, 2.075f, 38.5f, 144.39f, 19.2f, 5.0f, 3.0f),
    FOLDABLE_LIGHT_RAIN_LIGHT_WIND(0.24f, 0.98f, 0.5f, 0.0f, 1.175f, 11.9f, 123.6f, 3.0f, 3.5f, 2.0f),
    FOLDABLE_LIGHT_RAIN_MIDDLE_WIND(0.29f, 0.98f, 0.69f, 7.2f, 1.325f, 25.2f, 123.6f, 4.0f, 3.5f, 2.0f),
    FOLDABLE_LIGHT_RAIN_HEAVY_WIND(0.5f, 1.12f, 0.69f, 7.2f, 2.05f, 38.5f, 123.6f, 6.0f, 3.5f, 2.0f),
    FOLDABLE_MIDDLE_RAIN_LIGHT_WIND(0.24f, 0.98f, 0.5f, 3.0f, 1.175f, 11.9f, 144.39f, 5.2f, 3.5f, 2.0f),
    FOLDABLE_MIDDLE_RAIN_MIDDLE_WIND(0.29f, 0.98f, 0.69f, 7.2f, 1.325f, 25.2f, 144.39f, 9.2f, 3.5f, 2.0f),
    FOLDABLE_MIDDLE_RAIN_HEAVY_WIND(0.5f, 1.12f, 0.69f, 7.2f, 2.05f, 38.5f, 144.39f, 11.0f, 3.5f, 2.0f),
    FOLDABLE_HEAVY_RAIN_LIGHT_WIND(0.24f, 0.98f, 0.6f, 4.0f, 1.175f, 11.9f, 144.39f, 9.0f, 3.5f, 2.0f),
    FOLDABLE_HEAVY_RAIN_MIDDLE_WIND(0.29f, 0.98f, 0.69f, 7.2f, 1.325f, 25.2f, 144.39f, 14.0f, 3.5f, 2.0f),
    FOLDABLE_HEAVY_RAIN_HEAVY_WIND(0.5f, 1.12f, 0.69f, 7.2f, 2.05f, 38.5f, 144.39f, 16.0f, 3.5f, 2.0f);

    public final float mCPSizeScale;
    public final float mCPSpeedScale;
    public final float mDegree;
    public final float mDegreeRandom;
    public final float mDensity;
    public final float mParticleSize;
    public final float mShiftX;
    public final float mShooterX;
    public final float mSpeed;
    public final float mSpeedRandom;

    RainConfig(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float f9, float f10) {
        this.mShooterX = f;
        this.mShiftX = f2;
        this.mSpeedRandom = f3;
        this.mDegreeRandom = f4;
        this.mSpeed = f5;
        this.mDegree = f6;
        this.mParticleSize = f7;
        this.mDensity = f8;
        this.mCPSizeScale = f9;
        this.mCPSpeedScale = f10;
    }
}
