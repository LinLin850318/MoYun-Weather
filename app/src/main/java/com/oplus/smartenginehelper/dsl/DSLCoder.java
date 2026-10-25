package com.oplus.smartenginehelper.dsl;

import com.oplus.smartenginehelper.OJson;

import com.heytap.voiceassistant.sdk.tts.constant.SpeechConstant;
import com.oplus.quickgame.sdk.hall.Constant;
import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.AnimEntity;
import com.oplus.smartenginehelper.entity.AnimListenerEntity;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import com.oplus.smartenginehelper.entity.ClickEntity;
import com.oplus.smartenginehelper.entity.ContentProviderClickEntity;
import com.oplus.smartenginehelper.entity.ContentProviderListenerEntity;
import com.oplus.smartenginehelper.entity.DrawableEntity;
import com.oplus.smartenginehelper.entity.ListDataEntity;
import com.oplus.smartenginehelper.entity.ListLayoutEntity;
import com.oplus.smartenginehelper.entity.StartActivityClickEntity;
import com.oplus.smartenginehelper.entity.StartActivityListenerEntity;
import com.oplus.smartenginehelper.entity.StartAnimClickEntity;
import com.oplus.smartenginehelper.entity.StartServiceClickEntity;
import com.oplus.smartenginehelper.entity.StartServiceListenerEntity;
import com.oplus.smartenginehelper.entity.TextEntity;
import com.oplus.smartenginehelper.entity.VideoEntity;
import com.oplus.smartenginehelper.entity.ViewEntity;
import com.oplus.smartenginehelper.entity.appusage.DrawInfo;
import java.nio.charset.Charset;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class DSLCoder {
    private final JSONObject jsonObject;

    public DSLCoder(byte[] byteArray) {
        Intrinsics.checkNotNullParameter(byteArray, "byteArray");
        this.jsonObject = OJson.obj(new String(byteArray, Charsets.UTF_8));
    }

    public final void setTextViewText(String id, String value) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(value, "value");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "text", value);
    }

    public final void setTextViewTextSize(String id, String value) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(value, "value");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_SIZE, value);
    }

    public final void setTextViewTextSize(String id, int value) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_SIZE, Integer.valueOf(value));
    }

    public final void setTextColor(String id, int color) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_COLOR, Integer.valueOf(color));
    }

    public final void setTextColor(String id, String color) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(color, "color");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_COLOR, color);
    }

    public final void setTextViewCompoundDrawables(String id, String start, String top, String end, String bottom) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(start, "start");
        Intrinsics.checkNotNullParameter(top, "top");
        Intrinsics.checkNotNullParameter(end, "end");
        Intrinsics.checkNotNullParameter(bottom, "bottom");
        DSLUtils dSLUtils = DSLUtils.INSTANCE;
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_START, start);
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_TOP, top);
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_END, end);
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_BOTTOM, bottom);
    }

    public final void setTextViewCompoundDrawables(String id, int start, int top, int end, int bottom) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils dSLUtils = DSLUtils.INSTANCE;
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_START, Integer.valueOf(start));
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_TOP, Integer.valueOf(top));
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_END, Integer.valueOf(end));
        dSLUtils.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_BOTTOM, Integer.valueOf(bottom));
    }

    public final void setTextViewAlignment(String id, int align) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_ALIGN, Integer.valueOf(align));
    }

    public final void setTextViewTypeFace(String id, String typeFace) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(typeFace, "typeFace");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_TYPEFACE, typeFace);
    }

    public final void setTextViewTypeFaceStyle(String id, String textStyle) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(textStyle, "textStyle");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_STYLE, textStyle);
    }

    public final void setTextViewSingleLine(String id, boolean singleLine) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SINGLE_LINE, Boolean.valueOf(singleLine));
    }

    public final void setTextViewAutoLink(String id, String autoLink) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(autoLink, "autoLink");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_AUTO_LINK, autoLink);
    }

    public final void setTextViewIsAllCaps(String id, boolean isAllCap) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_TEXT_ALL_CAPS, Boolean.valueOf(isAllCap));
    }

    public final void setTextViewEllipsize(String id, String ellipsize) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(ellipsize, "ellipsize");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ELLIPSIZE, ellipsize);
    }

    public final void setTextViewLineSpacingMultiplier(String id, float lineSpacingMultiplier) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_LINE_SPACING_MULTIPLIER, Float.valueOf(lineSpacingMultiplier));
    }

    public final void setTextViewLineSpacingExtra(String id, float lineSpacingExtra) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_LINE_SPACING_EXTRA, Float.valueOf(lineSpacingExtra));
    }

    public final void setTextViewMaxLength(String id, int maxLength) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX_LENGTH, Integer.valueOf(maxLength));
    }

    public final void setTextViewAutoSizeTextType(String id, String autoSizeTextType) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(autoSizeTextType, "autoSizeTextType");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "autoSizeTextType", autoSizeTextType);
    }

    public final void setTextViewAutoSizeMinTextSize(String id, String autoSizeMinTextSize) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(autoSizeMinTextSize, "autoSizeMinTextSize");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "autoSizeMinTextSize", autoSizeMinTextSize);
    }

    public final void setTextViewAutoSizeMaxTextSize(String id, String autoSizeMaxTextSize) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(autoSizeMaxTextSize, "autoSizeMaxTextSize");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "autoSizeMaxTextSize", autoSizeMaxTextSize);
    }

    public final void setTextViewAutoSizeStepGranularity(String id, String autoSizeStepGranularity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(autoSizeStepGranularity, "autoSizeStepGranularity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "autoSizeStepGranularity", autoSizeStepGranularity);
    }

    public final void setTextViewGravity(String id, String gravity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(gravity, "gravity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "gravity", gravity);
    }

    public final void setTextViewTextFontWeight(String id, String textFontWeight) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(textFontWeight, "textFontWeight");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "textFontWeight", textFontWeight);
    }

    public final void setTextViewIncludeFontPadding(String id, boolean includeFontPadding) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.INCLUDE_FONT_PADDING, Boolean.valueOf(includeFontPadding));
    }

    public final void setImageViewResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SRC, src);
    }

    public final void setImageViewResource(String id, int src) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SRC, Integer.valueOf(src));
    }

    public final void setImageViewAdjustViewBounds(String id, boolean adjustViewBounds) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ADJUST_VIEW_BOUNDS, Boolean.valueOf(adjustViewBounds));
    }

    public final void setImageViewMaxWidth(String id, int maxWidth) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX_WIDTH, Integer.valueOf(maxWidth));
    }

    public final void setImageViewMaxHeight(String id, int maxHeight) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX_HEIGHT, Integer.valueOf(maxHeight));
    }

    public final void setImageScaleType(String id, String scaleType) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(scaleType, "scaleType");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SCALE_TYPE, scaleType);
    }

    public final void setImageDrawableAlpha(String id, int drawableAlpha) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAWABLE_ALPHA, Integer.valueOf(drawableAlpha));
    }

    public final void setRoundImageRadius(String id, int radius) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "borderRadius", Integer.valueOf(radius));
    }

    public final void setRoundImageType(String id, int type) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "imageType", Integer.valueOf(type));
    }

    public final void setImageType(String id, String type) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(type, "type");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "imageType", type);
    }

    public final void setRoundImageHasBorder(String id, boolean hasBorder) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "hasBorder", Boolean.valueOf(hasBorder));
    }

    public final void setRoundImageBorderColor(String id, int borderColor) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "borderColor", Integer.valueOf(borderColor));
    }

    public final void setLottieResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.ASSET_NAME, src);
    }

    public final void setLottieResource(String id, int rawId) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.ASSET_NAME, Integer.valueOf(rawId));
    }

    public final void setLottieLoop(String id, boolean loop) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.LOOP, Boolean.valueOf(loop));
    }

    public final void setLottieAutoPlay(String id, boolean autoPlay) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.AUTO_PLAY, Boolean.valueOf(autoPlay));
    }

    public final void setLottieProgress(String id, float progress) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS, Float.valueOf(progress));
    }

    public final void setLottieOnAnimationStart(String id, AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_START, jSONArray);
    }

    public final void setLottieOnAnimationStartToStartActivity(String id, StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_START, startActivityListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationStartToStartService(String id, StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_START, startServiceListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationStartToCallContentProvider(String id, ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_START, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationEnd(String id, AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_END, jSONArray);
    }

    public final void setLottieOnAnimationEndToStartActivity(String id, StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_END, startActivityListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationEndToStartService(String id, StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_END, startServiceListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationEndToCallContentProvider(String id, ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_END, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationCancel(String id, AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_CANCEL, jSONArray);
    }

    public final void setLottieOnAnimationCancelToStartActivity(String id, StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_CANCEL, startActivityListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationCancelToStartService(String id, StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_CANCEL, startServiceListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationCancelToCallContentProvider(String id, ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_CANCEL, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationRepeat(String id, AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_REPEAT, jSONArray);
    }

    public final void setLottieOnAnimationRepeatToStartActivity(String id, StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_REPEAT, startActivityListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationRepeatToStartService(String id, StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_REPEAT, startServiceListenerEntity.getMJSONObject());
    }

    public final void setLottieOnAnimationRepeatToCallContentProvider(String id, ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ON_ANIMATION_REPEAT, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setVideoViewResource(String id, int src) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SRC, Integer.valueOf(src));
    }

    public final void setVideoViewResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SRC, src);
    }

    public final void setVideoViewResizeMode(String id, int resizeMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, VideoEntity.RESIZE_MODE, Integer.valueOf(resizeMode));
    }

    public final void setVideoViewRepeatMode(String id, int repeatMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "repeatMode", Integer.valueOf(repeatMode));
    }

    public final void setVideoViewVolume(String id, float volume) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, VideoEntity.VOLUME_VALUE, Float.valueOf(volume));
    }

    public final void setVideoViewSpeed(String id, float speed) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, VideoEntity.PLAY_SPEED, Float.valueOf(speed));
    }

    public final void setVideoViewVisibleAutoPlay(String id, boolean value) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, VideoEntity.VISIBLE_AUTO_PLAY, Boolean.valueOf(value));
    }

    public final void setVideoViewInVisibleAutoPause(String id, boolean value) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, VideoEntity.INVISIBLE_AUTO_PAUSE, Boolean.valueOf(value));
    }

    public final void setBackground(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "background", src);
    }

    public final void setBackground(String id, DrawableEntity drawableEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(drawableEntity, "drawableEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "background", drawableEntity.getMJSONObject());
    }

    public final void setBackgroundResource(String id, int resId) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "background", Integer.valueOf(resId));
    }

    public final void setStateListAnimator(String id, String stateListAnimator) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(stateListAnimator, "stateListAnimator");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "stateListAnimator", stateListAnimator);
    }

    public final void setStateListAnimatorResource(String id, int resId) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "stateListAnimator", Integer.valueOf(resId));
    }

    public final void setLayoutWidth(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_width", Integer.valueOf(size));
    }

    public final void setLayoutHeight(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_height", Integer.valueOf(size));
    }

    public final void setPaddingStart(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "paddingStart", Integer.valueOf(size));
    }

    public final void setPaddingEnd(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "paddingEnd", Integer.valueOf(size));
    }

    public final void setPaddingTop(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "paddingTop", Integer.valueOf(size));
    }

    public final void setPaddingBottom(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "paddingBottom", Integer.valueOf(size));
    }

    public final void setMarginStart(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_marginStart", Integer.valueOf(size));
    }

    public final void setMarginEnd(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_marginEnd", Integer.valueOf(size));
    }

    public final void setMarginTop(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_marginTop", Integer.valueOf(size));
    }

    public final void setMarginBottom(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "layout_marginBottom", Integer.valueOf(size));
    }

    public final void setVisibility(String id, int visibility) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "visibility", Integer.valueOf(visibility));
    }

    public final void setAlpha(String id, float alpha) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "alpha", Float.valueOf(alpha));
    }

    public final void setEnabled(String id, boolean enabled) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.ENABLED, Boolean.valueOf(enabled));
    }

    public final void setClickable(String id, boolean clickable) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.CLICKABLE, Boolean.valueOf(clickable));
    }

    public final void setContentDescription(String id, String contentDescription) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentDescription, "contentDescription");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.CONTENT_DESCRIPTION, contentDescription);
    }

    public final void setMinWidth(String id, int minWidth) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.MIN_WIDTH, Integer.valueOf(minWidth));
    }

    public final void setMinHeight(String id, int minHeight) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.MIN_HEIGHT, Integer.valueOf(minHeight));
    }

    public final void setElevation(String id, float elevation) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.ELEVATION, Float.valueOf(elevation));
    }

    public final void setForceDarkAllowed(String id, boolean forceDarkAllowed) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.FORCE_DARK_ALLOWED, Boolean.valueOf(forceDarkAllowed));
    }

    public final void setTranslationX(String id, float translationX) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.TRANSLATION_X, Float.valueOf(translationX));
    }

    public final void setTranslationY(String id, float translationY) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.TRANSLATION_Y, Float.valueOf(translationY));
    }

    public final void setTranslationZ(String id, float translationZ) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.TRANSLATION_Z, Float.valueOf(translationZ));
    }

    public final void setRotation(String id, float rotation) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.ROTATION, Float.valueOf(rotation));
    }

    public final void setRotationX(String id, float rotationX) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.ROTATION_X, Float.valueOf(rotationX));
    }

    public final void setRotationY(String id, float rotationY) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.ROTATION_Y, Float.valueOf(rotationY));
    }

    public final void setPivotX(String id, float pivotX) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.TRANSFORM_PIVOT_X, Float.valueOf(pivotX));
    }

    public final void setPivotY(String id, float pivotY) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.TRANSFORM_PIVOT_Y, Float.valueOf(pivotY));
    }

    public final void setScaleX(String id, float scaleX) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.SCALE_X, Float.valueOf(scaleX));
    }

    public final void setScaleY(String id, float scaleY) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ViewEntity.SCALE_Y, Float.valueOf(scaleY));
    }

    public final void setAnim(String id, AnimEntity animEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(animEntity, "animEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ANIM, animEntity.getMJSONObject());
    }

    public final void setSliverAnim(String id, AnimEntity sliverAnimEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(sliverAnimEntity, "sliverAnimEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SLIVER_ANIM, sliverAnimEntity.getMJSONObject());
    }

    public final void setOnClick(String id, ClickEntity... clickEntities) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(clickEntities, "clickEntities");
        JSONArray jSONArray = new JSONArray();
        for (ClickEntity clickEntity : clickEntities) {
            OJson.put(jSONArray, clickEntity.getMJSONObject());
        }
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, jSONArray);
    }

    public final void setOnClickStartActivity(String id, StartActivityClickEntity startActivityClickEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startActivityClickEntity, "startActivityClickEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, startActivityClickEntity.getMJSONObject());
    }

    public final void setOnClickStartService(String id, StartServiceClickEntity startServiceClickEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startServiceClickEntity, "startServiceClickEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, startServiceClickEntity.getMJSONObject());
    }

    public final void setOnClickStartAnim(String id, StartAnimClickEntity startAnimClickEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(startAnimClickEntity, "startAnimClickEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, startAnimClickEntity.getMJSONObject());
    }

    public final void setOnClickStartContentProvider(String id, ContentProviderClickEntity contentProviderClickEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(contentProviderClickEntity, "contentProviderClickEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, contentProviderClickEntity.getMJSONObject());
    }

    public final void setOnClickApi(String id, ClickApiEntity clickApiEntity) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(clickApiEntity, "clickApiEntity");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_ONCLICK, clickApiEntity.getMJSONObject());
    }

    public final void setProgressMaxWidth(String id, int maxWidth) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX_WIDTH, Integer.valueOf(maxWidth));
    }

    public final void setProgressMaxHeight(String id, int maxHeight) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX_HEIGHT, Integer.valueOf(maxHeight));
    }

    public final void setProgressMin(String id, int min) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MIN, Integer.valueOf(min));
    }

    public final void setProgressMax(String id, int max) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_MAX, Integer.valueOf(max));
    }

    public final void setProgress(String id, int progress) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS, Integer.valueOf(progress));
    }

    public final void setSecondaryProgress(String id, int secondaryProgress) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SECONDARY_PROGRESS, Integer.valueOf(secondaryProgress));
    }

    public final void setProgressType(String id, String progressType) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressType, "progressType");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_TYPE, progressType);
    }

    public final void setProgressDrawable(String id, String progressDrawable) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressDrawable, "progressDrawable");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_DRAWABLE, progressDrawable);
    }

    public final void setIndeterminateDrawable(String id, String indeterminateDrawable) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(indeterminateDrawable, "indeterminateDrawable");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_INDETERMINATE_DRAWABLE, indeterminateDrawable);
    }

    public final void setProgressTint(String id, String progressTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressTint, "progressTint");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_TINT, progressTint);
    }

    public final void setSecondaryProgressTint(String id, String secondaryProgressTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(secondaryProgressTint, "secondaryProgressTint");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SECONDARY_PROGRESS_TINT, secondaryProgressTint);
    }

    public final void setProgressBackgroundTint(String id, String progressBackgroundTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressBackgroundTint, "progressBackgroundTint");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_BACKGROUND_TINT, progressBackgroundTint);
    }

    public final void setIndeterminateTint(String id, String indeterminateTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(indeterminateTint, "indeterminateTint");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_INDETERMINATE_TINT, indeterminateTint);
    }

    public final void setProgressTintMode(String id, String progressTintMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressTintMode, "progressTintMode");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_TINT_MODE, progressTintMode);
    }

    public final void setSecondaryProgressTintMode(String id, String secondaryProgressTintMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(secondaryProgressTintMode, "secondaryProgressTintMode");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_SECONDARY_PROGRESS_TINT_MODE, secondaryProgressTintMode);
    }

    public final void setProgressBackgroundTintMode(String id, String progressBackgroundTintMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressBackgroundTintMode, "progressBackgroundTintMode");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_PROGRESS_BACKGROUND_TINT_MODE, progressBackgroundTintMode);
    }

    public final void setIndeterminateTintMode(String id, String indeterminateTintMode) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(indeterminateTintMode, "indeterminateTintMode");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_INDETERMINATE_TINT_MODE, indeterminateTintMode);
    }

    public final void setIndeterminate(String id, boolean indeterminate) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_INDETERMINATE, Boolean.valueOf(indeterminate));
    }

    public final void setListOrientation(String id, String orientation) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(orientation, "orientation");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "orientation", orientation);
    }

    public final void setListSpanCount(String id, int count) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.SPAN_COUNT, Integer.valueOf(count));
    }

    public final void setListReverseLayout(String id, boolean isReverse) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.REVERSE_LAYOUT, Boolean.valueOf(isReverse));
    }

    public final void setListLayoutManager(String id, String layout) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(layout, "layout");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.LAYOUT_MANAGER, layout);
    }

    public final void setListHasFixedSize(String id, boolean hasFixedSize) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.HAS_FIXED_SIZE, Boolean.valueOf(hasFixedSize));
    }

    public final void setListPaginationOnScrollListener(String id, ContentProviderClickEntity listener) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(listener, "listener");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.PAGINATION_SCROLL_LISTENER, listener.getMJSONObject());
    }

    public final void setListSupportPageLoad(String id, boolean isSupport) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.SUPPORT_PAGINATION_LOAD, Boolean.valueOf(isSupport));
    }

    public final void setListClipToPadding(String id, boolean clipToPadding) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.CLIP_TO_PADDING, Boolean.valueOf(clipToPadding));
    }

    public final void setListData(String id, ListDataEntity listData) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(listData, "listData");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "data", listData.getMJSONArray());
    }

    public final void setListLayout(String id, ListLayoutEntity layout) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(layout, "layout");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.CHILD, layout.getMJSONArray());
    }

    public final void setStepDuration(String id, long duration) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DURATION, Long.valueOf(duration));
    }

    public final void setStepPercent(String id, float percent) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, "percent", Float.valueOf(percent));
    }

    public final void setStepFromNumber(String id, int fromNumber) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_FROM_NUMBER, Integer.valueOf(fromNumber));
    }

    public final void setStepNumber(String id, int number) {
        Intrinsics.checkNotNullParameter(id, "id");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_NUMBER, Integer.valueOf(number));
    }

    public final void setStepStepInfo(String id, String stepInfo) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(stepInfo, "stepInfo");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_STEP_INFO, stepInfo);
    }

    public final void setAppUsageDrawInfo(String id, DrawInfo drawInfo) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(drawInfo, "drawInfo");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, ParserTag.TAG_DRAW, drawInfo.getJsonObject());
    }

    public final void setCustomData(String id, String tag, Object value) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(tag, "tag");
        Intrinsics.checkNotNullParameter(value, "value");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, tag, value);
    }

    public final void removeData(String id, String tag) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(tag, "tag");
        DSLUtils.INSTANCE.tryReplaceOrAdd(this.jsonObject, id, tag, null);
    }

    public final byte[] build() {
        String jSONObject = this.jsonObject.toString();
        Intrinsics.checkNotNullExpressionValue(jSONObject, "jsonObject.toString()");
        Charset charset = Charsets.UTF_8;
        if (jSONObject == null) {
            throw new NullPointerException("null cannot be cast to non-null type java.lang.String");
        }
        byte[] bytes = jSONObject.getBytes(charset);
        Intrinsics.checkNotNullExpressionValue(bytes, "(this as java.lang.String).getBytes(charset)");
        return bytes;
    }

    public final byte[] createPatch(byte[] oldByteArray, byte[] newByteArray) {
        Intrinsics.checkNotNullParameter(newByteArray, "newByteArray");
        if (oldByteArray == null) {
            return newByteArray;
        }
        JSONArray jSONArray = new JSONArray();
        DSLUtils dSLUtils = DSLUtils.INSTANCE;
        Charset charset = Charsets.UTF_8;
        dSLUtils.parsePatch(OJson.obj(new String(oldByteArray, charset)), OJson.obj(new String(newByteArray, charset)), jSONArray);
        String jSONArray2 = jSONArray.toString();
        Intrinsics.checkNotNullExpressionValue(jSONArray2, "patchArray.toString()");
        if (jSONArray2 == null) {
            throw new NullPointerException("null cannot be cast to non-null type java.lang.String");
        }
        byte[] bytes = jSONArray2.getBytes(charset);
        Intrinsics.checkNotNullExpressionValue(bytes, "(this as java.lang.String).getBytes(charset)");
        return bytes;
    }
}
