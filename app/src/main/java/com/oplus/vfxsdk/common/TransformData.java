package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class TransformData {
    private final Float[] layout;
    private final String[] layout_expr;
    private final Float[] rotate;
    private final Float[] scale;

    public static /* synthetic */ TransformData copy$default(TransformData transformData, Float[] fArr, String[] strArr, Float[] fArr2, Float[] fArr3, int i, Object obj) {
        if ((i & 1) != 0) {
            fArr = transformData.layout;
        }
        if ((i & 2) != 0) {
            strArr = transformData.layout_expr;
        }
        if ((i & 4) != 0) {
            fArr2 = transformData.scale;
        }
        if ((i & 8) != 0) {
            fArr3 = transformData.rotate;
        }
        return transformData.copy(fArr, strArr, fArr2, fArr3);
    }

    /* renamed from: component1, reason: from getter */
    public final Float[] getLayout() {
        return this.layout;
    }

    /* renamed from: component2, reason: from getter */
    public final String[] getLayout_expr() {
        return this.layout_expr;
    }

    /* renamed from: component3, reason: from getter */
    public final Float[] getScale() {
        return this.scale;
    }

    /* renamed from: component4, reason: from getter */
    public final Float[] getRotate() {
        return this.rotate;
    }

    public final TransformData copy(Float[] layout, String[] layout_expr, Float[] scale, Float[] rotate) {
        Intrinsics.checkNotNullParameter(layout, "layout");
        Intrinsics.checkNotNullParameter(scale, "scale");
        Intrinsics.checkNotNullParameter(rotate, "rotate");
        return new TransformData(layout, layout_expr, scale, rotate);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TransformData)) {
            return false;
        }
        TransformData transformData = (TransformData) other;
        return Intrinsics.areEqual(this.layout, transformData.layout) && Intrinsics.areEqual(this.layout_expr, transformData.layout_expr) && Intrinsics.areEqual(this.scale, transformData.scale) && Intrinsics.areEqual(this.rotate, transformData.rotate);
    }

    public int hashCode() {
        int hashCode = Arrays.hashCode(this.layout) * 31;
        String[] strArr = this.layout_expr;
        return ((((hashCode + (strArr == null ? 0 : Arrays.hashCode(strArr))) * 31) + Arrays.hashCode(this.scale)) * 31) + Arrays.hashCode(this.rotate);
    }

    public String toString() {
        return "TransformData(layout=" + Arrays.toString(this.layout) + ", layout_expr=" + Arrays.toString(this.layout_expr) + ", scale=" + Arrays.toString(this.scale) + ", rotate=" + Arrays.toString(this.rotate) + ")";
    }

    public TransformData(Float[] layout, String[] strArr, Float[] scale, Float[] rotate) {
        Intrinsics.checkNotNullParameter(layout, "layout");
        Intrinsics.checkNotNullParameter(scale, "scale");
        Intrinsics.checkNotNullParameter(rotate, "rotate");
        this.layout = layout;
        this.layout_expr = strArr;
        this.scale = scale;
        this.rotate = rotate;
    }




}
