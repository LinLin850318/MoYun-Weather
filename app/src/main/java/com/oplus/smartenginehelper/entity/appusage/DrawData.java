package com.oplus.smartenginehelper.entity.appusage;

import com.oplus.smartenginehelper.OJson;

import kotlin.Metadata;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class DrawData {
    private final JSONObject mJSONObject = new JSONObject();

    public final DrawData setTop1(float top1) {
        OJson.put(this.mJSONObject, "top1", Float.valueOf(top1));
        return this;
    }

    public final DrawData setTop2(float top2) {
        OJson.put(this.mJSONObject, "top2", Float.valueOf(top2));
        return this;
    }

    public final DrawData setTop3(float top3) {
        OJson.put(this.mJSONObject, "top3", Float.valueOf(top3));
        return this;
    }

    public final DrawData setTop4(float top4) {
        OJson.put(this.mJSONObject, "top4", Float.valueOf(top4));
        return this;
    }

    public final DrawData setDefault(float r3) {
        OJson.put(this.mJSONObject, "default", Float.valueOf(r3));
        return this;
    }

    public final DrawData setIndexMark(String indexMark) {
        OJson.put(this.mJSONObject, "indexMark", indexMark);
        return this;
    }

    /* renamed from: getJsonObject, reason: from getter */
    public final JSONObject getMJSONObject() {
        return this.mJSONObject;
    }
}
