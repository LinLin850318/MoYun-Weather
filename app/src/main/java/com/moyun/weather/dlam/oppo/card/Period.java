package com.moyun.weather.dlam.oppo.card;

/** 天气时段常量与判定 */
public final class Period {
    private Period() {}
    public static boolean getNightTime(int period) {
        return period == 3 || period == 5 || period == 259;
    }
    public static final int DAWN = 3;
    public static final int MORNING = 0;
    public static final int NOON = 1;
    public static final int AFTERNOON = 4;
    public static final int NIGHTFALL = 2;
    public static final int EVENING = 5;
    public static final int NIGHT = 259;
}
