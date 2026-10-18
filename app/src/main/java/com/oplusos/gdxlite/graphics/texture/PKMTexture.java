package com.oplusos.gdxlite.graphics.texture;

import android.content.res.AssetManager;
import android.opengl.GLES20;
import android.os.Trace;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.utils.FileUtil;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class PKMTexture extends GLTexture {
    public final String mFilename;
    public final int mFormat;
    public int[] mTextureSize;

    public native void loadPkmTexture(AssetManager assetManager, String str, int i, int[] iArr);

    /* 墨云 v1.9.67：防御 native 库缺失。
     * OPPO 原版直接 System.loadLibrary("ETC2Loader")，若设备缺 so 会在 GL 线程抛
     * UnsatisfiedLinkError 直接杀掉整个进程（v1.9.66 线上事故）。
     * 加载失败时置 mNativeAvailable=false，load() 走占位纹理降级，绝不闪退。 */
    private static final boolean sNativeAvailable;

    static {
        boolean ok;
        try {
            System.loadLibrary("ETC2Loader");
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        sNativeAvailable = ok;
    }

    public PKMTexture(String str, int i) {
        this(str, i, 3553);
    }

    public PKMTexture(String str, int i, int i2) {
        super(i2, GLTool.glGenTexture());
        this.mTextureSize = new int[2];
        this.mFilename = str;
        this.mFormat = i;
        load();
    }

    public void load() {
        if (!sNativeAvailable) {
            // 降级：1x1 占位纹理，避免 GL 线程因缺 native 崩溃（引擎整体静默降级）
            GLES20.glTexImage2D(this.mTarget, 0, GLES20.GL_RGB, 1, 1, 0, GLES20.GL_RGB,
                GLES20.GL_UNSIGNED_BYTE, java.nio.ByteBuffer.wrap(new byte[]{(byte) 0x40, (byte) 0x50, (byte) 0x60}));
            unsafeSetFilter(this.mMinFilter, this.mMagFilter, true);
            unsafeSetWrap(this.mUWrap, this.mVWrap, true);
            GLES20.glBindTexture(this.mTarget, 0);
            return;
        }
        bind();
        Trace.beginSection("read texture");
        loadPkmTexture(FileUtil.getAssetManager(), this.mFilename, this.mFormat, this.mTextureSize);
        Trace.endSection();
        unsafeSetFilter(this.mMinFilter, this.mMagFilter, true);
        unsafeSetWrap(this.mUWrap, this.mVWrap, true);
        GLES20.glBindTexture(this.mTarget, 0);
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        delete();
    }
}
