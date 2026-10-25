package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class ExprExtra {
    private final String nodeId;
    private final String type;
    private final Object value;

    public static /* synthetic */ ExprExtra copy$default(ExprExtra exprExtra, String str, String str2, Object obj, int i, Object obj2) {
        if ((i & 1) != 0) {
            str = exprExtra.nodeId;
        }
        if ((i & 2) != 0) {
            str2 = exprExtra.type;
        }
        if ((i & 4) != 0) {
            obj = exprExtra.value;
        }
        return exprExtra.copy(str, str2, obj);
    }

    /* renamed from: component1, reason: from getter */
    public final String getNodeId() {
        return this.nodeId;
    }

    /* renamed from: component2, reason: from getter */
    public final String getType() {
        return this.type;
    }

    /* renamed from: component3, reason: from getter */
    public final Object getValue() {
        return this.value;
    }

    public final ExprExtra copy(String nodeId, String type, Object value) {
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(value, "value");
        return new ExprExtra(nodeId, type, value);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ExprExtra)) {
            return false;
        }
        ExprExtra exprExtra = (ExprExtra) other;
        return Intrinsics.areEqual(this.nodeId, exprExtra.nodeId) && Intrinsics.areEqual(this.type, exprExtra.type) && Intrinsics.areEqual(this.value, exprExtra.value);
    }

    public int hashCode() {
        return (((this.nodeId.hashCode() * 31) + this.type.hashCode()) * 31) + this.value.hashCode();
    }

    public String toString() {
        return "ExprExtra(nodeId=" + this.nodeId + ", type=" + this.type + ", value=" + this.value + ")";
    }

    public ExprExtra(String nodeId, String type, Object value) {
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(value, "value");
        this.nodeId = nodeId;
        this.type = type;
        this.value = value;
    }



}
