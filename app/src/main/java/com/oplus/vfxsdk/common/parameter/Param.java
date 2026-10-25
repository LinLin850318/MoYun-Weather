package com.oplus.vfxsdk.common.parameter;

import android.animation.TimeInterpolator;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class Param {
    public Object defaultValue;
    public final long delay;
    public final long duration;
    public TimeInterpolator interpolator;
    public final String ipol;
    public String name;

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Param)) {
            return false;
        }
        Param param = (Param) obj;
        return Intrinsics.areEqual(this.name, param.name) && Intrinsics.areEqual(this.defaultValue, param.defaultValue) && Intrinsics.areEqual(this.interpolator, param.interpolator) && this.duration == param.duration && this.delay == param.delay && Intrinsics.areEqual(this.ipol, param.ipol);
    }

    public int hashCode() {
        int hashCode = this.name.hashCode() * 31;
        Object obj = this.defaultValue;
        return ((((((((hashCode + (obj == null ? 0 : obj.hashCode())) * 31) + this.interpolator.hashCode()) * 31) + Long.hashCode(this.duration)) * 31) + Long.hashCode(this.delay)) * 31) + this.ipol.hashCode();
    }

    public String toString() {
        return "Param(name=" + this.name + ", defaultValue=" + this.defaultValue + ", interpolator=" + this.interpolator + ", duration=" + this.duration + ", delay=" + this.delay + ", ipol=" + this.ipol + ")";
    }

    public Param(String name, Object obj, TimeInterpolator interpolator, long j, long j2, String ipol) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(interpolator, "interpolator");
        Intrinsics.checkNotNullParameter(ipol, "ipol");
        this.name = name;
        this.defaultValue = obj;
        this.interpolator = interpolator;
        this.duration = j;
        this.delay = j2;
        this.ipol = ipol;
    }

    public final String getName() {
        return this.name;
    }

    public final Object getDefaultValue() {
        return this.defaultValue;
    }

    public final TimeInterpolator getInterpolator() {
        return this.interpolator;
    }

    public final void setInterpolator(TimeInterpolator timeInterpolator) {
        Intrinsics.checkNotNullParameter(timeInterpolator, "<set-?>");
        this.interpolator = timeInterpolator;
    }

    public /* synthetic */ Param(String str, Object obj, TimeInterpolator timeInterpolator, long j, long j2, String str2, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, obj, timeInterpolator, (i & 8) != 0 ? 0L : j, (i & 16) != 0 ? 0L : j2, (i & 32) != 0 ? "bezier" : str2);
    }
}
