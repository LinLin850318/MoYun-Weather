package com.oplus.vfxsdk.common.perf;

/* loaded from: classes4.dex */
public final class EngineStat {
    public int destroyEngineTime;
    public long engineHandle;
    public int initEngineTime;
    public int initViewTime;
    public int startEngineTime;
    public int stopEngineTime;
    public int surfaceAvailableTime;
    public long viewStartTimestamp;
    public String threadName = "";
    public String effectStartTimestamp = "";

    public final void setEngineHandle(long j) {
        this.engineHandle = j;
    }

    public final void setSurfaceAvailableTime(int i) {
        this.surfaceAvailableTime = i;
    }

    public final void setInitViewTime(int i) {
        this.initViewTime = i;
    }

    public final void setInitEngineTime(int i) {
        this.initEngineTime = i;
    }

    public final void setDestroyEngineTime(int i) {
        this.destroyEngineTime = i;
    }

    public final void setStartEngineTime(int i) {
        this.startEngineTime = i;
    }

    public final void setStopEngineTime(int i) {
        this.stopEngineTime = i;
    }

    public final void setViewStartTimestamp(long j) {
        this.viewStartTimestamp = j;
    }
}
