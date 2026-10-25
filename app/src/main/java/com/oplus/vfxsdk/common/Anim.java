package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class Anim {
    private final Float[] bezier;
    private final long duration;
    private final String type;
    private final String uniformName;
    private final Object value;

    public static /* synthetic */ Anim copy$default(Anim anim, String str, String str2, Float[] fArr, Object obj, long j, int i, Object obj2) {
        if ((i & 1) != 0) {
            str = anim.uniformName;
        }
        if ((i & 2) != 0) {
            str2 = anim.type;
        }
        if ((i & 4) != 0) {
            fArr = anim.bezier;
        }
        if ((i & 8) != 0) {
            obj = anim.value;
        }
        if ((i & 16) != 0) {
            j = anim.duration;
        }
        long j2 = j;
        return anim.copy(str, str2, fArr, obj, j2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getUniformName() {
        return this.uniformName;
    }

    /* renamed from: component2, reason: from getter */
    public final String getType() {
        return this.type;
    }

    /* renamed from: component3, reason: from getter */
    public final Float[] getBezier() {
        return this.bezier;
    }

    /* renamed from: component4, reason: from getter */
    public final Object getValue() {
        return this.value;
    }

    /* renamed from: component5, reason: from getter */
    public final long getDuration() {
        return this.duration;
    }

    public final Anim copy(String uniformName, String type, Float[] bezier, Object value, long duration) {
        Intrinsics.checkNotNullParameter(uniformName, "uniformName");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(value, "value");
        return new Anim(uniformName, type, bezier, value, duration);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Anim)) {
            return false;
        }
        Anim anim = (Anim) other;
        return Intrinsics.areEqual(this.uniformName, anim.uniformName) && Intrinsics.areEqual(this.type, anim.type) && Intrinsics.areEqual(this.bezier, anim.bezier) && Intrinsics.areEqual(this.value, anim.value) && this.duration == anim.duration;
    }

    public int hashCode() {
        return (((((((this.uniformName.hashCode() * 31) + this.type.hashCode()) * 31) + Arrays.hashCode(this.bezier)) * 31) + this.value.hashCode()) * 31) + Long.hashCode(this.duration);
    }

    public String toString() {
        return "Anim(uniformName=" + this.uniformName + ", type=" + this.type + ", bezier=" + Arrays.toString(this.bezier) + ", value=" + this.value + ", duration=" + this.duration + ")";
    }

    public Anim(String uniformName, String type, Float[] bezier, Object value, long j) {
        Intrinsics.checkNotNullParameter(uniformName, "uniformName");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(value, "value");
        this.uniformName = uniformName;
        this.type = type;
        this.bezier = bezier;
        this.value = value;
        this.duration = j;
    }





}
