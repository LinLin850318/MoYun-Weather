package com.oplus.weathereffect;


/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class Period {
    public static final int[] PERIOD_MAP = {0, 1, 2, 1440, 260};

    public static int getDayNightPeriod(int i) {
        return i & 65280;
    }

    public static int getPeriodIndex(int i) {
        return i & 255;
    }

    public static boolean isDaytime(int i) {
        return getDayNightPeriod(i) == 0;
    }

    public static int getSafePeriodIndex(int i) {
        int periodIndex = getPeriodIndex(i);
        return (periodIndex < 0 || periodIndex >= 5) ? getPeriodIndex(0) : periodIndex;
    }

    public static int checkDarkMode(int i, boolean z) {
        if (z && isDaytime(i)) {
            return 260;
        }
        return i;
    }

    public static int getPeriod(TimeInfo timeInfo) {
        if (timeInfo == null || timeInfo.getSunsetTime() == timeInfo.getSunriseTime()) {
            return 0;
        }
        int sunsetTime = timeInfo.getSunsetTime() - timeInfo.getSunriseTime();
        int currentTime = timeInfo.getCurrentTime() - timeInfo.getSunriseTime();
        if (sunsetTime < 0) {
            sunsetTime += 1440;
        }
        if (currentTime < 0) {
            currentTime += 1440;
        }
        if (sunsetTime < 120 || currentTime < 120) {
            return 0;
        }
        if (currentTime < sunsetTime - 120) {
            return 1;
        }
        if (currentTime < sunsetTime) {
            return 2;
        }
        return 1440;
    }
}
