package com.oplus.weathereffect;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class DefaultWeatherBackgroundConfig {
    public static final Object LOCK = new Object();
    public static int sGradientBottomRgb = 4619220;
    public static int sGradientTopRgb = 4619220;
    public static int sNightClearRgb = 4619220;

    public static float[] getDefaultGradientFloats() {
        int i;
        int i2;
        synchronized (LOCK) {
            i = sGradientTopRgb;
            i2 = sGradientBottomRgb;
        }
        return packToFloat8(i, i2);
    }

    public static int getNightClearRgb24() {
        int i;
        synchronized (LOCK) {
            i = sNightClearRgb;
        }
        return i;
    }

    public static float[] packToFloat8(int i, int i2) {
        float[] fArr = new float[8];
        fillStop(fArr, 0, i);
        fillStop(fArr, 4, i2);
        return fArr;
    }

    public static void fillStop(float[] fArr, int i, int i2) {
        fArr[i] = ((i2 >> 16) & 255) / 255.0f;
        fArr[i + 1] = ((i2 >> 8) & 255) / 255.0f;
        fArr[i + 2] = (i2 & 255) / 255.0f;
        fArr[i + 3] = 1.0f;
    }
}
