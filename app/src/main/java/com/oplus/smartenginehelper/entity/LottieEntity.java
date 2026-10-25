package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
/* loaded from: classes4.dex */
public final class LottieEntity extends ViewEntity {
    public LottieEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", ParserTag.TYPE_LOTTIE);
    }

    public final void setResource(String src) {
        Intrinsics.checkNotNullParameter(src, "src");
        OJson.put(getMJSONObject(), ParserTag.ASSET_NAME, src);
    }

    public final void setResource(int rawId) {
        OJson.put(getMJSONObject(), ParserTag.ASSET_NAME, rawId);
    }

    public final void setLoop(boolean loop) {
        OJson.put(getMJSONObject(), ParserTag.LOOP, loop);
    }

    public final void setAutoPlay(boolean autoPlay) {
        OJson.put(getMJSONObject(), ParserTag.AUTO_PLAY, autoPlay);
    }

    public final void setProgress(float progress) {
        OJson.put(getMJSONObject(), ParserTag.TAG_PROGRESS, Float.valueOf(progress));
    }

    public final void setOnAnimationStart(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_START, jSONArray);
    }

    public final void setOnAnimationStartToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_START, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationStartToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_START, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationStartToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_START, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEnd(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_END, jSONArray);
    }

    public final void setOnAnimationEndToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_END, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEndToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_END, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationEndToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_END, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancel(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_CANCEL, jSONArray);
    }

    public final void setOnAnimationCancelToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_CANCEL, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancelToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_CANCEL, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationCancelToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_CANCEL, contentProviderListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeat(AnimListenerEntity... animListenerEntities) {
        Intrinsics.checkNotNullParameter(animListenerEntities, "animListenerEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimListenerEntity animListenerEntity : animListenerEntities) {
            OJson.put(jSONArray, animListenerEntity.getMJSONObject());
        }
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_REPEAT, jSONArray);
    }

    public final void setOnAnimationRepeatToStartActivity(StartActivityListenerEntity startActivityListenerEntity) {
        Intrinsics.checkNotNullParameter(startActivityListenerEntity, "startActivityListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_REPEAT, startActivityListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeatToStartService(StartServiceListenerEntity startServiceListenerEntity) {
        Intrinsics.checkNotNullParameter(startServiceListenerEntity, "startServiceListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_REPEAT, startServiceListenerEntity.getMJSONObject());
    }

    public final void setOnAnimationRepeatToCallContentProvider(ContentProviderListenerEntity contentProviderListenerEntity) {
        Intrinsics.checkNotNullParameter(contentProviderListenerEntity, "contentProviderListenerEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ON_ANIMATION_REPEAT, contentProviderListenerEntity.getMJSONObject());
    }
}
