package com.oplus.vfxsdk.common.parameter;

import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public abstract class AbsParameter implements IParameter {
    public Function0 endCb;
    public final Param param;
    public Function0 startCb;
    public final IUpdate update;
    public Object value;

    public AbsParameter(Param param, IUpdate update) {
        Intrinsics.checkNotNullParameter(param, "param");
        Intrinsics.checkNotNullParameter(update, "update");
        this.param = param;
        this.update = update;
        this.value = param.getDefaultValue();
    }

    public final Param getParam() {
        return this.param;
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public Object getValue() {
        return this.value;
    }

    public void setValue(Object obj) {
        this.value = obj;
    }

    public void updateValue(Object obj) {
        if (Intrinsics.areEqual(getValue(), obj)) {
            return;
        }
        setValue(obj);
        IUpdate iUpdate = this.update;
        String name = this.param.getName();
        Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Any");
        iUpdate.updateValue(name, obj);
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public void setAnimStartListener(Function0 cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.startCb = cb;
    }

    @Override // com.oplus.vfxsdk.common.parameter.IParameter
    public void setAnimEndListener(Function0 cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.endCb = cb;
    }
}
