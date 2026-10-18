package com.oplusos.gdxlite.graphics.texture;

import com.oplusos.gdxlite.graphics.texture.Texture;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class TextureDescriptor implements Comparable<TextureDescriptor> {
    public GLTexture mTexture = null;
    public Texture.TextureFilter magFilter;
    public Texture.TextureFilter minFilter;
    public Texture.TextureWrap uWrap;
    public Texture.TextureWrap vWrap;

    public void set(GLTexture gLTexture, Texture.TextureFilter textureFilter, Texture.TextureFilter textureFilter2, Texture.TextureWrap textureWrap, Texture.TextureWrap textureWrap2) {
        this.mTexture = gLTexture;
        this.minFilter = textureFilter;
        this.magFilter = textureFilter2;
        this.uWrap = textureWrap;
        this.vWrap = textureWrap2;
    }

    public boolean equals(Object obj) {
        if (obj == null) {
            return false;
        }
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof TextureDescriptor)) {
            return false;
        }
        TextureDescriptor textureDescriptor = (TextureDescriptor) obj;
        return textureDescriptor.mTexture == this.mTexture && textureDescriptor.minFilter == this.minFilter && textureDescriptor.magFilter == this.magFilter && textureDescriptor.uWrap == this.uWrap && textureDescriptor.vWrap == this.vWrap;
    }

    public int hashCode() {
        GLTexture gLTexture = this.mTexture;
        long handle = ((((((((((gLTexture == null ? 0 : gLTexture.mTarget) * 811) + (gLTexture == null ? 0 : gLTexture.getHandle())) * 811) + (this.minFilter == null ? 0 : this.minFilter.getGLEnum())) * 811) + (this.magFilter == null ? 0 : this.magFilter.getGLEnum())) * 811) + (this.uWrap == null ? 0 : this.uWrap.getGLEnum())) * 811) + (this.vWrap != null ? this.vWrap.getGLEnum() : 0);
        return (int) ((handle >> 32) ^ handle);
    }

    @Override // java.lang.Comparable
    public int compareTo(TextureDescriptor textureDescriptor) {
        if (textureDescriptor == this) {
            return 0;
        }
        GLTexture gLTexture = this.mTexture;
        int i = gLTexture == null ? 0 : gLTexture.mTarget;
        GLTexture gLTexture2 = textureDescriptor.mTexture;
        int i2 = gLTexture2 == null ? 0 : gLTexture2.mTarget;
        if (i != i2) {
            return i - i2;
        }
        int handle = gLTexture == null ? 0 : gLTexture.getHandle();
        GLTexture gLTexture3 = textureDescriptor.mTexture;
        int handle2 = gLTexture3 == null ? 0 : gLTexture3.getHandle();
        if (handle != handle2) {
            return handle - handle2;
        }
        Texture.TextureFilter textureFilter = this.minFilter;
        if (textureFilter != textureDescriptor.minFilter) {
            if (textureFilter == null) {
                return 0;
            }
            int gLEnum = textureFilter.getGLEnum();
            Texture.TextureFilter textureFilter2 = textureDescriptor.minFilter;
            return gLEnum - (textureFilter2 != null ? textureFilter2.getGLEnum() : 0);
        }
        Texture.TextureFilter textureFilter3 = this.magFilter;
        if (textureFilter3 != textureDescriptor.magFilter) {
            if (textureFilter3 == null) {
                return 0;
            }
            int gLEnum2 = textureFilter3.getGLEnum();
            Texture.TextureFilter textureFilter4 = textureDescriptor.magFilter;
            return gLEnum2 - (textureFilter4 != null ? textureFilter4.getGLEnum() : 0);
        }
        Texture.TextureWrap textureWrap = this.uWrap;
        if (textureWrap != textureDescriptor.uWrap) {
            if (textureWrap == null) {
                return 0;
            }
            int gLEnum3 = textureWrap.getGLEnum();
            Texture.TextureWrap textureWrap2 = textureDescriptor.uWrap;
            return gLEnum3 - (textureWrap2 != null ? textureWrap2.getGLEnum() : 0);
        }
        Texture.TextureWrap textureWrap3 = this.vWrap;
        if (textureWrap3 == textureDescriptor.vWrap || textureWrap3 == null) {
            return 0;
        }
        int gLEnum4 = textureWrap3.getGLEnum();
        Texture.TextureWrap textureWrap4 = textureDescriptor.vWrap;
        return gLEnum4 - (textureWrap4 != null ? textureWrap4.getGLEnum() : 0);
    }
}
