package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public class ProgressEntity extends ViewEntity {
    public ProgressEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_PROGRESS);
    }

    public final void setMaxWidth(int maxWidth) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_WIDTH, maxWidth);
    }

    public final void setMaxHeight(int maxHeight) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX_HEIGHT, maxHeight);
    }

    public final void setMin(int min) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MIN, min);
    }

    public final void setMax(int max) {
        OJson.put(getMJSONObject(), ParserTag.TAG_MAX, max);
    }

    public final void setProgress(int progress) {
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS, progress);
    }

    public final void setSecondaryProgress(int secondaryProgress) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SECONDARY_PROGRESS, secondaryProgress);
    }

    public final void setProgressType(String progressType) {
        Intrinsics.checkNotNullParameter(progressType, "progressType");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_TYPE, progressType);
    }

    public final void setProgressDrawable(String progressDrawable) {
        Intrinsics.checkNotNullParameter(progressDrawable, "progressDrawable");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_DRAWABLE, progressDrawable);
    }

    public final void setIndeterminateDrawable(String indeterminateDrawable) {
        Intrinsics.checkNotNullParameter(indeterminateDrawable, "indeterminateDrawable");
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE_DRAWABLE, indeterminateDrawable);
    }

    public final void setProgressTint(String progressTint) {
        Intrinsics.checkNotNullParameter(progressTint, "progressTint");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_TINT, progressTint);
    }

    public final void setSecondaryProgressTint(String secondaryProgressTint) {
        Intrinsics.checkNotNullParameter(secondaryProgressTint, "secondaryProgressTint");
        OJson.put(getMJSONObject(), ParserTag.TAG_SECONDARY_PROGRESS_TINT, secondaryProgressTint);
    }

    public final void setProgressBackgroundTint(String progressBackgroundTint) {
        Intrinsics.checkNotNullParameter(progressBackgroundTint, "progressBackgroundTint");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_BACKGROUND_TINT, progressBackgroundTint);
    }

    public final void setIndeterminateTint(String indeterminateTint) {
        Intrinsics.checkNotNullParameter(indeterminateTint, "indeterminateTint");
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE_TINT, indeterminateTint);
    }

    public final void setProgressTintMode(String progressTintMode) {
        Intrinsics.checkNotNullParameter(progressTintMode, "progressTintMode");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_TINT_MODE, progressTintMode);
    }

    public final void setSecondaryProgressTintMode(String secondaryProgressTintMode) {
        Intrinsics.checkNotNullParameter(secondaryProgressTintMode, "secondaryProgressTintMode");
        OJson.put(getMJSONObject(), ParserTag.TAG_SECONDARY_PROGRESS_TINT_MODE, secondaryProgressTintMode);
    }

    public final void setProgressBackgroundTintMode(String progressBackgroundTintMode) {
        Intrinsics.checkNotNullParameter(progressBackgroundTintMode, "progressBackgroundTintMode");
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS_BACKGROUND_TINT_MODE, progressBackgroundTintMode);
    }

    public final void setIndeterminateTintMode(String indeterminateTintMode) {
        Intrinsics.checkNotNullParameter(indeterminateTintMode, "indeterminateTintMode");
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE_TINT_MODE, indeterminateTintMode);
    }

    public final void setIndeterminate(boolean indeterminate) {
        OJson.put(getMJSONObject(), ParserTag.TAG_INDETERMINATE, indeterminate);
    }
}
