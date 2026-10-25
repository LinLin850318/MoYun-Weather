package com.moyun.weather.dlam.oppo.card;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import com.moyun.weather.dlam.R;
import com.moyun.weather.dlam.oppo.card.ExtensionKt;
import com.moyun.weather.dlam.oppo.card.ThemeColor;
import com.moyun.weather.dlam.oppo.card.Period;
import com.moyun.weather.dlam.oppo.card.AppFeature;
import com.moyun.weather.dlam.oppo.card.AppFeatureUtils;
import com.moyun.weather.dlam.oppo.card.ResourcesUtils;
import com.moyun.weather.dlam.oppo.card.WeatherTypeUtils;
import kotlin.Pair;
/* loaded from: classes2.dex */
public final class CardBackgroundDrawable extends GradientDrawable {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion();
    private static final float[] COLORS_OFFSET_UNIVERSAL_24_48 = {0.0f, 0.24f, 0.48f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_1915_4768 = {0.0f, 0.1915f, 0.4768f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_3029_601 = {0.0f, 0.3029f, 0.601f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_32_60 = {0.0f, 0.32f, 0.6f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_2383_5967 = {0.0f, 0.2383f, 0.5967f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_23_50_75 = {0.0f, 0.23f, 0.5f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_25_50_75 = {0.0f, 0.25f, 0.5f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_25_45_75 = {0.0f, 0.25f, 0.45f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_15_40_70 = {0.0f, 0.15f, 0.4f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_15_36_70 = {0.0f, 0.15f, 0.36f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_1198_3249_5449 = {0.0f, 0.1198f, 0.3218f, 0.5449f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_24_50_70 = {0.0f, 0.24f, 0.5f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_2404_476_7163 = {0.0f, 0.2404f, 0.476f, 0.7163f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_20_4952_70 = {0.0f, 0.2f, 0.4952f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_2036_4544_733 = {0.0f, 0.2036f, 0.4544f, 0.733f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_1878_4704_7148 = {0.0f, 0.1878f, 0.4704f, 0.7148f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_20_45_72 = {0.0f, 0.2f, 0.45f, 0.72f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_20_50_70 = {0.0f, 0.2f, 0.5f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_25_50_70 = {0.0f, 0.25f, 0.5f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_20_45_70 = {0.0f, 0.2f, 0.45f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_24_4471_70 = {0.0f, 0.24f, 0.4471f, 0.7f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_24_48_7439 = {0.0f, 0.24f, 0.48f, 0.7439f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_1959_3637_5781 = {0.0f, 0.1959f, 0.3637f, 0.5781f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_1041_3141_5287 = {0.0f, 0.1041f, 0.3141f, 0.5287f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_40_60_80 = {0.0f, 0.4f, 0.6f, 0.8f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_20_45_75 = {0.0f, 0.2f, 0.45f, 0.75f, 1.0f};
    private static final float[] COLORS_OFFSET_UNIVERSAL_16_38_60 = {0.0f, 0.16f, 0.38f, 0.6f, 1.0f};
    private static final float[] COLORS_OFFSET_GLOW_SUNRISE = {0.0f, 0.1597f, 0.6042f, 1.0f};
    private static final float[] COLORS_OFFSET_GLOW_SUNSET = {0.0f, 0.0694f, 0.2153f, 1.0f};
    public static final WeatherCardColor getTypeColor(int i, boolean z) {
        return INSTANCE.getTypeColor(i, z);
    }
    public static final void setViewBackground(View view, int i, int i2, boolean z, boolean z2) {
        INSTANCE.setViewBackground(view, i, i2, z, z2);
    }

    public CardBackgroundDrawable() {
        setCornerRadius(ExtensionKt.getDp(16.0f));
        setGradientType(0);
    }
    /* loaded from: classes2.dex */
    public static final class Companion {
        private Companion() {
        }

        public static /* synthetic */ WeatherCardColor getTypeColor$default(Companion companion, int i, boolean z, int i2, Object obj) {
            if ((i2 & 2) != 0) {
                z = true;
            }
            return companion.getTypeColor(i, z);
        }
        public final WeatherCardColor getTypeColor(int weatherType, boolean anim16) {
            int weatherScreenType = WeatherTypeUtils.getWeatherScreenType(weatherType, false, anim16);
            if (weatherScreenType == 55) {
                return new MostlySunDay();
            }
            if (weatherScreenType == 57) {
                return new MostlyCloudy();
            }
            if (weatherScreenType != 58) {
                switch (weatherScreenType) {
                    case 1:
                        return new SunDay();
                    case 2:
                        return new Hail();
                    case 3:
                        return new SunDay();
                    case 4:
                    case 21:
                        return new Cloudy();
                    case 5:
                    case 22:
                        return new Overcast();
                    case 6:
                        return new LightRain();
                    case 7:
                        return new MiddleRain();
                    case 8:
                        return new HeavyRain();
                    case 9:
                    case 24:
                        return new Thundershower();
                    case 10:
                        return new LightSnow();
                    case 11:
                        return new MiddleSnow();
                    case 12:
                        return new HeavySnow();
                    case 13:
                        return new Fog();
                    case 14:
                        return new SandDust();
                    case 15:
                        return new Smog();
                    case 16:
                    case 23:
                        return new ThunderStorm();
                    case 17:
                        return new Sleet();
                    case 18:
                    case 25:
                        return new ThundershowerWithHail();
                    case 19:
                        return new Wind();
                    case 20:
                        return new Storm();
                    default:
                        return new Cloudy();
                }
            }
            return new PartlyCloudy();
        }
        public final void setViewBackground(View view, int weatherType, int r5, boolean darkMode, boolean unusualWeather) {
            Drawable background = view.getBackground();
            if (background instanceof CardBackgroundDrawable) {
                ((CardBackgroundDrawable) background).changeTo(weatherType, r5, darkMode, unusualWeather);
                return;
            }
            CardBackgroundDrawable cardBackgroundDrawable = new CardBackgroundDrawable();
            cardBackgroundDrawable.changeTo(weatherType, r5, darkMode, unusualWeather);
            view.setBackground(cardBackgroundDrawable);
        }
    }

    public final void setRadius(float radius) {
        setCornerRadius(radius);
    }

    public final void changeTo(int weatherType, int r5, boolean darkMode, boolean unusualWeather) {
        boolean isUseWeatherAnimOld = AppFeatureUtils.isUseWeatherAnimOld();
        WeatherCardColor typeColor = INSTANCE.getTypeColor(weatherType, !isUseWeatherAnimOld);
        if (!isUseWeatherAnimOld) {
            int[] colors = typeColor.getColors(r5, darkMode, unusualWeather);
            if (colors.length <= 2) {
                setColors(colors);
                setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
                return;
            }
            setOrientation(GradientDrawable.Orientation.BOTTOM_TOP);
            if (Build.VERSION.SDK_INT >= 29) {
                setColors(colors, typeColor.getColorsOffset(r5, unusualWeather));
                return;
            } else {
                setColors(colors);
                return;
            }
        }
        setColors(new int[]{((Number) typeColor.getStartColor(r5, darkMode).getFirst()).intValue(), ((Number) typeColor.getEndColor(r5, darkMode).getFirst()).intValue()});
    }

    public final int changeToDrawable(int weatherType, int r6) {
        return INSTANCE.getTypeColor(weatherType, false).getDrawable(r6);
    }

    public final void changeToDefault(boolean darkMode) {
        Cloudy cloudy = new Cloudy();
        if (!AppFeatureUtils.isUseWeatherAnimOld()) {
            int[] colors$default = WeatherCardColor.getColors$default(cloudy, 1, darkMode, false, 4, null);
            if (colors$default.length <= 2) {
                setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
                setColors(colors$default);
                return;
            }
            setOrientation(GradientDrawable.Orientation.BOTTOM_TOP);
            if (Build.VERSION.SDK_INT >= 29) {
                setColors(colors$default, WeatherCardColor.getColorsOffset$default(cloudy, 1, false, 2, null));
                return;
            } else {
                setColors(colors$default);
                return;
            }
        }
        setColors(new int[]{((Number) cloudy.getStartColor(1, darkMode).getFirst()).intValue(), ((Number) cloudy.getEndColor(1, darkMode).getFirst()).intValue()});
    }

    public final int changeToDefaultDrawable() {
        return new Cloudy().getDrawable(1);
    }
    /* loaded from: classes2.dex */
    public static abstract class WeatherCardColor {
        private boolean isUseThemeColor = true;

        public abstract float[] getColorsOffset(int r1, boolean unusualWeather);

        public abstract Pair<Integer, Boolean> getDarkEndColor();

        public abstract Pair<Integer, Boolean> getDarkStartColor();

        public abstract int[] getNightColors();

        public abstract int getNightDrawable();

        public abstract Pair<Integer, Boolean> getNightEndColor();

        public abstract Pair<Integer, Boolean> getNightStartColor();

        public abstract int[] getNoonColors();

        public abstract int getNormalDrawable();

        public abstract Pair<Integer, Boolean> getNormalEndColor();

        public abstract Pair<Integer, Boolean> getNormalStartColor();

        /* renamed from: isUseThemeColor, reason: from getter */
        public final boolean getIsUseThemeColor() {
            return this.isUseThemeColor;
        }

        public final void setUseThemeColor(boolean z) {
            this.isUseThemeColor = z;
        }

        public final Pair<Integer, Boolean> getStartColor(int r1, boolean darkMode) {
            if (darkMode) {
                return getDarkStartColor();
            }
            if (Period.getNightTime(r1)) {
                return getNightStartColor();
            }
            return getNormalStartColor();
        }

        public final Pair<Integer, Boolean> getEndColor(int r1, boolean darkMode) {
            if (darkMode) {
                return getDarkEndColor();
            }
            if (Period.getNightTime(r1)) {
                return getNightEndColor();
            }
            return getNormalEndColor();
        }

        public final int getDrawable(int r1) {
            if (Period.getNightTime(r1)) {
                return getNightDrawable();
            }
            return getNormalDrawable();
        }

        public static /* synthetic */ int[] getColors$default(WeatherCardColor weatherCardColor, int i, boolean z, boolean z2, int i2, Object obj) {
            if (obj != null) {
                throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: getColors");
            }
            if ((i2 & 4) != 0) {
                z2 = false;
            }
            return weatherCardColor.getColors(i, z, z2);
        }

        public final int[] getColors(int r3, boolean darkMode, boolean unusualWeather) {
            Pair<Integer, Boolean> startColor = getStartColor(r3, darkMode);
            if (((Boolean) startColor.getSecond()).booleanValue()) {
                return new int[]{((Number) startColor.getFirst()).intValue(), ((Number) getEndColor(r3, darkMode).getFirst()).intValue()};
            }
            if (r3 == 0) {
                return getMorningColors(unusualWeather);
            }
            if (r3 == 1) {
                return getNoonColors();
            }
            if (r3 == 2) {
                return getNightFallColors(unusualWeather);
            }
            if (r3 == 3) {
                return getDawnColors();
            }
            if (r3 == 4) {
                return getAfterNoonColors();
            }
            if (r3 == 5) {
                return getEveningColors();
            }
            if (r3 == 259) {
                return getNightColors();
            }
            return getNoonColors();
        }

        public int[] getDawnColors() {
            return getNightColors();
        }

        public static /* synthetic */ int[] getMorningColors$default(WeatherCardColor weatherCardColor, boolean z, int i, Object obj) {
            if (obj != null) {
                throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: getMorningColors");
            }
            if ((i & 1) != 0) {
                z = false;
            }
            return weatherCardColor.getMorningColors(z);
        }

        public int[] getMorningColors(boolean goldenSunlight) {
            return getNoonColors();
        }

        public final int[] getSpecialSunriseColors() {
            return ResourcesUtils.getIntArray(false ? R.array.golden_sun_light : R.array.glow_sunrise);
        }

        public final int[] getSpecialSunsetColors() {
            return ResourcesUtils.getIntArray(false ? R.array.sunset_glow_clouds : R.array.glow_sunset);
        }

        public final float[] getSpecialSunriseOffsets() {
            return false ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_1959_3637_5781 : CardBackgroundDrawable.COLORS_OFFSET_GLOW_SUNRISE;
        }

        public final float[] getSpecialSunsetOffsets() {
            return false ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_16_38_60 : CardBackgroundDrawable.COLORS_OFFSET_GLOW_SUNSET;
        }

        public int[] getAfterNoonColors() {
            return getNoonColors();
        }

        public static /* synthetic */ int[] getNightFallColors$default(WeatherCardColor weatherCardColor, boolean z, int i, Object obj) {
            if (obj != null) {
                throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: getNightFallColors");
            }
            if ((i & 1) != 0) {
                z = false;
            }
            return weatherCardColor.getNightFallColors(z);
        }

        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            return getNoonColors();
        }

        public int[] getEveningColors() {
            return getNightColors();
        }

        public static /* synthetic */ float[] getColorsOffset$default(WeatherCardColor weatherCardColor, int i, boolean z, int i2, Object obj) {
            if (obj != null) {
                throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: getColorsOffset");
            }
            if ((i2 & 2) != 0) {
                z = false;
            }
            return weatherCardColor.getColorsOffset(i, z);
        }
    }
    /* loaded from: classes2.dex */
    public static final class Cloudy extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_15_40_70;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 == 1) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            if (r2 == 2) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
                }
                return getSpecialSunsetOffsets();
            }
            if (r2 != 3 && r2 != 4) {
                return (r2 == 5 || r2 == 259) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getAfterNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_afternoon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 5, 108, 204), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 101, 169, 232), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 6, 109, 205), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 2, 88, 168), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 6, 109, 205)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 2, 88, 168)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class PartlyCloudy extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_15_40_70;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 == 1) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            if (r2 == 2) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
                }
                return getSpecialSunsetOffsets();
            }
            if (r2 != 3) {
                if (r2 == 4) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                }
                if (r2 != 5 && r2 != 259) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                }
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getAfterNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_afternoon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 5, 108, 204), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 101, 169, 232), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 6, 109, 205), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 2, 88, 168), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 6, 109, 205)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 2, 88, 168)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class MostlyCloudy extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_cloudy_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_15_40_70;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 == 1) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            if (r2 == 2) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
                }
                return getSpecialSunsetOffsets();
            }
            if (r2 != 3 && r2 != 4) {
                return (r2 == 5 || r2 == 259) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getAfterNoonColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_afternoon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.cloudy_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.cloudy_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 5, 108, 204), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 101, 169, 232), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 6, 109, 205), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 2, 88, 168), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 6, 109, 205)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 2, 88, 168)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Fog extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_fog_big_nigh_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_fog_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_32_60;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_2383_5967;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_32_60;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.fog_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.fog_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 105, 133, 161), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 164, 180, 195), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 105, 133, 161), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 121, 141, 159), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 95, 120, 144)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 71, 86, 100)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Hail extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_hail_noon_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_hail_noon_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_32_60;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_50_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.hail_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.hail_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 116, 119, 154), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 147, 148, 178), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 148, 150, 184), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 147, 149, 175), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 135, 137, 170)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 105, 106, 139)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class HeavyRain extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_rain_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_rain_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_2036_4544_733;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_1878_4704_7148;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_2036_4544_733;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.heavy_rain_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.heavy_rain_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 131, 145, 162), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 73, 84, 97), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 75, 87, 106)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 69, 77, 88)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class HeavySnow extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_snow_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_snow_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48_7439;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48_7439;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.middle_snow_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.middle_snow_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 150, 160, 188), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 100, 114, 154), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 81, 97, 137)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 70, 79, 104)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class LightRain extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_rain_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_rain_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_4952_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.rain_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.rain_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 131, 145, 162), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 73, 84, 97), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 75, 87, 106)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 69, 77, 88)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class LightSnow extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_snow_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_snow_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_4471_70;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_4471_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.light_snow_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.light_snow_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 150, 160, 188), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 100, 114, 154), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 81, 97, 137)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 70, 79, 104)), Boolean.FALSE);
        }
    }
    /* loaded from: classes2.dex */
    public static final class MiddleRain extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_rain_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_rain_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_4952_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.rain_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.rain_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 131, 145, 162), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 75, 87, 106), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 73, 84, 97), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 75, 87, 106)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 69, 77, 88)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class MiddleSnow extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_snow_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_snow_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48_7439;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48_7439;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.middle_snow_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.middle_snow_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 150, 160, 188), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 85, 103, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 100, 114, 154), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 81, 97, 137)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 70, 79, 104)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Overcast extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_overcast_big_night_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_overcast_big_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 != 1) {
                if (r2 == 2) {
                    if (!unusualWeather) {
                        return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_2404_476_7163;
                    }
                    return getSpecialSunsetOffsets();
                }
                if (r2 != 3) {
                    if (r2 != 4) {
                        if (r2 != 5 && r2 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_50_70;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_50_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_50_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.overcast_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.overcast_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.overcast_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.overcast_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 82, 91, 107), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 140, 151, 166), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 82, 91, 107), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 74, 87, 105), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 78, 86, 99)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 77, 81, 86)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class SandDust extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_sand_dust_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_sand_dust_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sand_dust_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.sand_dust_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 131, 118, 96), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 154, 143, 123), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 129, 115, 93), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 122, 110, 88), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 122, 110, 88)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 94, 84, 68)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Sleet extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_sleeting_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_sleeting_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_4471_70;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_50_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_4471_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sleeting_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.sleeting_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 85, 102, 133), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 143, 158, 180), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 85, 102, 133), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 90, 107, 133), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 85, 102, 133)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 85, 97, 116)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Smog extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_smog_night_small_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_smog_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_2383_5967;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_24_48;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.smog_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.smog_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 72, 72, 75), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 92, 92, 93), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 90, 90, 102), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 110, 111, 121), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 86, 87, 98)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 71, 72, 80)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Storm extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_storm_night_small_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_storm_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            return Period.getNightTime(r1) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_3029_601 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_1915_4768;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.storm_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.storm_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 117, 122, 136), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 159, 163, 175), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 117, 122, 136), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 117, 121, 132), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 117, 122, 136)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 108, 110, 115)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class SunDay extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_sunday_night_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_sunday_noon_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_15_36_70;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 == 1) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            if (r2 == 2) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
                }
                return getSpecialSunsetOffsets();
            }
            if (r2 == 3) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_23_50_75;
            }
            if (r2 != 4) {
                return (r2 == 5 || r2 == 259) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getDawnColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_dawn_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.sunday_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getAfterNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_afternoon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.sunday_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getEveningColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_evening_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 27, 80, 206), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 110, 142, 228), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 27, 80, 206), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 62, 94, 182), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 30, 74, 181)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 42, 68, 138)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class MostlySunDay extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_sunday_night_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_sunday_noon_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r2, boolean unusualWeather) {
            if (r2 == 0) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_15_36_70;
                }
                return getSpecialSunriseOffsets();
            }
            if (r2 == 1) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            if (r2 == 2) {
                if (!unusualWeather) {
                    return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_40_60_80;
                }
                return getSpecialSunsetOffsets();
            }
            if (r2 == 3) {
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_23_50_75;
            }
            if (r2 != 4) {
                return (r2 == 5 || r2 == 259) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getDawnColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_dawn_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getMorningColors(boolean goldenSunlight) {
            if (goldenSunlight) {
                return getSpecialSunriseColors();
            }
            return ResourcesUtils.getIntArray(R.array.sunday_morning_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getAfterNoonColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_afternoon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightFallColors(boolean sunsetGlowClouds) {
            if (sunsetGlowClouds) {
                return getSpecialSunsetColors();
            }
            return ResourcesUtils.getIntArray(R.array.sunday_nightfall_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getEveningColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_evening_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.sunday_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 27, 80, 206), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 110, 142, 228), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 27, 80, 206), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 62, 94, 182), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 30, 74, 181)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 42, 68, 138)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Thundershower extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_thundershower_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_thundershower_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_72;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_25_50_75;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_72;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.thundershower_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.thundershower_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 53, 56, 132), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 92, 95, 162), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 75, 54, 165), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 80, 67, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 71, 54, 146)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 59, 50, 114)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class ThunderStorm extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_thundershower_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_thundershower_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_72;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_72;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_45_72;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.thunderstorm_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.thunderstorm_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 53, 56, 132), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 92, 95, 162), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 75, 54, 165), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 80, 67, 148), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 71, 54, 146)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 59, 50, 114)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class ThundershowerWithHail extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_hail_thunderstorm_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_hail_thunderstorm_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            if (r1 != 0 && r1 != 1 && r1 != 2) {
                if (r1 != 3) {
                    if (r1 != 4) {
                        if (r1 != 5 && r1 != 259) {
                            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_50_70;
                        }
                    }
                }
                return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_50_70;
            }
            return CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_20_50_70;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.thundershower_hail_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.thundershower_hail_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 57, 66, 143), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 109, 115, 183), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 57, 66, 143), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 65, 71, 137), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 57, 66, 143)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 53, 57, 104)), Boolean.FALSE);
        }
    }
    /* loaded from: classes5.dex */
    public static final class Wind extends WeatherCardColor {
        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNightDrawable() {
            return R.drawable.weather_quick_card_wind_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int getNormalDrawable() {
            return R.drawable.weather_quick_card_wind_big_16_bg;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public float[] getColorsOffset(int r1, boolean unusualWeather) {
            return Period.getNightTime(r1) ? CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_3029_601 : CardBackgroundDrawable.COLORS_OFFSET_UNIVERSAL_1915_4768;
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNoonColors() {
            return ResourcesUtils.getIntArray(R.array.wind_noon_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public int[] getNightColors() {
            return ResourcesUtils.getIntArray(R.array.wind_night_colors);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalStartColor() {
            return new Pair<>(Color.argb(255, 85, 173, 222), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNormalEndColor() {
            return new Pair<>(Color.argb(255, 137, 197, 231), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightStartColor() {
            return new Pair<>(Color.argb(255, 85, 173, 222), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getNightEndColor() {
            return new Pair<>(Color.argb(255, 94, 163, 202), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkStartColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 84, 158, 199)), Boolean.FALSE);
        }

        @Override // com.oplus.weather.widget.CardBackgroundDrawable.WeatherCardColor
        public Pair<Integer, Boolean> getDarkEndColor() {
            return new Pair<>(Integer.valueOf(Color.argb(255, 82, 130, 156)), Boolean.FALSE);
        }
    }
}
