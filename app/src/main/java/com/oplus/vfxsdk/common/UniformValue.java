package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class UniformValue {
    private final float[] bezier;
    private final int delay;
    private final long duration;
    private final String ipol;
    private final String name;
    private final float[] spring;
    private final UniformType type;
    private Object[] values;

    public static /* synthetic */ UniformValue copy$default(UniformValue uniformValue, String str, UniformType uniformType, Object[] objArr, int i, long j, String str2, float[] fArr, float[] fArr2, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            str = uniformValue.name;
        }
        if ((i2 & 2) != 0) {
            uniformType = uniformValue.type;
        }
        if ((i2 & 4) != 0) {
            objArr = uniformValue.values;
        }
        if ((i2 & 8) != 0) {
            i = uniformValue.delay;
        }
        if ((i2 & 16) != 0) {
            j = uniformValue.duration;
        }
        if ((i2 & 32) != 0) {
            str2 = uniformValue.ipol;
        }
        if ((i2 & 64) != 0) {
            fArr = uniformValue.bezier;
        }
        if ((i2 & 128) != 0) {
            fArr2 = uniformValue.spring;
        }
        float[] fArr3 = fArr2;
        String str3 = str2;
        long j2 = j;
        Object[] objArr2 = objArr;
        int i3 = i;
        return uniformValue.copy(str, uniformType, objArr2, i3, j2, str3, fArr, fArr3);
    }

    /* renamed from: component1, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component2, reason: from getter */
    public final UniformType getType() {
        return this.type;
    }

    /* renamed from: component3, reason: from getter */
    public final Object[] getValues() {
        return this.values;
    }

    /* renamed from: component4, reason: from getter */
    public final int getDelay() {
        return this.delay;
    }

    /* renamed from: component5, reason: from getter */
    public final long getDuration() {
        return this.duration;
    }

    /* renamed from: component6, reason: from getter */
    public final String getIpol() {
        return this.ipol;
    }

    /* renamed from: component7, reason: from getter */
    public final float[] getBezier() {
        return this.bezier;
    }

    /* renamed from: component8, reason: from getter */
    public final float[] getSpring() {
        return this.spring;
    }

    public final UniformValue copy(String name, UniformType type, Object[] values, int delay, long duration, String ipol, float[] bezier, float[] spring) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(values, "values");
        Intrinsics.checkNotNullParameter(ipol, "ipol");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(spring, "spring");
        return new UniformValue(name, type, values, delay, duration, ipol, bezier, spring);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UniformValue)) {
            return false;
        }
        UniformValue uniformValue = (UniformValue) other;
        return Intrinsics.areEqual(this.name, uniformValue.name) && this.type == uniformValue.type && Intrinsics.areEqual(this.values, uniformValue.values) && this.delay == uniformValue.delay && this.duration == uniformValue.duration && Intrinsics.areEqual(this.ipol, uniformValue.ipol) && Intrinsics.areEqual(this.bezier, uniformValue.bezier) && Intrinsics.areEqual(this.spring, uniformValue.spring);
    }

    public int hashCode() {
        return (((((((((((((this.name.hashCode() * 31) + this.type.hashCode()) * 31) + Arrays.hashCode(this.values)) * 31) + Integer.hashCode(this.delay)) * 31) + Long.hashCode(this.duration)) * 31) + this.ipol.hashCode()) * 31) + Arrays.hashCode(this.bezier)) * 31) + Arrays.hashCode(this.spring);
    }

    public String toString() {
        return "UniformValue(name=" + this.name + ", type=" + this.type + ", values=" + Arrays.toString(this.values) + ", delay=" + this.delay + ", duration=" + this.duration + ", ipol=" + this.ipol + ", bezier=" + Arrays.toString(this.bezier) + ", spring=" + Arrays.toString(this.spring) + ")";
    }

    public UniformValue(String name, UniformType type, Object[] values, int i, long j, String ipol, float[] bezier, float[] spring) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(values, "values");
        Intrinsics.checkNotNullParameter(ipol, "ipol");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(spring, "spring");
        this.name = name;
        this.type = type;
        this.values = values;
        this.delay = i;
        this.duration = j;
        this.ipol = ipol;
        this.bezier = bezier;
        this.spring = spring;
    }




    public final void setValues(Object[] objArr) {
        Intrinsics.checkNotNullParameter(objArr, "<set-?>");
        this.values = objArr;
    }




    public /* synthetic */ UniformValue(String str, UniformType uniformType, Object[] objArr, int i, long j, String str2, float[] fArr, float[] fArr2, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, uniformType, objArr, (i2 & 8) != 0 ? 0 : i, (i2 & 16) != 0 ? 400L : j, str2, (i2 & 64) != 0 ? COEParseKt.getDefaultBezier() : fArr, (i2 & 128) != 0 ? COEParseKt.getDefaultSpring() : fArr2);
    }


}
