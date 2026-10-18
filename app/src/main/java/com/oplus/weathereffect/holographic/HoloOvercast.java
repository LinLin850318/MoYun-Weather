package com.oplus.weathereffect.holographic;

import android.content.Context;
import android.opengl.GLES20;
import android.util.Log;
import com.oplus.weathereffect.AdditionInfo;
import com.oplus.weathereffect.Debugger;
import com.oplus.weathereffect.WeatherEffect;
import com.oplus.weathereffect.WeatherEffectViewInterface;
import com.oplus.weathereffect.background.BackgroundTextureCache;
import com.oplus.weathereffect.background.GenerateBackground;
import com.oplus.weathereffect.holographic.decoder.FrameExtractor;
import com.oplus.weathereffect.holographic.decoder.VideoFrameExtractor;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.framebuffer.FrameBuffer;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.sprite.BackgroundSprite;
import com.oplusos.gdxlite.graphics.texture.DefaultTextureBinder;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Dispose;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class HoloOvercast extends WeatherEffect {
    public static final float[] PLANE_TEXTURE_DAY_COLOR = {0.4862745f, 0.5294118f, 0.59607846f, 1.0f, 0.28627452f, 0.32156864f, 0.38431373f, 1.0f};
    public static final float[] PLANE_TEXTURE_NIGHT_COLOR = {0.11372549f, 0.12941177f, 0.17254902f, 1.0f, 0.02745098f, 0.05490196f, 0.11372549f, 1.0f};
    public final long MAXTIME;
    public ExecutorService executorService;
    public FrameExtractor frameExtractor;
    public int frameId;
    public Future future;
    public AdditionInfo mAdditionInfo;
    public BackgroundVertices mBackground;
    public BackgroundVertices mBackgroundAnti;
    public BackgroundSprite mBackgroundSprite;
    public float mBeginX;
    public float mBeginY;
    public final HoloOvercastConfig mConfig;
    public Context mContext;
    public long mCurrentTime;
    public float mDeltaTime;
    public int mFps;
    public Runnable mFpsResetRunnable;
    public String mImagePath;
    public final long mInitTime;
    public final Boolean mIsDarkMode;
    public long mPreviousTime;
    public FrameBuffer mRenderPass;
    public Texture mTextureBackground;
    public TextureBinder mTextureBinder;
    public BackgroundTextureCache mTextureCache;
    public Texture[] mTextureImages;
    public ShaderProgram mTextureProgram;
    public Texture mTextureSrc;
    public Texture mTextureSrcG;
    public Texture mTextureSrcR;
    public final int numFrames;
    public int numPacks;
    public boolean overwriteTexture;
    public VideoFrameExtractor videoFrameExtractor;

    public HoloOvercast(WeatherEffectViewInterface weatherEffectViewInterface, int i, int i2, String str, AdditionInfo additionInfo, boolean z) {
        super(weatherEffectViewInterface, i, i2);
        this.frameId = 0;
        this.numPacks = 0;
        this.mBeginX = 0.0f;
        this.mBeginY = 0.0f;
        HoloOvercastConfig holoOvercastConfig = new HoloOvercastConfig();
        this.mConfig = holoOvercastConfig;
        this.mInitTime = System.nanoTime();
        this.mFps = 30;
        this.MAXTIME = 30L;
        this.mCurrentTime = 0L;
        this.mPreviousTime = 0L;
        this.mDeltaTime = 0.0f;
        this.overwriteTexture = false;
        this.mFpsResetRunnable = new Runnable() { // from class: com.oplus.weathereffect.holographic.HoloOvercast.2
            @Override // java.lang.Runnable
            public void run() {
                HoloOvercast.this.mFps = 30;
            }
        };
        this.mContext = weatherEffectViewInterface.getContext();
        this.mIsDarkMode = Boolean.valueOf(z);
        this.mAdditionInfo = additionInfo == null ? new AdditionInfo() : additionInfo;
        int i3 = holoOvercastConfig.NUM_FRAMES;
        this.numFrames = i3;
        this.numPacks = (i3 + 1) / 2;
        init(i, i2, str);
    }

    private void init(int i, int i2, String str) {
        this.mTextureProgram = new ShaderProgram("holographic/base.vert", "holographic/overcast_merged_bitmaps.frag");
        this.mBackground = new BackgroundVertices(true, false);
        this.mBackgroundAnti = new BackgroundVertices(true, true);
        this.mBackgroundSprite = new BackgroundSprite(true, false);
        this.mTextureBinder = new DefaultTextureBinder(0, 0, 6);
        this.mTextureCache = new BackgroundTextureCache();
        resize(i, i2);
        this.mTextureImages = new Texture[this.numPacks];
        this.mImagePath = str;
        int sunsetTime = this.mAdditionInfo.getTimeInfo().getSunsetTime();
        int sunriseTime = this.mAdditionInfo.getTimeInfo().getSunriseTime();
        int currentTime = this.mAdditionInfo.getTimeInfo().getCurrentTime();
        if (currentTime >= sunsetTime || currentTime < sunriseTime) {
            generateBgTexture(i, i2, false);
        } else if (this.mIsDarkMode.booleanValue()) {
            generateBgTexture(i, i2, false);
        } else {
            generateBgTexture(i, i2, true);
        }
        Texture texture = this.mTextureBackground;
        Texture.TextureFilter textureFilter = Texture.TextureFilter.Linear;
        texture.setFilter(textureFilter, textureFilter);
        Texture texture2 = this.mTextureBackground;
        Texture.TextureWrap textureWrap = Texture.TextureWrap.ClampToEdge;
        texture2.setWrap(textureWrap, textureWrap);
        VideoFrameExtractor videoFrameExtractor = new VideoFrameExtractor(this.numFrames, false, true, false);
        this.videoFrameExtractor = videoFrameExtractor;
        try {
            this.frameExtractor = new FrameExtractor(videoFrameExtractor, 6408, 5121, this.mContext.getAssets().openFd(this.mConfig.VIDEO_PATH));
            ExecutorService newSingleThreadExecutor = Executors.newSingleThreadExecutor();
            this.executorService = newSingleThreadExecutor;
            this.future = newSingleThreadExecutor.submit(this.frameExtractor);
            Log.d("HoloOvercast", "HoloOvercastEffect created!");
            setContinuousRendering(true);
            this.mPreviousTime = System.nanoTime();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public void resize(int i, int i2) {
        super.resize(i, i2);
        checkRenderPass();
        Dispose.dispose(this.mBackgroundSprite);
        this.mBackgroundSprite.create();
        this.mBackgroundSprite.resize(getWidth(), getHeight());
        Dispose.dispose(this.mTextureCache);
        this.mTextureCache.create(this.mTextureBinder);
        this.mTextureCache.resize(getWidth(), getHeight());
    }

    private void checkRenderPass() {
        if (this.mRenderPass == null) {
            Debugger.d("HoloOvercast", "mRenderPass created.");
            FrameBuffer frameBuffer = new FrameBuffer(PixelFormat.RGBA_8888, getWidth(), getHeight(), false);
            this.mRenderPass = frameBuffer;
            Texture texture = (Texture) frameBuffer.getColorBufferTexture();
            Texture.TextureFilter textureFilter = Texture.TextureFilter.Linear;
            texture.setFilter(textureFilter, textureFilter);
        }
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public void renderContent(float f) {
        if (updateBackgroundTexture()) {
            if (this.mRenderPass == null) {
                this.mRenderPass = new FrameBuffer(PixelFormat.RGBA_8888, getWidth(), getHeight(), false);
            }
            this.mTextureBinder.begin();
            this.mRenderPass.begin();
            GLES20.glDisable(3042);
            GLES20.glBlendFunc(1, 0);
            this.mTextureProgram.begin();
            this.mTextureProgram.setUniformi("s_TextureMap", this.mTextureBinder.bind(this.mTextureSrc));
            this.mTextureProgram.setUniformi("s_BackgroundMap", this.mTextureBinder.bind(this.mTextureBackground));
            this.mTextureProgram.setUniformf("u_resolution", getWidth(), getHeight());
            this.mTextureProgram.setUniformf("z_scaleX", 1.0f);
            this.mTextureProgram.setUniformf("z_scaleY", 1.0f);
            this.mTextureProgram.setUniformf("z_beginX", this.mBeginX);
            this.mTextureProgram.setUniformf("z_beginY", this.mBeginY);
            this.mTextureProgram.setUniformf("u_stretch", HoloOvercastConfig.STRETCH);
            this.mTextureProgram.setUniformf("u_alpha", getAlpha());
            this.mBackgroundAnti.draw(this.mTextureProgram);
            this.mTextureProgram.end();
            this.mRenderPass.end(0, 0, getWidth(), getHeight());
            this.frameId = (this.frameId + 1) % this.mConfig.NUM_FRAMES;
            this.mCurrentTime = System.nanoTime();
            float f2 = (this.mCurrentTime - this.mPreviousTime) / 1000000.0f;
            this.mDeltaTime = f2;
            if (30.0f > f2) {
                try {
                    Thread.sleep((long) (30.0f - f2));
                    this.mCurrentTime = System.nanoTime();
                    this.mDeltaTime = (this.mCurrentTime - this.mPreviousTime) / 1000000.0f;
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            this.mPreviousTime = System.nanoTime();
            GLES20.glEnable(3042);
            GLES20.glBlendFunc(770, 771);
            this.mBackgroundSprite.setTexture((Texture) this.mRenderPass.getColorBufferTexture(), false);
            this.mBackgroundSprite.render(this.mTextureBinder);
            this.mTextureBinder.end();
        }
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public boolean isNeedBgEffect() {
        return isFadingOut();
    }

    @Override // com.oplus.weathereffect.WeatherEffect
    public int requiredFPS() {
        return this.mFps;
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplus.weathereffect.controller.LongTouchListener
    public void onLongTouchDown() {
        super.onLongTouchDown();
        WeatherEffectViewInterface weatherEffectViewInterface = this.mWeatherSurfaceView;
        if (weatherEffectViewInterface != null) {
            weatherEffectViewInterface.removeCallbacks(this.mFpsResetRunnable);
        }
        this.mFps = 60;
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplus.weathereffect.controller.LongTouchListener
    public void onLongTouchMove(float f, float f2, float f3, float f4) {
        processTouchEventMove(f, f2);
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplus.weathereffect.controller.LongTouchListener
    public void onLongTouchUp() {
        WeatherEffectViewInterface weatherEffectViewInterface = this.mWeatherSurfaceView;
        if (weatherEffectViewInterface != null) {
            weatherEffectViewInterface.postDelayed(this.mFpsResetRunnable, 600L);
        }
    }

    private void processTouchEventMove(final float f, float f2) {
        postRunnable(new Runnable() { // from class: com.oplus.weathereffect.holographic.HoloOvercast.3
            @Override // java.lang.Runnable
            public void run() {
                try {
                    HoloOvercast.this.getWidth();
                } catch (IllegalArgumentException e) {
                    Debugger.e("HoloOvercast", e.getMessage());
                }
            }
        });
        this.mWeatherSurfaceView.requestRender(true);
    }

    private boolean updateBackgroundTexture() {
        Texture[] textureArr = this.mTextureImages;
        int i = this.frameId;
        if (textureArr[i / 2] == null || this.overwriteTexture) {
            if (i == 0) {
                textureArr[i / 2] = new Texture(this.mConfig.FIRST_FRAME_PATH);
                if (this.frameId != this.numFrames - 1) {
                    this.overwriteTexture = true;
                }
            } else if (!this.videoFrameExtractor.frameAvailable[i].get()) {
                this.frameId--;
            } else {
                if (this.overwriteTexture) {
                    this.mTextureImages[this.frameId / 2].dispose();
                    this.mTextureImages[this.frameId / 2] = null;
                }
                synchronized (this.videoFrameExtractor.mSyncBitmaps) {
                    VideoFrameExtractor videoFrameExtractor = this.videoFrameExtractor;
                    if (videoFrameExtractor.mDisposedBitmaps) {
                        return false;
                    }
                    Texture[] textureArr2 = this.mTextureImages;
                    int i2 = this.frameId;
                    textureArr2[i2 / 2] = new Texture(videoFrameExtractor.bitmaps[i2 / 2]);
                    int i3 = this.frameId;
                    if (i3 != this.numFrames - 1 && i3 % 2 == 0 && !this.videoFrameExtractor.frameAvailable[i3 + 1].get()) {
                        this.overwriteTexture = true;
                    } else {
                        this.overwriteTexture = false;
                        synchronized (this.videoFrameExtractor.mSyncBitmaps) {
                            try {
                                VideoFrameExtractor videoFrameExtractor2 = this.videoFrameExtractor;
                                if (!videoFrameExtractor2.mDisposedBitmaps) {
                                    videoFrameExtractor2.bitmaps[this.frameId / 2].recycle();
                                    this.videoFrameExtractor.bitmaps[this.frameId / 2] = null;
                                }
                            } catch (Throwable th) {
                                throw th;
                            }
                        }
                    }
                    if (this.frameId == this.numFrames - 1) {
                        this.frameExtractor = null;
                        this.videoFrameExtractor = null;
                    }
                }
            }
        }
        Texture texture = this.mTextureImages[this.frameId / 2];
        this.mTextureSrc = texture;
        Texture.TextureFilter textureFilter = Texture.TextureFilter.Linear;
        texture.setFilter(textureFilter, textureFilter);
        Texture texture2 = this.mTextureSrc;
        Texture.TextureWrap textureWrap = Texture.TextureWrap.ClampToEdge;
        texture2.setWrap(textureWrap, textureWrap);
        return true;
    }

    @Override // com.oplus.weathereffect.WeatherEffect, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Debugger.d("HoloOvercast", "HoloOvercast disposed!");
        this.future.cancel(true);
        this.executorService.shutdown();
        Dispose.dispose(this.mTextureProgram);
        Dispose.dispose(this.mBackground);
        Dispose.dispose(this.mBackgroundAnti);
        Dispose.dispose(this.mBackgroundSprite);
        Dispose.dispose(this.mTextureCache);
        Dispose.dispose(this.mRenderPass);
        Texture texture = this.mTextureSrc;
        if (texture != null) {
            Dispose.dispose(texture);
        }
        Texture texture2 = this.mTextureSrcR;
        if (texture2 != null) {
            Dispose.dispose(texture2);
        }
        Texture texture3 = this.mTextureSrcG;
        if (texture3 != null) {
            Dispose.dispose(texture3);
        }
        Dispose.dispose(this.mTextureBackground);
        for (int i = 0; i < this.numPacks; i++) {
            Texture texture4 = this.mTextureImages[i];
            if (texture4 != null) {
                texture4.dispose();
                this.mTextureImages[i] = null;
            }
        }
        this.mRenderPass = null;
        this.mTextureSrc = null;
        this.mTextureSrcR = null;
        this.mTextureSrcG = null;
        this.mTextureBackground = null;
        VideoFrameExtractor videoFrameExtractor = this.videoFrameExtractor;
        if (videoFrameExtractor != null) {
            videoFrameExtractor.deleteBitmaps();
        }
        setContinuousRendering(false);
    }

    public final void generateBgTexture(int i, int i2, boolean z) {
        GenerateBackground generateBackground = new GenerateBackground();
        generateBackground.setSize(i, i2);
        if (z) {
            this.mTextureBackground = generateBackground.createBgTexture(PLANE_TEXTURE_DAY_COLOR);
        } else {
            this.mTextureBackground = generateBackground.createBgTexture(PLANE_TEXTURE_NIGHT_COLOR);
        }
        generateBackground.dispose();
    }
}
