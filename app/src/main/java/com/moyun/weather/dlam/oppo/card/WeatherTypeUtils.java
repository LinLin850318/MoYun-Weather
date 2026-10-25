package com.moyun.weather.dlam.oppo.card;

/** OPPO 天气码 → 卡片渲染屏类型映射（按原版完整移植） */
public final class WeatherTypeUtils {
    private WeatherTypeUtils() {}

    public static int getWeatherScreenType(int weatherType) {
        return getWeatherScreenType(weatherType, false, false);
    }

    public static int getWeatherScreenType(int weatherType, boolean z) {
        return getWeatherScreenType(weatherType, z, false);
    }

    /** 全息云端开关墨云固定 false（走标准分支） */
    private static boolean supportHolographicEffect(int weatherType) {
        return false;
    }

    public static int getWeatherScreenType(int weatherType, boolean z, boolean anim16) {
        switch (weatherType) {
            case 0: return 1;                    // 晴
            case 1: case 2: case 3: case 8: return 7;   // 多云
            case 4: case 6: case 7: return 6;    // 阴
            case 9:
                if (anim16) return 7;
                return 8;
            case 5: case 10: case 11: case 12:
            case 13: case 14: case 15: case 16: return 8;  // 阵雨等
            case 17: case 18: case 19: case 20: case 21: return 2;  // 雷雨
            case 22: return supportHolographicEffect(weatherType) ? 24 : 9;
            case 23: return supportHolographicEffect(weatherType) ? 25 : 18;
            case 24: case 25: return supportHolographicEffect(weatherType) ? 23 : 16;
            case 26: case 28: case 29: return 10;  // 小雪
            case 27: case 30: case 31: case 32: return 11;  // 中雪
            case 33: case 34: case 35: case 36: return 12;  // 大雪
            case 37: return 17;                    // 雨夹雪
            case 38: case 39: case 40: case 41:
            case 42: case 43: case 44: return 13;  // 雾
            case 45: case 46: case 47: case 48: case 49: return 14;  // 沙尘
            case 50: case 51: case 52: case 53: return 15;  // 霾
            case 55:
                if (anim16) return 55;
                return 1;
            case 54: return 1;
            case 57:
                if (anim16) return 57;
                return 4;
            case 56: return 4;
            case 58: return anim16 ? 58 : 4;
            case 59: return 5;
            case 60: case 61: case 62: return 19;  // 大风
            case 63: case 64: case 65: case 66: case 67: return 20;  // 台风
            default: return 8;
        }
    }
}
