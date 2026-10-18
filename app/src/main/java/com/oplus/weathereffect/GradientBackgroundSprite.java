package com.oplus.weathereffect;

import com.oplusos.gdxlite.graphics.framebuffer.FrameBuffer;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.sprite.Sprite;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Dispose;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class GradientBackgroundSprite extends Sprite {
    public float mAlpha = 1.0f;
    public final boolean mAnti;
    public BackgroundVertices mBackground;
    public ShaderProgram mBgProgram;
    public FrameBuffer mFrameBuffer;
    public float mGradientPercent;
    public Texture mTextureDst;
    public Texture mTextureSrc;

    public GradientBackgroundSprite(boolean z) {
        this.mAnti = z;
    }

    public void setTexture(Texture texture, Texture texture2) {
        this.mTextureSrc = texture;
        Texture.TextureFilter textureFilter = Texture.TextureFilter.Linear;
        texture.setFilter(textureFilter, textureFilter);
        Texture texture3 = this.mTextureSrc;
        Texture.TextureWrap textureWrap = Texture.TextureWrap.ClampToEdge;
        texture3.setWrap(textureWrap, textureWrap);
        this.mTextureDst = texture2;
        texture2.setFilter(textureFilter, textureFilter);
        this.mTextureDst.setWrap(textureWrap, textureWrap);
    }

    public void setGradientPercent(float f) {
        this.mGradientPercent = f;
    }

    public void setAlpha(float f) {
        this.mAlpha = f;
    }

    public void create() {
        this.mBgProgram = new ShaderProgram("gradient/bg.vert", "gradient/bg.frag");
        this.mBackground = new BackgroundVertices(true, this.mAnti);
    }

    public void render(float f, TextureBinder textureBinder) {
        textureBinder.begin();
        this.mBgProgram.begin();
        this.mBgProgram.setUniformf("u_ratio", this.mGradientPercent);
        this.mBgProgram.setUniformi("u_texSrc", textureBinder.bind(this.mTextureSrc));
        this.mBgProgram.setUniformi("u_texDst", textureBinder.bind(this.mTextureDst));
        this.mBgProgram.setUniformf("u_alpha", this.mAlpha);
        this.mBackground.draw(this.mBgProgram);
        this.mBgProgram.end();
        textureBinder.end();
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Dispose.dispose(this.mFrameBuffer);
        this.mFrameBuffer = null;
        Dispose.dispose(this.mTextureSrc);
        Dispose.dispose(this.mTextureDst);
        Dispose.dispose(this.mBgProgram);
        Dispose.dispose(this.mBackground);
    }
}
