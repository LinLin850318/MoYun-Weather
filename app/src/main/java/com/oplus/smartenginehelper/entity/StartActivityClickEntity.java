package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class StartActivityClickEntity extends ClickEntity {
    private JSONObject mParamsJSONObject;

    public StartActivityClickEntity() {
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_ACTIVITY);
    }

    public final void setPackageName(String packageName) {
        Intrinsics.checkNotNullParameter(packageName, "packageName");
        OJson.put(getMJSONObject(), ParserTag.TAG_PACKAGE_NAME, packageName);
    }

    public final void setAction(String action) {
        Intrinsics.checkNotNullParameter(action, "action");
        OJson.put(getMJSONObject(), "action", action);
    }

    public final void setCategory(String category) {
        Intrinsics.checkNotNullParameter(category, "category");
        OJson.put(getMJSONObject(), ParserTag.TAG_CATEGORY, category);
    }

    public final void setData(String data) {
        Intrinsics.checkNotNullParameter(data, "data");
        OJson.put(getMJSONObject(), "data", data);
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

    public final void addFlag(int flag) {
        OJson.put(getMJSONObject(), ParserTag.TAG_FLAG, flag | getMJSONObject().optInt(ParserTag.TAG_FLAG, 0));
    }

    public final void setIntentType(String intentType) {
        Intrinsics.checkNotNullParameter(intentType, "intentType");
        OJson.put(getMJSONObject(), ParserTag.TAG_INTENT_TYPE, intentType);
    }
}
