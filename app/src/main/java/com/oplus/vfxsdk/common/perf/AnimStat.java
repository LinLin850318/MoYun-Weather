package com.oplus.vfxsdk.common.perf;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class AnimStat {
    public final long duration;
    public final long endTime;
    public final String name;
    public final long startTime;

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AnimStat)) {
            return false;
        }
        AnimStat animStat = (AnimStat) obj;
        return Intrinsics.areEqual(this.name, animStat.name) && this.startTime == animStat.startTime && this.endTime == animStat.endTime && this.duration == animStat.duration;
    }

    public int hashCode() {
        return (((((this.name.hashCode() * 31) + Long.hashCode(this.startTime)) * 31) + Long.hashCode(this.endTime)) * 31) + Long.hashCode(this.duration);
    }

    public String toString() {
        return "AnimStat(name=" + this.name + ", startTime=" + this.startTime + ", endTime=" + this.endTime + ", duration=" + this.duration + ")";
    }

    public AnimStat(String name, long j, long j2, long j3) {
        Intrinsics.checkNotNullParameter(name, "name");
        this.name = name;
        this.startTime = j;
        this.endTime = j2;
        this.duration = j3;
    }
}
