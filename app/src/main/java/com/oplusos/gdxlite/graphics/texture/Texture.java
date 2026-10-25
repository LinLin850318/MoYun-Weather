package com.oplusos.gdxlite.graphics.texture;

import android.graphics.Bitmap;
import android.opengl.GLES20;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.graphics.texture.TextureData;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class Texture extends GLTexture {
    public TextureData mData;

    public enum TextureFilter {
        Nearest(9728),
        Linear(9729),
        MipMap(9987),
        MipMapNearestNearest(9984),
        MipMapLinearNearest(9985),
        MipMapNearestLinear(9986),
        MipMapLinearLinear(9987);

        final int glEnum;

        TextureFilter(int i) {
            this.glEnum = i;
        }

        public int getGLEnum() {
            return this.glEnum;
        }
    }

    public enum TextureWrap {
        MirroredRepeat(33648),
        ClampToEdge(33071),
        Repeat(10497);

        final int glEnum;

        TextureWrap(int i) {
            this.glEnum = i;
        }

        public int getGLEnum() {
            return this.glEnum;
        }

    }

    public Texture(String str) {
        this(str, true, false);
    }

    public Texture(String str, boolean z, boolean z2) {
        this(TextureData.Factory.loadFromFile(str, z, z2));
    }

    public Texture(Bitmap bitmap) {
        this(new BitmapTextureData(bitmap, false, false));
    }

    public Texture(TextureData textureData) {
        this(3553, GLTool.glGenTexture(), textureData);
    }

    public Texture(int i, int i2, TextureData textureData) {
        super(i, i2);
        load(textureData);
    }

    public void load(TextureData textureData) {
        this.mData = textureData;
        if (!textureData.isPrepared()) {
            textureData.prepare();
        }
        bind();
        GLTexture.uploadImageData(3553, textureData);
        unsafeSetFilter(this.mMinFilter, this.mMagFilter, true);
        unsafeSetWrap(this.mUWrap, this.mVWrap, true);
        GLES20.glBindTexture(this.mTarget, 0);
    }

    public int getWidth() {
        return this.mData.getWidth();
    }

    public int getHeight() {
        return this.mData.getHeight();
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        TextureData textureData = this.mData;
        if (textureData != null) {
            textureData.dispose();
        }
        delete();
    }

    public String toString() {
        TextureData textureData = this.mData;
        if (textureData instanceof FileTextureData) {
            return textureData.toString();
        }
        return super.toString();
    }
}
