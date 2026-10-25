package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import okio.Segment;
/* loaded from: classes4.dex */
public final /* data */ class Uniform {
    private final Integer colorMode;
    private final Integer filterMode;
    private final boolean flip;
    private final int format;
    private final int height;
    private final int id;
    private final String mediaType;
    private final String name;
    private final UniformType type;
    private final Object value;
    private final float w;
    private final int width;
    private final Integer wrapMode;
    private final float x;
    private final float y;
    private final float z;

    /* renamed from: component1, reason: from getter */
    public final int getId() {
        return this.id;
    }

    /* renamed from: component10, reason: from getter */
    public final int getHeight() {
        return this.height;
    }

    /* renamed from: component11, reason: from getter */
    public final int getFormat() {
        return this.format;
    }

    /* renamed from: component12, reason: from getter */
    public final boolean getFlip() {
        return this.flip;
    }

    /* renamed from: component13, reason: from getter */
    public final Integer getWrapMode() {
        return this.wrapMode;
    }

    /* renamed from: component14, reason: from getter */
    public final String getMediaType() {
        return this.mediaType;
    }

    /* renamed from: component15, reason: from getter */
    public final Integer getFilterMode() {
        return this.filterMode;
    }

    /* renamed from: component16, reason: from getter */
    public final Integer getColorMode() {
        return this.colorMode;
    }

    /* renamed from: component2, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component3, reason: from getter */
    public final UniformType getType() {
        return this.type;
    }

    /* renamed from: component4, reason: from getter */
    public final Object getValue() {
        return this.value;
    }

    /* renamed from: component5, reason: from getter */
    public final float getX() {
        return this.x;
    }

    /* renamed from: component6, reason: from getter */
    public final float getY() {
        return this.y;
    }

    /* renamed from: component7, reason: from getter */
    public final float getZ() {
        return this.z;
    }

    /* renamed from: component8, reason: from getter */
    public final float getW() {
        return this.w;
    }

    /* renamed from: component9, reason: from getter */
    public final int getWidth() {
        return this.width;
    }

    public final Uniform copy(int id, String name, UniformType type, Object value, float x, float y, float z, float w, int width, int height, int format, boolean flip, Integer wrapMode, String mediaType, Integer filterMode, Integer colorMode) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(mediaType, "mediaType");
        return new Uniform(id, name, type, value, x, y, z, w, width, height, format, flip, wrapMode, mediaType, filterMode, colorMode);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Uniform)) {
            return false;
        }
        Uniform uniform = (Uniform) other;
        return this.id == uniform.id && Intrinsics.areEqual(this.name, uniform.name) && this.type == uniform.type && Intrinsics.areEqual(this.value, uniform.value) && Float.compare(this.x, uniform.x) == 0 && Float.compare(this.y, uniform.y) == 0 && Float.compare(this.z, uniform.z) == 0 && Float.compare(this.w, uniform.w) == 0 && this.width == uniform.width && this.height == uniform.height && this.format == uniform.format && this.flip == uniform.flip && Intrinsics.areEqual(this.wrapMode, uniform.wrapMode) && Intrinsics.areEqual(this.mediaType, uniform.mediaType) && Intrinsics.areEqual(this.filterMode, uniform.filterMode) && Intrinsics.areEqual(this.colorMode, uniform.colorMode);
    }

    /* JADX WARN: Multi-variable type inference failed */
    public int hashCode() {
        int hashCode = ((((Integer.hashCode(this.id) * 31) + this.name.hashCode()) * 31) + this.type.hashCode()) * 31;
        Object obj = this.value;
        int hashCode2 = (((((((((((((((hashCode + (obj == null ? 0 : obj.hashCode())) * 31) + Float.hashCode(this.x)) * 31) + Float.hashCode(this.y)) * 31) + Float.hashCode(this.z)) * 31) + Float.hashCode(this.w)) * 31) + Integer.hashCode(this.width)) * 31) + Integer.hashCode(this.height)) * 31) + Integer.hashCode(this.format)) * 31;
        boolean z = this.flip;
        int i = z ? 1 : 0;
        int i2 = (hashCode2 + i) * 31;
        Integer num = this.wrapMode;
        int hashCode3 = (((i2 + (num == null ? 0 : num.hashCode())) * 31) + this.mediaType.hashCode()) * 31;
        Integer num2 = this.filterMode;
        int hashCode4 = (hashCode3 + (num2 == null ? 0 : num2.hashCode())) * 31;
        Integer num3 = this.colorMode;
        return hashCode4 + (num3 != null ? num3.hashCode() : 0);
    }

    public String toString() {
        return "Uniform(id=" + this.id + ", name=" + this.name + ", type=" + this.type + ", value=" + this.value + ", x=" + this.x + ", y=" + this.y + ", z=" + this.z + ", w=" + this.w + ", width=" + this.width + ", height=" + this.height + ", format=" + this.format + ", flip=" + this.flip + ", wrapMode=" + this.wrapMode + ", mediaType=" + this.mediaType + ", filterMode=" + this.filterMode + ", colorMode=" + this.colorMode + ")";
    }

    public Uniform(int i, String name, UniformType type, Object obj, float f, float f2, float f3, float f4, int i2, int i3, int i4, boolean z, Integer num, String mediaType, Integer num2, Integer num3) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(mediaType, "mediaType");
        this.id = i;
        this.name = name;
        this.type = type;
        this.value = obj;
        this.x = f;
        this.y = f2;
        this.z = f3;
        this.w = f4;
        this.width = i2;
        this.height = i3;
        this.format = i4;
        this.flip = z;
        this.wrapMode = num;
        this.mediaType = mediaType;
        this.filterMode = num2;
        this.colorMode = num3;
    }













    public /* synthetic */ Uniform(int i, String str, UniformType uniformType, Object obj, float f, float f2, float f3, float f4, int i2, int i3, int i4, boolean z, Integer num, String str2, Integer num2, Integer num3, int i5, DefaultConstructorMarker defaultConstructorMarker) {
        this(i, str, uniformType, obj, f, f2, f3, f4, (i5 & 256) != 0 ? 100 : i2, (i5 & 512) != 0 ? 100 : i3, (i5 & 1024) != 0 ? 0 : i4, (i5 & 2048) != 0 ? true : z, (i5 & 4096) != 0 ? 10497 : num, (i5 & Segment.SIZE) != 0 ? "" : str2, (i5 & 16384) != 0 ? 9729 : num2, (i5 & 32768) != 0 ? 32856 : num3);
    }




}
