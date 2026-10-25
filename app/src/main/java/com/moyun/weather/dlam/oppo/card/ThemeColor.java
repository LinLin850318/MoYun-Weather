package com.moyun.weather.dlam.oppo.card;

import android.graphics.Color;
import kotlin.Pair;

/** 主题色拾取（原版按主题取色，墨云统一走天气配色） */
public final class ThemeColor {
    private ThemeColor() {}
    public static Pair<Integer, Boolean> pick(int colorRes, int fallbackColor, boolean useThemeColor) {
        return new Pair<>(fallbackColor, Boolean.FALSE);
    }
    public static int mixColor(int a, int b, float ratio) {
        int ar = Color.alpha(a), ag = Color.red(a), ab = Color.blue(a), aa = Color.green(a);
        int br = Color.alpha(b), bg = Color.red(b), bb = Color.blue(b), ba = Color.green(b);
        int r = (int) (ag + (bg - ag) * ratio);
        int g = (int) (aa + (ba - aa) * ratio);
        int bl = (int) (ab + (bb - ab) * ratio);
        int al = (int) (ar + (br - ar) * ratio);
        return Color.argb(al, r, g, bl);
    }
}
