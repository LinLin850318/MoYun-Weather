package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import java.util.ArrayList;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class ListLayoutEntity {
    private final JSONArray mJSONArray = new JSONArray();
    private final ArrayList<JSONObject> mLayoutList = new ArrayList<>();

    public static /* synthetic */ void setItemLayout$default(ListLayoutEntity listLayoutEntity, ViewEntity viewEntity, int i, int i2, Object obj) {
        if ((i2 & 2) != 0) {
            i = 0;
        }
        listLayoutEntity.setItemLayout(viewEntity, i);
    }

    public final void setItemLayout(ViewEntity viewEntity, int viewType) {
        Intrinsics.checkNotNullParameter(viewEntity, "viewEntity");
        JSONObject mJSONObject = viewEntity.getMJSONObject();
        JSONObject jSONObject = new JSONObject();
        OJson.put(jSONObject, ParserTag.CHILD_LAYOUT, mJSONObject);
        OJson.put(jSONObject, ParserTag.VIEW_TYPE, viewType);
        setItemLayout(jSONObject);
    }

    private final void setItemLayout(JSONObject jsonObject) {
        if (jsonObject == null || this.mLayoutList.contains(jsonObject)) {
            return;
        }
        this.mLayoutList.add(jsonObject);
        addLayout(jsonObject);
    }

    private final void addLayout(JSONObject jsonObject) {
        OJson.put(this.mJSONArray, jsonObject);
    }

    /* renamed from: getJSONArray, reason: from getter */
    public final JSONArray getMJSONArray() {
        return this.mJSONArray;
    }
}
