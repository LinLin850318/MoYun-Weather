package com.oplus.smartenginehelper.sliver;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class SliverUtils {
    public static final SliverUtils INSTANCE = new SliverUtils();

    private SliverUtils() {
    }

    public final void tryReplaceOrAdd(JSONArray jsonArray, String id, String key, Object value) {
        Intrinsics.checkNotNullParameter(jsonArray, "jsonArray");
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(value, "value");
        int length = jsonArray.length();
        for (int i = 0; i < length; i++) {
            JSONObject optJSONObject = jsonArray.optJSONObject(i);
            optJSONObject.optString("type");
            if (Intrinsics.areEqual(id, optJSONObject.optString("id"))) {
                if (Intrinsics.areEqual(ParserTag.TAG_ONCLICK, key)) {
                    JSONArray optJSONArray = optJSONObject.optJSONArray(key);
                    if (optJSONArray != null) {
                        int length2 = optJSONArray.length();
                        int i2 = 0;
                        while (true) {
                            if (i2 >= length2) {
                                i2 = -1;
                                break;
                            }
                            JSONObject optJSONObject2 = optJSONArray.optJSONObject(i2);
                            if (optJSONObject2 != null && Intrinsics.areEqual(ParserTag.TAG_ACTIVITY, optJSONObject2.optString("type"))) {
                                break;
                            } else {
                                i2++;
                            }
                        }
                        if (i2 == -1) {
                            OJson.put(optJSONArray, value);
                        } else {
                            OJson.put(optJSONArray, i2, value);
                        }
                    } else {
                        JSONArray jSONArray = new JSONArray();
                        OJson.put(jSONArray, value);
                        OJson.put(optJSONObject, key, jSONArray);
                    }
                } else {
                    OJson.put(optJSONObject, key, value);
                }
            }
        }
    }
}
