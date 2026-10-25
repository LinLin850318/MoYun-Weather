package com.oplus.vfxsdk.naive.parse;

import com.oplus.vfxsdk.common.AbsAnimator;
import com.oplus.vfxsdk.common.AnimLine;
import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.AnimatorValue;
import com.oplus.vfxsdk.common.COEData;
import com.oplus.vfxsdk.common.COEParse;
import com.oplus.vfxsdk.common.ChannelData;
import com.oplus.vfxsdk.common.IKey;
import com.oplus.vfxsdk.common.parameter.IPop;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import java.util.HashMap;
import java.util.Map;
import kotlin.collections.ArraysKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class AnimatorNative extends AbsAnimator {
    public AnimatorNative animator;
    public HashMap builtinAnimMap;
    public static final Companion Companion = new Companion(null);
    public static final IUpdate update = new IUpdate() { // from class: com.oplus.vfxsdk.naive.parse.AnimatorNative$Companion$update$1
        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
        public void updateValue(String key, Object value) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(value, "value");
        }

        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
        public void updateValueIndex(ChannelData channelData, String key, Object value, int i) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(value, "value");
            if (channelData == null) {
                return;
            }
            channelData.addChannel(value, i);
        }

        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
        public void updateValueIndexKey(ChannelData channelData, String key, Object value, int i, String animKey) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(value, "value");
            Intrinsics.checkNotNullParameter(animKey, "animKey");
            if (channelData == null) {
                return;
            }
            channelData.setTempKey(animKey);
            channelData.addChannel(value, i);
        }
    };
    public static final IPop pop = new IPop() { // from class: com.oplus.vfxsdk.naive.parse.AnimatorNative$Companion$pop$1
        @Override // com.oplus.vfxsdk.common.parameter.IPop
        public Object popValue(ChannelData channelData, String key, int i) {
            Object channel;
            Intrinsics.checkNotNullParameter(key, "key");
            return (channelData == null || (channel = channelData.getChannel(i)) == null) ? new Object() : channel;
        }
    };

    /* loaded from: classes.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final IUpdate getUpdate() {
            return AnimatorNative.update;
        }

        public final IPop getPop() {
            return AnimatorNative.pop;
        }
    }

    public AnimatorNative(COEData coeData, int i) {
        super(coeData, i);
        Intrinsics.checkNotNullParameter(coeData, "coeData");
        this.animator = this;
        this.builtinAnimMap = new HashMap();
    }

    @Override // com.oplus.vfxsdk.common.IAnimator
    public AnimatorNative getAnimator() {
        return this.animator;
    }

    @Override // com.oplus.vfxsdk.common.AbsAnimator
    public HashMap initAnimators(IUpdate iUpdate, IPop iPop) {
        return super.initAnimators(update, pop);
    }

    public final void initBuiltin(Animator animator, final AnimLine animeLine, IUpdate builtinUpdate) {
        final ChannelData channelData;
        Intrinsics.checkNotNullParameter(animator, "animator");
        Intrinsics.checkNotNullParameter(animeLine, "animeLine");
        Intrinsics.checkNotNullParameter(builtinUpdate, "builtinUpdate");
        String str = (String) COEParse.INSTANCE.getBuiltinAnimLineMap().get(animeLine.getKey());
        if (str == null) {
            return;
        }
        if (this.builtinAnimMap.containsKey(str)) {
            channelData = (ChannelData) this.builtinAnimMap.get(str);
        } else {
            channelData = new ChannelData();
        }
        Intrinsics.checkNotNull(channelData);
        channelData.setName(str);
        channelData.setType(animeLine.getType());
        IKey iKey = (IKey) ArraysKt.getOrNull(animeLine.getAnimKeys(), 0);
        channelData.addChannel(Float.valueOf(iKey != null ? iKey.getValue() : 0.0f), animeLine.getIndex());
        animeLine.setChannelData(channelData);
        animator.setAnimLineUpdate(animeLine.hashCode(), new IUpdate() { // from class: com.oplus.vfxsdk.naive.parse.AnimatorNative$initBuiltin$1
            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValueIndex(ChannelData channelData2, String str2, Object obj, int i) {
                IUpdate.DefaultImpls.updateValueIndex(this, channelData2, str2, obj, i);
            }

            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValueIndexKey(ChannelData channelData2, String str2, Object obj, int i, String str3) {
                IUpdate.DefaultImpls.updateValueIndexKey(this, channelData2, str2, obj, i, str3);
            }

            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValue(String key, Object value) {
                Intrinsics.checkNotNullParameter(key, "key");
                Intrinsics.checkNotNullParameter(value, "value");
                channelData.addChannel(value, animeLine.getIndex());
            }
        });
        animator.setAnimLinePop(animeLine.hashCode(), new IPop() { // from class: com.oplus.vfxsdk.naive.parse.AnimatorNative$initBuiltin$2
            @Override // com.oplus.vfxsdk.common.parameter.IPop
            public Object popValue(ChannelData channelData2, String key, int i) {
                Object channel;
                Intrinsics.checkNotNullParameter(key, "key");
                return (channelData2 == null || (channel = channelData2.getChannel(i)) == null) ? new Object() : channel;
            }
        });
        this.builtinAnimMap.put(channelData.getName(), channelData);
        channelData.setUpdate(builtinUpdate);
    }

    public final HashMap getBuiltinAnimMap() {
        return this.builtinAnimMap;
    }

    public final void initBuiltinAnimMap(HashMap animParams, IUpdate update2) {
        Animator animator;
        Intrinsics.checkNotNullParameter(animParams, "animParams");
        Intrinsics.checkNotNullParameter(update2, "update");
        for (Object obj : animParams.entrySet()) {
            Map.Entry entry = (Map.Entry) obj;
            HashMap animators = getAnimators();
            if (animators == null || (animator = (Animator) animators.get(entry.getKey())) == null) {
                return;
            }
            Intrinsics.checkNotNull(animator);
            for (AnimLine animLine : ((AnimatorValue) entry.getValue()).getAnimLines()) {
                initBuiltin(animator, animLine, update2);
            }
        }
    }
}
