package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
/* loaded from: classes4.dex */
public abstract class ViewGroupEntity extends ViewEntity {
    private JSONArray mChildJSONArray;

    public ViewGroupEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
    }

    public final void addView(ViewEntity viewEntity) {
        Intrinsics.checkNotNullParameter(viewEntity, "viewEntity");
        if (this.mChildJSONArray == null) {
            this.mChildJSONArray = new JSONArray();
            OJson.put(getMJSONObject(), ParserTag.TAG_CHILD, this.mChildJSONArray);
        }
        JSONArray jSONArray = this.mChildJSONArray;
        if (jSONArray != null) {
            OJson.put(jSONArray, viewEntity.getMJSONObject());
        }
    }
}
