package com.oplus.vfxsdk.naive.coe.engine;

import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class ParameterEntry<T> {
    private final String paraName;
    private final int passIndex;
    private final T[] values;

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ ParameterEntry copy$default(ParameterEntry parameterEntry, int i, String str, Object[] objArr, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            i = parameterEntry.passIndex;
        }
        if ((i2 & 2) != 0) {
            str = parameterEntry.paraName;
        }
        if ((i2 & 4) != 0) {
            objArr = parameterEntry.values;
        }
        return parameterEntry.copy(i, str, objArr);
    }

    /* renamed from: component1, reason: from getter */
    public final int getPassIndex() {
        return this.passIndex;
    }

    /* renamed from: component2, reason: from getter */
    public final String getParaName() {
        return this.paraName;
    }

    public final T[] component3() {
        return this.values;
    }

    public final ParameterEntry<T> copy(int passIndex, String paraName, T[] values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        return new ParameterEntry<>(passIndex, paraName, values);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ParameterEntry)) {
            return false;
        }
        ParameterEntry parameterEntry = (ParameterEntry) other;
        return this.passIndex == parameterEntry.passIndex && Intrinsics.areEqual(this.paraName, parameterEntry.paraName) && Intrinsics.areEqual(this.values, parameterEntry.values);
    }

    public int hashCode() {
        return (((Integer.hashCode(this.passIndex) * 31) + this.paraName.hashCode()) * 31) + Arrays.hashCode(this.values);
    }

    public String toString() {
        return "ParameterEntry(passIndex=" + this.passIndex + ", paraName=" + this.paraName + ", values=" + Arrays.toString(this.values) + ")";
    }

    public ParameterEntry(int i, String paraName, T[] values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        this.passIndex = i;
        this.paraName = paraName;
        this.values = values;
    }



    public final T[] getValues() {
        return this.values;
    }
}
