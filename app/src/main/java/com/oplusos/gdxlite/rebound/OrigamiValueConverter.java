package com.oplusos.gdxlite.rebound;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class OrigamiValueConverter {
    public static double frictionFromOrigamiValue(double d2) {
        if (d2 == 0.0d) {
            return 0.0d;
        }
        return ((d2 - 8.0d) * 3.0d) + 25.0d;
    }

    public static double tensionFromOrigamiValue(double d2) {
        if (d2 == 0.0d) {
            return 0.0d;
        }
        return ((d2 - 30.0d) * 3.62d) + 194.0d;
    }
}
