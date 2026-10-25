package com.oplus.vfxsdk.common;

import android.animation.TimeInterpolator;
import com.oplus.smartenginehelper.ParserTag;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class AnimKey implements IKey {
    private final float[] bezier;
    private float cacheValue;
    private String expr;
    private TimeInterpolator interpolator;
    private final String ipol;
    private final float[] spring;
    private final float time;
    private final String type;
    private float value;

    public static /* synthetic */ AnimKey copy$default(AnimKey animKey, float f, float f2, String str, float f3, String str2, float[] fArr, float[] fArr2, String str3, TimeInterpolator timeInterpolator, int i, Object obj) {
        if ((i & 1) != 0) {
            f = animKey.time;
        }
        if ((i & 2) != 0) {
            f2 = animKey.value;
        }
        if ((i & 4) != 0) {
            str = animKey.type;
        }
        if ((i & 8) != 0) {
            f3 = animKey.cacheValue;
        }
        if ((i & 16) != 0) {
            str2 = animKey.ipol;
        }
        if ((i & 32) != 0) {
            fArr = animKey.bezier;
        }
        if ((i & 64) != 0) {
            fArr2 = animKey.spring;
        }
        if ((i & 128) != 0) {
            str3 = animKey.expr;
        }
        if ((i & 256) != 0) {
            timeInterpolator = animKey.interpolator;
        }
        String str4 = str3;
        TimeInterpolator timeInterpolator2 = timeInterpolator;
        float[] fArr3 = fArr;
        float[] fArr4 = fArr2;
        String str5 = str2;
        String str6 = str;
        return animKey.copy(f, f2, str6, f3, str5, fArr3, fArr4, str4, timeInterpolator2);
    }

    /* renamed from: component1, reason: from getter */
    public final float getTime() {
        return this.time;
    }

    /* renamed from: component2, reason: from getter */
    public final float getValue() {
        return this.value;
    }

    /* renamed from: component3, reason: from getter */
    public final String getType() {
        return this.type;
    }

    /* renamed from: component4, reason: from getter */
    public final float getCacheValue() {
        return this.cacheValue;
    }

    /* renamed from: component5, reason: from getter */
    public final String getIpol() {
        return this.ipol;
    }

    /* renamed from: component6, reason: from getter */
    public final float[] getBezier() {
        return this.bezier;
    }

    /* renamed from: component7, reason: from getter */
    public final float[] getSpring() {
        return this.spring;
    }

    /* renamed from: component8, reason: from getter */
    public final String getExpr() {
        return this.expr;
    }

    /* renamed from: component9, reason: from getter */
    public final TimeInterpolator getInterpolator() {
        return this.interpolator;
    }

    public final AnimKey copy(float time, float value, String type, float cacheValue, String ipol, float[] bezier, float[] spring, String expr, TimeInterpolator interpolator) {
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(ipol, "ipol");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(spring, "spring");
        return new AnimKey(time, value, type, cacheValue, ipol, bezier, spring, expr, interpolator);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AnimKey)) {
            return false;
        }
        AnimKey animKey = (AnimKey) other;
        return Float.compare(this.time, animKey.time) == 0 && Float.compare(this.value, animKey.value) == 0 && Intrinsics.areEqual(this.type, animKey.type) && Float.compare(this.cacheValue, animKey.cacheValue) == 0 && Intrinsics.areEqual(this.ipol, animKey.ipol) && Intrinsics.areEqual(this.bezier, animKey.bezier) && Intrinsics.areEqual(this.spring, animKey.spring) && Intrinsics.areEqual(this.expr, animKey.expr) && Intrinsics.areEqual(this.interpolator, animKey.interpolator);
    }

    public int hashCode() {
        int hashCode = ((((((((((((Float.hashCode(this.time) * 31) + Float.hashCode(this.value)) * 31) + this.type.hashCode()) * 31) + Float.hashCode(this.cacheValue)) * 31) + this.ipol.hashCode()) * 31) + Arrays.hashCode(this.bezier)) * 31) + Arrays.hashCode(this.spring)) * 31;
        String str = this.expr;
        int hashCode2 = (hashCode + (str == null ? 0 : str.hashCode())) * 31;
        TimeInterpolator timeInterpolator = this.interpolator;
        return hashCode2 + (timeInterpolator != null ? timeInterpolator.hashCode() : 0);
    }

    public String toString() {
        return "AnimKey(time=" + this.time + ", value=" + this.value + ", type=" + this.type + ", cacheValue=" + this.cacheValue + ", ipol=" + this.ipol + ", bezier=" + Arrays.toString(this.bezier) + ", spring=" + Arrays.toString(this.spring) + ", expr=" + this.expr + ", interpolator=" + this.interpolator + ")";
    }

    public AnimKey(float f, float f2, String type, float f3, String ipol, float[] bezier, float[] spring, String str, TimeInterpolator timeInterpolator) {
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(ipol, "ipol");
        Intrinsics.checkNotNullParameter(bezier, "bezier");
        Intrinsics.checkNotNullParameter(spring, "spring");
        this.time = f;
        this.value = f2;
        this.type = type;
        this.cacheValue = f3;
        this.ipol = ipol;
        this.bezier = bezier;
        this.spring = spring;
        this.expr = str;
        this.interpolator = timeInterpolator;
    }

    public /* synthetic */ AnimKey(float f, float f2, String str, float f3, String str2, float[] fArr, float[] fArr2, String str3, TimeInterpolator timeInterpolator, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(f, f2, str, f3, str2, fArr, fArr2, (i & 128) != 0 ? null : str3, (i & 256) != 0 ? null : timeInterpolator);
    }

    @Override // com.oplus.vfxsdk.common.IKey
    public void setValue(float f) {
        this.value = f;
    }


    @Override // com.oplus.vfxsdk.common.IKey
    public void setCacheValue(float f) {
        this.cacheValue = f;
    }





    public final void setExpr(String str) {
        this.expr = str;
    }


    public final void setInterpolator(TimeInterpolator timeInterpolator) {
        this.interpolator = timeInterpolator;
    }
}
