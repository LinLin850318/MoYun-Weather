package com.oplus.vfxsdk.common;

import com.oplus.vfxsdk.common.parameter.IPop;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import com.oplus.weather.service.room.entities.AirQuality;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final /* data */ class AnimLine {
    private final IKey[] animKeys;
    private ChannelData channelData;
    private final int index;
    private final String key;
    private final float lastTime;
    private final String name;
    private String nodeId;
    private IPop pop;
    private final UniformType type;
    private IUpdate update;

    public static /* synthetic */ AnimLine copy$default(AnimLine animLine, String str, String str2, String str3, UniformType uniformType, int i, float f, IKey[] iKeyArr, ChannelData channelData, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            str = animLine.nodeId;
        }
        if ((i2 & 2) != 0) {
            str2 = animLine.key;
        }
        if ((i2 & 4) != 0) {
            str3 = animLine.name;
        }
        if ((i2 & 8) != 0) {
            uniformType = animLine.type;
        }
        if ((i2 & 16) != 0) {
            i = animLine.index;
        }
        if ((i2 & 32) != 0) {
            f = animLine.lastTime;
        }
        if ((i2 & 64) != 0) {
            iKeyArr = animLine.animKeys;
        }
        if ((i2 & 128) != 0) {
            channelData = animLine.channelData;
        }
        IKey[] iKeyArr2 = iKeyArr;
        ChannelData channelData2 = channelData;
        int i3 = i;
        float f2 = f;
        return animLine.copy(str, str2, str3, uniformType, i3, f2, iKeyArr2, channelData2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getNodeId() {
        return this.nodeId;
    }

    /* renamed from: component2, reason: from getter */
    public final String getKey() {
        return this.key;
    }

    /* renamed from: component3, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component4, reason: from getter */
    public final UniformType getType() {
        return this.type;
    }

    /* renamed from: component5, reason: from getter */
    public final int getIndex() {
        return this.index;
    }

    /* renamed from: component6, reason: from getter */
    public final float getLastTime() {
        return this.lastTime;
    }

    /* renamed from: component7, reason: from getter */
    public final IKey[] getAnimKeys() {
        return this.animKeys;
    }

    /* renamed from: component8, reason: from getter */
    public final ChannelData getChannelData() {
        return this.channelData;
    }

    public final AnimLine copy(String nodeId, String key, String name, UniformType type, int index, float lastTime, IKey[] animKeys, ChannelData channelData) {
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(animKeys, "animKeys");
        return new AnimLine(nodeId, key, name, type, index, lastTime, animKeys, channelData);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AnimLine)) {
            return false;
        }
        AnimLine animLine = (AnimLine) other;
        return Intrinsics.areEqual(this.nodeId, animLine.nodeId) && Intrinsics.areEqual(this.key, animLine.key) && Intrinsics.areEqual(this.name, animLine.name) && this.type == animLine.type && this.index == animLine.index && Float.compare(this.lastTime, animLine.lastTime) == 0 && Intrinsics.areEqual(this.animKeys, animLine.animKeys) && Intrinsics.areEqual(this.channelData, animLine.channelData);
    }

    public int hashCode() {
        int hashCode = ((((((((((((this.nodeId.hashCode() * 31) + this.key.hashCode()) * 31) + this.name.hashCode()) * 31) + this.type.hashCode()) * 31) + Integer.hashCode(this.index)) * 31) + Float.hashCode(this.lastTime)) * 31) + Arrays.hashCode(this.animKeys)) * 31;
        ChannelData channelData = this.channelData;
        return hashCode + (channelData == null ? 0 : channelData.hashCode());
    }

    public String toString() {
        return "AnimLine(nodeId=" + this.nodeId + ", key=" + this.key + ", name=" + this.name + ", type=" + this.type + ", index=" + this.index + ", lastTime=" + this.lastTime + ", animKeys=" + Arrays.toString(this.animKeys) + ", channelData=" + this.channelData + ")";
    }

    public AnimLine(String nodeId, String key, String name, UniformType type, int i, float f, IKey[] animKeys, ChannelData channelData) {
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(animKeys, "animKeys");
        this.nodeId = nodeId;
        this.key = key;
        this.name = name;
        this.type = type;
        this.index = i;
        this.lastTime = f;
        this.animKeys = animKeys;
        this.channelData = channelData;
    }


    public final void setNodeId(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.nodeId = str;
    }








    public final void setChannelData(ChannelData channelData) {
        this.channelData = channelData;
    }

    public final IUpdate getUpdate() {
        return this.update;
    }

    public final void setUpdate(IUpdate iUpdate) {
        this.update = iUpdate;
    }

    public final IPop getPop() {
        return this.pop;
    }

    public final void setPop(IPop iPop) {
        this.pop = iPop;
    }

    public final Pair<String, String> getMapKey() {
        return new Pair<>(this.nodeId, this.name);
    }
}
