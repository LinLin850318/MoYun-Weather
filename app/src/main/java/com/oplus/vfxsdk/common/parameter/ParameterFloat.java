package com.oplus.vfxsdk.common.parameter;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class ParameterFloat extends AbsParameter {
    public ParameterFloat(Param param, IUpdate update) {
        super(param, update);
        Intrinsics.checkNotNullParameter(param, "param");
        Intrinsics.checkNotNullParameter(update, "update");
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public Float copyValue() {
        return (Float) getValue();
    }
}
