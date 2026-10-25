package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class AnimEntity {
    private final JSONObject mJSONObject;

    public AnimEntity(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        JSONObject jSONObject = new JSONObject();
        this.mJSONObject = jSONObject;
        OJson.put(jSONObject, "id", id);
    }

    public final void setAfterId(String afterId) {
        Intrinsics.checkNotNullParameter(afterId, "afterId");
        OJson.put(this.mJSONObject, ParserTag.TAG_AFTER, afterId);
    }

    public final void setAnimSet(AnimSetEntity animSetEntity) {
        Intrinsics.checkNotNullParameter(animSetEntity, "animSetEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ANIM_SET, animSetEntity.getMJSONArray());
    }

    /* renamed from: getJSONObject, reason: from getter */
    public final JSONObject getMJSONObject() {
        return this.mJSONObject;
    }
}
