package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class AnimatorEntity {
    private final JSONObject mJSONObject;
    private final JSONArray mParamsJSONArray;
    private final JSONObject mParamsJSONObject;

    public AnimatorEntity(String paramsName, float... values) {
        Intrinsics.checkNotNullParameter(paramsName, "paramsName");
        Intrinsics.checkNotNullParameter(values, "values");
        JSONObject jSONObject = new JSONObject();
        this.mJSONObject = jSONObject;
        JSONObject jSONObject2 = new JSONObject();
        this.mParamsJSONObject = jSONObject2;
        this.mParamsJSONArray = new JSONArray();
        OJson.put(jSONObject, "params", jSONObject2);
        for (float f : values) {
            OJson.put(this.mParamsJSONArray, Float.valueOf(f));
        }
        OJson.put(this.mParamsJSONObject, paramsName, this.mParamsJSONArray);
    }

    public AnimatorEntity(String paramsName) {
        Intrinsics.checkNotNullParameter(paramsName, "paramsName");
        JSONObject jSONObject = new JSONObject();
        this.mJSONObject = jSONObject;
        JSONObject jSONObject2 = new JSONObject();
        this.mParamsJSONObject = jSONObject2;
        JSONArray jSONArray = new JSONArray();
        this.mParamsJSONArray = jSONArray;
        OJson.put(jSONObject, "params", jSONObject2);
        OJson.put(jSONObject2, paramsName, jSONArray);
    }

    public final void addValues(float value) {
        OJson.put(this.mParamsJSONArray, Float.valueOf(value));
    }

    public final void addValues(String value) {
        Intrinsics.checkNotNullParameter(value, "value");
        OJson.put(this.mParamsJSONArray, value);
    }

    public final void setDuration(long duration) {
        OJson.put(this.mJSONObject, ParserTag.TAG_DURATION, duration);
    }

    public final void setStartDelay(long startDelay) {
        OJson.put(this.mJSONObject, ParserTag.TAG_START_DELAY, startDelay);
    }

    public final void setRepeatCount(int repeatCount) {
        OJson.put(this.mJSONObject, ParserTag.TAG_REPEAT_COUNT, repeatCount);
    }

    public final void setRepeatMode(int repeatMode) {
        OJson.put(this.mJSONObject, "repeatMode", repeatMode);
    }

    public final void setTarget(String... targets) {
        Intrinsics.checkNotNullParameter(targets, "targets");
        OJson.put(this.mJSONObject, ParserTag.TAG_TARGET, OJson.arr(targets));
    }

    public final void setInterpolator(float x1, float y1, float x2, float y2) {
        OJson.put(this.mJSONObject, ParserTag.TAG_INTERPOLATOR, OJson.arr(new float[]{x1, y1, x2, y2}));
    }

    public final void setOnAnimationStart(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_START, jSONArray);
    }

    public final void setOnAnimationStartToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_START, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationStartToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_START, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationStartToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_START, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEnd(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_END, jSONArray);
    }

    public final void setOnAnimationEndToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_END, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEndToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_END, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEndToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_END, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancel(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_CANCEL, jSONArray);
    }

    public final void setOnAnimationCancelToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_CANCEL, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancelToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_CANCEL, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancelToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_CANCEL, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeat(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_REPEAT, jSONArray);
    }

    public final void setOnAnimationRepeatToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_REPEAT, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeatToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_REPEAT, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeatToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ON_ANIMATION_REPEAT, contentProviderListenerEntity.getMJSONObject());
    }

    /* renamed from: getJSONObject, reason: from getter */
    public final JSONObject getMJSONObject() {
        return this.mJSONObject;
    }
}
