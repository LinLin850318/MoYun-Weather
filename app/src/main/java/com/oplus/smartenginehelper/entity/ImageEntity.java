package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import android.widget.ImageView;
import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public class ImageEntity extends ViewEntity {
    public static final String SCALE_TYPE_CENTER = "center";
    public static final String SCALE_TYPE_CENTER_CROP = "centerCrop";
    public static final String SCALE_TYPE_CENTER_INSIDE = "centerInside";
    public static final String SCALE_TYPE_FIT_CENTER = "fitCenter";
    public static final String SCALE_TYPE_FIT_END = "fitEnd";
    public static final String SCALE_TYPE_FIT_START = "fitStart";
    public static final String SCALE_TYPE_FIT_XY = "fitXY";
    public static final String SCALE_TYPE_MATRIX = "matrix";
    /* loaded from: classes4.dex */
    public final /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;

        static {
            int[] iArr = new int[ImageView.ScaleType.values().length];
            $EnumSwitchMapping$0 = iArr;
            iArr[ImageView.ScaleType.CENTER.ordinal()] = 1;
            iArr[ImageView.ScaleType.CENTER_CROP.ordinal()] = 2;
            iArr[ImageView.ScaleType.CENTER_INSIDE.ordinal()] = 3;
            iArr[ImageView.ScaleType.MATRIX.ordinal()] = 4;
            iArr[ImageView.ScaleType.FIT_END.ordinal()] = 5;
            iArr[ImageView.ScaleType.FIT_CENTER.ordinal()] = 6;
            iArr[ImageView.ScaleType.FIT_START.ordinal()] = 7;
            iArr[ImageView.ScaleType.FIT_XY.ordinal()] = 8;
        }
    }

    public ImageEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "image");
    }

    public final void setCropToPadding(boolean cropToPadding) {
        OJson.put(getMJSONObject(), ParserTag.TAG_CROP_TO_PADDING, cropToPadding);
    }

    public final void setDrawableAlpha(int alpha) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_ALPHA, alpha);
    }

    public final void setScaleType(ImageView.ScaleType scaleType) {
        Intrinsics.checkNotNullParameter(scaleType, "scaleType");
        int i = WhenMappings.$EnumSwitchMapping$0[scaleType.ordinal()];
        String str = SCALE_TYPE_FIT_CENTER;
        switch (i) {
            case 1:
                str = "center";
                break;
            case 2:
                str = SCALE_TYPE_CENTER_CROP;
                break;
            case 3:
                str = SCALE_TYPE_CENTER_INSIDE;
                break;
            case 4:
                str = SCALE_TYPE_MATRIX;
                break;
            case 5:
                str = SCALE_TYPE_FIT_END;
                break;
            case 7:
                str = SCALE_TYPE_FIT_START;
                break;
            case 8:
                str = SCALE_TYPE_FIT_XY;
                break;
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_SCALE_TYPE, str);
    }

    public final void setMaxWidth(int size) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_WIDTH, size);
    }

    public final void setMaxHeight(int size) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_HEIGHT, size);
    }

    public final void setAdjustViewBounds(boolean adjustViewBounds) {
        OJson.put(getMJSONObject(), ParserTag.TAG_ADJUST_VIEW_BOUNDS, adjustViewBounds);
    }

    public final void setSrc(String src) {
        Intrinsics.checkNotNullParameter(src, "src");
        OJson.put(getMJSONObject(), ParserTag.TAG_SRC, src);
    }

    public final void setSrc(int drawableId) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SRC, drawableId);
    }
}
