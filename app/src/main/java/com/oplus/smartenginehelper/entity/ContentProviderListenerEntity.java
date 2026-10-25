package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class ContentProviderListenerEntity extends AnimListenerEntity {
    private JSONObject mParamsJSONObject;

    public ContentProviderListenerEntity() {
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_CP);
    }

    public final void setUri(String uri) {
        Intrinsics.checkNotNullParameter(uri, "uri");
        OJson.put(getMJSONObject(), "uri", uri);
    }

    public final void setMethod(String method) {
        Intrinsics.checkNotNullParameter(method, "method");
        OJson.put(getMJSONObject(), "method", method);
    }

    public final void setParams(String key, String value) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(value, "value");
        if (this.mParamsJSONObject == null) {
            this.mParamsJSONObject = new JSONObject();
            OJson.put(getMJSONObject(), "params", this.mParamsJSONObject);
        }
        JSONObject jSONObject = this.mParamsJSONObject;
        if (jSONObject != null) {
            OJson.put(jSONObject, key, value);
        }
    }
}
