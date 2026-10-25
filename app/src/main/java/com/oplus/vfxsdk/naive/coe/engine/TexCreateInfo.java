package com.oplus.vfxsdk.naive.coe.engine;

import android.graphics.Bitmap;
import java.nio.ByteBuffer;

/* loaded from: classes4.dex */
public class TexCreateInfo {
    private Bitmap bitmap;
    private Boolean createInMainCtx;
    private FilterMode filterMode;
    private boolean flipY;
    private int height;
    private ImageType imageType;
    private PixelFormat pixelFormat;
    private ByteBuffer rawBuffer;
    private String texturePath;
    private int width;
    private WrapMode wrapMode;

    /* loaded from: classes4.dex */
    public enum FilterMode {
        NEAREST,
        LINEAR
    }

    /* loaded from: classes4.dex */
    public enum ImageType {
        INVALID,
        TEXTURE_2D,
        TEXTURE_3D,
        TEXTURE_CUBE,
        TEXTURE_EXTERNAL
    }

    /* loaded from: classes4.dex */
    public enum PixelFormat {
        INVALID,
        RGB8Unorm,
        RGBA8Unorm,
        ETC2_RGB8Unorm,
        ETC2_RGBA8Unorm,
        ASTC_4x4_LDR,
        ASTC_4x4_sRGB,
        ASTC_5x5_LDR,
        ASTC_5x5_sRGB,
        ASTC_6x6_LDR,
        ASTC_6x6_sRGB,
        ASTC_8x8_LDR,
        ASTC_8x8_sRGB,
        ASTC_10x10_LDR,
        ASTC_10x10_sRGB,
        ASTC_12x12_LDR,
        ASTC_12x12_sRGB,
        RGB16SFloat,
        RGBA16SFloat,
        RGB32SFloat,
        RGBA32SFloat,
        ETC1_RGB8Unorm
    }

    /* loaded from: classes4.dex */
    public enum WrapMode {
        REPEAT,
        CLAMP,
        BORDER,
        MIRROR
    }

    public Bitmap getBitmap() {
        return this.bitmap;
    }

    public void setBitmap(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public void setImageType(ImageType imageType) {
        this.imageType = imageType;
    }

    public void setPixelFormat(PixelFormat pixelFormat) {
        this.pixelFormat = pixelFormat;
    }

    public void setWidth(int i) {
        this.width = i;
    }

    public void setHeight(int i) {
        this.height = i;
    }

    public void setWrapMode(WrapMode wrapMode) {
        this.wrapMode = wrapMode;
    }

    public void setFilterMode(FilterMode filterMode) {
        this.filterMode = filterMode;
    }

    public void setTexturePath(String str) {
        this.texturePath = str;
    }

    public void setFlipY(boolean z) {
        this.flipY = z;
    }

    public void setRawBuffer(ByteBuffer byteBuffer) {
        this.rawBuffer = byteBuffer;
    }

    public void setInMainCtx(Boolean bool) {
        this.createInMainCtx = bool;
    }

    public ImageType getImageType() {
        return this.imageType;
    }

    public PixelFormat getPixelFormat() {
        return this.pixelFormat;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    public WrapMode getWrapMode() {
        return this.wrapMode;
    }

    public FilterMode getFilterMode() {
        return this.filterMode;
    }

    public String getTexturePath() {
        return this.texturePath;
    }

    public boolean getFlipY() {
        return this.flipY;
    }

    public ByteBuffer getRawBuffer() {
        return this.rawBuffer;
    }

    public boolean getInMainCtx() {
        return this.createInMainCtx.booleanValue();
    }

    public TexCreateInfo() {
        this.imageType = ImageType.TEXTURE_2D;
        this.pixelFormat = PixelFormat.RGBA8Unorm;
        this.wrapMode = WrapMode.REPEAT;
        this.filterMode = FilterMode.NEAREST;
        this.flipY = false;
        this.texturePath = null;
        this.bitmap = null;
        this.rawBuffer = null;
        this.createInMainCtx = Boolean.FALSE;
    }

    public TexCreateInfo(Bitmap bitmap) {
        this.imageType = ImageType.TEXTURE_2D;
        this.pixelFormat = PixelFormat.RGBA8Unorm;
        this.wrapMode = WrapMode.REPEAT;
        this.filterMode = FilterMode.NEAREST;
        this.flipY = false;
        this.texturePath = null;
        this.rawBuffer = null;
        this.createInMainCtx = Boolean.FALSE;
        this.bitmap = bitmap;
    }

    public TexCreateInfo(ByteBuffer byteBuffer) {
        this.imageType = ImageType.TEXTURE_2D;
        this.pixelFormat = PixelFormat.RGBA8Unorm;
        this.wrapMode = WrapMode.REPEAT;
        this.filterMode = FilterMode.NEAREST;
        this.flipY = false;
        this.texturePath = null;
        this.bitmap = null;
        this.createInMainCtx = Boolean.FALSE;
        this.rawBuffer = byteBuffer;
    }

    public TexCreateInfo(String str, PixelFormat pixelFormat) {
        this.imageType = ImageType.TEXTURE_2D;
        this.pixelFormat = PixelFormat.RGBA8Unorm;
        this.wrapMode = WrapMode.REPEAT;
        this.filterMode = FilterMode.NEAREST;
        this.flipY = false;
        this.bitmap = null;
        this.rawBuffer = null;
        this.createInMainCtx = Boolean.FALSE;
        this.texturePath = str;
        this.pixelFormat = pixelFormat;
    }
}
