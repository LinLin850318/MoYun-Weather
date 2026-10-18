package com.oplusos.gdxlite.graphics.sprite;

import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Dispose;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class BackgroundSprite extends Sprite {
    public final boolean mAnti;
    public ShaderProgram mProgram;
    public Texture mTextureBg;
    public boolean mTextureDisposable = true;
    public final boolean mVBOEnable;
    public BackgroundVertices mVertices;

    public BackgroundSprite(boolean z, boolean z2) {
        this.mVBOEnable = z;
        this.mAnti = z2;
    }

    public void setTexture(Texture texture, boolean z) {
        this.mTextureBg = texture;
        this.mTextureDisposable = z;
    }

    public void create() {
        this.mProgram = new ShaderProgram("com/oplusos/gdxlite/common/bg.vert", "com/oplusos/gdxlite/common/bg.frag");
        this.mVertices = new BackgroundVertices(this.mVBOEnable, this.mAnti);
    }

    public void render(TextureBinder textureBinder) {
        render(0.0f, textureBinder);
    }

    public void render(float f, TextureBinder textureBinder) {
        this.mProgram.begin();
        this.mProgram.setUniformi("u_tex0", textureBinder.bind(this.mTextureBg));
        this.mVertices.draw(this.mProgram);
        this.mProgram.end();
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Dispose.dispose(this.mProgram);
        Dispose.dispose(this.mVertices);
        if (this.mTextureDisposable) {
            Dispose.dispose(this.mTextureBg);
        }
    }
}
