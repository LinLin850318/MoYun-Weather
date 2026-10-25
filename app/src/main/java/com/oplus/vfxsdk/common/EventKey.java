package com.oplus.vfxsdk.common;

import com.amap.api.maps.AMap;
import com.oplus.smartenginehelper.ParserTag;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class EventKey implements IKey {
    private final String action;
    private float cacheValue;
    private final String custom;
    private final String eventType;
    private final Integer[] linkIds;
    private final String name;
    private final float time;
    private final String type;
    private float value;

    public static /* synthetic */ EventKey copy$default(EventKey eventKey, float f, String str, float f2, float f3, String str2, String str3, String str4, Integer[] numArr, String str5, int i, Object obj) {
        if ((i & 1) != 0) {
            f = eventKey.time;
        }
        if ((i & 2) != 0) {
            str = eventKey.type;
        }
        if ((i & 4) != 0) {
            f2 = eventKey.value;
        }
        if ((i & 8) != 0) {
            f3 = eventKey.cacheValue;
        }
        if ((i & 16) != 0) {
            str2 = eventKey.eventType;
        }
        if ((i & 32) != 0) {
            str3 = eventKey.action;
        }
        if ((i & 64) != 0) {
            str4 = eventKey.name;
        }
        if ((i & 128) != 0) {
            numArr = eventKey.linkIds;
        }
        if ((i & 256) != 0) {
            str5 = eventKey.custom;
        }
        Integer[] numArr2 = numArr;
        String str6 = str5;
        String str7 = str3;
        String str8 = str4;
        String str9 = str2;
        float f4 = f2;
        return eventKey.copy(f, str, f4, f3, str9, str7, str8, numArr2, str6);
    }

    /* renamed from: component1, reason: from getter */
    public final float getTime() {
        return this.time;
    }

    /* renamed from: component2, reason: from getter */
    public final String getType() {
        return this.type;
    }

    /* renamed from: component3, reason: from getter */
    public final float getValue() {
        return this.value;
    }

    /* renamed from: component4, reason: from getter */
    public final float getCacheValue() {
        return this.cacheValue;
    }

    /* renamed from: component5, reason: from getter */
    public final String getEventType() {
        return this.eventType;
    }

    /* renamed from: component6, reason: from getter */
    public final String getAction() {
        return this.action;
    }

    /* renamed from: component7, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component8, reason: from getter */
    public final Integer[] getLinkIds() {
        return this.linkIds;
    }

    /* renamed from: component9, reason: from getter */
    public final String getCustom() {
        return this.custom;
    }

    public final EventKey copy(float time, String type, float value, float cacheValue, String eventType, String action, String name, Integer[] linkIds, String custom) {
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(eventType, "eventType");
        return new EventKey(time, type, value, cacheValue, eventType, action, name, linkIds, custom);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof EventKey)) {
            return false;
        }
        EventKey eventKey = (EventKey) other;
        return Float.compare(this.time, eventKey.time) == 0 && Intrinsics.areEqual(this.type, eventKey.type) && Float.compare(this.value, eventKey.value) == 0 && Float.compare(this.cacheValue, eventKey.cacheValue) == 0 && Intrinsics.areEqual(this.eventType, eventKey.eventType) && Intrinsics.areEqual(this.action, eventKey.action) && Intrinsics.areEqual(this.name, eventKey.name) && Intrinsics.areEqual(this.linkIds, eventKey.linkIds) && Intrinsics.areEqual(this.custom, eventKey.custom);
    }

    public int hashCode() {
        int hashCode = ((((((((Float.hashCode(this.time) * 31) + this.type.hashCode()) * 31) + Float.hashCode(this.value)) * 31) + Float.hashCode(this.cacheValue)) * 31) + this.eventType.hashCode()) * 31;
        String str = this.action;
        int hashCode2 = (hashCode + (str == null ? 0 : str.hashCode())) * 31;
        String str2 = this.name;
        int hashCode3 = (hashCode2 + (str2 == null ? 0 : str2.hashCode())) * 31;
        Integer[] numArr = this.linkIds;
        int hashCode4 = (hashCode3 + (numArr == null ? 0 : Arrays.hashCode(numArr))) * 31;
        String str3 = this.custom;
        return hashCode4 + (str3 != null ? str3.hashCode() : 0);
    }

    public String toString() {
        return "EventKey(time=" + this.time + ", type=" + this.type + ", value=" + this.value + ", cacheValue=" + this.cacheValue + ", eventType=" + this.eventType + ", action=" + this.action + ", name=" + this.name + ", linkIds=" + Arrays.toString(this.linkIds) + ", custom=" + this.custom + ")";
    }

    public EventKey(float f, String type, float f2, float f3, String eventType, String str, String str2, Integer[] numArr, String str3) {
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(eventType, "eventType");
        this.time = f;
        this.type = type;
        this.value = f2;
        this.cacheValue = f3;
        this.eventType = eventType;
        this.action = str;
        this.name = str2;
        this.linkIds = numArr;
        this.custom = str3;
    }

    public /* synthetic */ EventKey(float f, String str, float f2, float f3, String str2, String str3, String str4, Integer[] numArr, String str5, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(f, str, f2, f3, str2, (i & 32) != 0 ? null : str3, (i & 64) != 0 ? null : str4, (i & 128) != 0 ? null : numArr, (i & 256) != 0 ? null : str5);
    }

    @Override // com.oplus.vfxsdk.common.IKey
    public void setValue(float f) {
        this.value = f;
    }

    @Override // com.oplus.vfxsdk.common.IKey
    public void setCacheValue(float f) {
        this.cacheValue = f;
    }





}
