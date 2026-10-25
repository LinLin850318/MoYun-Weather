package com.moyun.weather.dlam.oppo.card;

public final class ExtensionKt {
    private ExtensionKt() {}
    public static float getDp(float v) {
        return v * android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }
}
