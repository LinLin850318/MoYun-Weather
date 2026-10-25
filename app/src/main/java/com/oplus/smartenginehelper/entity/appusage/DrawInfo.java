package com.oplus.smartenginehelper.entity.appusage;

import com.oplus.smartenginehelper.OJson;

import com.oplus.weather.service.room.entities.AirQuality;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class DrawInfo {
    private final JSONObject mDrawJsonObject = new JSONObject();
    private final JSONArray mDrawDataArray = new JSONArray();

    public final DrawInfo setType(int type) {
        OJson.put(this.mDrawJsonObject, "type", type);
        return this;
    }

    public final DrawInfo setRectWidth(float rectWidth) {
        OJson.put(this.mDrawJsonObject, "rectWidth", Float.valueOf(rectWidth));
        return this;
    }

    public final DrawInfo setMaxValue(float maxValue) {
        OJson.put(this.mDrawJsonObject, "maxValue", Float.valueOf(maxValue));
        return this;
    }

    public final DrawInfo setTopPadding(float topPadding) {
        OJson.put(this.mDrawJsonObject, "topPadding", Float.valueOf(topPadding));
        return this;
    }

    public final DrawInfo setYMaxString(String yMaxString) {
        Intrinsics.checkNotNullParameter(yMaxString, "yMaxString");
        OJson.put(this.mDrawJsonObject, "yMaxString", yMaxString);
        return this;
    }

    public final DrawInfo setYMediumString(String yMediumString) {
        Intrinsics.checkNotNullParameter(yMediumString, "yMediumString");
        OJson.put(this.mDrawJsonObject, "yMediumString", yMediumString);
        return this;
    }

    public final DrawInfo setYMinString(String yMinString) {
        Intrinsics.checkNotNullParameter(yMinString, "yMinString");
        OJson.put(this.mDrawJsonObject, "yMinString", yMinString);
        return this;
    }

    public final DrawInfo setTop1Color(String top1Color) {
        Intrinsics.checkNotNullParameter(top1Color, "top1Color");
        OJson.put(this.mDrawJsonObject, "top1Color", top1Color);
        return this;
    }

    public final DrawInfo setTop2Color(String top2Color) {
        Intrinsics.checkNotNullParameter(top2Color, "top2Color");
        OJson.put(this.mDrawJsonObject, "top2Color", top2Color);
        return this;
    }

    public final DrawInfo setTop3Color(String top3Color) {
        Intrinsics.checkNotNullParameter(top3Color, "top3Color");
        OJson.put(this.mDrawJsonObject, "top3Color", top3Color);
        return this;
    }

    public final DrawInfo setTop4Color(String top4Color) {
        Intrinsics.checkNotNullParameter(top4Color, "top4Color");
        OJson.put(this.mDrawJsonObject, "top4Color", top4Color);
        return this;
    }

    public final DrawInfo setDefaultColor(String defaultColor) {
        Intrinsics.checkNotNullParameter(defaultColor, "defaultColor");
        OJson.put(this.mDrawJsonObject, "defaultColor", defaultColor);
        return this;
    }

    public final DrawInfo setBackgroundColor(String backgroundColor) {
        Intrinsics.checkNotNullParameter(backgroundColor, "backgroundColor");
        OJson.put(this.mDrawJsonObject, "backgroundColor", backgroundColor);
        return this;
    }

    public final DrawInfo setShowDashLine(boolean showDashLine) {
        OJson.put(this.mDrawJsonObject, "showDashLine", showDashLine);
        return this;
    }

    public final DrawInfo setShowAnim(boolean showAnim) {
        OJson.put(this.mDrawJsonObject, "showAnim", showAnim);
        return this;
    }

    public final DrawInfo setChartStartMargin(Float chartStartMargin) {
        if (chartStartMargin == null) {
            this.mDrawJsonObject.remove("chartStartMargin");
            return this;
        }
        OJson.put(this.mDrawJsonObject, "chartStartMargin", chartStartMargin);
        return this;
    }

    public final DrawInfo setChartEndMargin(Float chartEndMargin) {
        if (chartEndMargin == null) {
            this.mDrawJsonObject.remove("chartEndMargin");
            return this;
        }
        OJson.put(this.mDrawJsonObject, "chartEndMargin", chartEndMargin);
        return this;
    }

    public final DrawInfo setChartBottomMargin(Float chartBottomMargin) {
        if (chartBottomMargin == null) {
            this.mDrawJsonObject.remove("chartBottomMargin");
            return this;
        }
        OJson.put(this.mDrawJsonObject, "chartBottomMargin", chartBottomMargin);
        return this;
    }

    public final DrawInfo addData(DrawData drawData) {
        Intrinsics.checkNotNullParameter(drawData, "drawData");
        OJson.put(this.mDrawDataArray, drawData.getMJSONObject());
        return this;
    }

    public final DrawInfo removeData(int index) {
        this.mDrawDataArray.remove(index);
        return this;
    }

    public final DrawInfo setData(int index, DrawData drawData) {
        Intrinsics.checkNotNullParameter(drawData, "drawData");
        OJson.put(this.mDrawDataArray, index, drawData.getMJSONObject());
        return this;
    }

    public final JSONObject getJsonObject() {
        if (this.mDrawDataArray.length() > 0) {
            OJson.put(this.mDrawJsonObject, "data", this.mDrawDataArray);
        }
        return this.mDrawJsonObject;
    }
}
