package com.oplus.vfxsdk.naive.parse;

import com.oplus.vfxsdk.common.Uniform;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class SystemUniform {
    private final int passIndex;
    private final Uniform uniform;

    public static /* synthetic */ SystemUniform copy$default(SystemUniform systemUniform, int i, Uniform uniform, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            i = systemUniform.passIndex;
        }
        if ((i2 & 2) != 0) {
            uniform = systemUniform.uniform;
        }
        return systemUniform.copy(i, uniform);
    }

    /* renamed from: component1, reason: from getter */
    public final int getPassIndex() {
        return this.passIndex;
    }

    /* renamed from: component2, reason: from getter */
    public final Uniform getUniform() {
        return this.uniform;
    }

    public final SystemUniform copy(int passIndex, Uniform uniform) {
        Intrinsics.checkNotNullParameter(uniform, "uniform");
        return new SystemUniform(passIndex, uniform);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SystemUniform)) {
            return false;
        }
        SystemUniform systemUniform = (SystemUniform) other;
        return this.passIndex == systemUniform.passIndex && Intrinsics.areEqual(this.uniform, systemUniform.uniform);
    }

    public int hashCode() {
        return (Integer.hashCode(this.passIndex) * 31) + this.uniform.hashCode();
    }

    public String toString() {
        return "SystemUniform(passIndex=" + this.passIndex + ", uniform=" + this.uniform + ")";
    }

    public SystemUniform(int i, Uniform uniform) {
        Intrinsics.checkNotNullParameter(uniform, "uniform");
        this.passIndex = i;
        this.uniform = uniform;
    }


}
