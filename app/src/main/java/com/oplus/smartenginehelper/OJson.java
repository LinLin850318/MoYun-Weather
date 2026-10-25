package com.oplus.smartenginehelper;

import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** unchecked org.json helpers (Kotlin source did not declare checked exceptions) */
public final class OJson {
    private OJson() {}

    public static void put(JSONObject o, String key, Object value) {
        try {
            o.put(key, value);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public static void put(JSONArray a, Object value) {
        a.put(value);
    }

    public static void put(JSONArray a, int index, Object value) {
        try {
            a.put(index, value);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public static JSONObject obj(String json) {
        try {
            return new JSONObject(json);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public static JSONObject obj(Map<?, ?> map) {
        return new JSONObject(map);
    }

    public static JSONArray arr(Object array) {
        try {
            return new JSONArray(array);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }
}
