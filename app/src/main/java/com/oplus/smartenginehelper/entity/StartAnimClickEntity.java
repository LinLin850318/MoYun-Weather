package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class StartAnimClickEntity extends ClickEntity {
    public StartAnimClickEntity() {
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_CLICK_ANIM);
    }

    public final void setAnimSet(AnimSetEntity animSetEntity) {
        Intrinsics.checkNotNullParameter(animSetEntity, "animSetEntity");
        OJson.put(getMJSONObject(), ParserTag.TAG_ANIM_SET, animSetEntity.getMJSONArray());
    }
}
