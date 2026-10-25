package com.oplus.vfxsdk.common;

import java.util.Arrays;
import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class COEMiniData {
    private HashMap<String, AnimatorValue> animParams;
    private ExprExtra[] exprExtras;
    private COEExpressions expressions;

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ COEMiniData copy$default(COEMiniData cOEMiniData, HashMap hashMap, COEExpressions cOEExpressions, ExprExtra[] exprExtraArr, int i, Object obj) {
        if ((i & 1) != 0) {
            hashMap = cOEMiniData.animParams;
        }
        if ((i & 2) != 0) {
            cOEExpressions = cOEMiniData.expressions;
        }
        if ((i & 4) != 0) {
            exprExtraArr = cOEMiniData.exprExtras;
        }
        return cOEMiniData.copy(hashMap, cOEExpressions, exprExtraArr);
    }

    public final HashMap<String, AnimatorValue> component1() {
        return this.animParams;
    }

    /* renamed from: component2, reason: from getter */
    public final COEExpressions getExpressions() {
        return this.expressions;
    }

    /* renamed from: component3, reason: from getter */
    public final ExprExtra[] getExprExtras() {
        return this.exprExtras;
    }

    public final COEMiniData copy(HashMap<String, AnimatorValue> animParams, COEExpressions expressions, ExprExtra[] exprExtras) {
        return new COEMiniData(animParams, expressions, exprExtras);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof COEMiniData)) {
            return false;
        }
        COEMiniData cOEMiniData = (COEMiniData) other;
        return Intrinsics.areEqual(this.animParams, cOEMiniData.animParams) && Intrinsics.areEqual(this.expressions, cOEMiniData.expressions) && Intrinsics.areEqual(this.exprExtras, cOEMiniData.exprExtras);
    }

    public int hashCode() {
        HashMap<String, AnimatorValue> hashMap = this.animParams;
        int hashCode = (hashMap == null ? 0 : hashMap.hashCode()) * 31;
        COEExpressions cOEExpressions = this.expressions;
        int hashCode2 = (hashCode + (cOEExpressions == null ? 0 : cOEExpressions.hashCode())) * 31;
        ExprExtra[] exprExtraArr = this.exprExtras;
        return hashCode2 + (exprExtraArr != null ? Arrays.hashCode(exprExtraArr) : 0);
    }

    public String toString() {
        return "COEMiniData(animParams=" + this.animParams + ", expressions=" + this.expressions + ", exprExtras=" + Arrays.toString(this.exprExtras) + ")";
    }

    public COEMiniData(HashMap<String, AnimatorValue> hashMap, COEExpressions cOEExpressions, ExprExtra[] exprExtraArr) {
        this.animParams = hashMap;
        this.expressions = cOEExpressions;
        this.exprExtras = exprExtraArr;
    }

    public final HashMap<String, AnimatorValue> getAnimParams() {
        return this.animParams;
    }

    public final void setAnimParams(HashMap<String, AnimatorValue> hashMap) {
        this.animParams = hashMap;
    }


    public final void setExpressions(COEExpressions cOEExpressions) {
        this.expressions = cOEExpressions;
    }


    public final void setExprExtras(ExprExtra[] exprExtraArr) {
        this.exprExtras = exprExtraArr;
    }
}
