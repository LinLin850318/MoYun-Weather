package com.oplus.smartenginehelper.dsl;

import com.oplus.smartenginehelper.OJson;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import com.oplus.smartenginehelper.ParserTag;
import java.util.Iterator;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes.dex */
public final class DSLUtils {
    public static final DSLUtils INSTANCE = new DSLUtils();
    public static final String SMART_PACKAGE = "com.oplus.smartengine";

    private DSLUtils() {
    }

    private final void tryReplaceOrAddInternal(JSONObject entityObject, String id, String key, Object value) {
        if (Intrinsics.areEqual(id, entityObject.optString("id"))) {
            if (value == null) {
                entityObject.remove(key);
            } else {
                OJson.put(entityObject, key, value);
            }
        }
    }

    public final void tryReplaceOrAdd(JSONObject jsonObject, String id, String key, Object value) {
        Intrinsics.checkNotNullParameter(jsonObject, "jsonObject");
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(key, "key");
        tryReplaceOrAddInternal(jsonObject, id, key, value);
        JSONArray optJSONArray = jsonObject.optJSONArray(ParserTag.TAG_CHILD);
        if (optJSONArray != null) {
            int length = optJSONArray.length();
            for (int i = 0; i < length; i++) {
                JSONObject entityObject = optJSONArray.optJSONObject(i);
                if (Intrinsics.areEqual(ParserTag.TYPE_CONSTRAINT, entityObject.optString("type"))) {
                    Intrinsics.checkNotNullExpressionValue(entityObject, "entityObject");
                    tryReplaceOrAdd(entityObject, id, key, value);
                } else {
                    Intrinsics.checkNotNullExpressionValue(entityObject, "entityObject");
                    tryReplaceOrAddInternal(entityObject, id, key, value);
                }
            }
        }
    }

    public final void parsePatch(JSONObject oldJSONObject, JSONObject newJSONObject, JSONArray patchArray) {
        Intrinsics.checkNotNullParameter(oldJSONObject, "oldJSONObject");
        Intrinsics.checkNotNullParameter(newJSONObject, "newJSONObject");
        Intrinsics.checkNotNullParameter(patchArray, "patchArray");
        parseEntityPatch(oldJSONObject, newJSONObject, patchArray);
        JSONArray optJSONArray = newJSONObject.optJSONArray(ParserTag.TAG_CHILD);
        JSONArray optJSONArray2 = oldJSONObject.optJSONArray(ParserTag.TAG_CHILD);
        if (optJSONArray == null || optJSONArray2 == null) {
            return;
        }
        int length = optJSONArray.length();
        for (int i = 0; i < length; i++) {
            JSONObject optJSONObject = optJSONArray.optJSONObject(i);
            JSONObject optJSONObject2 = optJSONArray2.optJSONObject(i);
            if (optJSONObject2 != null && optJSONObject != null) {
                if (Intrinsics.areEqual(ParserTag.TYPE_CONSTRAINT, optJSONObject.optString("type")) && Intrinsics.areEqual(ParserTag.TYPE_CONSTRAINT, optJSONObject2.optString("type"))) {
                    parsePatch(optJSONObject2, optJSONObject, patchArray);
                } else {
                    parseEntityPatch(optJSONObject2, optJSONObject, patchArray);
                }
            }
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:11:0x0033. Please report as an issue. */
    /* JADX WARN: Removed duplicated region for block: B:69:0x005d A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:72:0x001a A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final void parseEntityPatch(JSONObject oldJSONObject, JSONObject newJSONObject, JSONArray patchArray) {
        JSONObject jSONObject = new JSONObject();
        int i = 0;
        boolean z = newJSONObject.length() < oldJSONObject.length();
        if (!z) {
            Iterator<String> keys = newJSONObject.keys();
            while (keys.hasNext()) {
                String next = keys.next();
                if (next != null) {
                    switch (next.hashCode()) {
                        case -1351902487:
                            if (!next.equals(ParserTag.TAG_ONCLICK)) {
                                break;
                            } else {
                                Object opt = oldJSONObject.opt(next);
                                Object opt2 = newJSONObject.opt(next);
                                if (opt != null) {
                                    i++;
                                }
                                if (opt != null && opt2 != null) {
                                    if (!Intrinsics.areEqual(opt.toString(), opt2.toString())) {
                                        OJson.put(jSONObject, next, opt2);
                                        break;
                                    } else {
                                        break;
                                    }
                                } else if (!Intrinsics.areEqual(opt, opt2)) {
                                    OJson.put(jSONObject, next, opt2);
                                    break;
                                } else {
                                    break;
                                }
                            }
                        case -99188444:
                            if (!next.equals(ParserTag.TAG_SLIVER_ANIM)) {
                                break;
                            } else {
                                if (oldJSONObject.has(next)) {
                                    i++;
                                }
                                JSONObject optJSONObject = newJSONObject.optJSONObject(next);
                                if (optJSONObject == null) {
                                    break;
                                } else {
                                    OJson.put(jSONObject, next, optJSONObject);
                                    break;
                                }
                            }
                        case 3355:
                            if (!next.equals("id")) {
                                break;
                            } else if (!oldJSONObject.has(next)) {
                                i++;
                                break;
                            } else {
                                break;
                            }
                        case 2998801:
                            if (!next.equals(ParserTag.TAG_ANIM)) {
                                break;
                            } else if (!oldJSONObject.has(next)) {
                            }
                            break;
                        case 3575610:
                            if (!next.equals("type")) {
                                break;
                            } else if (!oldJSONObject.has(next)) {
                            }
                            break;
                        case 94631196:
                            if (!next.equals(ParserTag.TAG_CHILD)) {
                                break;
                            } else if (!oldJSONObject.has(next)) {
                            }
                            break;
                    }
                }
                Object opt3 = oldJSONObject.opt(next);
                Object opt4 = newJSONObject.opt(next);
                if (opt3 != null) {
                    i++;
                }
                if (!Intrinsics.areEqual(opt3, opt4)) {
                    OJson.put(jSONObject, next, opt4);
                }
            }
            if (oldJSONObject.length() <= i ? z : true) {
                OJson.put(patchArray, newJSONObject);
                return;
            } else {
                if (jSONObject.length() > 0) {
                    OJson.put(jSONObject, "id", newJSONObject.optString("id"));
                    OJson.put(jSONObject, "type", newJSONObject.optString("type"));
                    OJson.put(patchArray, jSONObject);
                    return;
                }
                return;
            }
        }
        OJson.put(patchArray, newJSONObject);
    }

    public final long getEngineVersionCode(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        try {
            PackageManager packageManager = context.getPackageManager();
            Intrinsics.checkNotNullExpressionValue(packageManager, "context.packageManager");
            PackageInfo packageInfo = packageManager.getPackageInfo(SMART_PACKAGE, 0);
            if (packageInfo != null) {
                return packageInfo.getLongVersionCode();
            }
            return -1L;
        } catch (Exception unused) {
            return -1L;
        }
    }
}
