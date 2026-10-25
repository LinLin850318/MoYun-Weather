package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public class ButtonEntity extends TextEntity {
    public ButtonEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", ParserTag.TYPE_BUTTON);
    }
}
