package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public class TextEntity extends ViewEntity {
    public static final String ALIGN_CENTER = "center";
    public static final String ALIGN_GRAVITY = "gravity";
    public static final String ALIGN_TEXT_END = "textEnd";
    public static final String ALIGN_TEXT_START = "textStart";
    public static final String ALIGN_VIEW_END = "viewEnd";
    public static final String ALIGN_VIEW_START = "viewStart";
    public static final String AUTO_LINK_ALL = "all";
    public static final String AUTO_LINK_EMAIL = "email";
    public static final String AUTO_LINK_PHONE = "phone";
    public static final String AUTO_LINK_WEB = "web";
    public static final String AUTO_SIZE_MAX_TEXT_TYPE = "autoSizeMaxTextSize";
    public static final String AUTO_SIZE_MIN_TEXT_TYPE = "autoSizeMinTextSize";
    public static final String AUTO_SIZE_STEP_GRANULARITY = "autoSizeStepGranularity";
    public static final String AUTO_SIZE_TEXT_TYPE = "autoSizeTextType";
    public static final String ELLIPSIZE_END = "end";
    public static final String ELLIPSIZE_MIDDLE = "middle";
    public static final String ELLIPSIZE_START = "start";
    public static final String GRAVITY = "gravity";
    public static final String TEXT_FONT_WEIGHT = "textFontWeight";
    public static final String TYPEFACE_NORMAL = "normal";
    public static final String TYPEFACE_STYLE_BOLD = "bold";
    public static final String TYPEFACE_STYLE_BOLD_ITALIC = "bold_italic";
    public static final String TYPEFACE_STYLE_ITALIC = "italic";
    public static final String TYPEFACE_STYLE_NORMAL = "normal";

    public TextEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "text");
    }

    public final void setText(String text) {
        Intrinsics.checkNotNullParameter(text, "text");
        OJson.put(getMJSONObject(), "text", text);
    }

    public final void setText(int resId) {
        OJson.put(getMJSONObject(), "text", resId);
    }

    public final void setText(ContentProviderClickEntity contentProviderClickEntity) {
        Intrinsics.checkNotNullParameter(contentProviderClickEntity, "contentProviderClickEntity");
        OJson.put(getMJSONObject(), "text", contentProviderClickEntity.getMJSONObject());
    }

    public final void setTextColor(String textColor) {
        Intrinsics.checkNotNullParameter(textColor, "textColor");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_COLOR, textColor);
    }

    public final void setTextColor(int textColor) {
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_COLOR, textColor);
    }

    public final void setTextSize(String textSize) {
        Intrinsics.checkNotNullParameter(textSize, "textSize");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_SIZE, textSize);
    }

    public final void setTextSize(int textSize) {
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_SIZE, String.valueOf(textSize));
    }

    public final void setAutoSizeTextType(String autoSizeTextType) {
        Intrinsics.checkNotNullParameter(autoSizeTextType, "autoSizeTextType");
        OJson.put(getMJSONObject(), "autoSizeTextType", autoSizeTextType);
    }

    public final void setAutoSizeMinTextSize(int autoSizeMinTextSize) {
        OJson.put(getMJSONObject(), "autoSizeMinTextSize", autoSizeMinTextSize);
    }

    public final void setAutoSizeMaxTextSize(int autoSizeMaxTextSize) {
        OJson.put(getMJSONObject(), "autoSizeMaxTextSize", autoSizeMaxTextSize);
    }

    public final void setAutoSizeStepGranularity(int autoSizeStepGranularity) {
        OJson.put(getMJSONObject(), "autoSizeStepGranularity", autoSizeStepGranularity);
    }

    public final void setGravity(String gravity) {
        Intrinsics.checkNotNullParameter(gravity, "gravity");
        OJson.put(getMJSONObject(), "gravity", gravity);
    }

    public final void setTextAlignment(String textAlignment) {
        Intrinsics.checkNotNullParameter(textAlignment, "textAlignment");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_ALIGN, textAlignment);
    }

    public final void setTypeFace(String typeFace) {
        Intrinsics.checkNotNullParameter(typeFace, "typeFace");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_TYPEFACE, typeFace);
    }

    public final void setTypeFaceStyle(String typeFaceStyle) {
        Intrinsics.checkNotNullParameter(typeFaceStyle, "typeFaceStyle");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_STYLE, typeFaceStyle);
    }

    public final void setTextFontWeight(int textFontWeight) {
        OJson.put(getMJSONObject(), "textFontWeight", textFontWeight);
    }

    public final void setAutoLink(String autoLink) {
        Intrinsics.checkNotNullParameter(autoLink, "autoLink");
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_AUTO_LINK, autoLink);
    }

    public final void setSingleLine(boolean singleLine) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SINGLE_LINE, singleLine);
    }

    public final void setIsAllCaps(boolean isAllCaps) {
        OJson.put(getMJSONObject(), ParserTag.TAG_TEXT_ALL_CAPS, isAllCaps);
    }

    public final void setEllipsize(String ellipsize) {
        Intrinsics.checkNotNullParameter(ellipsize, "ellipsize");
        OJson.put(getMJSONObject(), ParserTag.TAG_ELLIPSIZE, ellipsize);
    }

    public final void setMinLines(int minLines) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MIN_LINES, minLines);
    }

    public final void setMaxLines(int maxLines) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_LINES, maxLines);
    }

    public final void setScrollHorizontally(boolean scrollHorizontally) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SCROLL_HORIZONTALLY, scrollHorizontally);
    }

    public final void setDrawableTop(String drawableTop) {
        Intrinsics.checkNotNullParameter(drawableTop, "drawableTop");
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_TOP, drawableTop);
    }

    public final void setDrawableTop(int drawableTop) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_TOP, drawableTop);
    }

    public final void setDrawableStart(String drawableStart) {
        Intrinsics.checkNotNullParameter(drawableStart, "drawableStart");
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_START, drawableStart);
    }

    public final void setDrawableStart(int drawableStart) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_START, drawableStart);
    }

    public final void setDrawableBottom(String drawableBottom) {
        Intrinsics.checkNotNullParameter(drawableBottom, "drawableBottom");
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_BOTTOM, drawableBottom);
    }

    public final void setDrawableBottom(int drawableBottom) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_BOTTOM, drawableBottom);
    }

    public final void setDrawableEnd(String drawableEnd) {
        Intrinsics.checkNotNullParameter(drawableEnd, "drawableEnd");
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_END, drawableEnd);
    }

    public final void setDrawableEnd(int drawableEnd) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_END, drawableEnd);
    }

    public final void setDrawablePadding(int drawablePadding) {
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_PADDING, drawablePadding);
    }

    public final void setLineSpacingMultiplier(float lineSpacingMultiplier) {
        OJson.put(getMJSONObject(), ParserTag.TAG_LINE_SPACING_MULTIPLIER, Float.valueOf(lineSpacingMultiplier));
    }

    public final void setLineSpacingExtra(float lineSpacingExtra) {
        OJson.put(getMJSONObject(), ParserTag.TAG_LINE_SPACING_EXTRA, Float.valueOf(lineSpacingExtra));
    }

    public final void setMaxLength(int maxLength) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_LENGTH, maxLength);
    }
}
