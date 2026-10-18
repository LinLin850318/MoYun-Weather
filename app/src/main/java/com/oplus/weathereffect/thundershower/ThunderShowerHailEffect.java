package com.oplus.weathereffect.thundershower;

import com.oplus.weathereffect.AdditionInfo;
import com.oplus.weathereffect.Debugger;
import com.oplus.weathereffect.Period;
import com.oplus.weathereffect.WeatherEffect;
import com.oplus.weathereffect.WeatherEffectViewInterface;
import com.oplus.weathereffect.hail.HailSprite;
import com.oplus.weathereffect.hail.HailType;
import com.oplus.weathereffect.rain.RainSprite;
import com.oplus.weathereffect.rain.RainType;
import com.oplusos.gdxlite.graphics.texture.DefaultTextureBinder;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.utils.Dispose;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ThunderShowerHailEffect extends WeatherEffect {
    public float mAlphaStrength;
    public final FlashSprite mFlashSprite;
    public final HailSprite mHailSprite;
    public final RainSprite mRainSprite;
    public final TextureBinder mTextureBinder;

    @Override // com.oplus.weathereffect.WeatherEffect
    public int requiredFPS() {
        return 60;
    }

    public ThunderShowerHailEffect(WeatherEffectViewInterface weatherEffectViewInterface, int i, int i2, int i3, AdditionInfo additionInfo) {
        super(weatherEffectViewInterface, i, i2);
        Debugger.d("ThunderShowerEffect", "ThunderShowerHailEffect created!");
        FlashSprite flashSprite = new FlashSprite();
        this.mFlashSprite = flashSprite;
        flashSprite.create();
        flashSprite.resize(getWidth(), getHeight());
        RainSprite rainSprite = new RainSprite(RainType.MIDDLE, additionInfo);
        this.mRainSprite = rainSprite;
        rainSprite.setParticleSizeScale(this.mParticleScale);
        rainSprite.create();
        rainSprite.resize(i, i2);
        HailSprite hailSprite = new HailSprite(HailType.HailWithThunder, additionInfo);
        this.mHailSprite = hailSprite;
        hailSprite.create();
        hailSprite.resize(getWidth(), getHeight());
        hailSprite.setParticleSizeScale(this.mParticleScale);
        this.mTextureBinder = new DefaultTextureBinder(0, 6, 10);
        switchDayNight(i3);
        setContinuousRendering(true);
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public void renderContent(float f) {
        this.mTextureBinder.begin();
        this.mFlashSprite.setAlpha(getAlpha());
        this.mFlashSprite.render(f, this.mTextureBinder);
        this.mRainSprite.updateUniforms(getTime(), getAlpha() * this.mAlphaStrength, getTimeScale(), getViewportY());
        this.mRainSprite.render(f, this.mTextureBinder);
        this.mHailSprite.updateUniforms(getAlpha() * this.mAlphaStrength, getTimeScale(), getViewportY());
        this.mHailSprite.render(f, this.mTextureBinder);
        this.mTextureBinder.end();
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public void switchDayNight(int i) {
        super.switchDayNight(i);
        this.mAlphaStrength = Period.isDaytime(i) ? 1.0f : 0.7f;
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        super.dispose();
        Debugger.d("ThunderShowerEffect", "ThunderShowerHailEffect disposed!");
        Dispose.dispose(this.mFlashSprite);
        Dispose.dispose(this.mRainSprite);
        Dispose.dispose(this.mHailSprite);
        setContinuousRendering(false);
    }
}
