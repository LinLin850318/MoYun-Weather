package com.oplus.vfxsdk.common.parameter;

import com.oplus.vfxsdk.common.ChannelData;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public interface IUpdate {
    void updateValue(String str, Object obj);

    void updateValueIndex(ChannelData channelData, String str, Object obj, int i);

    void updateValueIndexKey(ChannelData channelData, String str, Object obj, int i, String str2);

    /* loaded from: classes4.dex */
    public static final class DefaultImpls {
        public static void updateValueIndex(IUpdate iUpdate, ChannelData channelData, String key, Object value, int i) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(value, "value");
            iUpdate.updateValue(key, value);
        }

        public static void updateValueIndexKey(IUpdate iUpdate, ChannelData channelData, String key, Object value, int i, String animKey) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(value, "value");
            Intrinsics.checkNotNullParameter(animKey, "animKey");
            iUpdate.updateValueIndex(channelData, key, value, i);
        }
    }
}
