package com.oplusos.gdxlite.graphics.framebuffer;

import android.graphics.Bitmap;
import android.opengl.GLES20;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.texture.TextureData;
import com.oplusos.gdxlite.utils.GdxRuntimeException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ByteTextureData implements TextureData {
    public ByteBuffer mBuffer;
    public final PixelFormat mFormat;
    public final int mHeight;
    public boolean mPrepared = false;
    public final int mWidth;

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public boolean useMipMaps() {
        return false;
    }

    public ByteTextureData(PixelFormat pixelFormat, int i, int i2) {
        if (pixelFormat == null) {
            throw new GdxRuntimeException("PixelFormat cannot be null.");
        }
        this.mFormat = pixelFormat;
        this.mWidth = i;
        this.mHeight = i2;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public void consumeCustomData(int i) {
        GLES20.glTexParameteri(i, 33084, 0);
        GLES20.glTexParameteri(i, 33085, 0);
        GLES20.glTexImage2D(i, 0, this.mFormat.internalFormat(), getWidth(), getHeight(), 0, this.mFormat.format(), this.mFormat.type(), this.mBuffer);
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public Bitmap consumeBitmap() {
        throw new GdxRuntimeException("This TextureData implementation does not return a Bitmap");
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        ByteBuffer byteBuffer = this.mBuffer;
        if (byteBuffer != null) {
            byteBuffer.clear();
            this.mBuffer = null;
        }
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public boolean disposeBitmap() {
        throw new GdxRuntimeException("This TextureData implementation does not return a Bitmap");
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public int getHeight() {
        return this.mHeight;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public int getWidth() {
        return this.mWidth;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public TextureData.TextureDataType getType() {
        return TextureData.TextureDataType.CUSTOM;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public boolean isPrepared() {
        return this.mPrepared;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.TextureData
    public void prepare() {
        if (!this.mPrepared) {
            ByteBuffer allocateDirect = ByteBuffer.allocateDirect(((this.mWidth * this.mHeight) * this.mFormat.bitsPerPixel()) / 8);
            this.mBuffer = allocateDirect;
            allocateDirect.order(ByteOrder.nativeOrder());
            this.mPrepared = true;
            return;
        }
        throw new GdxRuntimeException("Already prepared");
    }
}
