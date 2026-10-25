package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import android.graphics.drawable.GradientDrawable;
import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
/* loaded from: classes4.dex */
public final class GradientDrawableEntity extends DrawableEntity {
    public GradientDrawableEntity() {
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_GRADIENT_DRAWABLE);
    }

    public final void setShape(int shape) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SHAPE, shape);
    }

    public final void setShape(String shape) {
        Intrinsics.checkNotNullParameter(shape, "shape");
        OJson.put(getMJSONObject(), ParserTag.TAG_SHAPE, shape);
    }

    public final void setGradientType(int gradientType) {
        OJson.put(getMJSONObject(), ParserTag.TAG_GRADIENT_TYPE, gradientType);
    }

    public final void setGradientType(String gradientType) {
        Intrinsics.checkNotNullParameter(gradientType, "gradientType");
        OJson.put(getMJSONObject(), ParserTag.TAG_GRADIENT_TYPE, gradientType);
    }

    public final void setOrientation(String orientation) {
        Intrinsics.checkNotNullParameter(orientation, "orientation");
        OJson.put(getMJSONObject(), "orientation", orientation);
    }

    public final void setOrientation(GradientDrawable.Orientation orientation) {
        Intrinsics.checkNotNullParameter(orientation, "orientation");
        OJson.put(getMJSONObject(), "orientation", orientation);
    }

    public final void setCornerRadius(float cornerRadius) {
        OJson.put(getMJSONObject(), ParserTag.TAG_CORNER_RADIUS, Float.valueOf(cornerRadius));
    }

    public final void setCornerRadii(float... cornerRadiusArray) {
        Intrinsics.checkNotNullParameter(cornerRadiusArray, "cornerRadiusArray");
        JSONArray jSONArray = new JSONArray();
        for (float f : cornerRadiusArray) {
            OJson.put(jSONArray, Float.valueOf(f));
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_CORNER_RADII, jSONArray);
    }

    public final void setColors(int... colors) {
        Intrinsics.checkNotNullParameter(colors, "colors");
        JSONArray jSONArray = new JSONArray();
        for (int i : colors) {
            OJson.put(jSONArray, i);
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_COLORS, jSONArray);
    }

    public final void setColors(String... colors) {
        Intrinsics.checkNotNullParameter(colors, "colors");
        JSONArray jSONArray = new JSONArray();
        for (String str : colors) {
            OJson.put(jSONArray, str);
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_COLORS, jSONArray);
    }

    public final void setOffsets(float... offsets) {
        Intrinsics.checkNotNullParameter(offsets, "offsets");
        JSONArray jSONArray = new JSONArray();
        for (float f : offsets) {
            OJson.put(jSONArray, Float.valueOf(f));
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_OFFSETS, jSONArray);
    }
}
