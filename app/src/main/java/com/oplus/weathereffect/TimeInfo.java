package com.oplus.weathereffect;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class TimeInfo implements Cloneable {
    public int mCurrentTime;
    public int mSunriseTime;
    public int mSunsetTime;

    public final boolean between(int i, int i2, int i3) {
        return i < i2 && i3 >= i && i3 <= i2;
    }

    public int getSunriseTime() {
        return this.mSunriseTime;
    }

    public void setSunriseTime(int i) {
        this.mSunriseTime = i;
    }

    public int getSunsetTime() {
        return this.mSunsetTime;
    }

    public void setSunsetTime(int i) {
        this.mSunsetTime = i;
    }

    public int getCurrentTime() {
        return this.mCurrentTime;
    }

    public void setCurrentTime(int i) {
        this.mCurrentTime = i;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof TimeInfo)) {
            return false;
        }
        TimeInfo timeInfo = (TimeInfo) obj;
        return this.mCurrentTime == timeInfo.mCurrentTime && this.mSunsetTime == timeInfo.mSunsetTime && this.mSunriseTime == timeInfo.mSunriseTime;
    }

    public boolean needGradient() {
        return this.mSunsetTime > this.mSunriseTime;
    }

    public boolean needSunrise() {
        int i = this.mSunriseTime;
        return between(i, i + 120, this.mCurrentTime);
    }

    public boolean needSunset() {
        int i = this.mSunsetTime;
        return between(i - 120, i, this.mCurrentTime);
    }

    public float getGradientPercent() {
        if (!needGradient()) {
            return 0.0f;
        }
        int i = this.mSunriseTime;
        if (between(i, i + 120, this.mCurrentTime)) {
            return (this.mCurrentTime - this.mSunriseTime) / 120.0f;
        }
        int i2 = this.mSunsetTime;
        if (between(i2 - 120, i2, this.mCurrentTime)) {
            return 1.0f - ((this.mSunsetTime - this.mCurrentTime) / 120.0f);
        }
        return 0.0f;
    }

    public String toString() {
        return "mCurrentTime " + this.mCurrentTime + " mSunriseTime " + this.mSunriseTime + " mSunsetTime " + this.mSunsetTime;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public TimeInfo m129clone() {
        try {
            return (TimeInfo) super.clone();
        } catch (CloneNotSupportedException e) {
            TimeInfo timeInfo = new TimeInfo();
            Debugger.e("TimeInfo", e.getMessage());
            return timeInfo;
        }
    }
}
