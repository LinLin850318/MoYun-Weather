package com.oplus.vfxsdk.common.parameter;

import kotlin.jvm.functions.Function0;

public interface IParameter {
    Object copyValue();

    Object getValue();

    void setAnimEndListener(Function0 function0);

    void setAnimStartListener(Function0 function0);
}
