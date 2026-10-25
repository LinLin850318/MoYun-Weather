package com.oplus.vfxsdk.naive.coe.model;

import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class COEOptions {
    public int caps;
    public String renderThreadName;

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof COEOptions)) {
            return false;
        }
        COEOptions cOEOptions = (COEOptions) obj;
        return this.caps == cOEOptions.caps && Intrinsics.areEqual(this.renderThreadName, cOEOptions.renderThreadName);
    }

    public int hashCode() {
        int hashCode = Integer.hashCode(this.caps) * 31;
        String str = this.renderThreadName;
        return hashCode + (str == null ? 0 : str.hashCode());
    }

    public String toString() {
        return "COEOptions(caps=" + this.caps + ", renderThreadName=" + this.renderThreadName + ")";
    }

    public COEOptions(int i, String str) {
        this.caps = i;
        this.renderThreadName = str;
    }

    public /* synthetic */ COEOptions(int i, String str, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this((i2 & 1) != 0 ? 0 : i, (i2 & 2) != 0 ? null : str);
    }

    public final int getCaps() {
        return this.caps;
    }

    public final String getRenderThreadName() {
        return this.renderThreadName;
    }
}
