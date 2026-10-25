package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class ClickApiEntity extends ClickEntity {
    public static final String ANIMATE_ENABLE = "animateEnable";
    public static final String DELAY = "delay";
    public static final String END_ANIM = "endAnim";
    public static final String NEW_SRC = "newSrc";
    public static final String NEW_TEXT = "newText";
    public static final String NEW_TEXT_COLOR = "newTextColor";
    public static final String NEW_TEXT_SIZE = "newTextSize";
    public static final String NEW_VOLUME = "newVolume";
    public static final String PAUSE_ALL_VIDEO = "pauseAllVideo";
    public static final String PAUSE_VIDEO = "pauseVideo";
    public static final String PLAY_ALL_VIDEO = "playAllVideo";
    public static final String PLAY_VIDEO = "playVideo";
    public static final String RELEASE_VIDEO = "releaseVideo";
    public static final String RUN_ANIM = "runAnim";
    public static final String RUN_ANIM_DELAY = "runAnimDelay";
    public static final String SEEK_VIDEO = "seekVideo";
    public static final String SET_ALPHA = "setAlpha";
    public static final String SET_BACKGROUND = "setBackground";
    public static final String SET_ENABLED = "setEnabled";
    public static final String SET_IMAGE_SRC = "setImageSrc";
    public static final String SET_INDETERMINATE_DRAWABLE = "setIndeterminateDrawable";
    public static final String SET_INDETERMINATE_TINT = "setIndeterminateTint";
    public static final String SET_PROGRESS = "setProgress";
    public static final String SET_PROGRESS_BACKGROUND_TINT = "setProgressBackgroundTint";
    public static final String SET_PROGRESS_DRAWABLE = "setProgressDrawable";
    public static final String SET_PROGRESS_TINT = "setProgressTint";
    public static final String SET_SECONDARY_PROGRESS = "setSecondaryProgress";
    public static final String SET_SECONDARY_PROGRESS_TINT = "setSecondaryProgressTint";
    public static final String SET_TEXT = "setText";
    public static final String SET_TEXT_COLOR = "setTextColor";
    public static final String SET_TEXT_COLOR_STRING = "setTextColorString";
    public static final String SET_TEXT_COMPOUND_DRAWABLE = "setTextCompoundDrawable";
    public static final String SET_TEXT_SIZE = "setTextSize";
    public static final String SET_VIDEO_SPEED = "setVideoSpeed";
    public static final String SET_VIDEO_SRC = "setVideoSrc";
    public static final String SET_VIDEO_VOLUME = "setVideoVolume";
    public static final String SET_VISIBILITY = "setVisibility";
    public static final String SET_VISIBILITY_STR = "setVisibilityStr";
    public static final String SPEED = "speed";
    public static final String TIME = "time";

    public final void playAllVideo() {
        OJson.put(getMJSONObject(), "type", PLAY_ALL_VIDEO);
    }

    public final void pauseAllVideo() {
        OJson.put(getMJSONObject(), "type", PAUSE_ALL_VIDEO);
    }

    public final void playVideo(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", PLAY_VIDEO);
        OJson.put(getMJSONObject(), "id", id);
    }

    public final void pauseVideo(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", PAUSE_VIDEO);
        OJson.put(getMJSONObject(), "id", id);
    }

    public final void seekVideo(String id, int time) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SEEK_VIDEO);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), "time", time);
    }

    public final void setVideoVolume(String id, float newVolume) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_VIDEO_VOLUME);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_VOLUME, Float.valueOf(newVolume));
    }

    public final void setVideoSpeed(String id, float speed) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_VIDEO_SPEED);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), SPEED, Float.valueOf(speed));
    }

    public final void setVideoSrc(String id, String newSrc) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(newSrc, "newSrc");
        OJson.put(getMJSONObject(), "type", SET_VIDEO_SRC);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_SRC, newSrc);
    }

    public final void releaseVideo(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", RELEASE_VIDEO);
        OJson.put(getMJSONObject(), "id", id);
    }

    public final void runAnim() {
        OJson.put(getMJSONObject(), "type", RUN_ANIM);
    }

    public final void endAnim() {
        OJson.put(getMJSONObject(), "type", END_ANIM);
    }

    public final void runAnimDelay(long delay) {
        OJson.put(getMJSONObject(), "type", RUN_ANIM_DELAY);
        OJson.put(getMJSONObject(), DELAY, delay);
    }

    public final void setImageSrc(String id, String newSrc) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(newSrc, "newSrc");
        OJson.put(getMJSONObject(), "type", SET_IMAGE_SRC);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_SRC, newSrc);
    }

    public final void setText(String id, String newText) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(newText, "newText");
        OJson.put(getMJSONObject(), "type", SET_TEXT);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_TEXT, newText);
    }

    public final void setTextColor(String id, int newTextColor) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_TEXT_COLOR);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_TEXT_COLOR, newTextColor);
    }

    public final void setTexColorString(String id, String newTextColor) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(newTextColor, "newTextColor");
        OJson.put(getMJSONObject(), "type", SET_TEXT_COLOR_STRING);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_TEXT_COLOR, newTextColor);
    }

    public final void setTextSize(String id, int newTextSize) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_TEXT_SIZE);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), NEW_TEXT_SIZE, newTextSize);
    }

    public final void setTextCompoundDrawable(String id, String drawableStart, String drawableTop, String drawableEnd, String drawableBottom) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(drawableStart, "drawableStart");
        Intrinsics.checkNotNullParameter(drawableTop, "drawableTop");
        Intrinsics.checkNotNullParameter(drawableEnd, "drawableEnd");
        Intrinsics.checkNotNullParameter(drawableBottom, "drawableBottom");
        OJson.put(getMJSONObject(), "type", SET_TEXT_COMPOUND_DRAWABLE);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_START, drawableStart);
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_TOP, drawableTop);
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_END, drawableEnd);
        OJson.put(getMJSONObject(), ParserTag.TAG_DRAWABLE_BOTTOM, drawableBottom);
    }

    public final void setBackground(String id, String background) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(background, "background");
        OJson.put(getMJSONObject(), "type", SET_BACKGROUND);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), "background", background);
    }

    public final void setAlpha(String id, float alpha) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_ALPHA);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), "alpha", Float.valueOf(alpha));
    }

    public final void setEnabled(String id, boolean enabled) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_ENABLED);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ViewEntity.ENABLED, enabled);
    }

    public final void setVisibilityStr(String id, String visibility) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(visibility, "visibility");
        OJson.put(getMJSONObject(), "type", SET_VISIBILITY_STR);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), "visibility", visibility);
    }

    public final void setVisibility(String id, int visibility) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_VISIBILITY);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), "visibility", visibility);
    }

    public final void setProgress(String id, int progress, boolean animateEnable) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_PROGRESS);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS, progress);
        OJson.put(getMJSONObject(), ANIMATE_ENABLE, animateEnable);
    }

    public final void setSecondaryProgress(String id, int secondaryProgress) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", SET_SECONDARY_PROGRESS);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_SECONDARY_PROGRESS, secondaryProgress);
    }

    public final void setProgressDrawable(String id, String progressDrawable) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressDrawable, "progressDrawable");
        OJson.put(getMJSONObject(), "type", SET_PROGRESS_DRAWABLE);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_DRAWABLE, progressDrawable);
    }

    public final void setIndeterminateDrawable(String id, String indeterminateDrawable) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(indeterminateDrawable, "indeterminateDrawable");
        OJson.put(getMJSONObject(), "type", SET_INDETERMINATE_DRAWABLE);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE_DRAWABLE, indeterminateDrawable);
    }

    public final void setProgressTint(String id, String progressTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressTint, "progressTint");
        OJson.put(getMJSONObject(), "type", SET_PROGRESS_TINT);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_TINT, progressTint);
    }

    public final void setSecondaryProgressTint(String id, String secondaryProgressTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(secondaryProgressTint, "secondaryProgressTint");
        OJson.put(getMJSONObject(), "type", SET_SECONDARY_PROGRESS_TINT);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_SECONDARY_PROGRESS_TINT, secondaryProgressTint);
    }

    public final void setProgressBackgroundTint(String id, String progressBackgroundTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(progressBackgroundTint, "progressBackgroundTint");
        OJson.put(getMJSONObject(), "type", SET_PROGRESS_BACKGROUND_TINT);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_BACKGROUND_TINT, progressBackgroundTint);
    }

    public final void setIndeterminateTint(String id, String indeterminateTint) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(indeterminateTint, "indeterminateTint");
        OJson.put(getMJSONObject(), "type", SET_INDETERMINATE_TINT);
        OJson.put(getMJSONObject(), "id", id);
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE_TINT, indeterminateTint);
    }
}
