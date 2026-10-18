package com.oplusos.gdxlite.graphics.texture;

import android.graphics.Bitmap;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.framebuffer.ByteTextureData;
import com.oplusos.gdxlite.graphics.framebuffer.FloatTextureData;
import com.oplusos.gdxlite.utils.Disposable;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public interface TextureData extends Disposable {

    public enum TextureDataType {
        BITMAP,
        CUSTOM
    }

    Bitmap consumeBitmap();

    void consumeCustomData(int i);

    boolean disposeBitmap();

    int getHeight();

    TextureDataType getType();

    int getWidth();

    boolean isPrepared();

    void prepare();

    boolean useMipMaps();

    public static class Factory {
        public static TextureData loadFromFile(String str, boolean z, boolean z2) {
            return new FileTextureData(str, z, z2);
        }

        public static TextureData createWithFormat(PixelFormat pixelFormat, int i, int i2) {
            int type = pixelFormat.type();
            if (type == 5121) {
                return new ByteTextureData(pixelFormat, i, i2);
            }
            if (type == 5126 || type == 5131) {
                return new FloatTextureData(pixelFormat, i, i2);
            }
            return new GLOnlyTextureData(i, i2, 0, pixelFormat);
        }
    }
}
