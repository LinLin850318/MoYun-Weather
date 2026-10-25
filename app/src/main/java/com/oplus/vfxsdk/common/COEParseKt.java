package com.oplus.vfxsdk.common;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public abstract class COEParseKt {
    public static final float[] DefaultSpring = {0.0f, 0.6f, 0.0f};
    public static final float[] DefaultBezier = {0.3f, 0.0f, 0.1f, 1.0f};

    public static final float[] getDefaultSpring() {
        return DefaultSpring;
    }

    public static final float[] getDefaultBezier() {
        return DefaultBezier;
    }

    public static final void correctBezier(float[] bezier) {
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        int length = bezier.length;
        for (int i = 0; i < length; i++) {
            if (i % 2 == 0) {
                float f = bezier[i];
                if (f < 0.0f) {
                    f = 0.0f;
                }
                bezier[i] = f;
            }
        }
    }
}
