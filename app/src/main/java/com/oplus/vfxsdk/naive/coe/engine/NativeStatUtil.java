package com.oplus.vfxsdk.naive.coe.engine;

import com.oplus.vfxsdk.common.perf.EngineStat;
import com.oplus.vfxsdk.common.perf.StatUtil;
import kotlin.jvm.internal.DefaultConstructorMarker;

/* loaded from: classes4.dex */
public abstract class NativeStatUtil {
    public static final Companion Companion = new Companion(null);

    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final EngineStat getEngineStat(long j) {
            return StatUtil.Companion.getEngineStat(j);
        }
    }
}
