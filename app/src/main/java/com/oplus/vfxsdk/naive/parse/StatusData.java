package com.oplus.vfxsdk.naive.parse;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class StatusData {
    private final Object anim;
    private final Object value;

    public static /* synthetic */ StatusData copy$default(StatusData statusData, Object obj, Object obj2, int i, Object obj3) {
        if ((i & 1) != 0) {
            obj = statusData.value;
        }
        if ((i & 2) != 0) {
            obj2 = statusData.anim;
        }
        return statusData.copy(obj, obj2);
    }

    /* renamed from: component1, reason: from getter */
    public final Object getValue() {
        return this.value;
    }

    /* renamed from: component2, reason: from getter */
    public final Object getAnim() {
        return this.anim;
    }

    public final StatusData copy(Object value, Object anim) {
        Intrinsics.checkNotNullParameter(value, "value");
        Intrinsics.checkNotNullParameter(anim, "anim");
        return new StatusData(value, anim);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StatusData)) {
            return false;
        }
        StatusData statusData = (StatusData) other;
        return Intrinsics.areEqual(this.value, statusData.value) && Intrinsics.areEqual(this.anim, statusData.anim);
    }

    public int hashCode() {
        return (this.value.hashCode() * 31) + this.anim.hashCode();
    }

    public String toString() {
        return "StatusData(value=" + this.value + ", anim=" + this.anim + ")";
    }

    public StatusData(Object value, Object anim) {
        Intrinsics.checkNotNullParameter(value, "value");
        Intrinsics.checkNotNullParameter(anim, "anim");
        this.value = value;
        this.anim = anim;
    }


}
