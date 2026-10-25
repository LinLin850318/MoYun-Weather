package com.oplus.vfxsdk.common.perf;

import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public abstract class StatUtil {
    public static final Companion Companion = new Companion(null);
    public static Stat stats = new Stat();

    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final Stat getStats() {
            return StatUtil.stats;
        }

        public final FileStat getFileStat(String key) {
            Intrinsics.checkNotNullParameter(key, "key");
            if (getStats().getFileStats().get(key) != null) {
                Object obj = getStats().getFileStats().get(key);
                Intrinsics.checkNotNull(obj);
                return (FileStat) obj;
            }
            FileStat fileStat = new FileStat();
            getStats().getFileStats().put(key, fileStat);
            return fileStat;
        }

        public final EngineStat getEngineStat(long j) {
            if (getStats().getEngineStats().get(Long.valueOf(j)) != null) {
                Object obj = getStats().getEngineStats().get(Long.valueOf(j));
                Intrinsics.checkNotNull(obj);
                return (EngineStat) obj;
            }
            EngineStat engineStat = new EngineStat();
            getStats().getEngineStats().put(Long.valueOf(j), engineStat);
            return engineStat;
        }
    }
}
