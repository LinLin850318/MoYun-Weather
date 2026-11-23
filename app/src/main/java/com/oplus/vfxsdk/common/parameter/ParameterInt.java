package com.oplus.vfxsdk.common.parameter;

import kotlin.jvm.internal.Intrinsics;

public final class ParameterInt extends AbsParameter {
    public ParameterInt(Param param, IUpdate update) {
        super(param, update);
        Intrinsics.checkNotNullParameter(param, "param");
        Intrinsics.checkNotNullParameter(update, "update");
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public Integer copyValue() {
        return (Integer) getValue();
    }
}
