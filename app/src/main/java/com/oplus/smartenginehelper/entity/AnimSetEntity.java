package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
/* loaded from: classes4.dex */
public final class AnimSetEntity {
    private final JSONArray mJSONArray = new JSONArray();

    public final void addAnimator(AnimatorEntity animatorEntity) {
        Intrinsics.checkNotNullParameter(animatorEntity, "animatorEntity");
        OJson.put(this.mJSONArray, animatorEntity.getMJSONObject());
    }

    public final void addAnimatorsSequentially(AnimatorEntity... animatorEntities) {
        Intrinsics.checkNotNullParameter(animatorEntities, "animatorEntities");
        for (AnimatorEntity animatorEntity : animatorEntities) {
            OJson.put(this.mJSONArray, animatorEntity.getMJSONObject());
        }
    }

    public final void addAnimatorsTogether(AnimatorEntity... animatorEntities) {
        Intrinsics.checkNotNullParameter(animatorEntities, "animatorEntities");
        JSONArray jSONArray = new JSONArray();
        for (AnimatorEntity animatorEntity : animatorEntities) {
            OJson.put(jSONArray, animatorEntity.getMJSONObject());
        }
        OJson.put(this.mJSONArray, jSONArray);
    }

    /* renamed from: getJSONArray, reason: from getter */
    public final JSONArray getMJSONArray() {
        return this.mJSONArray;
    }
}
