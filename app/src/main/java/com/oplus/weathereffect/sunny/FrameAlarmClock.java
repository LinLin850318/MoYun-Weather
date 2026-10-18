package com.oplus.weathereffect.sunny;

import android.os.SystemClock;
import com.oplusos.gdxlite.math.MathUtils;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class FrameAlarmClock {
    public boolean mAlarmEnable = false;
    public long mAlarmTime;
    public long mDelayTime;
    public OnWakeUpListener mListener;

    public interface OnWakeUpListener {
        void onWakeUp();
    }

    public FrameAlarmClock(long j, OnWakeUpListener onWakeUpListener) {
        this.mDelayTime = MathUtils.clamp(j, 0L, 1000000000L);
        this.mListener = onWakeUpListener;
    }

    public void start() {
        this.mAlarmTime = SystemClock.elapsedRealtime() + this.mDelayTime;
        this.mAlarmEnable = true;
    }

    public void stop() {
        this.mAlarmEnable = false;
    }

    public void tick() {
        if (!this.mAlarmEnable || SystemClock.elapsedRealtime() <= this.mAlarmTime) {
            return;
        }
        this.mAlarmEnable = false;
        OnWakeUpListener onWakeUpListener = this.mListener;
        if (onWakeUpListener != null) {
            onWakeUpListener.onWakeUp();
        }
    }
}
