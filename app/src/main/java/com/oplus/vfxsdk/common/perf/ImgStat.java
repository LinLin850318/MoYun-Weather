package com.oplus.vfxsdk.common.perf;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class ImgStat {
    public final int fileSize;
    public final int loadTime;
    public final String mediaType;
    public final String name;

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ImgStat)) {
            return false;
        }
        ImgStat imgStat = (ImgStat) obj;
        return Intrinsics.areEqual(this.name, imgStat.name) && this.fileSize == imgStat.fileSize && Intrinsics.areEqual(this.mediaType, imgStat.mediaType) && this.loadTime == imgStat.loadTime;
    }

    public int hashCode() {
        return (((((this.name.hashCode() * 31) + Integer.hashCode(this.fileSize)) * 31) + this.mediaType.hashCode()) * 31) + Integer.hashCode(this.loadTime);
    }

    public String toString() {
        return "ImgStat(name=" + this.name + ", fileSize=" + this.fileSize + ", mediaType=" + this.mediaType + ", loadTime=" + this.loadTime + ")";
    }

    public ImgStat(String name, int i, String mediaType, int i2) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(mediaType, "mediaType");
        this.name = name;
        this.fileSize = i;
        this.mediaType = mediaType;
        this.loadTime = i2;
    }
}
