package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class RoundImageEntity extends ImageEntity {
    public static final String TAG_BORDER_COLOR = "borderColor";
    public static final String TAG_BORDER_RADIUS = "borderRadius";
    public static final String TAG_HAS_BORDER = "hasBorder";
    public static final String TAG_IMAGE_TYPE = "imageType";
    public static final int TYPE_CIRCLE = 0;
    public static final int TYPE_ROUND = 1;

    public RoundImageEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "roundImage");
    }

    public final void setBorderRadius(int radius) {
        OJson.put(getMJSONObject(), "borderRadius", radius);
    }

    public final void setImageType(int type) {
        OJson.put(getMJSONObject(), "imageType", type);
    }

    public final void setImageType(String type) {
        Intrinsics.checkNotNullParameter(type, "type");
        OJson.put(getMJSONObject(), "imageType", type);
    }

    public final void setHasBorder(boolean hasBorder) {
        OJson.put(getMJSONObject(), "hasBorder", hasBorder);
    }

    public final void setBorderColor(int borderColor) {
        OJson.put(getMJSONObject(), "borderColor", borderColor);
    }
}
