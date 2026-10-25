package com.oplus.vfxsdk.common;

import java.util.Arrays;
import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class COEData {
    private HashMap<String, AnimatorValue> animParams;
    private long cT;
    private long cV;
    private COEExpressions expressions;
    private Layer[] layers;
    private int mV;
    private String name;
    private int v;

    public static /* synthetic */ COEData copy$default(COEData cOEData, String str, int i, int i2, long j, long j2, Layer[] layerArr, COEExpressions cOEExpressions, HashMap hashMap, int i3, Object obj) {
        if ((i3 & 1) != 0) {
            str = cOEData.name;
        }
        if ((i3 & 2) != 0) {
            i = cOEData.v;
        }
        if ((i3 & 4) != 0) {
            i2 = cOEData.mV;
        }
        if ((i3 & 8) != 0) {
            j = cOEData.cT;
        }
        if ((i3 & 16) != 0) {
            j2 = cOEData.cV;
        }
        if ((i3 & 32) != 0) {
            layerArr = cOEData.layers;
        }
        if ((i3 & 64) != 0) {
            cOEExpressions = cOEData.expressions;
        }
        if ((i3 & 128) != 0) {
            hashMap = cOEData.animParams;
        }
        HashMap hashMap2 = hashMap;
        Layer[] layerArr2 = layerArr;
        long j3 = j2;
        long j4 = j;
        int i4 = i2;
        return cOEData.copy(str, i, i4, j4, j3, layerArr2, cOEExpressions, hashMap2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component2, reason: from getter */
    public final int getV() {
        return this.v;
    }

    /* renamed from: component3, reason: from getter */
    public final int getMV() {
        return this.mV;
    }

    /* renamed from: component4, reason: from getter */
    public final long getCT() {
        return this.cT;
    }

    /* renamed from: component5, reason: from getter */
    public final long getCV() {
        return this.cV;
    }

    /* renamed from: component6, reason: from getter */
    public final Layer[] getLayers() {
        return this.layers;
    }

    /* renamed from: component7, reason: from getter */
    public final COEExpressions getExpressions() {
        return this.expressions;
    }

    public final HashMap<String, AnimatorValue> component8() {
        return this.animParams;
    }

    public final COEData copy(String name, int v, int mV, long cT, long cV, Layer[] layers, COEExpressions expressions, HashMap<String, AnimatorValue> animParams) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(layers, "layers");
        Intrinsics.checkNotNullParameter(expressions, "expressions");
        return new COEData(name, v, mV, cT, cV, layers, expressions, animParams);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof COEData)) {
            return false;
        }
        COEData cOEData = (COEData) other;
        return Intrinsics.areEqual(this.name, cOEData.name) && this.v == cOEData.v && this.mV == cOEData.mV && this.cT == cOEData.cT && this.cV == cOEData.cV && Intrinsics.areEqual(this.layers, cOEData.layers) && Intrinsics.areEqual(this.expressions, cOEData.expressions) && Intrinsics.areEqual(this.animParams, cOEData.animParams);
    }

    public int hashCode() {
        int hashCode = ((((((((((((this.name.hashCode() * 31) + Integer.hashCode(this.v)) * 31) + Integer.hashCode(this.mV)) * 31) + Long.hashCode(this.cT)) * 31) + Long.hashCode(this.cV)) * 31) + Arrays.hashCode(this.layers)) * 31) + this.expressions.hashCode()) * 31;
        HashMap<String, AnimatorValue> hashMap = this.animParams;
        return hashCode + (hashMap == null ? 0 : hashMap.hashCode());
    }

    public String toString() {
        return "COEData(name=" + this.name + ", v=" + this.v + ", mV=" + this.mV + ", cT=" + this.cT + ", cV=" + this.cV + ", layers=" + Arrays.toString(this.layers) + ", expressions=" + this.expressions + ", animParams=" + this.animParams + ")";
    }

    public COEData(String name, int i, int i2, long j, long j2, Layer[] layers, COEExpressions expressions, HashMap<String, AnimatorValue> hashMap) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(layers, "layers");
        Intrinsics.checkNotNullParameter(expressions, "expressions");
        this.name = name;
        this.v = i;
        this.mV = i2;
        this.cT = j;
        this.cV = j2;
        this.layers = layers;
        this.expressions = expressions;
        this.animParams = hashMap;
    }

    public /* synthetic */ COEData(String str, int i, int i2, long j, long j2, Layer[] layerArr, COEExpressions cOEExpressions, HashMap hashMap, int i3, DefaultConstructorMarker defaultConstructorMarker) {
        this((i3 & 1) != 0 ? "" : str, (i3 & 2) != 0 ? 0 : i, (i3 & 4) != 0 ? 0 : i2, (i3 & 8) != 0 ? 0L : j, (i3 & 16) != 0 ? 1L : j2, layerArr, cOEExpressions, hashMap);
    }


    public final void setName(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.name = str;
    }


    public final void setV(int i) {
        this.v = i;
    }


    public final void setMV(int i) {
        this.mV = i;
    }


    public final void setCT(long j) {
        this.cT = j;
    }


    public final void setCV(long j) {
        this.cV = j;
    }


    public final void setLayers(Layer[] layerArr) {
        Intrinsics.checkNotNullParameter(layerArr, "<set-?>");
        this.layers = layerArr;
    }


    public final void setExpressions(COEExpressions cOEExpressions) {
        Intrinsics.checkNotNullParameter(cOEExpressions, "<set-?>");
        this.expressions = cOEExpressions;
    }

    public final HashMap<String, AnimatorValue> getAnimParams() {
        return this.animParams;
    }

    public final void setAnimParams(HashMap<String, AnimatorValue> hashMap) {
        this.animParams = hashMap;
    }
}
