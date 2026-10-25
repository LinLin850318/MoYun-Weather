package com.oplus.vfxsdk.common;

import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public abstract class AnimatorKt {
    public static final int binarySearchByKey(Object[] objArr, Comparable key, Function1 selector) {
        Intrinsics.checkNotNullParameter(objArr, "<this>");
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(selector, "selector");
        int length = objArr.length - 1;
        int i = 0;
        while (i <= length) {
            int i2 = i + length;
            int compareTo = key.compareTo((Comparable) selector.invoke(objArr[i2]));
            if (compareTo < 0) {
                length = i2 - 1;
            } else {
                if (compareTo <= 0) {
                    return i2;
                }
                i = i2 + 1;
            }
        }
        return i;
    }
}
