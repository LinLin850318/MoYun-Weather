package com.oplus.weathereffect.holothunder;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class WeatherConstants {
    public static final String[] LIGHTNING_TEXTURES = {"thunder/lightning0.webp", "thunder/lightning1.webp", "thunder/lightning2.webp", "thunder/lightning3.webp", "thunder/lightning4.webp"};
    public static final String[] LIGHTNING_TEXTURES_WIDESCREEN = {"thunder/lightning5.webp", "thunder/lightning6.webp", "thunder/lightning7.webp", "thunder/lightning8.webp", "thunder/lightning9.webp"};
    public static final int[] FLASH_KEYFRAME_TIME = {0, 67, 67, 33, 100, 67, 267, 90, 65, 45};
    public static final float[] FLASH_KEYFRAME_STRENGTH = {0.2f, 0.6f, 0.6f, 0.0f, 1.0f, 1.0f, 0.0f, 1.0f, 1.0f, 0.0f};
    public static final int LIGHTNING_EFFECT_DURATION = Math.max(801, 450);
    public static final int LIGHTNING_TOTAL_DURATION = Math.max(801, 450) + 2000;

    public static float getFlashStrength(long j) {
        if (j < 0) {
            return 0.0f;
        }
        int i = 1;
        while (true) {
            int[] iArr = FLASH_KEYFRAME_TIME;
            if (i >= iArr.length) {
                return 1.0f;
            }
            int i2 = iArr[i];
            if (j <= i2) {
                float f = (j * 1.0f) / i2;
                float[] fArr = FLASH_KEYFRAME_STRENGTH;
                float f2 = fArr[i - 1];
                return f2 + ((fArr[i] - f2) * f);
            }
            j -= i2;
            i++;
        }
    }
}
