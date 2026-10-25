package com.oplus.vfxsdk.common;

import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class PassParams {
    private final UniformValue[] uniformPrams;

    public static /* synthetic */ PassParams copy$default(PassParams passParams, UniformValue[] uniformValueArr, int i, Object obj) {
        if ((i & 1) != 0) {
            uniformValueArr = passParams.uniformPrams;
        }
        return passParams.copy(uniformValueArr);
    }

    /* renamed from: component1, reason: from getter */
    public final UniformValue[] getUniformPrams() {
        return this.uniformPrams;
    }

    public final PassParams copy(UniformValue[] uniformPrams) {
        Intrinsics.checkNotNullParameter(uniformPrams, "uniformPrams");
        return new PassParams(uniformPrams);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return (other instanceof PassParams) && Intrinsics.areEqual(this.uniformPrams, ((PassParams) other).uniformPrams);
    }

    public int hashCode() {
        return Arrays.hashCode(this.uniformPrams);
    }

    public String toString() {
        return "PassParams(uniformPrams=" + Arrays.toString(this.uniformPrams) + ")";
    }

    public PassParams(UniformValue[] uniformPrams) {
        Intrinsics.checkNotNullParameter(uniformPrams, "uniformPrams");
        this.uniformPrams = uniformPrams;
    }

}
