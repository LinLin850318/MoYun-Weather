package com.oplus.weathereffect.smog;

import android.opengl.GLES20;
import com.oplus.weathereffect.AdditionInfo;
import com.oplus.weathereffect.Debugger;
import com.oplus.weathereffect.Period;
import com.oplus.weathereffect.WeatherEffect;
import com.oplus.weathereffect.WeatherEffectViewInterface;
import com.oplus.weathereffect.WindLevel;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.framebuffer.FrameBuffer;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.texture.DefaultTextureBinder;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Dispose;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class SmogEffect extends WeatherEffect {
    public AdditionInfo mAdditionInfo;
    public BackgroundVertices mBackground;
    public BackgroundVertices mBackgroundAnti;
    public SmogConfig mConfig;
    public ShaderProgram mFinalProgram;
    public FrameBuffer mFrameBuffer;
    public boolean mIsDaytime;
    public ShaderProgram mSmogProgram;
    public TextureBinder mTextureBinder;
    public Texture mTextureDither;

    @Override // com.oplus.weathereffect.WeatherEffect
    public int requiredFPS() {
        return 30;
    }

    public SmogEffect(WeatherEffectViewInterface weatherEffectViewInterface, int i, int i2, int i3, AdditionInfo additionInfo) {
        super(weatherEffectViewInterface, i, i2);
        Debugger.d("SmogEffect", "SmogEffect created!");
        this.mAdditionInfo = additionInfo;
        initWindLevel();
        init(i3);
    }

    /* renamed from: com.oplus.weathereffect.smog.SmogEffect$1, reason: invalid class name */
    public static /* synthetic */ class AnonymousClass1 {
        public static final /* synthetic */ int[] $SwitchMap$com$oplus$weathereffect$WindLevel;

        static {
            int[] iArr = new int[WindLevel.values().length];
            $SwitchMap$com$oplus$weathereffect$WindLevel = iArr;
            try {
                iArr[WindLevel.MIDDLE.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                $SwitchMap$com$oplus$weathereffect$WindLevel[WindLevel.HEAVY.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                $SwitchMap$com$oplus$weathereffect$WindLevel[WindLevel.LIGHT.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
        }
    }

    private void initWindLevel() {
        int i = AnonymousClass1.$SwitchMap$com$oplus$weathereffect$WindLevel[this.mAdditionInfo.getWindLevel().ordinal()];
        if (i == 1) {
            this.mConfig = SmogConfig.MIDDLE_WIND;
        } else if (i == 2) {
            this.mConfig = SmogConfig.HEAVY_WIND;
        } else {
            this.mConfig = SmogConfig.LIGHT_WIND;
        }
    }

    public final void init(int i) {
        this.mIsDaytime = Period.getDayNightPeriod(i) == 0;
        this.mSmogProgram = new ShaderProgram("smog/smoke.vert", this.mIsDaytime ? "smog/smog.frag" : "smog/smog_night.frag");
        this.mFinalProgram = new ShaderProgram("base.vert", "smog/final.frag");
        this.mBackground = new BackgroundVertices(true, false);
        this.mBackgroundAnti = new BackgroundVertices(true, true);
        this.mTextureBinder = new DefaultTextureBinder(0, 6, 2);
        Texture texture = new Texture("dithering.png");
        this.mTextureDither = texture;
        Texture.TextureWrap textureWrap = Texture.TextureWrap.Repeat;
        texture.setWrap(textureWrap, textureWrap);
        setContinuousRendering(true);
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public void renderContent(float f) {
        if (this.mFrameBuffer == null) {
            this.mFrameBuffer = new FrameBuffer(PixelFormat.RGBA_8888, getWidth() / 3, getHeight() / 3, false);
        }
        this.mTextureBinder.begin();
        this.mFrameBuffer.begin();
        GLES20.glDisable(3042);
        this.mSmogProgram.begin();
        this.mSmogProgram.setUniformi("u_period", this.mIsDaytime ? 1 : 0);
        this.mSmogProgram.setUniformf("u_time", getTime());
        this.mSmogProgram.setUniformf("u_aspect", getAspect());
        this.mSmogProgram.setUniformf("u_alpha", getAlpha());
        this.mSmogProgram.setUniformf("u_x_scale", this.mConfig.mXScale);
        this.mSmogProgram.setUniformf("u_y_scale", this.mConfig.mYScale);
        this.mSmogProgram.setUniformf("u_move_speed", this.mConfig.mMoveSpeed);
        this.mSmogProgram.setUniformi("u_texDither", this.mTextureBinder.bind(this.mTextureDither));
        this.mBackground.draw(this.mSmogProgram);
        this.mSmogProgram.end();
        this.mFrameBuffer.end(0, getViewportY(), getWidth(), getHeight());
        GLES20.glEnable(3042);
        this.mFinalProgram.begin();
        this.mFinalProgram.setUniformi("u_tex0", this.mTextureBinder.bind(this.mFrameBuffer.getColorBufferTexture()));
        this.mBackgroundAnti.draw(this.mFinalProgram);
        this.mFinalProgram.end();
        this.mTextureBinder.end();
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        super.dispose();
        Debugger.d("SmogEffect", "SmogEffect destroyed!");
        Dispose.dispose(this.mBackground);
        Dispose.dispose(this.mBackgroundAnti);
        Dispose.dispose(this.mSmogProgram);
        Dispose.dispose(this.mFinalProgram);
        Dispose.dispose(this.mFrameBuffer);
        this.mFrameBuffer = null;
        Dispose.dispose(this.mTextureDither);
        setContinuousRendering(false);
    }
}
