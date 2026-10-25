package com.moyun.weather.dlam.oppo.card;

import com.moyun.weather.dlam.MoyunApp;

public final class ResourcesUtils {
    private ResourcesUtils() {}
    public static int[] getIntArray(int resId) {
        try {
            return MoyunApp.Companion.get().getResources().getIntArray(resId);
        } catch (Throwable t) {
            return new int[]{0xFF6C7FA3, 0xFF465577};
        }
    }
}
