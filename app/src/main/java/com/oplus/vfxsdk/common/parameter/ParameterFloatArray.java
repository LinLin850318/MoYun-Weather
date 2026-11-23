package com.oplus.vfxsdk.common.parameter;

import kotlin.jvm.internal.Intrinsics;

public final class ParameterFloatArray extends AbsParameter {
    public ParameterFloatArray(Param param, IUpdate update) {
        super(param, update);
        Intrinsics.checkNotNullParameter(param, "param");
        Intrinsics.checkNotNullParameter(update, "update");
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public float[] copyValue() {
        return (float[]) ((float[]) getValue()).clone();
    }
}
