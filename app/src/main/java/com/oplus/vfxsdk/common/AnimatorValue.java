package com.oplus.vfxsdk.common;

import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class AnimatorValue {
    private final AnimLine[] animLines;
    private final float currentTime;
    private final AnimLine eventLine;
    private final int id;
    private final String name;

    public static /* synthetic */ AnimatorValue copy$default(AnimatorValue animatorValue, int i, String str, float f, AnimLine[] animLineArr, AnimLine animLine, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            i = animatorValue.id;
        }
        if ((i2 & 2) != 0) {
            str = animatorValue.name;
        }
        if ((i2 & 4) != 0) {
            f = animatorValue.currentTime;
        }
        if ((i2 & 8) != 0) {
            animLineArr = animatorValue.animLines;
        }
        if ((i2 & 16) != 0) {
            animLine = animatorValue.eventLine;
        }
        AnimLine animLine2 = animLine;
        float f2 = f;
        return animatorValue.copy(i, str, f2, animLineArr, animLine2);
    }

    /* renamed from: component1, reason: from getter */
    public final int getId() {
        return this.id;
    }

    /* renamed from: component2, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component3, reason: from getter */
    public final float getCurrentTime() {
        return this.currentTime;
    }

    /* renamed from: component4, reason: from getter */
    public final AnimLine[] getAnimLines() {
        return this.animLines;
    }

    /* renamed from: component5, reason: from getter */
    public final AnimLine getEventLine() {
        return this.eventLine;
    }

    public final AnimatorValue copy(int id, String name, float currentTime, AnimLine[] animLines, AnimLine eventLine) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(animLines, "animLines");
        return new AnimatorValue(id, name, currentTime, animLines, eventLine);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AnimatorValue)) {
            return false;
        }
        AnimatorValue animatorValue = (AnimatorValue) other;
        return this.id == animatorValue.id && Intrinsics.areEqual(this.name, animatorValue.name) && Float.compare(this.currentTime, animatorValue.currentTime) == 0 && Intrinsics.areEqual(this.animLines, animatorValue.animLines) && Intrinsics.areEqual(this.eventLine, animatorValue.eventLine);
    }

    public int hashCode() {
        int hashCode = ((((((Integer.hashCode(this.id) * 31) + this.name.hashCode()) * 31) + Float.hashCode(this.currentTime)) * 31) + Arrays.hashCode(this.animLines)) * 31;
        AnimLine animLine = this.eventLine;
        return hashCode + (animLine == null ? 0 : animLine.hashCode());
    }

    public String toString() {
        return "AnimatorValue(id=" + this.id + ", name=" + this.name + ", currentTime=" + this.currentTime + ", animLines=" + Arrays.toString(this.animLines) + ", eventLine=" + this.eventLine + ")";
    }

    public AnimatorValue(int i, String name, float f, AnimLine[] animLines, AnimLine animLine) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(animLines, "animLines");
        this.id = i;
        this.name = name;
        this.currentTime = f;
        this.animLines = animLines;
        this.eventLine = animLine;
    }

    public /* synthetic */ AnimatorValue(int i, String str, float f, AnimLine[] animLineArr, AnimLine animLine, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(i, str, f, animLineArr, (i2 & 16) != 0 ? null : animLine);
    }





}
