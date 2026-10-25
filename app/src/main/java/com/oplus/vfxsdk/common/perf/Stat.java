package com.oplus.vfxsdk.common.perf;

import java.util.HashMap;

/* loaded from: classes4.dex */
public final class Stat {
    public HashMap FileStats = new HashMap();
    public HashMap EngineStats = new HashMap();

    public final HashMap getFileStats() {
        return this.FileStats;
    }

    public final HashMap getEngineStats() {
        return this.EngineStats;
    }
}
